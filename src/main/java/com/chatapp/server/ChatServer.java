package com.chatapp.server;

import com.chatapp.common.ChatMessage;
import com.chatapp.common.ChatMessage.Type;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ChatServer listens for incoming TCP connections and spawns a ClientHandler
 * thread for each connected client. Uses a virtual-thread executor (Java 21)
 * for lightweight concurrency.
 *
 * Usage:  java -cp out com.chatapp.server.ChatServer [port]
 *         Default port: 5000
 */
public class ChatServer {

    //  Constants 
    private static final int DEFAULT_PORT    = 5000;
    private static final int MAX_CLIENTS     = 50;

    //State 
    private final int                        port;
    private final List<ClientHandler>        clients;   // thread-safe list
    private final ExecutorService            threadPool;
    private volatile boolean                 running;

    //  Constructor 
    public ChatServer(int port) {
        this.port       = port;
        this.clients    = new CopyOnWriteArrayList<>();
        // Java 21 Virtual Threads — one per client, ultra-lightweight
        this.threadPool = Executors.newVirtualThreadPerTaskExecutor();
        this.running    = false;
    }

    // ── Start ─────────────────────────────────────────────────────────────────

    public void start() {
        running = true;
        printBanner();

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            serverSocket.setReuseAddress(true);
            System.out.printf("✓ Server started on port %d. Waiting for clients...%n%n", port);

            // Graceful shutdown hook
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\n[Server] Shutting down...");
                running = false;
                broadcast(new ChatMessage("SERVER", "Server is shutting down.", Type.SERVER_INFO), null);
                threadPool.shutdownNow();
            }));

            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();

                    if (clients.size() >= MAX_CLIENTS) {
                        System.out.println("[Server] Max clients reached. Rejecting connection.");
                        clientSocket.close();
                        continue;
                    }

                    ClientHandler handler = new ClientHandler(clientSocket, this);
                    threadPool.submit(handler);

                } catch (IOException e) {
                    if (running) System.err.println("[Server] Accept error: " + e.getMessage());
                }
            }

        } catch (IOException e) {
            System.err.println("[Server] Could not start server: " + e.getMessage());
        } finally {
            threadPool.shutdown();
        }
    }

    // ── Broadcast ─────────────────────────────────────────────────────────────

    /**
     * Sends a message to ALL connected clients except the optional excludeClient.
     */
    public void broadcast(ChatMessage message, ClientHandler excludeClient) {
        for (ClientHandler client : clients) {
            if (client != excludeClient) {
                client.sendMessage(message);
            }
        }
    }

    // ── Client registry ───────────────────────────────────────────────────────

    public void registerClient(ClientHandler client) {
        clients.add(client);
        printConnectedUsers();
    }

    public void removeClient(ClientHandler client) {
        clients.remove(client);
        printConnectedUsers();
    }

    public ClientHandler getClientByUsername(String username) {
        return clients.stream()
                .filter(c -> c.getUsername().equalsIgnoreCase(username))
                .findFirst()
                .orElse(null);
    }

    public int getClientCount() { return clients.size(); }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void printConnectedUsers() {
        System.out.printf("[Server] Connected users (%d): %s%n",
                clients.size(),
                clients.stream().map(ClientHandler::getUsername).toList());
    }

    private void printBanner() {
        System.out.println("""
                ╔══════════════════════════════════════════╗
                ║      Console Chat Application - Server   ║
                ║      Java 21 · Sockets · Multithreading  ║
                ╚══════════════════════════════════════════╝
                """);
    }

    // ── Main ──────────────────────────────────────────────────────────────────

    public static void main(String[] args) {
        int port = (args.length > 0) ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        new ChatServer(port).start();
    }
}
