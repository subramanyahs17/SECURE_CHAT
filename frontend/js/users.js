/**
 * SecureChat Users Sidebar Management
 * Fetches registered users, renders sidebar items, and updates ONLINE/OFFLINE status & unread badges dynamically.
 */

let allUsers = [];
const unreadCounts = {}; // senderId -> count

async function loadUsers(currentUserId) {
    try {
        const response = await fetch(`/api/users/others/${currentUserId}`);
        if (!response.ok) throw new Error('Failed to load users');
        allUsers = await response.json();
        renderUserSidebar();
    } catch (error) {
        console.error('[Users] Error loading user list:', error);
    }
}

function renderUserSidebar() {
    const userListContainer = document.getElementById('user-list');
    if (!userListContainer) return;

    userListContainer.innerHTML = '';

    if (allUsers.length === 0) {
        userListContainer.innerHTML = `
            <div style="padding: 20px; text-align: center; color: var(--text-secondary); font-size: 13px;">
                No other users found. Open another browser window to log in as a second user!
            </div>
        `;
        return;
    }

    allUsers.forEach(user => {
        const userItem = document.createElement('div');
        userItem.className = 'user-item';
        userItem.dataset.userId = user.id;
        if (activeRecipient && sameId(activeRecipient.id, user.id)) {
            userItem.classList.add('active');
        }

        const isOnline = user.status === 'ONLINE';
        const initial = user.username.charAt(0).toUpperCase();
        const unread = unreadCounts[user.id] || 0;

        userItem.innerHTML = `
            <div class="user-avatar">
                ${initial}
                <div class="status-dot ${isOnline ? 'online' : 'offline'}" id="status-dot-${user.id}"></div>
            </div>
            <div class="user-info">
                <div style="display: flex; justify-content: space-between; align-items: center;">
                    <div class="user-name">${escapeHTML(user.username)}</div>
                    <div class="unread-badge" id="unread-badge-${user.id}" style="${unread > 0 ? 'display: inline-block;' : 'display: none;'} background: var(--accent-primary); color: #fff; font-size: 11px; padding: 2px 6px; border-radius: 10px; font-weight: 700;">
                        ${unread}
                    </div>
                </div>
                <div class="user-status-text" id="status-text-${user.id}">
                    ${isOnline ? '🟢 Online' : '⚪ Offline'}
                </div>
                <div class="user-last-message" id="last-message-${user.id}"></div>
            </div>
        `;

        userItem.addEventListener('click', () => {
            clearUnreadBadge(user.id);
            selectUserConversation(user);
        });
        userListContainer.appendChild(userItem);
    });
}

function updateUserStatusInSidebar(userId, status) {
    let user = allUsers.find(u => u.id === userId);
    if (user) {
        user.status = status;
    } else {
        // If new user joined dynamically, refresh user list
        const currentUser = getCurrentUser ? getCurrentUser() : JSON.parse(sessionStorage.getItem('secure_chat_user') || localStorage.getItem('secure_chat_user'));
        if (currentUser && userId !== currentUser.id) {
            loadUsers(currentUser.id);
            return;
        }
    }

    const statusDot = document.getElementById(`status-dot-${userId}`);
    const statusText = document.getElementById(`status-text-${userId}`);

    if (statusDot && statusText) {
        const isOnline = status === 'ONLINE';
        statusDot.className = `status-dot ${isOnline ? 'online' : 'offline'}`;
        statusText.textContent = isOnline ? '🟢 Online' : '⚪ Offline';
    }
}

function incrementUnreadBadge(senderId) {
    unreadCounts[senderId] = (unreadCounts[senderId] || 0) + 1;
    const badge = document.getElementById(`unread-badge-${senderId}`);
    if (badge) {
        badge.textContent = unreadCounts[senderId];
        badge.style.display = 'inline-block';
    }
}

function clearUnreadBadge(senderId) {
    unreadCounts[senderId] = 0;
    const badge = document.getElementById(`unread-badge-${senderId}`);
    if (badge) {
        badge.style.display = 'none';
    }
}

function updateSidebarPreview(userId, text) {
    const preview = document.getElementById(`last-message-${userId}`);
    if (preview && text) {
        preview.textContent = text;
    }
}
