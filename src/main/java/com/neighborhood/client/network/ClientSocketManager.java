package com.neighborhood.client.network;

import com.neighborhood.common.PacketProtocol;
import java.io.*;
import java.net.Socket;
import java.util.function.Consumer;

public class ClientSocketManager {
    private static ClientSocketManager instance;
    private Socket socket;
    private BufferedReader streamIn;
    private PrintWriter streamOut;
    private volatile boolean connected = false;

    private String serverIp;
    private String currentUsername;
    private String currentRole;
    private String currentHouseholdId;

    private Consumer<String> messageListener;

    private ClientSocketManager() {}

    public static synchronized ClientSocketManager getInstance() {
        if (instance == null) {
            instance = new ClientSocketManager();
        }
        return instance;
    }

    public boolean connect(String ip, int port) {
        try {
            close();
            this.serverIp = ip;
            this.socket = new Socket(ip, port);
            this.streamIn = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            this.streamOut = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
            this.connected = true;
            startListeningThread();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public void setMessageListener(Consumer<String> listener) {
        this.messageListener = listener;
    }

    public synchronized void sendRequest(String packet) {
        if (streamOut != null && connected) {
            streamOut.println(packet);
        }
    }

    private void startListeningThread() {
        Thread listenerThread = new Thread(() -> {
            try {
                String line;
                while (connected && (line = streamIn.readLine()) != null) {
                    String[] parts = PacketProtocol.parse(line);
                    if (parts.length > 0 && PacketProtocol.END_MEETING.equals(parts[0])) {
                        String endedRoomId = parts.length > 1 ? parts[1] : "";
                        com.neighborhood.client.ui.MeetingRoomFrame.handleMeetingEndedByHost(endedRoomId);
                        continue;
                    }
                    if (messageListener != null) {
                        messageListener.accept(line);
                    }
                }
            } catch (IOException e) {
                if (connected && messageListener != null) {
                    messageListener.accept(PacketProtocol.build(PacketProtocol.FORCE_BAN, "Mất kết nối tới máy chủ!"));
                }
            }
        });
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    public void setSessionInfo(String username, String role, String householdId) {
        this.currentUsername = username;
        this.currentRole = role;
        this.currentHouseholdId = householdId;
    }

    public String getServerIp() { return serverIp; }
    public String getCurrentUsername() { return currentUsername; }
    public String getCurrentRole() { return currentRole; }
    public String getCurrentHouseholdId() { return currentHouseholdId; }

    public synchronized void close() {
        connected = false;
        try {
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) {}
    }
}