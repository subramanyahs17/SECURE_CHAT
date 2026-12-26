# Secure Chat Application

A secure, real-time, multi-user web chat application built with **Java 17/23**, **Spring Boot 3.3.0**, **Spring Data JPA**, **MySQL**, **AES-GCM Authenticated Encryption**, **WebSockets**, and a modern **HTML5/CSS3/Vanilla JS** responsive web interface.

---

## 🌟 Features

- **Person-Name Login**: Enter your name (e.g. Rajath, Harish, Rahul, Akash) to join instantly.
- **Private One-to-One Chat**: Select any contact from the sidebar to start a private conversation.
- **AES-GCM Encryption**: Every message is encrypted using `AES/GCM/NoPadding` with a unique 12-byte random IV generated via `SecureRandom`.
- **Anti-Tamper Security**: 128-bit GCM authentication tags detect and reject any corrupted or modified ciphertexts in MySQL.
- **MySQL Message Persistence**: Store users, conversations, and encrypted message payloads cleanly in MySQL.
- **Real-Time WebSocket Engine**: Instant bidirectional messaging without HTTP polling over `/ws`.
- **Online / Offline User Status**: Live green (🟢) and gray (⚪) status indicators broadcasted in real-time.
- **Typing Indicator**: Dynamic typing feedback ("Harish is typing...").
- **Java Multithreading**: `ExecutorService` thread pool for background message processing.
- **Modern Responsive UI**: Dark/Light mode toggle stored in `localStorage`, glassmorphism aesthetics, responsive mobile layout.

---

## 🏗️ Architecture & Project Structure

```
secure_chat_application/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/securechat/
│       │   │   ├── SecureChatApplication.java
│       │   │   ├── config/          (WebSocket & App Configuration)
│       │   │   ├── controller/      (REST Controllers & View Routes)
│       │   │   ├── dto/             (UserDTO, MessageDTO, LoginRequest)
│       │   │   ├── entity/          (User, Conversation, Message Entities)
│       │   │   ├── repository/      (Spring Data JPA Repositories)
│       │   │   ├── service/         (UserService, MessageService, Concurrency)
│       │   │   ├── websocket/       (ChatWebSocketEndpoint)
│       │   │   └── encryption/      (AESGCMService with SecureRandom IV)
│       │   └── resources/
│       │       ├── application.properties
│       │       └── static/          (Mirrored Web Assets)
│       └── test/
├── frontend/
│   ├── login.html
│   ├── chat.html
│   ├── css/          (variables.css, global.css, login.css, chat.css, etc.)
│   └── js/           (login.js, chat.js, websocket.js, users.js, utils.js)
├── database/
│   └── schema.sql
└── README.md
```

---

## 🗄️ Database Setup (MySQL)

1. Ensure MySQL Server (8.0+) is running on `localhost:3306`.
2. Import the schema using MySQL CLI or MySQL Workbench:
   ```sql
   mysql -u root -p < database/schema.sql
   ```
3. Update `backend/src/main/resources/application.properties` 
   ```

---

## 🚀 Running the Application

### Option 1: Run via Maven command line
Navigate to the root directory and run:
```powershell
mvn spring-boot:run -f backend/pom.xml
```

### Option 2: Run via Java JAR
```powershell
mvn clean package -f backend/pom.xml
java -jar backend/target/secure-chat-1.0.0.jar
```

### Option 3: Run from IDE (IntelliJ IDEA / VS Code / Eclipse)
Open the `backend/` folder and execute `SecureChatApplication.java`.

---

## 💻 Accessing the Application

1. Open your web browser to:
   ```
   http://localhost:8080/
   ```
2. Enter your name (e.g. `Rajath`) and click **[ JOIN CHAT ]**.
3. Open a second browser window (or Incognito tab) to `http://localhost:8080/`, log in as `Harish`, and begin real-time secure chatting!

---

## 🔒 Security Verification

To verify that message content is encrypted in MySQL with 0 plaintext leaks, execute:
```sql
USE secure_chat;
SELECT id, conversation_id, sender_id, encrypted_content, iv FROM messages;
```
Result shows only Base64 encoded ciphertexts and unique IVs!
