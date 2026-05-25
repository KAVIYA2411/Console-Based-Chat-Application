package com.chatapp.client;

import com.chatapp.common.ChatMessage;
import com.chatapp.common.ChatMessage.Type;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

/**
 * ChatClient connects to ChatServer and provides an interactive console UI.
 *
 * Commands:
 *   /pm <username> <message>   — send a private message
 *   /users                     — list online users  (server responds)
 *   /quit                      — disconnect
 *   <anything else>            — broadcast to all
 *
 * Usage:  java -cp out com.chatapp.client.ChatClient [host] [port]
 *         Defaults: localhost 5000
 */
public class ChatClient {

    // ── Constants ─────────────────────────────────────────────────────────────

    private static final String DEFAULT_HOST = "localhost";
    private static final int    DEFAULT_PORT = 5000;

    // ── State ─────────────────────────────────────────────────────────────────

    private final String host;
    private final int    port;
    private volatile boolean connected = false;

    private ObjectOutputStream out;
    private String             username;

    // ── Constructor ───────────────────────────────────────────────────────────

    public ChatClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    // ── Connect & Run ─────────────────────────────────────────────────────────

    public void connect() {
        printBanner();
        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter your username: ");
        username = scanner.nextLine().trim();

        if (username.isBlank()) {
            System.out.println("[Client] Username cannot be empty.");
            return;
        }

        System.out.printf("Connecting to %s:%d...%n", host, port);

        try (Socket socket = new Socket(host, port)) {
            connected = true;

            // ObjectOutputStream must be created BEFORE ObjectInputStream
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

            // Send the JOIN handshake — server uses this to register the username
            sendMessage(new ChatMessage(username, "joined", Type.JOIN));

            // Start background receiver thread
            MessageReceiver receiver = new MessageReceiver(in, this);
            Thread receiverThread = Thread.ofVirtual()
                    .name("receiver-" + username)
                    .start(receiver);

            System.out.printf("""
                    ✓ Connected as '%s'
                    ─────────────────────────────────────────
                    Commands:
                      /pm <user> <msg>  — private message
                      /users            — list online users
                      /quit             — exit
                    ─────────────────────────────────────────
                    %n""", username);

            // ── Main input loop ────────────────────────────────────────────
            while (connected) {
                System.out.print("You: ");
                String input = scanner.nextLine().trim();

                if (input.isBlank()) continue;

                if (input.equalsIgnoreCase("/quit")) {
                    connected = false;
                    receiver.stop();
                    break;
                }

                processInput(input);
            }

            System.out.println("[Client] Goodbye!");
            receiverThread.interrupt();

        } catch (IOException e) {
            System.err.printf("[Client] Could not connect to %s:%d — %s%n", host, port, e.getMessage());
        }
    }

    // ── Command processing ────────────────────────────────────────────────────

    private void processInput(String input) {
        if (input.startsWith("/pm ")) {
            // Format:  /pm <username> <message text>
            String[] parts = input.split(" ", 3);
            if (parts.length < 3) {
                System.out.println("[Client] Usage: /pm <username> <message>");
                return;
            }
            String target  = parts[1];
            String content = parts[2];
            sendMessage(new ChatMessage(username, content, Type.PRIVATE, target));

        } else if (input.equalsIgnoreCase("/users")) {
            // Trigger a server-side user list response
            sendMessage(new ChatMessage(username, "/users", Type.SERVER_INFO));

        } else {
            // Regular broadcast message
            sendMessage(new ChatMessage(username, input, Type.USER_MESSAGE));
        }
    }

    // ── Send ──────────────────────────────────────────────────────────────────

    private synchronized void sendMessage(ChatMessage message) {
        try {
            out.writeObject(message);
            out.flush();
            out.reset();
        } catch (IOException e) {
            System.err.println("[Client] Failed to send: " + e.getMessage());
            connected = false;
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    public void setConnected(boolean connected) { this.connected = connected; }

    private void printBanner() {
        System.out.println("""
                ╔══════════════════════════════════════════╗
                ║      Console Chat Application - Client   ║
                ║      Java 21 · Sockets · Multithreading  ║
                ╚══════════════════════════════════════════╝
                """);
    }

    // ── Main ──────────────────────────────────────────────────────────────────

    public static void main(String[] args) {
        String host = (args.length > 0) ? args[0] : DEFAULT_HOST;
        int    port = (args.length > 1) ? Integer.parseInt(args[1]) : DEFAULT_PORT;
        new ChatClient(host, port).connect();
    }
}
