package com.chatapp.client;

import com.chatapp.common.ChatMessage;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;

/**
 * MessageReceiver runs as a background daemon thread on the client.
 * It continuously reads ChatMessage objects from the server and prints them
 * to the console, keeping the main thread free for user input.
 */
public class MessageReceiver implements Runnable {

    private final ObjectInputStream in;
    private final ChatClient        client;
    private volatile boolean        active = true;

    public MessageReceiver(ObjectInputStream in, ChatClient client) {
        this.in     = in;
        this.client = client;
    }

    @Override
    public void run() {
        try {
            while (active) {
                ChatMessage message = (ChatMessage) in.readObject();
                if (message != null) {
                    // Print the message on its own line, then re-prompt the user
                    System.out.println("\r" + message);           // \r clears the input line
                    System.out.print("You: ");                    // restore input prompt
                }
            }
        } catch (EOFException | java.net.SocketException e) {
            if (active) {
                System.out.println("\n[Client] Disconnected from server.");
                client.setConnected(false);
            }
        } catch (IOException | ClassNotFoundException e) {
            if (active) {
                System.err.println("[Client] Receive error: " + e.getMessage());
                client.setConnected(false);
            }
        }
    }

    public void stop() { active = false; }
}
