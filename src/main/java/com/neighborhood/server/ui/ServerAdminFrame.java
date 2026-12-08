package com.neighborhood.server.ui;

import com.neighborhood.common.AccessLog;
import com.neighborhood.common.User;
import com.neighborhood.server.dao.AccessLogDAO;
import com.neighborhood.server.dao.UserDAO;
import com.neighborhood.server.network.ClientHandler;
import com.neighborhood.server.network.MultiThreadTCPServer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ServerAdminFrame extends JFrame {
    // Bảng màu Dark Mode đồng bộ với thiết kế
    private static final Color BG_DARK = new Color(24, 26, 27);
    private static final Color CARD_BG = new Color(32, 35, 37);
    private static final Color ROW_ALT_BG = new Color(28, 30, 32);
    private static final Color HEADER_TABLE_BG = new Color(36, 39, 42);
    private static final Color BORDER_DARK = new Color(54, 58, 62);
    private static final Color TEXT_PRIMARY = new Color(241, 243, 245);
    private static final Color TEXT_MUTED = new Color(156, 163, 175);

    private static final Color GREEN_PRIMARY = new Color(16, 110, 62);
    private static final Color GREEN_BADGE_BG = new Color(19, 62, 40);
    private static final Color GREEN_TEXT = new Color(74, 222, 128);

    private static final Color RED_PRIMARY = new Color(211, 47, 47);
    private static final Color RED_BADGE_BG = new Color(69, 26, 26);
    private static final Color RED_TEXT = new Color(248, 113, 113);
    private static final Color ORANGE_COUNT = new Color(249, 115, 22);

    private final MultiThreadTCPServer tcpServer;
    private final UserDAO userDAO = new UserDAO();
    private final AccessLogDAO logDAO = new AccessLogDAO();

    private boolean isServerRunning = false;

    // Header components
    private RoundedPanel statusBadgePanel;
    private JLabel lblServerStatusBadge;
    private JButton btnToggleServer;

    // KPI components
    private JLabel lblOnlineCountBig, lblOnlineThreadsSub;

    // Tab navigation & Table CardLayout
    private JButton btnTabOnline, btnTabLogs;
    private CardLayout tableCardLayout;
    private JPanel tableCardPanel;

    private DefaultTableModel onlineClientsModel, accessLogsModel;
    private JTable tblOnlineClients, tblAccessLogs;

    // Console log buffer (giữ tương thích với logEvent từ MultiThreadTCPServer)
    private final JTextArea txtConsoleBuffer = new JTextArea();

    public ServerAdminFrame() {
        setTitle("Bảng điều khiển Máy chủ Trung tâm - Hệ thống Quản lý Tổ Dân Phố");
        setSize(1220, 740);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        tcpServer = new MultiThreadTCPServer(8888, 9999, this);
        initUI();
        refreshTables();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(BG_DARK);
        root.setBorder(new EmptyBorder(18, 24, 22, 24));

        JPanel topStack = new JPanel();
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        topStack.setOpaque(false);

        topStack.add(createHeaderBar());
        topStack.add(Box.createVerticalStrut(18));
        topStack.add(createKpiCardsRow());
        topStack.add(Box.createVerticalStrut(18));
        topStack.add(createTabFilterBar());

        root.add(topStack, BorderLayout.NORTH);
        root.add(createMainTableSection(), BorderLayout.CENTER);

        setContentPane(root);
    }

    // ==================== 1. HEADER BAR ====================
    private JPanel createHeaderBar() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_DARK),
                new EmptyBorder(0, 0, 14, 0)
        ));

        JPanel leftGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftGroup.setOpaque(false);

        RoundedPanel iconBox = new RoundedPanel(10, GREEN_PRIMARY, null);
        iconBox.setPreferredSize(new Dimension(40, 40));
        iconBox.setLayout(new GridBagLayout());
        JLabel lblIcon = new JLabel("🖥");
        lblIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        lblIcon.setForeground(Color.WHITE);
        iconBox.add(lblIcon);

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titleRow.setOpaque(false);

        JLabel lblTitle = new JLabel("Bảng điều khiển Máy chủ Trung tâm");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 19));
        lblTitle.setForeground(TEXT_PRIMARY);

        statusBadgePanel = new RoundedPanel(10, RED_BADGE_BG, new Color(127, 29, 29));
        statusBadgePanel.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 3));
        lblServerStatusBadge = new JLabel("Server đang dừng • Chưa mở cổng kết nối");
        lblServerStatusBadge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblServerStatusBadge.setForeground(RED_TEXT);
        statusBadgePanel.add(lblServerStatusBadge);

        titleRow.add(lblTitle);
        titleRow.add(statusBadgePanel);

        JLabel lblSub = new JLabel("Giám sát kết nối đa luồng TCP/UDP, nhật ký đăng nhập/đăng xuất và kiểm soát tài khoản");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(TEXT_MUTED);
        lblSub.setBorder(new EmptyBorder(3, 2, 0, 0));

        titleStack.add(titleRow);
        titleStack.add(lblSub);

        leftGroup.add(iconBox);
        leftGroup.add(titleStack);

        // Nút Khởi động / Dừng máy chủ góc phải
        btnToggleServer = new JButton("▶  Khởi động máy chủ");
        btnToggleServer.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnToggleServer.setBackground(GREEN_PRIMARY);
        btnToggleServer.setForeground(Color.WHITE);
        btnToggleServer.setFocusPainted(false);
        btnToggleServer.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnToggleServer.setPreferredSize(new Dimension(175, 38));
        btnToggleServer.addActionListener(e -> toggleServerState());

        JPanel rightWrap = new JPanel(new GridBagLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(btnToggleServer);

        header.add(leftGroup, BorderLayout.WEST);
        header.add(rightWrap, BorderLayout.EAST);
        return header;
    }

    private void toggleServerState() {
        if (!isServerRunning) {
            tcpServer.startServer();
            isServerRunning = true;
            btnToggleServer.setText("⏹  Dừng máy chủ");
            btnToggleServer.setBackground(RED_PRIMARY);
            statusBadgePanel.updateColors(GREEN_BADGE_BG, new Color(22, 101, 52));
            lblServerStatusBadge.setText("Server đang hoạt động • Đã kết nối CSDL MySQL");
            lblServerStatusBadge.setForeground(GREEN_TEXT);
        } else {
            tcpServer.stopServer();
            isServerRunning = false;
            btnToggleServer.setText("▶  Khởi động máy chủ");
            btnToggleServer.setBackground(GREEN_PRIMARY);
            statusBadgePanel.updateColors(RED_BADGE_BG, new Color(127, 29, 29));
            lblServerStatusBadge.setText("Server đang dừng • Đã ngắt cổng kết nối");
            lblServerStatusBadge.setForeground(RED_TEXT);
        }
        refreshTables();
    }

    // ==================== 2. HÀNG 4 THẺ THÔNG SỐ KỸ THUẬT ====================
    private JPanel createKpiCardsRow() {
        JPanel grid = new JPanel(new GridLayout(1, 4, 16, 0));
        grid.setOpaque(false);
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105));

        grid.add(createMetricCard("TCP Server Engine", "Port 8888", TEXT_PRIMARY, "0.0.0.0 • MultiThreadTCPServer"));
        grid.add(createMetricCard("UDP Media Relay", "Port 9999", TEXT_PRIMARY, "Broadcast Audio/Video Stream"));
        grid.add(createMetricCard("MySQL Database (JDBC)", "Port 3306", TEXT_PRIMARY, "127.0.0.1 • quan_ly_to_dan_pho"));

        lblOnlineCountBig = new JLabel("0");
        lblOnlineCountBig.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblOnlineCountBig.setForeground(ORANGE_COUNT);

        lblOnlineThreadsSub = new JLabel("0 ClientHandler Threads");
        lblOnlineThreadsSub.setFont(new Font("Consolas", Font.PLAIN, 11));
        lblOnlineThreadsSub.setForeground(TEXT_MUTED);

        grid.add(createCustomMetricCard("Client đang trực tuyến", lblOnlineCountBig, lblOnlineThreadsSub));
        return grid;
    }

    private JPanel createMetricCard(String title, String bigValue, Color bigColor, String subText) {
        JLabel lblBig = new JLabel(bigValue);
        lblBig.setFont(new Font("Segoe UI", Font.BOLD, 23));
        lblBig.setForeground(bigColor);

        JLabel lblSub = new JLabel(subText);
        lblSub.setFont(new Font("Consolas", Font.PLAIN, 11));
        lblSub.setForeground(TEXT_MUTED);

        return createCustomMetricCard(title, lblBig, lblSub);
    }

    private JPanel createCustomMetricCard(String title, JLabel lblBig, JLabel lblSub) {
        RoundedPanel card = new RoundedPanel(12, CARD_BG, BORDER_DARK);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(14, 18, 14, 18));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblTitle.setForeground(TEXT_MUTED);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblBig.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblBig.setBorder(new EmptyBorder(6, 0, 6, 0));

        lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(lblTitle);
        card.add(lblBig);
        card.add(lblSub);
        return card;
    }

    // ==================== 3. THANH TAB PILL ĐIỀU HƯỚNG ====================
    private JPanel createTabFilterBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JPanel tabsLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        tabsLeft.setOpaque(false);

        btnTabOnline = createTabPillButton("Người đang trực tuyến (Online Clients)", true);
        btnTabLogs = createTabPillButton("Nhật ký truy cập (Access Logs)", false);

        tabsLeft.add(btnTabOnline);
        tabsLeft.add(btnTabLogs);

        JLabel lblRealtimeNote = new JLabel("Cập nhật thời gian thực từ SessionManager");
        lblRealtimeNote.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblRealtimeNote.setForeground(TEXT_MUTED);

        JPanel rightWrap = new JPanel(new GridBagLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(lblRealtimeNote);

        btnTabOnline.addActionListener(e -> {
            styleTabPill(btnTabOnline, true);
            styleTabPill(btnTabLogs, false);
            tableCardLayout.show(tableCardPanel, "ONLINE");
            refreshTables();
        });

        btnTabLogs.addActionListener(e -> {
            styleTabPill(btnTabOnline, false);
            styleTabPill(btnTabLogs, true);
            tableCardLayout.show(tableCardPanel, "LOGS");
            refreshTables();
        });

        bar.add(tabsLeft, BorderLayout.WEST);
        bar.add(rightWrap, BorderLayout.EAST);
        return bar;
    }

    private JButton createTabPillButton(String text, boolean active) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(250, 36));
        styleTabPill(btn, active);
        return btn;
    }

    private void styleTabPill(JButton btn, boolean active) {
        if (active) {
            btn.setBackground(GREEN_PRIMARY);
            btn.setForeground(Color.WHITE);
            btn.setBorder(new EmptyBorder(6, 14, 6, 14));
        } else {
            btn.setBackground(CARD_BG);
            btn.setForeground(TEXT_PRIMARY);
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER_DARK, 1, true),
                    new EmptyBorder(5, 13, 5, 13)
            ));
        }
    }

    // ==================== 4. BẢNG DỮ LIỆU CHÍNH ====================
    private JPanel createMainTableSection() {
        tableCardLayout = new CardLayout();
        tableCardPanel = new JPanel(tableCardLayout);
        tableCardPanel.setOpaque(false);

        // --- Bảng 1: Người dùng & Trạng thái trực tuyến / Ban ---
        onlineClientsModel = new DefaultTableModel(
                new String[]{"User ID", "Tên đăng nhập", "Vai trò", "Địa chỉ IP : Port", "Đăng nhập lúc", "Trạng thái", "Thao tác"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 6; // Chỉ cho phép bấm nút ở cột Thao tác
            }
        };
        tblOnlineClients = new JTable(onlineClientsModel);
        styleDarkTable(tblOnlineClients);
        configureOnlineClientsColumns();

        JScrollPane scrollOnline = createDarkScrollPane(tblOnlineClients);
        tableCardPanel.add(scrollOnline, "ONLINE");

        // --- Bảng 2: Nhật ký truy cập (Access Logs) ---
        accessLogsModel = new DefaultTableModel(
                new String[]{"Log ID", "Tên đăng nhập", "Địa chỉ IP", "Cổng TCP", "Thời gian đăng nhập", "Thời gian đăng xuất"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tblAccessLogs = new JTable(accessLogsModel);
        styleDarkTable(tblAccessLogs);

        JScrollPane scrollLogs = createDarkScrollPane(tblAccessLogs);
        tableCardPanel.add(scrollLogs, "LOGS");

        return tableCardPanel;
    }

    private JScrollPane createDarkScrollPane(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(BORDER_DARK, 1, true));
        sp.getViewport().setBackground(CARD_BG);
        sp.setBackground(CARD_BG);
        return sp;
    }

    private void styleDarkTable(JTable table) {
        table.setRowHeight(44);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setBackground(CARD_BG);
        table.setForeground(TEXT_PRIMARY);
        table.setGridColor(BORDER_DARK);
        table.setShowVerticalLines(false);
        table.setSelectionBackground(new Color(42, 48, 52));
        table.setSelectionForeground(TEXT_PRIMARY);

        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(HEADER_TABLE_BG);
        table.getTableHeader().setForeground(TEXT_MUTED);
        table.getTableHeader().setPreferredSize(new Dimension(0, 40));
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_DARK));

        // Renderer mặc định cho các cột chữ thường
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, col);
                lbl.setBackground(isSelected ? new Color(42, 48, 52) : (row % 2 == 0 ? CARD_BG : ROW_ALT_BG));
                lbl.setBorder(new EmptyBorder(0, 14, 0, 14));

                if (col == 0 || col == 2 || col == 3 || col == 4) {
                    lbl.setFont(new Font("Consolas", col == 2 ? Font.BOLD : Font.PLAIN, 12));
                    lbl.setForeground(col == 2 ? new Color(147, 197, 253) : TEXT_MUTED);
                } else {
                    lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
                    lbl.setForeground(TEXT_PRIMARY);
                }
                return lbl;
            }
        });
    }

    private void configureOnlineClientsColumns() {
        tblOnlineClients.getColumnModel().getColumn(0).setPreferredWidth(85);
        tblOnlineClients.getColumnModel().getColumn(1).setPreferredWidth(185);
        tblOnlineClients.getColumnModel().getColumn(2).setPreferredWidth(110);
        tblOnlineClients.getColumnModel().getColumn(3).setPreferredWidth(185);
        tblOnlineClients.getColumnModel().getColumn(4).setPreferredWidth(175);
        tblOnlineClients.getColumnModel().getColumn(5).setPreferredWidth(150);
        tblOnlineClients.getColumnModel().getColumn(6).setPreferredWidth(150);

        // Cột 5: Badge Trạng thái (Trực tuyến / Đã khóa / Ngoại tuyến)
        tblOnlineClients.getColumnModel().getColumn(5).setCellRenderer(new TableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JPanel cell = new JPanel(new GridBagLayout());
                cell.setBackground(isSelected ? new Color(42, 48, 52) : (row % 2 == 0 ? CARD_BG : ROW_ALT_BG));

                String status = value != null ? value.toString() : "Ngoại tuyến";
                Color bg, fg, border;
                if ("Trực tuyến".equals(status)) {
                    bg = GREEN_BADGE_BG;
                    fg = GREEN_TEXT;
                    border = new Color(22, 101, 52);
                } else if (status.contains("Banned") || status.contains("khóa")) {
                    bg = RED_BADGE_BG;
                    fg = RED_TEXT;
                    border = new Color(127, 29, 29);
                } else {
                    bg = new Color(45, 49, 53);
                    fg = TEXT_MUTED;
                    border = BORDER_DARK;
                }

                RoundedPanel pill = new RoundedPanel(10, bg, border);
                pill.setLayout(new FlowLayout(FlowLayout.CENTER, 12, 2));
                JLabel lbl = new JLabel(status);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
                lbl.setForeground(fg);
                pill.add(lbl);

                cell.add(pill);
                return cell;
            }
        });

        // Cột 6: Nút Khóa (Ban) / Mở khóa (Unban) trực tiếp trên từng dòng
        tblOnlineClients.getColumnModel().getColumn(6).setCellRenderer(new ActionButtonCellRenderer());
        tblOnlineClients.getColumnModel().getColumn(6).setCellEditor(new ActionButtonCellEditor());
    }

    // ==================== 5. CẬP NHẬT DỮ LIỆU THỜI GIAN THỰC ====================
    public void logEvent(String msg) {
        SwingUtilities.invokeLater(() -> {
            String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            txtConsoleBuffer.append("[" + time + "] " + msg + "\n");
        });
    }

    public void refreshTables() {
        SwingUtilities.invokeLater(() -> {
            Map<String, ClientHandler> activeMap = tcpServer.getActiveClients();
            int onlineCount = activeMap.size();

            lblOnlineCountBig.setText(String.valueOf(onlineCount));
            lblOnlineThreadsSub.setText(onlineCount + " ClientHandler Threads");

            // Lấy thời gian đăng nhập mới nhất từ AccessLog để hiển thị đẹp như ảnh
            Map<String, String> latestLoginTimeMap = new HashMap<>();
            List<AccessLog> recentLogs = logDAO.getRecentLogs();
            for (AccessLog log : recentLogs) {
                latestLoginTimeMap.putIfAbsent(log.getUsername(), log.getLoginTime());
            }

            // 1. Đổ dữ liệu bảng Người dùng & Trạng thái trực tuyến
            if (tblOnlineClients.isEditing()) {
                tblOnlineClients.getCellEditor().stopCellEditing();
            }
            onlineClientsModel.setRowCount(0);

            List<User> allUsers = userDAO.getAllUsers();
            // Ưu tiên hiển thị người đang trực tuyến lên đầu, tiếp theo là người bị khóa / ngoại tuyến
            allUsers.sort((u1, u2) -> {
                boolean o1 = activeMap.containsKey(u1.getUsername());
                boolean o2 = activeMap.containsKey(u2.getUsername());
                if (o1 != o2) return o1 ? -1 : 1;
                return Integer.compare(u1.getUserId(), u2.getUserId());
            });

            for (User u : allUsers) {
                ClientHandler handler = activeMap.get(u.getUsername());
                boolean isOnline = (handler != null);

                String ipPort = isOnline
                        ? handler.getClientIp() + ":" + handler.getClientPort()
                        : "—";
                String loginTime = latestLoginTimeMap.getOrDefault(u.getUsername(), "—");

                String statusText;
                if (u.isBanned()) {
                    statusText = "Đã khóa (Banned)";
                } else if (isOnline) {
                    statusText = "Trực tuyến";
                } else {
                    statusText = "Ngoại tuyến";
                }

                String actionText = u.isBanned() ? "Mở khóa (Unban)" : "Khóa (Ban)";

                onlineClientsModel.addRow(new Object[]{
                        "#" + u.getUserId(),
                        u.getUsername(),
                        u.getRole(),
                        ipPort,
                        loginTime,
                        statusText,
                        actionText
                });
            }

            // 2. Đổ dữ liệu bảng Nhật ký truy cập (Access Logs)
            accessLogsModel.setRowCount(0);
            for (AccessLog l : recentLogs) {
                accessLogsModel.addRow(new Object[]{
                        "#" + l.getLogId(),
                        l.getUsername(),
                        l.getIpAddress(),
                        l.getClientPort(),
                        l.getLoginTime(),
                        l.getLogoutTime() != null ? l.getLogoutTime() : "Đang hoạt động"
                });
            }
        });
    }

    // ==================== RENDERER & EDITOR CHO NÚT BAN / UNBAN TRONG BẢNG ====================
    private class ActionButtonCellRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JPanel panel = new JPanel(new GridBagLayout());
            panel.setBackground(isSelected ? new Color(42, 48, 52) : (row % 2 == 0 ? CARD_BG : ROW_ALT_BG));

            String label = value != null ? value.toString() : "Khóa (Ban)";
            boolean isUnban = label.contains("Mở khóa");

            JButton btn = new JButton(label);
            btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
            btn.setFocusPainted(false);
            btn.setPreferredSize(new Dimension(118, 28));
            if (isUnban) {
                btn.setBackground(new Color(45, 49, 53));
                btn.setForeground(TEXT_PRIMARY);
                btn.setBorder(BorderFactory.createLineBorder(BORDER_DARK, 1, true));
            } else {
                btn.setBackground(RED_PRIMARY);
                btn.setForeground(Color.WHITE);
                btn.setBorder(new EmptyBorder(4, 10, 4, 10));
            }

            panel.add(btn);
            return panel;
        }
    }

    private class ActionButtonCellEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new GridBagLayout());
        private final JButton btn = new JButton();
        private String currentUsername;
        private boolean shouldBan;

        ActionButtonCellEditor() {
            btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
            btn.setFocusPainted(false);
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btn.setPreferredSize(new Dimension(118, 28));
            btn.addActionListener(e -> {
                fireEditingStopped();
                if (currentUsername != null) {
                    tcpServer.banOrUnbanUser(currentUsername, shouldBan);
                }
            });
            panel.add(btn);
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            panel.setBackground(new Color(42, 48, 52));
            currentUsername = table.getValueAt(row, 1).toString();
            String label = value != null ? value.toString() : "Khóa (Ban)";
            shouldBan = !label.contains("Mở khóa");

            btn.setText(label);
            if (!shouldBan) {
                btn.setBackground(new Color(45, 49, 53));
                btn.setForeground(TEXT_PRIMARY);
                btn.setBorder(BorderFactory.createLineBorder(BORDER_DARK, 1, true));
            } else {
                btn.setBackground(RED_PRIMARY);
                btn.setForeground(Color.WHITE);
                btn.setBorder(new EmptyBorder(4, 10, 4, 10));
            }
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return btn.getText();
        }
    }

    // ==================== CUSTOM PANEL BO GÓC ====================
    private static class RoundedPanel extends JPanel {
        private final int radius;
        private Color bgColor;
        private Color borderColor;

        RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        void updateColors(Color bgColor, Color borderColor) {
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            repaint();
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