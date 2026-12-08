package com.neighborhood.client.ui;

import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.common.PacketProtocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

public class ResidentNoticeMeetingPanel extends JPanel {
    private static final Color DARK_GREEN = new Color(7, 62, 35);
    private static final Color MAIN_BG = new Color(250, 251, 250);
    private static final Color BORDER_GRAY = new Color(224, 228, 232);
    private static final Color TEXT_DARK = new Color(24, 30, 36);
    private static final Color TEXT_MUTED = new Color(108, 117, 125);
    private static final Color MINT_BADGE_BG = new Color(212, 245, 224);
    private static final Color ENDED_BG = new Color(233, 236, 239);
    private static final Color UPCOMING_BG = new Color(255, 243, 224);
    private static final Color UPCOMING_TEXT = new Color(180, 83, 9);

    private JPanel roomsContainer;
    private JPanel schedulesContainer;

    public ResidentNoticeMeetingPanel() {
        setLayout(new BorderLayout(0, 16));
        setBackground(MAIN_BG);
        setBorder(new EmptyBorder(20, 26, 20, 26));

        add(createHeader(), BorderLayout.NORTH);
        add(createSplitLists(), BorderLayout.CENTER);
    }

    public void reloadData() {
        ClientSocketManager client = ClientSocketManager.getInstance();
        client.sendRequest(PacketProtocol.build(PacketProtocol.GET_MEETINGS));
        client.sendRequest(PacketProtocol.build(PacketProtocol.GET_ALL_SCHEDULES));
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel lblTitle = new JLabel("Thông báo & Cuộc họp Tổ dân phố");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));
        lblTitle.setForeground(TEXT_DARK);

        JLabel lblSub = new JLabel("Tham gia phòng họp trực tuyến đang diễn ra và theo dõi lịch họp, thông báo từ Ban điều hành tổ");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(TEXT_MUTED);

        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(lblSub);

        JButton btnRefresh = new JButton("🔄  Làm mới");
        btnRefresh.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnRefresh.setBackground(Color.WHITE);
        btnRefresh.setForeground(TEXT_DARK);
        btnRefresh.setFocusPainted(false);
        btnRefresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRefresh.setPreferredSize(new Dimension(115, 36));
        btnRefresh.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(5, 12, 5, 12)
        ));
        btnRefresh.addActionListener(e -> reloadData());

        header.add(titleBox, BorderLayout.WEST);
        header.add(btnRefresh, BorderLayout.EAST);
        return header;
    }

    private JPanel createSplitLists() {
        JPanel grid = new JPanel(new GridLayout(1, 2, 18, 0));
        grid.setOpaque(false);

        // Cột trái: Danh sách cuộc họp trực tuyến (Phòng họp)
        RoundedPanel leftCard = new RoundedPanel(14, Color.WHITE, BORDER_GRAY);
        leftCard.setLayout(new BorderLayout(0, 12));
        leftCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel lblLeftTitle = new JLabel("📹  Danh sách phòng họp trực tuyến");
        lblLeftTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblLeftTitle.setForeground(TEXT_DARK);

        roomsContainer = new JPanel();
        roomsContainer.setLayout(new BoxLayout(roomsContainer, BoxLayout.Y_AXIS));
        roomsContainer.setOpaque(false);

        JScrollPane leftScroll = new JScrollPane(roomsContainer);
        leftScroll.setBorder(BorderFactory.createEmptyBorder());
        leftScroll.getViewport().setBackground(Color.WHITE);
        leftScroll.getVerticalScrollBar().setUnitIncrement(16);

        leftCard.add(lblLeftTitle, BorderLayout.NORTH);
        leftCard.add(leftScroll, BorderLayout.CENTER);

        // Cột phải: Danh sách lịch họp & thông báo đã lên lịch
        RoundedPanel rightCard = new RoundedPanel(14, Color.WHITE, BORDER_GRAY);
        rightCard.setLayout(new BorderLayout(0, 12));
        rightCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel lblRightTitle = new JLabel("📅  Lịch họp & Thông báo đã lên lịch");
        lblRightTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblRightTitle.setForeground(TEXT_DARK);

        schedulesContainer = new JPanel();
        schedulesContainer.setLayout(new BoxLayout(schedulesContainer, BoxLayout.Y_AXIS));
        schedulesContainer.setOpaque(false);

        JScrollPane rightScroll = new JScrollPane(schedulesContainer);
        rightScroll.setBorder(BorderFactory.createEmptyBorder());
        rightScroll.getViewport().setBackground(Color.WHITE);
        rightScroll.getVerticalScrollBar().setUnitIncrement(16);

        rightCard.add(lblRightTitle, BorderLayout.NORTH);
        rightCard.add(rightScroll, BorderLayout.CENTER);

        grid.add(leftCard);
        grid.add(rightCard);
        return grid;
    }

    public void updateRoomsList(String rowsData) {
        SwingUtilities.invokeLater(() -> {
            roomsContainer.removeAll();
            if (rowsData == null || rowsData.isEmpty()) {
                JLabel lblEmpty = new JLabel("Hiện chưa có phòng họp trực tuyến nào.");
                lblEmpty.setFont(new Font("Segoe UI", Font.ITALIC, 12));
                lblEmpty.setForeground(TEXT_MUTED);
                roomsContainer.add(lblEmpty);
            } else {
                String[] rows = rowsData.split(Pattern.quote(PacketProtocol.ROW_SEP));
                for (String r : rows) {
                    if (r.isEmpty()) continue;
                    String[] c = r.split(Pattern.quote(PacketProtocol.COL_SEP), -1);
                    if (c.length < 5) continue;
                    roomsContainer.add(createMeetingRoomItemCard(c[1], c[2], c[3], c[4]));
                    roomsContainer.add(Box.createVerticalStrut(10));
                }
            }
            roomsContainer.add(Box.createVerticalGlue());
            roomsContainer.revalidate();
            roomsContainer.repaint();
        });
    }

    public void updateSchedulesList(String rowsData) {
        SwingUtilities.invokeLater(() -> {
            schedulesContainer.removeAll();
            if (rowsData == null || rowsData.isEmpty()) {
                JLabel lblEmpty = new JLabel("Chưa có lịch họp hoặc thông báo nào được lên lịch.");
                lblEmpty.setFont(new Font("Segoe UI", Font.ITALIC, 12));
                lblEmpty.setForeground(TEXT_MUTED);
                schedulesContainer.add(lblEmpty);
            } else {
                String[] rows = rowsData.split(Pattern.quote(PacketProtocol.ROW_SEP));
                for (String r : rows) {
                    if (r.isEmpty()) continue;
                    String[] c = r.split(Pattern.quote(PacketProtocol.COL_SEP), -1);
                    if (c.length < 6) continue;
                    schedulesContainer.add(createScheduleNoticeCard(c[1], c[2], c[3], c[4], c[5]));
                    schedulesContainer.add(Box.createVerticalStrut(10));
                }
            }
            schedulesContainer.add(Box.createVerticalGlue());
            schedulesContainer.revalidate();
            schedulesContainer.repaint();
        });
    }

    private JPanel createMeetingRoomItemCard(String roomName, String host, String status, String createdAt) {
        boolean isActive = "ACTIVE".equalsIgnoreCase(status);
        RoundedPanel card = new RoundedPanel(12,
                isActive ? new Color(246, 252, 248) : new Color(248, 249, 250),
                isActive ? new Color(167, 224, 190) : BORDER_GRAY);
        card.setLayout(new BorderLayout(10, 0));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 74));

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JLabel lblName = new JLabel(roomName);
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblName.setForeground(TEXT_DARK);

        JLabel lblMeta = new JLabel("Chủ trì: " + host + " • " + createdAt);
        lblMeta.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblMeta.setForeground(TEXT_MUTED);

        info.add(lblName);
        info.add(Box.createVerticalStrut(4));
        info.add(lblMeta);

        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);

        if (isActive) {
            JButton btnJoin = new JButton("Tham gia");
            btnJoin.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnJoin.setBackground(DARK_GREEN);
            btnJoin.setForeground(Color.WHITE);
            btnJoin.setFocusPainted(false);
            btnJoin.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnJoin.setPreferredSize(new Dimension(96, 34));
            btnJoin.addActionListener(e -> new MeetingRoomFrame().setVisible(true));
            right.add(btnJoin);
        } else {
            JLabel lblEnded = new JLabel("Đã kết thúc");
            lblEnded.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lblEnded.setForeground(TEXT_MUTED);
            lblEnded.setOpaque(true);
            lblEnded.setBackground(ENDED_BG);
            lblEnded.setBorder(new EmptyBorder(5, 10, 5, 10));
            right.add(lblEnded);
        }

        card.add(info, BorderLayout.CENTER);
        card.add(right, BorderLayout.EAST);
        return card;
    }

    private JPanel createScheduleNoticeCard(String isoDate, String startTime, String format, String title, String agenda) {
        LocalDate meetingDate = LocalDate.parse(isoDate);
        boolean isPassed = meetingDate.isBefore(LocalDate.now());
        String displayDate = meetingDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        RoundedPanel card = new RoundedPanel(12,
                isPassed ? new Color(248, 249, 250) : Color.WHITE,
                isPassed ? BORDER_GRAY : new Color(251, 191, 36));
        card.setLayout(new BorderLayout(10, 0));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, agenda.isEmpty() ? 74 : 92));

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTitle.setForeground(isPassed ? TEXT_MUTED : TEXT_DARK);

        JLabel lblTime = new JLabel("🕒 " + startTime + " • Ngày " + displayDate + " (" + format + ")");
        lblTime.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblTime.setForeground(isPassed ? TEXT_MUTED : UPCOMING_TEXT);

        info.add(lblTitle);
        info.add(Box.createVerticalStrut(3));
        info.add(lblTime);

        if (!agenda.isEmpty()) {
            JLabel lblAgenda = new JLabel(agenda);
            lblAgenda.setFont(new Font("Segoe UI", Font.ITALIC, 11));
            lblAgenda.setForeground(TEXT_MUTED);
            info.add(Box.createVerticalStrut(3));
            info.add(lblAgenda);
        }

        JLabel badgeStatus = new JLabel(isPassed ? "Đã kết thúc" : "Sắp diễn ra");
        badgeStatus.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badgeStatus.setForeground(isPassed ? TEXT_MUTED : UPCOMING_TEXT);
        badgeStatus.setOpaque(true);
        badgeStatus.setBackground(isPassed ? ENDED_BG : UPCOMING_BG);
        badgeStatus.setBorder(new EmptyBorder(5, 10, 5, 10));

        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);
        right.add(badgeStatus);

        card.add(info, BorderLayout.CENTER);
        card.add(right, BorderLayout.EAST);
        return card;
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