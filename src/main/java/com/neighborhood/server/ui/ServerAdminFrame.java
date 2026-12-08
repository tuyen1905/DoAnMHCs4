package com.neighborhood.server.ui;

import com.neighborhood.common.AccessLog;
import com.neighborhood.common.User;
import com.neighborhood.server.dao.AccessLogDAO;
import com.neighborhood.server.dao.UserDAO;
import com.neighborhood.server.network.ClientHandler;
import com.neighborhood.server.network.MultiThreadTCPServer;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ServerAdminFrame extends JFrame {
    private final MultiThreadTCPServer tcpServer;
    private final UserDAO userDAO = new UserDAO();
    private final AccessLogDAO logDAO = new AccessLogDAO();

    private JButton btnStart, btnStop, btnBan, btnUnban, btnRefresh;
    private JLabel lblStatus;
    private DefaultTableModel onlineModel, usersModel, logsModel;
    private JTable tblOnline, tblUsers, tblLogs;
    private JTextArea txtConsole;

    public ServerAdminFrame() {
        setTitle("HỆ THỐNG QUẢN LÝ TỔ DÂN PHỐ - SERVER ADMIN DASHBOARD");
        setSize(1050, 680);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        tcpServer = new MultiThreadTCPServer(8888, 9999, this);
        initUI();
        refreshTables();
    }

    private void initUI() {
        // Top Control Bar
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        btnStart = new JButton("Khởi động Server (8888/9999)");
        btnStop = new JButton("Dừng Server");
        btnStop.setEnabled(false);
        btnRefresh = new JButton("Làm mới dữ liệu");
        lblStatus = new JLabel("Trạng thái: ĐANG DỪNG");
        lblStatus.setForeground(Color.RED);
        lblStatus.setFont(new Font("Segoe UI", Font.BOLD, 13));

        topPanel.add(btnStart);
        topPanel.add(btnStop);
        topPanel.add(btnRefresh);
        topPanel.add(Box.createHorizontalStrut(20));
        topPanel.add(lblStatus);

        // Tabs
        JTabbedPane tabbedPane = new JTabbedPane();

        // Tab 1: Đang trực tuyến
        onlineModel = new DefaultTableModel(new String[]{"Tài khoản", "Vai trò", "Mã hộ khẩu", "Địa chỉ IP", "Cổng TCP"}, 0);
        tblOnline = new JTable(onlineModel);
        tabbedPane.addTab("Client Đang Trực Tuyến", new JScrollPane(tblOnline));

        // Tab 2: Quản lý Tài khoản & Ban/Unban
        JPanel userPanel = new JPanel(new BorderLayout(5, 5));
        usersModel = new DefaultTableModel(new String[]{"ID", "Tên đăng nhập", "Vai trò", "Mã hộ khẩu", "Trạng thái khóa"}, 0);
        tblUsers = new JTable(usersModel);
        JPanel userActionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnBan = new JButton("Khóa tài khoản (Ban)");
        btnBan.setBackground(new Color(220, 53, 69));
        btnBan.setForeground(Color.WHITE);
        btnUnban = new JButton("Mở khóa (Unban)");
        userActionPanel.add(btnBan);
        userActionPanel.add(btnUnban);
        userPanel.add(new JScrollPane(tblUsers), BorderLayout.CENTER);
        userPanel.add(userActionPanel, BorderLayout.SOUTH);
        tabbedPane.addTab("Quản lý Tài khoản (Ban / Unban)", userPanel);

        // Tab 3: Nhật ký truy cập
        logsModel = new DefaultTableModel(new String[]{"Log ID", "Tài khoản", "Địa chỉ IP", "Cổng", "Thời gian Login", "Thời gian Logout"}, 0);
        tblLogs = new JTable(logsModel);
        tabbedPane.addTab("Nhật ký Đăng nhập / Đăng xuất", new JScrollPane(tblLogs));

        // Console Log phía dưới
        txtConsole = new JTextArea(7, 50);
        txtConsole.setEditable(false);
        txtConsole.setFont(new Font("Consolas", Font.PLAIN, 12));
        JScrollPane consoleScroll = new JScrollPane(txtConsole);
        consoleScroll.setBorder(BorderFactory.createTitledBorder("Nhật ký hoạt động hệ thống (System Log)"));

        setLayout(new BorderLayout());
        add(topPanel, BorderLayout.NORTH);
        add(tabbedPane, BorderLayout.CENTER);
        add(consoleScroll, BorderLayout.SOUTH);

        // Sự kiện nút bấm
        btnStart.addActionListener(e -> {
            tcpServer.startServer();
            btnStart.setEnabled(false);
            btnStop.setEnabled(true);
            lblStatus.setText("Trạng thái: ĐANG HOẠT ĐỘNG (TCP 8888 | UDP 9999)");
            lblStatus.setForeground(new Color(0, 150, 0));
        });

        btnStop.addActionListener(e -> {
            tcpServer.stopServer();
            btnStart.setEnabled(true);
            btnStop.setEnabled(false);
            lblStatus.setText("Trạng thái: ĐANG DỪNG");
            lblStatus.setForeground(Color.RED);
        });

        btnRefresh.addActionListener(e -> refreshTables());

        btnBan.addActionListener(e -> handleBanAction(true));
        btnUnban.addActionListener(e -> handleBanAction(false));
    }

    private void handleBanAction(boolean ban) {
        int row = tblUsers.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một tài khoản trong bảng!");
            return;
        }
        String username = usersModel.getValueAt(row, 1).toString();
        tcpServer.banOrUnbanUser(username, ban);
    }

    public void logEvent(String msg) {
        SwingUtilities.invokeLater(() -> {
            String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            txtConsole.append("[" + time + "] " + msg + "\n");
        });
    }

    public void refreshTables() {
        SwingUtilities.invokeLater(() -> {
            // 1. Bảng Online
            onlineModel.setRowCount(0);
            for (ClientHandler h : tcpServer.getActiveClients().values()) {
                User u = h.getCurrentUser();
                if (u != null) {
                    onlineModel.addRow(new Object[]{u.getUsername(), u.getRole(), u.getHouseholdId(), h.getClientIp(), h.getClientPort()});
                }
            }
            // 2. Bảng Users
            usersModel.setRowCount(0);
            for (User u : userDAO.getAllUsers()) {
                usersModel.addRow(new Object[]{
                        u.getUserId(), u.getUsername(), u.getRole(), u.getHouseholdId(),
                        u.isBanned() ? "ĐÃ BỊ KHÓA (BANNED)" : "Hoạt động"
                });
            }
            // 3. Bảng Logs
            logsModel.setRowCount(0);
            for (AccessLog l : logDAO.getRecentLogs()) {
                logsModel.addRow(new Object[]{l.getLogId(), l.getUsername(), l.getIpAddress(), l.getClientPort(), l.getLoginTime(), l.getLogoutTime()});
            }
        });
    }
}