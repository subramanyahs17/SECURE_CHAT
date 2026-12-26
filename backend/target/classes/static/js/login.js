/**
 * SecureChat Login Form Handler
 * Submits person-name login request to Spring Boot REST API (/api/users/login),
 * stores active session in sessionStorage (isolated per browser window/tab),
 * and redirects to chat dashboard.
 */

document.addEventListener('DOMContentLoaded', () => {
    initTheme();

    const loginForm = document.getElementById('login-form');
    const usernameInput = document.getElementById('username-input');
    const errorBanner = document.getElementById('error-banner');

    // Auto redirect if session already active in this tab
    const savedUser = sessionStorage.getItem('secure_chat_user') || localStorage.getItem('secure_chat_user');
    if (savedUser && window.location.pathname.endsWith('login.html')) {
        window.location.href = 'chat.html';
        return;
    }

    if (loginForm) {
        loginForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            errorBanner.style.display = 'none';

            const username = usernameInput.value.trim();
            if (!username) {
                showError('Please enter your name');
                return;
            }

            try {
                const response = await fetch('/api/users/login', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ username: username })
                });

                if (!response.ok) {
                    throw new Error('Login failed. Please try again.');
                }

                const user = await response.json();
                // Store in sessionStorage so different tabs/windows can log in as different users simultaneously
                sessionStorage.setItem('secure_chat_user', JSON.stringify(user));
                localStorage.setItem('secure_chat_user', JSON.stringify(user));

                // Redirect to Chat Dashboard
                window.location.href = 'chat.html';
            } catch (err) {
                showError(err.message || 'Unable to connect to server');
            }
        });
    }
});

function showError(message) {
    const errorBanner = document.getElementById('error-banner');
    if (errorBanner) {
        errorBanner.textContent = message;
        errorBanner.style.display = 'block';
    }
}
