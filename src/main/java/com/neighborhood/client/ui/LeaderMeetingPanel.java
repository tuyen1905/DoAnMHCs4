package com.neighborhood.client.ui;

import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.common.PacketProtocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.regex.Pattern;

public class LeaderMeetingPanel extends JPanel {
    private static final Color DARK_GREEN = new Color(7, 62, 35);
    private static final Color MAIN_BG = new Color(250, 251, 250);
    private static final Color BORDER_GRAY = new Color(224, 228, 232);
    private static final Color TEXT_DARK = new Color(24, 30, 36);
    private static final Color TEXT_MUTED = new Color(108, 117, 125);
    private static final Color MINT_BADGE_BG = new Color(212, 245, 224);
    private static final Color DANGER_RED = new Color(220, 38, 38);

    private JTextField txtRoomName;
    private JPanel roomsListContainer;

    public LeaderMeetingPanel() {
        setLayout(new BorderLayout(0, 16));
        setBackground(MAIN_BG);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        add(createHeader(), BorderLayout.NORTH);
        add(createMainContent(), BorderLayout.CENTER);
    }

    public void loadMeetings() {
        ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.GET_MEETINGS));
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel lblTitle = new JLabel("Họp Tổ dân phố Trực tuyến (UDP Media)");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));
        lblTitle.setForeground(TEXT_DARK);

        JLabel lblSub = new JLabel("Khởi tạo phòng họp với tên chủ đề cụ thể, mời các hộ gia đình tham gia và quản lý phiên họp");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(TEXT_MUTED);

        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(lblSub);

        header.add(titleBox, BorderLayout.WEST);
        return header;
    }

    private JPanel createMainContent() {
        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);

        // 1. Thẻ tạo phòng họp mới với tên phòng
        RoundedPanel createCard = new RoundedPanel(14, Color.WHITE, BORDER_GRAY);
        createCard.setLayout(new BorderLayout(14, 0));
        createCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        createCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        JPanel inputGroup = new JPanel();
        inputGroup.setLayout(new BoxLayout(inputGroup, BoxLayout.Y_AXIS));
        inputGroup.setOpaque(false);

        JLabel lblInputTitle = new JLabel("Tên phòng họp trực tuyến mới");
        lblInputTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblInputTitle.setForeground(TEXT_DARK);
        lblInputTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtRoomName = new JTextField();
        txtRoomName.putClientProperty("JTextField.placeholderText", "Nhập tên phòng họp (Ví dụ: Họp triển khai kế hoạch Quý IV / Rà soát NVQS)...");
        txtRoomName.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtRoomName.setPreferredSize(new Dimension(0, 38));
        txtRoomName.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtRoomName.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));

        inputGroup.add(lblInputTitle);
        inputGroup.add(Box.createVerticalStrut(6));
        inputGroup.add(txtRoomName);

        JButton btnCreateRoom = new JButton("📹  Tạo phòng & Mời họp");
        btnCreateRoom.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCreateRoom.setBackground(DARK_GREEN);
        btnCreateRoom.setForeground(Color.WHITE);
        btnCreateRoom.setFocusPainted(false);
        btnCreateRoom.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCreateRoom.setPreferredSize(new Dimension(205, 42));
        btnCreateRoom.addActionListener(e -> handleCreateRoom());
        txtRoomName.addActionListener(e -> handleCreateRoom());

        JPanel btnWrap = new JPanel(new GridBagLayout());
        btnWrap.setOpaque(false);
        btnWrap.add(btnCreateRoom);

        createCard.add(inputGroup, BorderLayout.CENTER);
        createCard.add(btnWrap, BorderLayout.EAST);

        // 2. Danh sách phòng họp đã tạo
        RoundedPanel listCard = new RoundedPanel(14, Color.WHITE, BORDER_GRAY);
        listCard.setLayout(new BorderLayout(0, 12));
        listCard.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel lblListHeader = new JLabel("Danh sách các phòng họp đã tạo");
        lblListHeader.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblListHeader.setForeground(TEXT_DARK);

        roomsListContainer = new JPanel();
        roomsListContainer.setLayout(new BoxLayout(roomsListContainer, BoxLayout.Y_AXIS));
        roomsListContainer.setOpaque(false);

        JScrollPane scroll = new JScrollPane(roomsListContainer);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        listCard.add(lblListHeader, BorderLayout.NORTH);
        listCard.add(scroll, BorderLayout.CENTER);

        body.add(createCard, BorderLayout.NORTH);
        body.add(listCard, BorderLayout.CENTER);
        return body;
    }

    private void handleCreateRoom() {
        String roomName = txtRoomName.getText().trim();
        if (roomName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập tên phòng họp trước khi tạo!", "Thiếu tên phòng", JOptionPane.WARNING_MESSAGE);
            txtRoomName.requestFocus();
            return;
        }
        ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.START_MEETING, roomName));
        txtRoomName.setText("");
        new MeetingRoomFrame().setVisible(true);
    }

    public void updateRoomsList(String rowsData) {
        SwingUtilities.invokeLater(() -> {
            roomsListContainer.removeAll();
            if (rowsData == null || rowsData.isEmpty()) {
                JLabel lblEmpty = new JLabel("Chưa có phòng họp trực tuyến nào được tạo.");
                lblEmpty.setFont(new Font("Segoe UI", Font.ITALIC, 13));
                lblEmpty.setForeground(TEXT_MUTED);
                roomsListContainer.add(lblEmpty);
            } else {
                String[] rows = rowsData.split(Pattern.quote(PacketProtocol.ROW_SEP));
                for (String r : rows) {
                    if (r.isEmpty()) continue;
                    String[] c = r.split(Pattern.quote(PacketProtocol.COL_SEP), -1);
                    if (c.length < 5) continue;
                    roomsListContainer.add(createRoomRowCard(c[0], c[1], c[2], c[3], c[4]));
                    roomsListContainer.add(Box.createVerticalStrut(10));
                }
            }
            roomsListContainer.add(Box.createVerticalGlue());
            roomsListContainer.revalidate();
            roomsListContainer.repaint();
        });
    }

    private JPanel createRoomRowCard(String roomId, String roomName, String host, String status, String createdAt) {
        boolean isActive = "ACTIVE".equalsIgnoreCase(status);
        RoundedPanel row = new RoundedPanel(12, isActive ? new Color(246, 252, 248) : new Color(248, 249, 250),
                isActive ? new Color(167, 224, 190) : BORDER_GRAY);
        row.setLayout(new BorderLayout(12, 0));
        row.setBorder(new EmptyBorder(12, 16, 12, 16));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        JPanel leftInfo = new JPanel();
        leftInfo.setLayout(new BoxLayout(leftInfo, BoxLayout.Y_AXIS));
        leftInfo.setOpaque(false);

        JLabel lblName = new JLabel(roomName);
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblName.setForeground(TEXT_DARK);

        JLabel lblMeta = new JLabel("Chủ trì: " + host + "  •  Tạo lúc: " + createdAt);
        lblMeta.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblMeta.setForeground(TEXT_MUTED);

        leftInfo.add(lblName);
        leftInfo.add(Box.createVerticalStrut(3));
        leftInfo.add(lblMeta);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        rightActions.setOpaque(false);

        if (isActive) {
            JLabel badgeLive = new JLabel("● Đang diễn ra");
            badgeLive.setFont(new Font("Segoe UI", Font.BOLD, 11));
            badgeLive.setForeground(DARK_GREEN);
            badgeLive.setOpaque(true);
            badgeLive.setBackground(MINT_BADGE_BG);
            badgeLive.setBorder(new EmptyBorder(5, 10, 5, 10));

            JButton btnRejoin = new JButton("Vào lại phòng");
            btnRejoin.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnRejoin.setBackground(DARK_GREEN);
            btnRejoin.setForeground(Color.WHITE);
            btnRejoin.setFocusPainted(false);
            btnRejoin.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnRejoin.addActionListener(e -> new MeetingRoomFrame().setVisible(true));

            JButton btnEnd = new JButton("Kết thúc họp");
            btnEnd.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnEnd.setBackground(Color.WHITE);
            btnEnd.setForeground(DANGER_RED);
            btnEnd.setFocusPainted(false);
            btnEnd.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnEnd.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(254, 202, 202), 1, true),
                    new EmptyBorder(5, 10, 5, 10)
            ));
            btnEnd.addActionListener(e -> ClientSocketManager.getInstance().sendRequest(
                    PacketProtocol.build(PacketProtocol.END_MEETING, roomId)
            ));

            rightActions.add(badgeLive);
            rightActions.add(btnRejoin);
            rightActions.add(btnEnd);
        } else {
            JLabel badgeEnded = new JLabel("Đã kết thúc");
            badgeEnded.setFont(new Font("Segoe UI", Font.BOLD, 11));
            badgeEnded.setForeground(TEXT_MUTED);
            badgeEnded.setOpaque(true);
            badgeEnded.setBackground(new Color(233, 236, 239));
            badgeEnded.setBorder(new EmptyBorder(5, 12, 5, 12));
            rightActions.add(badgeEnded);
        }

        row.add(leftInfo, BorderLayout.CENTER);
        row.add(rightActions, BorderLayout.EAST);
        return row;
    }

    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bgColor;
        private final Color borderColor;

        RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape round = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (bgColor != null) {
                g2.setColor(bgColor);
                g2.fill(round);
            }
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.draw(round);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}