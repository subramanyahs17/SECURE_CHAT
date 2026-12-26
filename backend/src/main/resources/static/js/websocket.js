/**
 * SecureChat Real-Time WebSocket Client Engine
 * Connects to Spring Boot /ws endpoint, manages reconnects, and dispatches real-time frames.
 */

class WebSocketClient {
    constructor() {
        this.socket = null;
        this.callbacks = {};
        this.reconnectTimer = null;
        this.currentUser = null;
    }

    connect(user) {
        this.currentUser = user;
        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        const host = window.location.host || 'localhost:8080';
        const wsUrl = `${protocol}//${host}/ws`;

        console.log(`[WebSocket] Connecting to ${wsUrl}...`);
        this.socket = new WebSocket(wsUrl);

        this.socket.onopen = () => {
            console.log('[WebSocket] Connected cleanly!');
            // Send JOIN frame to register session with server
            this.sendFrame({
                type: 'JOIN',
                senderId: this.currentUser.id,
                senderUsername: this.currentUser.username
            });

            if (this.callbacks['onOpen']) this.callbacks['onOpen']();
        };

        this.socket.onmessage = (event) => {
            try {
                const frame = JSON.parse(event.data);
                if (this.callbacks['onFrame']) {
                    this.callbacks['onFrame'](frame);
                }
            } catch (e) {
                console.error('[WebSocket] Invalid frame JSON:', e);
            }
        };

        this.socket.onclose = () => {
            console.warn('[WebSocket] Connection closed. Retrying in 3 seconds...');
            if (this.callbacks['onClose']) this.callbacks['onClose']();
            
            // Auto Reconnect
            this.reconnectTimer = setTimeout(() => {
                this.connect(this.currentUser);
            }, 3000);
        };

        this.socket.onerror = (error) => {
            console.error('[WebSocket] Socket error encountered:', error);
        };
    }

    sendFrame(frame) {
        if (this.socket && this.socket.readyState === WebSocket.OPEN) {
            this.socket.send(JSON.stringify(frame));
        } else {
            console.warn('[WebSocket] Cannot send frame, socket not OPEN');
        }
    }

    on(event, callback) {
        this.callbacks[event] = callback;
    }
}

const wsClient = new WebSocketClient();
