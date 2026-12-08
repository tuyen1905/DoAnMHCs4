package com.neighborhood.server.network;

import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UDPMediaRelay extends Thread {
    private final int udpPort;
    private DatagramSocket udpSocket;
    private volatile boolean running = false;
    // Lưu danh sách người đang trong phòng họp: username -> địa chỉ IP:Port UDP
    private final ConcurrentHashMap<String, InetSocketAddress> participants = new ConcurrentHashMap<>();

    public UDPMediaRelay(int udpPort) {
        this.udpPort = udpPort;
    }

    public void removeParticipant(String username) {
        participants.remove(username);
    }

    public void clearParticipants() {
        participants.clear();
    }

    @Override
    public void run() {
        try {
            udpSocket = new DatagramSocket(udpPort);
            running = true;
            byte[] buffer = new byte[65507];

            while (running) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                udpSocket.receive(packet);

                int len = packet.getLength();
                if (len < 17) continue; // Header: 1 byte type + 16 bytes username

                String sender = new String(packet.getData(), 1, 16, StandardCharsets.UTF_8).trim();
                InetSocketAddress senderAddr = new InetSocketAddress(packet.getAddress(), packet.getPort());
                participants.put(sender, senderAddr);

                // Phát quảng bá (Broadcast) gói tin tới các thành viên khác trong phòng họp
                for (Map.Entry<String, InetSocketAddress> entry : participants.entrySet()) {
                    if (!entry.getKey().equals(sender)) {
                        InetSocketAddress target = entry.getValue();
                        DatagramPacket forward = new DatagramPacket(
                                packet.getData(), 0, len, target.getAddress(), target.getPort()
                        );
                        udpSocket.send(forward);
                    }
                }
            }
        } catch (Exception e) {
            if (running) e.printStackTrace();
        }
    }

    public void stopRelay() {
        running = false;
        participants.clear();
        if (udpSocket != null && !udpSocket.isClosed()) {
            udpSocket.close();
        }
    }
}