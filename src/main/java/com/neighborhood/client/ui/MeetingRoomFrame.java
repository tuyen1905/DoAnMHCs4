package com.neighborhood.client.ui;

import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.client.network.UDPMediaClient;
import com.neighborhood.common.PacketProtocol;
import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.concurrent.ConcurrentHashMap;

public class MeetingRoomFrame extends JFrame {
    private final JPanel videoGridPanel;
    private final ConcurrentHashMap<String, JLabel> videoTiles = new ConcurrentHashMap<>();
    private UDPMediaClient mediaClient;
    private boolean micOn = true;
    private boolean camOn = true;

    public MeetingRoomFrame() {
        String username = ClientSocketManager.getInstance().getCurrentUsername();
        String serverIp = ClientSocketManager.getInstance().getServerIp();

        setTitle("PHÒNG HỌP TỔ DÂN PHỐ TRỰC TUYẾN - Thành viên: " + username);
        setSize(860, 560);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        videoGridPanel = new JPanel(new GridLayout(0, 2, 10, 10));
        videoGridPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        videoGridPanel.setBackground(new Color(30, 30, 30));

        JPanel controlBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        JButton btnToggleMic = new JButton("Tắt Micro");
        JButton btnToggleCam = new JButton("Tắt Camera");
        JButton btnLeave = new JButton("Rời phòng họp");
        btnLeave.setBackground(new Color(220, 53, 69));
        btnLeave.setForeground(Color.WHITE);

        controlBar.add(btnToggleMic);
        controlBar.add(btnToggleCam);
        controlBar.add(btnLeave);

        add(new JScrollPane(videoGridPanel), BorderLayout.CENTER);
        add(controlBar, BorderLayout.SOUTH);

        try {
            mediaClient = new UDPMediaClient(username, serverIp, 9999, this::updateVideoTile);
            mediaClient.start();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Lỗi khởi tạo kênh UDP Media: " + e.getMessage());
        }

        btnToggleMic.addActionListener(e -> {
            micOn = !micOn;
            if (mediaClient != null) mediaClient.setMicEnabled(micOn);
            btnToggleMic.setText(micOn ? "Tắt Micro" : "Bật Micro");
        });

        btnToggleCam.addActionListener(e -> {
            camOn = !camOn;
            if (mediaClient != null) mediaClient.setCamEnabled(camOn);
            btnToggleCam.setText(camOn ? "Tắt Camera" : "Bật Camera");
        });

        btnLeave.addActionListener(e -> closeRoom());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeRoom();
            }
        });
    }

    private void updateVideoTile(String participantName, BufferedImage frame) {
        SwingUtilities.invokeLater(() -> {
            JLabel tile = videoTiles.computeIfAbsent(participantName, name -> {
                JLabel lbl = new JLabel(name, SwingConstants.CENTER);
                lbl.setVerticalTextPosition(SwingConstants.BOTTOM);
                lbl.setHorizontalTextPosition(SwingConstants.CENTER);
                lbl.setForeground(Color.WHITE);
                lbl.setBorder(BorderFactory.createLineBorder(Color.GRAY));
                videoGridPanel.add(lbl);
                videoGridPanel.revalidate();
                return lbl;
            });
            tile.setIcon(new ImageIcon(frame));
        });
    }

    private void closeRoom() {
        if (mediaClient != null) mediaClient.stop();
        ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.LEAVE_MEETING));
        dispose();
    }
}