/**
 * SecureChat Active Conversation & Messaging Module
 * WhatsApp-style: your sent message appears instantly in the open chat,
 * is saved on the server, and your friend sees it live or when they open the chat.
 */

let activeRecipient = null;
let currentConversationId = null;
let typingTimeout = null;

function getCurrentUser() {
    const userStr = sessionStorage.getItem('secure_chat_user') || localStorage.getItem('secure_chat_user');
    return userStr ? JSON.parse(userStr) : null;
}

function sameId(a, b) {
    return a != null && b != null && Number(a) === Number(b);
}

async function selectUserConversation(user) {
    activeRecipient = user;

    document.querySelectorAll('.user-item').forEach(item => item.classList.remove('active'));
    const selectedItem = document.querySelector(`.user-item[data-user-id="${user.id}"]`);
    if (selectedItem) selectedItem.classList.add('active');

    document.getElementById('empty-state').style.display = 'none';
    const chatView = document.getElementById('active-chat-view');
    chatView.style.display = 'flex';
    chatView.classList.add('is-open');
    document.getElementById('active-user-name').textContent = user.username;

    const isOnline = user.status === 'ONLINE';
    document.getElementById('active-user-status').textContent = isOnline ? '🟢 Online' : '⚪ Offline';

    const messageInput = document.getElementById('message-input');
    if (messageInput) {
        messageInput.disabled = false;
        messageInput.placeholder = 'Type a message...';
        messageInput.focus();
    }

    try {
        const currentUser = getCurrentUser();
        const response = await fetch(`/api/chat/conversation?userOneId=${currentUser.id}&userTwoId=${user.id}`);
        if (!response.ok) throw new Error('Failed to open conversation');
        currentConversationId = await response.json();
        await loadConversationMessages(currentConversationId);
    } catch (e) {
        console.error('[Chat] Error initializing conversation:', e);
    }
}

async function loadConversationMessages(conversationId) {
    if (conversationId == null) return;

    try {
        const response = await fetch(`/api/chat/messages/${conversationId}`);
        if (!response.ok) throw new Error('Failed to load messages');
        const messages = await response.json();

        const messageArea = document.getElementById('message-area');
        messageArea.innerHTML = '';

        const currentUser = getCurrentUser();
        if (!messages || messages.length === 0) {
            showEmptyConversationHint();
        } else {
            messages.forEach(msg => {
                renderMessageBubble(msg, currentUser.id, false);
            });
        }

        scrollToBottom();
    } catch (e) {
        console.error('[Chat] Error loading messages:', e);
    }
}

function showEmptyConversationHint() {
    const messageArea = document.getElementById('message-area');
    if (!messageArea || messageArea.querySelector('.empty-thread-hint')) return;
    const hint = document.createElement('div');
    hint.className = 'empty-thread-hint';
    hint.textContent = 'No messages yet. Send a message to start the chat.';
    messageArea.appendChild(hint);
}

function clearEmptyConversationHint() {
    const hint = document.querySelector('#message-area .empty-thread-hint');
    if (hint) hint.remove();
}

function renderMessageBubble(msg, currentUserId, animate = true) {
    const messageArea = document.getElementById('message-area');
    if (!messageArea || !msg) return;

    const messageId = msg.id != null ? String(msg.id) : (msg.messageId != null ? String(msg.messageId) : null);
    if (messageId && messageArea.querySelector(`[data-message-id="${messageId}"]`)) {
        return;
    }

    clearEmptyConversationHint();

    const isOutgoing = sameId(msg.senderId, currentUserId);
    const wrapper = document.createElement('div');
    wrapper.className = `message-wrapper ${isOutgoing ? 'outgoing' : 'incoming'}`;
    if (!animate) wrapper.classList.add('no-anim');
    if (messageId) wrapper.dataset.messageId = messageId;

    wrapper.innerHTML = `
        <div class="message-bubble">${escapeHTML(msg.content || '')}</div>
        <div class="message-meta">
            <span>${formatTime(msg.timestamp)}</span>
            ${isOutgoing ? '<span class="message-ticks">✓✓</span>' : ''}
            <span class="message-encryption-tag">🔒 AES-256</span>
        </div>
    `;

    messageArea.appendChild(wrapper);
    scrollToBottom();
}

function handleIncomingChatMessage(frame) {
    const currentUser = getCurrentUser();
    if (!currentUser || !frame) return;
    if (sameId(frame.senderId, currentUser.id)) return;

    const incoming = {
        id: frame.messageId,
        senderId: frame.senderId,
        senderUsername: frame.senderUsername,
        content: frame.content,
        timestamp: frame.timestamp
    };

    const isThisChatOpen = activeRecipient && sameId(activeRecipient.id, frame.senderId)
        && currentConversationId != null
        && (frame.conversationId == null || sameId(frame.conversationId, currentConversationId));

    if (isThisChatOpen) {
        renderMessageBubble(incoming, currentUser.id, true);
    } else {
        incrementUnreadBadge(frame.senderId);
        updateSidebarPreview(frame.senderId, frame.content);
    }
}

async function sendChatMessage() {
    const input = document.getElementById('message-input');
    const content = input.value.trim();
    if (!content || !activeRecipient) return;

    const currentUser = getCurrentUser();
    if (!currentUser) return;

    input.value = '';
    input.focus();
    clearEmptyConversationHint();

    const localMsg = {
        senderId: currentUser.id,
        senderUsername: currentUser.username,
        content: content,
        timestamp: new Date().toISOString()
    };
    renderMessageBubble(localMsg, currentUser.id, true);
    updateSidebarPreview(activeRecipient.id, content);

    try {
        const response = await fetch('/api/chat/send', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                senderId: currentUser.id,
                recipientId: activeRecipient.id,
                content: content
            })
        });

        if (!response.ok) throw new Error('Failed to send message via API');
        const savedMsg = await response.json();
        currentConversationId = savedMsg.conversationId;

        const lastBubble = document.querySelector('#message-area .message-wrapper.outgoing:last-child');
        if (lastBubble && savedMsg.id != null && !lastBubble.dataset.messageId) {
            lastBubble.dataset.messageId = String(savedMsg.id);
        }

        wsClient.sendFrame({
            type: 'CHAT_MESSAGE',
            conversationId: savedMsg.conversationId,
            messageId: savedMsg.id,
            senderId: currentUser.id,
            senderUsername: currentUser.username,
            recipientId: activeRecipient.id,
            content: content,
            timestamp: savedMsg.timestamp
        });
    } catch (e) {
        console.error('[Chat] Failed to send message:', e);
        const lastBubble = document.querySelector('#message-area .message-wrapper.outgoing:last-child');
        if (lastBubble) {
            lastBubble.classList.add('failed');
            const meta = lastBubble.querySelector('.message-meta');
            if (meta) {
                const fail = document.createElement('span');
                fail.className = 'message-failed';
                fail.textContent = 'Not sent';
                meta.appendChild(fail);
            }
        }
    }
}

function handleTypingInput() {
    if (!activeRecipient) return;
    const currentUser = getCurrentUser();
    if (!currentUser) return;

    wsClient.sendFrame({
        type: 'TYPING',
        senderId: currentUser.id,
        recipientId: activeRecipient.id,
        isTyping: true
    });

    clearTimeout(typingTimeout);
    typingTimeout = setTimeout(() => {
        wsClient.sendFrame({
            type: 'TYPING',
            senderId: currentUser.id,
            recipientId: activeRecipient.id,
            isTyping: false
        });
    }, 2000);
}

function showTypingIndicator(senderId, isTyping) {
    if (activeRecipient && sameId(activeRecipient.id, senderId)) {
        const indicator = document.getElementById('typing-indicator');
        if (indicator) {
            indicator.style.display = isTyping ? 'inline' : 'none';
        }
    }
}

function scrollToBottom() {
    const messageArea = document.getElementById('message-area');
    if (messageArea) {
        requestAnimationFrame(() => {
            messageArea.scrollTop = messageArea.scrollHeight;
        });
    }
}
