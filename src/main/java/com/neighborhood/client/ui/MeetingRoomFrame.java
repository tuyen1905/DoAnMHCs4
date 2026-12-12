package com.neighborhood.client.ui;

import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.client.network.UDPMediaClient;
import com.neighborhood.common.PacketProtocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.concurrent.ConcurrentHashMap;

public class MeetingRoomFrame extends JFrame {
    private static final Color BG_DARK = new Color(24, 25, 28);
    private static final Color TILE_BG = new Color(42, 44, 48);
    private static final Color TILE_SPEAKING_BG = new Color(50, 54, 52);
    private static final Color BORDER_DEFAULT = new Color(68, 71, 78);
    private static final Color BORDER_SPEAKING = new Color(110, 168, 134);
    private static final Color GREEN_BADGE_BG = new Color(13, 66, 38);
    private static final Color RED_DANGER = new Color(217, 48, 37);

    private static MeetingRoomFrame activeInstance;

    private String roomId;
    private String roomTitle;
    private String hostName;
    private final boolean isLeader;
    private final String currentUsername;
    private final String normalizedSelfKey;

    private final JPanel videoGridPanel;
    private final JLabel lblTitle;
    private final JLabel lblSubtitle;
    private final ConcurrentHashMap<String, ParticipantTile> videoTiles = new ConcurrentHashMap<>();

    private UDPMediaClient mediaClient;
    private Timer camTimeoutTimer;
    private boolean micOn = true;
    private boolean camOn = true;
    private boolean isClosing = false;

    // Constructor mặc định (lấy động tên chủ trì là user hiện tại nếu chưa truyền)
    public MeetingRoomFrame() {
        this("1",
                "Phòng họp Tổ dân phố — " + ClientSocketManager.getInstance().getCurrentUsername(),
                ClientSocketManager.getInstance().getCurrentUsername());
    }

    // Constructor truyền đầy đủ thông tin phòng họp từ Dashboard / gói START_MEETING
    public MeetingRoomFrame(String roomId, String roomTitle, String hostName) {
        this.currentUsername = ClientSocketManager.getInstance().getCurrentUsername() != null
                ? ClientSocketManager.getInstance().getCurrentUsername().trim()
                : "ThanhVien";
        this.normalizedSelfKey = normalizeKey(this.currentUsername);

        this.roomId = (roomId != null && !roomId.trim().isEmpty()) ? roomId.trim() : "1";
        this.hostName = (hostName != null && !hostName.trim().isEmpty()) ? hostName.trim() : this.currentUsername;
        this.roomTitle = (roomTitle != null && !roomTitle.trim().isEmpty())
                ? roomTitle.trim()
                : ("Phòng họp Tổ dân phố — " + this.hostName);

        String role = ClientSocketManager.getInstance().getCurrentRole();
        this.isLeader = "LEADER".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
        String serverIp = ClientSocketManager.getInstance().getServerIp();

        activeInstance = this;

        setTitle("Phòng họp trực tuyến - " + this.roomTitle);
        setSize(1060, 680);
        setMinimumSize(new Dimension(760, 520));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        getContentPane().setBackground(BG_DARK);
        setLayout(new BorderLayout());

        // ==================== 1. HEADER BAR ====================
        JPanel headerBar = new JPanel(new BorderLayout());
        headerBar.setBackground(BG_DARK);
        headerBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(45, 47, 52)),
                new EmptyBorder(12, 20, 12, 20)
        ));

        JPanel leftHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftHeader.setOpaque(false);

        JLabel iconBox = new JLabel(createCamIcon(new Color(74, 222, 128), 18));
        iconBox.setOpaque(true);
        iconBox.setBackground(GREEN_BADGE_BG);
        iconBox.setPreferredSize(new Dimension(38, 38));
        iconBox.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel titleGroup = new JPanel();
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.setOpaque(false);

        lblTitle = new JLabel(this.roomTitle);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTitle.setForeground(Color.WHITE);

        lblSubtitle = new JLabel("Chủ trì: " + this.hostName + " • 1 thành viên đang tham gia");
        lblSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSubtitle.setForeground(new Color(165, 170, 178));

        titleGroup.add(lblTitle);
        titleGroup.add(Box.createVerticalStrut(2));
        titleGroup.add(lblSubtitle);

        leftHeader.add(iconBox);
        leftHeader.add(titleGroup);

        JLabel lblNetworkBadge = new JLabel("  UDP 9999 • Đang kết nối  ");
        lblNetworkBadge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblNetworkBadge.setForeground(new Color(74, 222, 128));
        lblNetworkBadge.setOpaque(true);
        lblNetworkBadge.setBackground(GREEN_BADGE_BG);
        lblNetworkBadge.setBorder(BorderFactory.createLineBorder(new Color(22, 101, 52), 1, true));

        JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        rightHeader.setOpaque(false);
        rightHeader.add(lblNetworkBadge);

        headerBar.add(leftHeader, BorderLayout.WEST);
        headerBar.add(rightHeader, BorderLayout.EAST);

        // ==================== 2. DYNAMIC VIDEO GRID ====================
        videoGridPanel = new JPanel(new GridLayout(1, 1, 12, 12));
        videoGridPanel.setBackground(BG_DARK);
        videoGridPanel.setBorder(new EmptyBorder(14, 18, 14, 18));

        // Chỉ tạo duy nhất 1 ô cho tài khoản của chính mình
        getOrCreateTile(this.currentUsername);

        // ==================== 3. BOTTOM CONTROL BAR ====================
        JPanel controlBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 12));
        controlBar.setBackground(BG_DARK);
        controlBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(45, 47, 52)));

        JButton btnToggleMic = createControlButton("Tắt Micro", createMicIcon(Color.WHITE, true), new Color(46, 48, 54));
        JButton btnToggleCam = createControlButton("Tắt Camera", createCamIcon(Color.WHITE, 15), new Color(46, 48, 54));
        JButton btnLeave = createControlButton("Rời phòng họp", createPhoneOffIcon(Color.WHITE), RED_DANGER);

        controlBar.add(btnToggleMic);
        controlBar.add(btnToggleCam);
        controlBar.add(btnLeave);

        if (isLeader) {
            JButton btnEndAll = createControlButton("Kết thúc cuộc họp", createStopIcon(Color.WHITE), new Color(153, 27, 27));
            btnEndAll.addActionListener(e -> {
                int cf = JOptionPane.showConfirmDialog(this,
                        "Kết thúc cuộc họp sẽ ngắt kết nối và đẩy toàn bộ thành viên ra khỏi phòng.\nBạn có chắc chắn muốn kết thúc?",
                        "Xác nhận kết thúc cuộc họp", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (cf == JOptionPane.YES_OPTION) {
                    ClientSocketManager.getInstance().sendRequest(
                            PacketProtocol.build(PacketProtocol.END_MEETING, this.roomId)
                    );
                    forceKickOut(null);
                }
            });
            controlBar.add(btnEndAll);
        }

        add(headerBar, BorderLayout.NORTH);
        add(videoGridPanel, BorderLayout.CENTER);
        add(controlBar, BorderLayout.SOUTH);

        // Khởi chạy UDP Media Client
        try {
            mediaClient = new UDPMediaClient(this.currentUsername, serverIp, 9999, this::updateVideoTile);
            mediaClient.start();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Lỗi khởi tạo kênh UDP Media: " + e.getMessage());
        }

        // Timer kiểm tra nếu thành viên khác tắt camera (ngừng gửi frame > 1.2s) -> tự chuyển về Avatar Logo
        camTimeoutTimer = new Timer(500, e -> {
            long now = System.currentTimeMillis();
            for (ParticipantTile tile : videoTiles.values()) {
                if (!tile.isSelf && tile.hasCam && (now - tile.lastFrameTime > 1200)) {
                    tile.setCamState(false);
                }
            }
        });
        camTimeoutTimer.start();

        // Sự kiện bật/tắt Mic
        btnToggleMic.addActionListener(e -> {
            micOn = !micOn;
            if (mediaClient != null) mediaClient.setMicEnabled(micOn);
            btnToggleMic.setText(micOn ? "Tắt Micro" : "Bật Micro");
            btnToggleMic.setIcon(createMicIcon(Color.WHITE, micOn));
            btnToggleMic.setBackground(micOn ? new Color(46, 48, 54) : RED_DANGER);

            ParticipantTile selfTile = videoTiles.get(normalizedSelfKey);
            if (selfTile != null) selfTile.setMicState(micOn);
        });

        // Sự kiện bật/tắt Camera -> Tắt cam là hiện Avatar Logo ngay lập tức
        btnToggleCam.addActionListener(e -> {
            camOn = !camOn;
            if (mediaClient != null) mediaClient.setCamEnabled(camOn);
            btnToggleCam.setText(camOn ? "Tắt Camera" : "Bật Camera");
            btnToggleCam.setBackground(camOn ? new Color(46, 48, 54) : RED_DANGER);

            ParticipantTile selfTile = videoTiles.get(normalizedSelfKey);
            if (selfTile != null) selfTile.setCamState(camOn);
        });

        btnLeave.addActionListener(e -> leaveRoomNormally());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                leaveRoomNormally();
            }
        });
    }

    /**
     * Cập nhật động thông tin phòng họp nếu nhận được từ Server
     */
    public void updateMeetingInfo(String roomId, String roomTitle, String hostName) {
        SwingUtilities.invokeLater(() -> {
            if (roomId != null && !roomId.isEmpty()) this.roomId = roomId;
            if (roomTitle != null && !roomTitle.isEmpty()) {
                this.roomTitle = roomTitle;
                lblTitle.setText(roomTitle);
                setTitle("Phòng họp trực tuyến - " + roomTitle);
            }
            if (hostName != null && !hostName.isEmpty()) {
                this.hostName = hostName;
            }
            recalculateGridLayout();
        });
    }

    public static void handleMeetingEndedByHost(String endedRoomId) {
        SwingUtilities.invokeLater(() -> {
            if (activeInstance != null && !activeInstance.isClosing) {
                if (endedRoomId == null || endedRoomId.isEmpty() || endedRoomId.equals(activeInstance.roomId)) {
                    activeInstance.forceKickOut("Tổ trưởng đã kết thúc cuộc họp!");
                }
            }
        });
    }

    private void updateVideoTile(String participantName, BufferedImage frame) {
        SwingUtilities.invokeLater(() -> {
            if (isClosing || participantName == null) return;
            String key = normalizeKey(participantName);

            // Nếu là chính mình và đang tắt camera -> bỏ qua frame trễ trên đường truyền, giữ Avatar Logo
            if (key.equals(normalizedSelfKey) && !camOn) {
                return;
            }

            ParticipantTile tile = getOrCreateTile(participantName);
            tile.updateFrame(frame);
        });
    }

    private ParticipantTile getOrCreateTile(String participantName) {
        String key = normalizeKey(participantName);
        boolean isSelf = key.equals(normalizedSelfKey);
        return videoTiles.computeIfAbsent(key, k -> {
            String cleanDisplay = isSelf ? currentUsername : participantName.trim();
            ParticipantTile tile = new ParticipantTile(cleanDisplay, isSelf);
            if (isSelf) tile.setCamState(camOn);
            videoGridPanel.add(tile);
            recalculateGridLayout();
            return tile;
        });
    }

    public void removeParticipant(String participantName) {
        SwingUtilities.invokeLater(() -> {
            if (participantName == null) return;
            String key = normalizeKey(participantName);
            if (key.equals(normalizedSelfKey)) return;
            ParticipantTile tile = videoTiles.remove(key);
            if (tile != null) {
                videoGridPanel.remove(tile);
                recalculateGridLayout();
            }
        });
    }

    private static String normalizeKey(String rawName) {
        if (rawName == null) return "";
        // Loại bỏ hậu tố "(Bạn)" hoặc "(Local)" nếu có và chuẩn hóa chữ thường để không bao giờ bị trùng 2 ô
        return rawName.replace("(Bạn)", "")
                .replace("(Local)", "")
                .trim()
                .toLowerCase();
    }

    private void recalculateGridLayout() {
        int count = Math.max(1, videoTiles.size());
        int cols;
        int rows;

        if (count == 1) {
            rows = 1;
            cols = 1;
        } else if (count == 2) {
            rows = 1;
            cols = 2;
        } else if (count <= 4) {
            rows = 2;
            cols = 2;
        } else if (count <= 6) {
            rows = 2;
            cols = 3;
        } else if (count <= 9) {
            rows = 3;
            cols = 3;
        } else {
            cols = (int) Math.ceil(Math.sqrt(count));
            rows = (int) Math.ceil((double) count / cols);
        }

        videoGridPanel.setLayout(new GridLayout(rows, cols, 12, 12));
        lblSubtitle.setText("Chủ trì: " + hostName + " • " + count + " thành viên đang tham gia");
        videoGridPanel.revalidate();
        videoGridPanel.repaint();
    }

    private void cleanupResources() {
        if (camTimeoutTimer != null) camTimeoutTimer.stop();
        if (mediaClient != null) mediaClient.stop();
    }

    private void leaveRoomNormally() {
        if (isClosing) return;
        isClosing = true;
        activeInstance = null;
        cleanupResources();
        ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.LEAVE_MEETING, roomId));
        dispose();
    }

    private void forceKickOut(String reasonMessage) {
        if (isClosing) return;
        isClosing = true;
        activeInstance = null;
        cleanupResources();
        dispose();
        if (reasonMessage != null && !reasonMessage.isEmpty()) {
            JOptionPane.showMessageDialog(null, reasonMessage, "Thông báo phòng họp", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // ==================== COMPONENT Ô VIDEO CỦA TỪNG THÀNH VIÊN ====================
    private static class ParticipantTile extends JPanel {
        private final String displayName;
        private final boolean isSelf;
        private final String initials;
        private BufferedImage currentFrame;
        private boolean hasMic = true;
        private boolean hasCam = false;
        private long lastFrameTime = 0;

        ParticipantTile(String displayName, boolean isSelf) {
            this.displayName = displayName;
            this.isSelf = isSelf;
            this.initials = extractInitials(displayName);
            setOpaque(false);
        }

        void updateFrame(BufferedImage frame) {
            if (frame == null) return;
            this.currentFrame = frame;
            this.hasCam = true;
            this.lastFrameTime = System.currentTimeMillis();
            repaint();
        }

        void setMicState(boolean on) {
            this.hasMic = on;
            repaint();
        }

        void setCamState(boolean on) {
            this.hasCam = on;
            if (!on) {
                this.currentFrame = null;
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int w = getWidth();
            int h = getHeight();
            boolean isStreaming = hasCam && currentFrame != null;

            Shape cardShape = new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 14, 14);
            g2.setColor(isStreaming ? TILE_SPEAKING_BG : TILE_BG);
            g2.fill(cardShape);

            g2.setClip(cardShape);

            if (isStreaming) {
                // BẬT CAMERA -> Hiển thị khung hình Webcam co giãn đúng tỉ lệ
                double imgRatio = (double) currentFrame.getWidth() / currentFrame.getHeight();
                double boxRatio = (double) w / h;
                int drawW, drawH, drawX, drawY;
                if (imgRatio > boxRatio) {
                    drawH = h;
                    drawW = (int) (h * imgRatio);
                    drawX = (w - drawW) / 2;
                    drawY = 0;
                } else {
                    drawW = w;
                    drawH = (int) (w / imgRatio);
                    drawX = 0;
                    drawY = (h - drawH) / 2;
                }
                g2.drawImage(currentFrame, drawX, drawY, drawW, drawH, null);
            } else {
                // TẮT CAMERA -> Hiển thị Avatar Logo tròn ở chính giữa
                int avatarSize = Math.min(84, Math.max(52, Math.min(w, h) / 4));
                int cx = (w - avatarSize) / 2;
                int cy = (h - avatarSize) / 2 - 10;

                // Vòng hào quang nhẹ quanh Avatar
                g2.setColor(isSelf ? new Color(16, 124, 65, 55) : new Color(255, 255, 255, 20));
                g2.fillOval(cx - 6, cy - 6, avatarSize + 12, avatarSize + 12);

                // Hình tròn Avatar chính
                g2.setColor(isSelf ? new Color(11, 79, 45) : new Color(62, 66, 74));
                g2.fillOval(cx, cy, avatarSize, avatarSize);

                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, avatarSize / 3));
                FontMetrics fm = g2.getFontMetrics();
                int tx = cx + (avatarSize - fm.stringWidth(initials)) / 2;
                int ty = cy + ((avatarSize - fm.getHeight()) / 2) + fm.getAscent();
                g2.drawString(initials, tx, ty);

                String statusText = "Camera đang tắt";
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                g2.setColor(new Color(165, 172, 180));
                FontMetrics fmSub = g2.getFontMetrics();
                g2.drawString(statusText, (w - fmSub.stringWidth(statusText)) / 2, cy + avatarSize + 24);
            }

            // Lớp phủ mờ nhẹ ở chân thẻ để tên luôn đọc rõ kể cả khi nền webcam sáng
            GradientPaint bottomShadow = new GradientPaint(0, h - 46, new Color(0, 0, 0, 0), 0, h, new Color(0, 0, 0, 170));
            g2.setPaint(bottomShadow);
            g2.fillRect(0, h - 46, w, 46);

            // Nhãn góc trên bên trái
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            g2.setColor(isSelf ? new Color(110, 231, 183) : new Color(180, 185, 192));
            g2.drawString(isSelf ? "Bạn (Local)" : displayName, 14, 24);

            // Icon Micro góc trên bên phải
            drawMiniMicBadge(g2, w - 30, 12, hasMic);

            // Tên hiển thị góc dưới bên trái
            String bottomLabel = isSelf ? displayName + " (Bạn)" : displayName;
            g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
            g2.setColor(Color.WHITE);
            g2.drawString(bottomLabel, 14, h - 14);

            g2.setClip(null);
            g2.setStroke(new BasicStroke(isStreaming ? 1.8f : 1.0f));
            g2.setColor(isStreaming ? BORDER_SPEAKING : BORDER_DEFAULT);
            g2.draw(cardShape);

            g2.dispose();
        }

        private void drawMiniMicBadge(Graphics2D g2, int x, int y, boolean enabled) {
            g2.setColor(enabled ? new Color(74, 222, 128) : new Color(156, 163, 175));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(x + 5, y + 1, 5, 8, 4, 4);
            g2.drawArc(x + 2, y + 4, 11, 8, 180, 180);
            g2.drawLine(x + 7, y + 12, x + 7, y + 15);
            if (!enabled) {
                g2.setColor(RED_DANGER);
                g2.drawLine(x + 1, y + 1, x + 14, y + 14);
            }
        }

        private static String extractInitials(String name) {
            if (name == null || name.trim().isEmpty()) return "TV";
            String[] parts = name.trim().split("\\s+");
            if (parts.length == 1) {
                return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
            }
            return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
        }
    }

    // ==================== HELPER VẼ BUTTON & VECTOR ICON ====================
    private JButton createControlButton(String text, Icon icon, Color bg) {
        JButton btn = new JButton(text, icon);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(Color.WHITE);
        btn.setBackground(bg);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setIconTextGap(8);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(75, 78, 86), 1, true),
                new EmptyBorder(9, 18, 9, 18)
        ));
        return btn;
    }

    private static Icon createMicIcon(Color color, boolean enabled) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(x + 5, y + 1, 5, 8, 4, 4);
                g2.drawArc(x + 2, y + 4, 11, 8, 180, 180);
                g2.drawLine(x + 7, y + 12, x + 7, y + 15);
                if (!enabled) g2.drawLine(x + 2, y + 2, x + 13, y + 14);
                g2.dispose();
            }
            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 16; }
        };
    }

    private static Icon createCamIcon(Color color, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(x + 1, y + 3, 10, 10, 3, 3);
                g2.drawPolygon(new int[]{x + 11, x + 15, x + 15, x + 11}, new int[]{y + 6, y + 4, y + 12, y + 10}, 4);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    private static Icon createPhoneOffIcon(Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawArc(x + 1, y + 5, 14, 8, 20, 140);
                g2.dispose();
            }
            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 16; }
        };
    }

    private static Icon createStopIcon(Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillRoundRect(x + 2, y + 2, 12, 12, 3, 3);
                g2.dispose();
            }
            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 16; }
        };
    }
}