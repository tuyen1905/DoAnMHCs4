package com.neighborhood.server.network;

import com.neighborhood.common.PacketProtocol;
import com.neighborhood.server.dao.UserDAO;
import com.neighborhood.server.ui.ServerAdminFrame;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ConcurrentHashMap;

public class MultiThreadTCPServer {
    private final int tcpPort;
    private final int udpPort;
    private ServerSocket serverSocket;
    private UDPMediaRelay udpRelay;
    private volatile boolean isRunning = false;

    private final ConcurrentHashMap<String, ClientHandler> activeClients = new ConcurrentHashMap<>();
    private final ServerAdminFrame adminUI;
    private final UserDAO userDAO = new UserDAO();

    public MultiThreadTCPServer(int tcpPort, int udpPort, ServerAdminFrame adminUI) {
        this.tcpPort = tcpPort;
        this.udpPort = udpPort;
        this.adminUI = adminUI;
    }

    public void startServer() {
        if (isRunning) return;
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(tcpPort);
                udpRelay = new UDPMediaRelay(udpPort);
                udpRelay.start();
                isRunning = true;

                adminUI.logEvent("Hệ thống Server đã khởi động (TCP: " + tcpPort + " | UDP: " + udpPort + ")");
                while (isRunning) {
                    Socket clientSocket = serverSocket.accept();
                    ClientHandler handler = new ClientHandler(clientSocket, this);
                    handler.start();
                }
            } catch (IOException e) {
                if (isRunning) adminUI.logEvent("Lỗi Server: " + e.getMessage());
            }
        }).start();
    }

    public void stopServer() {
        isRunning = false;
        for (ClientHandler handler : activeClients.values()) {
            handler.closeConnection();
        }
        activeClients.clear();
        if (udpRelay != null) udpRelay.stopRelay();
        try {
            if (serverSocket != null && !serverSocket.isClosed()) serverSocket.close();
        } catch (IOException ignored) {}
        adminUI.logEvent("Đã dừng hoạt động máy chủ.");
        adminUI.refreshTables();
    }

    public boolean isUserOnline(String username) {
        return activeClients.containsKey(username);
    }

    public void registerOnlineClient(String username, ClientHandler handler) {
        activeClients.put(username, handler);
        adminUI.logEvent("Người dùng [" + username + "] đăng nhập từ IP: " + handler.getClientIp());
        adminUI.refreshTables();
    }

    public void removeOnlineClient(String username) {
        activeClients.remove(username);
        adminUI.logEvent("Người dùng [" + username + "] đã ngắt kết nối.");
        adminUI.refreshTables();
    }

    public ConcurrentHashMap<String, ClientHandler> getActiveClients() {
        return activeClients;
    }

    public UDPMediaRelay getUdpRelay() {
        return udpRelay;
    }

    public void sendPrivateMessage(String sender, String receiver, String packet) {
        ClientHandler target = activeClients.get(receiver);
        if (target != null) target.sendMessage(packet);
        ClientHandler self = activeClients.get(sender);
        if (self != null && !sender.equals(receiver)) self.sendMessage(packet);
    }

    public void broadcastAll(String packet) {
        for (ClientHandler handler : activeClients.values()) {
            handler.sendMessage(packet);
        }
    }

    public void broadcastOnlineList() {
        String users = String.join(",", activeClients.keySet());
        broadcastAll(PacketProtocol.build(PacketProtocol.ONLINE_LIST, users));
    }

    public void banOrUnbanUser(String username, boolean ban) {
        userDAO.setBanStatus(username, ban);
        if (ban) {
            ClientHandler handler = activeClients.get(username);
            if (handler != null) {
                handler.forceBanDisconnect();
            }
            adminUI.logEvent("ADMIN đã KHÓA (Ban) tài khoản: " + username);
        } else {
            adminUI.logEvent("ADMIN đã MỞ KHÓA (Unban) tài khoản: " + username);
        }
        adminUI.refreshTables();
    }
}