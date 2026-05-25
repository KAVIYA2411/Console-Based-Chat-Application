package com.chatapp.server;

import com.chatapp.common.ChatMessage;
import com.chatapp.common.ChatMessage.Type;

import java.io.*;
import java.net.Socket;

/**
 * ClientHandler runs on its own thread for each connected client.
 * It reads incoming messages and delegates them to ChatServer for broadcasting.
 */
public class ClientHandler implements Runnable {

    private final Socket         socket;
    private final ChatServer     server;
    private ObjectOutputStream   out;
    private ObjectInputStream    in;
    private String               username;

    public ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
    }

    // ── Thread entry point ────────────────────────────────────────────────────

    @Override
    public void run() {
        try {
            // Streams must be opened in this order (out first) to avoid deadlock
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in  = new ObjectInputStream(socket.getInputStream());

            // First message from the client is always their chosen username
            ChatMessage joinMsg = (ChatMessage) in.readObject();
            username = joinMsg.getSender();

            // Register with the server so broadcasts reach this client
            server.registerClient(this);

            // Announce the newcomer to everyone
            server.broadcast(new ChatMessage("SERVER", username + " has joined the chat!", Type.JOIN), null);

            System.out.printf("[Server] %s connected from %s%n",
                    username, socket.getInetAddress().getHostAddress());

            // ── Main read loop ─────────────────────────────────────────────
            ChatMessage message;
            while ((message = (ChatMessage) in.readObject()) != null) {
                handleMessage(message);
            }

        } catch (EOFException | java.net.SocketException e) {
            // Client disconnected cleanly
        } catch (IOException | ClassNotFoundException e) {
            System.err.printf("[Server] Error with client %s: %s%n", username, e.getMessage());
        } finally {
            disconnect();
        }
    }

    // ── Message routing ───────────────────────────────────────────────────────

    private void handleMessage(ChatMessage message) {
        switch (message.getType()) {
            case PRIVATE -> {
                // Route private message only to the intended recipient
                String target = message.getRecipient();
                ClientHandler targetHandler = server.getClientByUsername(target);
                if (targetHandler != null) {
                    targetHandler.sendMessage(message);
                    sendMessage(new ChatMessage("SERVER",
                            "Private message sent to " + target, Type.SERVER_INFO));
                } else {
                    sendMessage(new ChatMessage("SERVER",
                            "User '" + target + "' not found.", Type.SERVER_INFO));
                }
            }
            case USER_MESSAGE -> {
                System.out.printf("[%s] %s%n", username, message.getContent());
                server.broadcast(message, null); // broadcast to all
            }
            default -> server.broadcast(message, null);
        }
    }

    // ── Outbound send ─────────────────────────────────────────────────────────

    /**
     * Thread-safe message delivery to this client's output stream.
     */
    public synchronized void sendMessage(ChatMessage message) {
        try {
            out.writeObject(message);
            out.flush();
            out.reset(); // prevent ObjectOutputStream caching stale references
        } catch (IOException e) {
            System.err.printf("[Server] Failed to send message to %s: %s%n", username, e.getMessage());
        }
    }

    // ── Cleanup ───────────────────────────────────────────────────────────────

    private void disconnect() {
        if (username != null) {
            server.removeClient(this);
            server.broadcast(new ChatMessage("SERVER", username + " has left the chat.", Type.LEAVE), this);
            System.out.printf("[Server] %s disconnected.%n", username);
        }
        try { socket.close(); } catch (IOException ignored) {}
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public String getUsername() { return username; }
}
