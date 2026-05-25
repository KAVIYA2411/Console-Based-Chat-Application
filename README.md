# Console-Based Chat Application

A **real-time multi-user chat application** built with Java 21, Socket Programming, and Multithreading.

---

## Tech Stack

| Technology | Usage |
|---|---|
| **Java 21** | Language & runtime |
| **Socket Programming** | TCP client-server communication |
| **Multithreading / Virtual Threads** | Concurrent client handling |
| **ObjectInputStream / ObjectOutputStream** | Serialized message transmission |
| **CopyOnWriteArrayList** | Thread-safe client registry |

---

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│                       ChatServer                        │
│  ┌──────────────┐     ┌──────────────────────────────┐  │
│  │ ServerSocket │────▶│  Virtual Thread Pool          │  │
│  │  port: 5000  │     │  (one thread per client)      │  │
│  └──────────────┘     └──────────────────────────────┘  │
│                                   │                      │
│         ┌─────────────────────────┼────────────────┐    │
│         ▼                         ▼                ▼    │
│  ┌─────────────┐         ┌─────────────┐   ┌─────────────┐│
│  │ClientHandler│         │ClientHandler│   │ClientHandler││
│  │   Alice     │         │    Bob      │   │  Charlie    ││
│  └──────┬──────┘         └──────┬──────┘   └──────┬──────┘│
└─────────┼──────────────────────┼─────────────────┼───────┘
          │  ObjectStream         │                 │
   ┌──────▼──────┐        ┌──────▼──────┐   ┌──────▼──────┐
   │ ChatClient  │        │ ChatClient  │   │ ChatClient  │
   │   Alice     │        │    Bob      │   │  Charlie    │
   │(console UI) │        │(console UI) │   │(console UI) │
   └─────────────┘        └─────────────┘   └─────────────┘
```

---

## Project Structure

```
ChatApp/
├── src/main/java/com/chatapp/
│   ├── common/
│   │   └── ChatMessage.java       # Serializable message model (shared)
│   ├── server/
│   │   ├── ChatServer.java        # Accepts connections, manages clients
│   │   └── ClientHandler.java     # One thread per connected client
│   └── client/
│       ├── ChatClient.java        # Console UI + sends messages
│       └── MessageReceiver.java   # Background thread reads from server
├── out/                           # Compiled .class files
├── compile.sh                     # Build script
├── run-server.sh                  # Start server
└── run-client.sh                  # Start client
```

---

## Quick Start

### 1. Compile
```bash
chmod +x compile.sh run-server.sh run-client.sh
./compile.sh
```

### 2. Start the Server (Terminal 1)
```bash
./run-server.sh          # default port 5000
./run-server.sh 8080     # custom port
```

### 3. Start Clients (Terminal 2, 3, ...)
```bash
./run-client.sh                    # localhost:5000
./run-client.sh 192.168.1.10 5000  # remote host
```

### 4. Start Clients Manually via java
```bash
java -cp out com.chatapp.client.ChatClient
```

---

## Chat Commands

| Command | Description |
|---|---|
| `<message>` | Broadcast message to all users |
| `/pm <username> <message>` | Send a private message |
| `/users` | Request online user list |
| `/quit` | Disconnect from the server |

---

## Key Concepts Demonstrated

### Socket Programming
- `ServerSocket` accepts incoming TCP connections on a port
- `Socket` represents each client connection with its own I/O streams
- `ObjectInputStream` / `ObjectOutputStream` serialize `ChatMessage` objects

### Multithreading
- **Server**: Java 21 Virtual Threads (`Thread.ofVirtual()`) — one per client, extremely lightweight
- **Client**: Background `MessageReceiver` thread reads incoming messages asynchronously
- **Thread Safety**: `CopyOnWriteArrayList` for the client registry; `synchronized` on `sendMessage()`

### Client-Server Architecture
- Server acts as a message broker — clients never communicate directly
- Broadcast pattern: server iterates all registered `ClientHandler`s
- Private messaging: server looks up recipient by username and delivers directly

### Exception Handling
- `EOFException` / `SocketException` — clean disconnect detection
- `IOException` — network failures
- Graceful shutdown hook via `Runtime.getRuntime().addShutdownHook()`

---

## Sample Session

```
╔══════════════════════════════════════════╗
║      Console Chat Application - Client   ║
╚══════════════════════════════════════════╝

Enter your username: Alice
Connecting to localhost:5000...
✓ Connected as 'Alice'
─────────────────────────────────────────
Commands:
  /pm <user> <msg>  — private message
  /users            — list online users
  /quit             — exit
─────────────────────────────────────────

[10:32:01] *** Bob joined the chat ***
You: Hello everyone!
[10:32:10] Alice: Hello everyone!
You: /pm Bob Hey Bob, private message!
[10:32:20] [SERVER] Private message sent to Bob
You: /quit
[Client] Goodbye!
```
