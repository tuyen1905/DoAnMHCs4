package com.neighborhood.client.ui;

import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.common.PacketProtocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

public class LoginFrame extends JFrame {
    // Bảng màu chủ đạo
    private static final Color DARK_GREEN = new Color(7, 62, 35);
    private static final Color CARD_GREEN_BG = new Color(18, 78, 48);
    private static final Color MINT_BADGE_BG = new Color(185, 246, 202);
    private static final Color MINT_TEXT = new Color(167, 235, 194);
    private static final Color LIGHT_BG = new Color(248, 249, 250);
    private static final Color TAB_BG = new Color(238, 240, 242);
    private static final Color TEXT_MUTED = new Color(108, 117, 125);
    private static final Color BORDER_GRAY = new Color(218, 222, 228);

    // Thành phần bên trái (Banner + Cấu hình TCP)
    private JTextArea txtLeftHeading, txtLeftSubtext;
    private JTextField txtServerIp, txtServerPort;

    // Thành phần bên phải (Chuyển Tab & Form)
    private JButton btnTabLogin, btnTabRegister;
    private CardLayout formCardLayout;
    private JPanel formCardPanel;

    // Form Đăng nhập
    private JTextField txtLoginUser;
    private JPasswordField txtLoginPass;

    // Form Đăng ký
    private JTextField txtRegHouseholdId, txtRegUser;
    private JPasswordField txtRegPass, txtRegConfirmPass;

    public LoginFrame() {
        setTitle("Tổ Dân Phố Số 3 - Hệ thống Quản lý & Giao tiếp Cộng đồng");
        setSize(1100, 680);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        initUI();
    }

    private void initUI() {
        // Chia tỷ lệ 30% (cột trái: 330px) - 70% (cột phải: 770px)
        JPanel mainContainer = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        JPanel leftPanel = createLeftBannerPanel();
        leftPanel.setPreferredSize(new Dimension(330, 680));
        leftPanel.setMinimumSize(new Dimension(330, 680));
        gbc.gridx = 0;
        gbc.weightx = 0.3;
        mainContainer.add(leftPanel, gbc);

        JPanel rightPanel = createRightFormContainer();
        rightPanel.setPreferredSize(new Dimension(770, 680));
        rightPanel.setMinimumSize(new Dimension(770, 680));
        gbc.gridx = 1;
        gbc.weightx = 0.7;
        mainContainer.add(rightPanel, gbc);

        setContentPane(mainContainer);
    }

    // ==================== CỘT TRÁI (30%): BANNER XANH & TRẠNG THÁI TCP ====================
    private JPanel createLeftBannerPanel() {
        JPanel leftPanel = new JPanel(new BorderLayout(0, 12));
        leftPanel.setBackground(DARK_GREEN);
        leftPanel.setBorder(new EmptyBorder(28, 22, 28, 22));

        // 1. Header Logo
        JPanel headerPanel = new JPanel(new BorderLayout(10, 0));
        headerPanel.setOpaque(false);

        JPanel iconBox = new RoundedPanel(10, new Color(24, 86, 54), new Color(60, 130, 92));
        iconBox.setPreferredSize(new Dimension(38, 38));
        iconBox.setLayout(new GridBagLayout());
        JLabel lblIcon = new JLabel("🏢");
        lblIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        lblIcon.setForeground(Color.WHITE);
        iconBox.add(lblIcon);

        JPanel brandText = new JPanel();
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        brandText.setOpaque(false);
        JLabel lblBrandTitle = new JLabel("Tổ Dân Phố Số 3");
        lblBrandTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblBrandTitle.setForeground(Color.WHITE);
        JLabel lblBrandSub = new JLabel("Quản lý & Giao tiếp Cộng đồng");
        lblBrandSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblBrandSub.setForeground(MINT_TEXT);
        brandText.add(lblBrandTitle);
        brandText.add(lblBrandSub);

        headerPanel.add(iconBox, BorderLayout.WEST);
        headerPanel.add(brandText, BorderLayout.CENTER);

        // 2. Nội dung giới thiệu vừa khít cột 30% (286px khả dụng)
        JPanel centerTextPanel = new JPanel();
        centerTextPanel.setLayout(new BoxLayout(centerTextPanel, BoxLayout.Y_AXIS));
        centerTextPanel.setOpaque(false);
        centerTextPanel.setBorder(new EmptyBorder(32, 2, 0, 2));

        txtLeftHeading = createWrappedTextArea(
                "Chào mừng trở lại\ncổng thông tin cư dân",
                new Font("Segoe UI", Font.BOLD, 22),
                Color.WHITE,
                282
        );

        txtLeftSubtext = createWrappedTextArea(
                "Kết nối trực tiếp với Ban điều hành tổ dân phố, tra cứu sổ hộ khẩu gia đình, nhận thông báo khẩn và tham gia họp trực tuyến mọi lúc mọi nơi.",
                new Font("Segoe UI", Font.PLAIN, 13),
                MINT_TEXT,
                282
        );
        txtLeftSubtext.setBorder(new EmptyBorder(14, 0, 0, 0));

        centerTextPanel.add(txtLeftHeading);
        centerTextPanel.add(txtLeftSubtext);

        // 3. Khung Trạng thái kết nối TCP phía dưới
        RoundedPanel tcpCard = new RoundedPanel(14, CARD_GREEN_BG, new Color(55, 125, 88));
        tcpCard.setLayout(new BorderLayout(8, 10));
        tcpCard.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel tcpTop = new JPanel(new BorderLayout());
        tcpTop.setOpaque(false);
        JLabel lblTcpTitle = new JLabel("Trạng thái kết nối TCP");
        lblTcpTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTcpTitle.setForeground(Color.WHITE);

        RoundedPanel badgeReady = new RoundedPanel(10, MINT_BADGE_BG, null);
        badgeReady.setLayout(new FlowLayout(FlowLayout.CENTER, 8, 2));
        JLabel lblReady = new JLabel("Sẵn sàng");
        lblReady.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblReady.setForeground(DARK_GREEN);
        badgeReady.add(lblReady);

        tcpTop.add(lblTcpTitle, BorderLayout.WEST);
        tcpTop.add(badgeReady, BorderLayout.EAST);

        JPanel tcpGrid = new JPanel(new GridLayout(2, 2, 10, 3));
        tcpGrid.setOpaque(false);
        JLabel lblIpCaption = new JLabel("Địa chỉ máy chủ");
        lblIpCaption.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblIpCaption.setForeground(MINT_TEXT);

        JLabel lblPortCaption = new JLabel("Cổng dịch vụ");
        lblPortCaption.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblPortCaption.setForeground(MINT_TEXT);

        txtServerIp = createTransparentInput("127.0.0.1");
        txtServerPort = createTransparentInput("8888");

        tcpGrid.add(lblIpCaption);
        tcpGrid.add(lblPortCaption);
        tcpGrid.add(txtServerIp);
        tcpGrid.add(txtServerPort);

        tcpCard.add(tcpTop, BorderLayout.NORTH);
        tcpCard.add(tcpGrid, BorderLayout.CENTER);

        leftPanel.add(headerPanel, BorderLayout.NORTH);
        leftPanel.add(centerTextPanel, BorderLayout.CENTER);
        leftPanel.add(tcpCard, BorderLayout.SOUTH);

        return leftPanel;
    }

    private JTextArea createWrappedTextArea(String text, Font font, Color color, int maxWidth) {
        JTextArea area = new JTextArea(text);
        area.setFont(font);
        area.setForeground(color);
        area.setOpaque(false);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        area.setMaximumSize(new Dimension(maxWidth, 250));
        return area;
    }

    private JTextField createTransparentInput(String defaultVal) {
        JTextField tf = new JTextField(defaultVal);
        tf.setOpaque(false);
        tf.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(75, 145, 108)));
        tf.setForeground(Color.WHITE);
        tf.setCaretColor(Color.WHITE);
        tf.setFont(new Font("Segoe UI", Font.BOLD, 13));
        return tf;
    }

    // ==================== CỘT PHẢI (70%): KHUNG THẺ ĐĂNG NHẬP / ĐĂNG KÝ ====================
    private JPanel createRightFormContainer() {
        JPanel rightWrapper = new JPanel(new GridBagLayout());
        rightWrapper.setBackground(LIGHT_BG);

        RoundedPanel card = new RoundedPanel(18, Color.WHITE, BORDER_GRAY);
        card.setPreferredSize(new Dimension(450, 530));
        card.setLayout(new BorderLayout(0, 18));
        card.setBorder(new EmptyBorder(24, 32, 26, 32));

        // Thanh chuyển Tab
        RoundedPanel tabSwitcher = new RoundedPanel(10, TAB_BG, BORDER_GRAY);
        tabSwitcher.setLayout(new GridLayout(1, 2, 4, 0));
        tabSwitcher.setBorder(new EmptyBorder(4, 4, 4, 4));
        tabSwitcher.setPreferredSize(new Dimension(386, 44));

        btnTabLogin = createTabButton("Đăng nhập", true);
        btnTabRegister = createTabButton("Đăng ký mới", false);

        tabSwitcher.add(btnTabLogin);
        tabSwitcher.add(btnTabRegister);

        formCardLayout = new CardLayout();
        formCardPanel = new JPanel(formCardLayout);
        formCardPanel.setOpaque(false);
        formCardPanel.add(createLoginFormPanel(), "LOGIN");
        formCardPanel.add(createRegisterFormPanel(), "REGISTER");

        card.add(tabSwitcher, BorderLayout.NORTH);
        card.add(formCardPanel, BorderLayout.CENTER);

        btnTabLogin.addActionListener(e -> switchTab(true));
        btnTabRegister.addActionListener(e -> switchTab(false));

        rightWrapper.add(card);
        return rightWrapper;
    }

    private JButton createTabButton(String text, boolean active) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        styleTabButton(btn, active);
        return btn;
    }

    private void styleTabButton(JButton btn, boolean active) {
        if (active) {
            btn.setBackground(Color.WHITE);
            btn.setForeground(new Color(25, 30, 36));
            btn.setBorder(BorderFactory.createLineBorder(BORDER_GRAY, 1, true));
        } else {
            btn.setBackground(TAB_BG);
            btn.setForeground(TEXT_MUTED);
            btn.setBorder(BorderFactory.createEmptyBorder());
        }
    }

    private void switchTab(boolean isLoginTab) {
        styleTabButton(btnTabLogin, isLoginTab);
        styleTabButton(btnTabRegister, !isLoginTab);
        if (isLoginTab) {
            formCardLayout.show(formCardPanel, "LOGIN");
            txtLeftHeading.setText("Chào mừng trở lại\ncổng thông tin cư dân");
            txtLeftSubtext.setText("Kết nối trực tiếp với Ban điều hành tổ dân phố, tra cứu sổ hộ khẩu gia đình, nhận thông báo khẩn và tham gia họp trực tuyến mọi lúc mọi nơi.");
        } else {
            formCardLayout.show(formCardPanel, "REGISTER");
            txtLeftHeading.setText("Khởi tạo tài khoản\nđại diện hộ gia đình");
            txtLeftSubtext.setText("Mỗi tài khoản cư dân được gắn trực tiếp với một Mã số hộ khẩu duy nhất trong cơ sở dữ liệu MySQL để bảo đảm tính riêng tư giữa các hộ.");
        }
    }

    // -------------------- FORM 1: ĐĂNG NHẬP --------------------
    private JPanel createLoginFormPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);

        JLabel title = new JLabel("Đăng nhập hệ thống");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(new Color(20, 25, 30));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Nhập tên tài khoản và mật khẩu đã được cấp để truy cập.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(TEXT_MUTED);
        subtitle.setBorder(new EmptyBorder(4, 0, 18, 0));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtLoginUser = new JTextField();
        txtLoginPass = new JPasswordField();

        p.add(title);
        p.add(subtitle);
        p.add(createLabeledInput("Tên đăng nhập", "👤  Ví dụ: thontruong hoặc hodan1", txtLoginUser));
        p.add(createHelperText("Tài khoản Thôn trưởng hoặc đại diện hộ gia đình"));
        p.add(Box.createVerticalStrut(14));

        p.add(createLabeledInput("Mật khẩu", "🔒  Nhập mật khẩu của bạn", txtLoginPass));
        p.add(createHelperText("Mật khẩu mặc định tài khoản mẫu: 123456"));
        p.add(Box.createVerticalStrut(24));

        JButton btnSubmitLogin = createPrimaryButton("Đăng nhập vào hệ thống");
        btnSubmitLogin.addActionListener(e -> performLogin());
        txtLoginPass.addActionListener(e -> performLogin());
        p.add(btnSubmitLogin);

        return p;
    }

    // -------------------- FORM 2: ĐĂNG KÝ MỚI --------------------
    private JPanel createRegisterFormPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);

        JLabel title = new JLabel("Đăng ký tài khoản hộ dân");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(new Color(20, 25, 30));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("<html>Nhập Mã số hộ khẩu do Tổ trưởng cấp để liên kết tài khoản với sổ hộ khẩu gia đình.</html>");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(TEXT_MUTED);
        subtitle.setBorder(new EmptyBorder(4, 0, 12, 0));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtRegHouseholdId = new JTextField();
        txtRegUser = new JTextField();
        txtRegPass = new JPasswordField();
        txtRegConfirmPass = new JPasswordField();

        p.add(title);
        p.add(subtitle);

        p.add(createLabeledInput("Mã số hộ khẩu (Household ID)", "🪪  Ví dụ: HK004", txtRegHouseholdId));
        p.add(createHelperText("Mã định danh sổ hộ khẩu (HK001, HK002...)"));
        p.add(Box.createVerticalStrut(10));

        p.add(createLabeledInput("Tên đăng nhập", "👤  Ví dụ: hk004_tranthilan", txtRegUser));
        p.add(createHelperText("Viết liền không dấu, duy nhất trên hệ thống"));
        p.add(Box.createVerticalStrut(10));

        JPanel passRow = new JPanel(new GridLayout(1, 2, 10, 0));
        passRow.setOpaque(false);
        passRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        passRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        passRow.add(createLabeledInput("Mật khẩu", "Tối thiểu 6 ký tự", txtRegPass));
        passRow.add(createLabeledInput("Xác nhận mật khẩu", "Nhập lại mật khẩu", txtRegConfirmPass));
        p.add(passRow);
        p.add(Box.createVerticalStrut(12));

        RoundedPanel roleBox = new RoundedPanel(8, new Color(241, 243, 245), BORDER_GRAY);
        roleBox.setLayout(new BorderLayout());
        roleBox.setBorder(new EmptyBorder(9, 12, 9, 12));
        roleBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        roleBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblRoleLeft = new JLabel("Quyền mặc định khi đăng ký");
        lblRoleLeft.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblRoleLeft.setForeground(TEXT_MUTED);
        JLabel lblRoleRight = new JLabel("RESIDENT");
        lblRoleRight.setFont(new Font("Consolas", Font.BOLD, 12));
        lblRoleRight.setForeground(new Color(40, 45, 50));
        roleBox.add(lblRoleLeft, BorderLayout.WEST);
        roleBox.add(lblRoleRight, BorderLayout.EAST);

        p.add(roleBox);
        p.add(Box.createVerticalStrut(14));

        JButton btnSubmitReg = createPrimaryButton("Xác nhận đăng ký");
        btnSubmitReg.addActionListener(e -> performRegister());
        p.add(btnSubmitReg);

        return p;
    }

    // ==================== TIỆN ÍCH TẠO Ô NHẬP LIỆU & NÚT BẤM ====================
    private JPanel createLabeledInput(String labelText, String placeholder, JTextField field) {
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setOpaque(false);
        box.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lbl = new JLabel(labelText);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(new Color(35, 40, 45));
        lbl.setBorder(new EmptyBorder(0, 0, 5, 0));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.putClientProperty("JTextField.placeholderText", placeholder);
        field.setPreferredSize(new Dimension(100, 36));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(5, 10, 5, 10)
        ));

        box.add(lbl);
        box.add(field);
        return box;
    }

    private JLabel createHelperText(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lbl.setForeground(TEXT_MUTED);
        lbl.setBorder(new EmptyBorder(3, 0, 0, 0));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    private JButton createPrimaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(DARK_GREEN);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(386, 42));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(new Color(12, 85, 48));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(DARK_GREEN);
            }
        });
        return btn;
    }

    // ==================== XỬ LÝ MẠNG TCP ĐĂNG NHẬP & ĐĂNG KÝ ====================
    private int getServerPort() {
        try {
            return Integer.parseInt(txtServerPort.getText().trim());
        } catch (NumberFormatException e) {
            return 8888;
        }
    }

    private void performLogin() {
        String ip = txtServerIp.getText().trim();
        int port = getServerPort();
        String user = txtLoginUser.getText().trim();
        String pass = new String(txtLoginPass.getPassword()).trim();

        if (ip.isEmpty() || user.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ Tên đăng nhập và Mật khẩu!", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        ClientSocketManager client = ClientSocketManager.getInstance();
        if (!client.connect(ip, port)) {
            JOptionPane.showMessageDialog(this, "Không thể kết nối tới Server (" + ip + ":" + port + ")!\nHãy chắc chắn chương trình Server đã được khởi động.", "Lỗi kết nối TCP", JOptionPane.ERROR_MESSAGE);
            return;
        }

        client.setMessageListener(raw -> {
            String[] parts = PacketProtocol.parse(raw);
            if (PacketProtocol.LOGIN_OK.equals(parts[0])) {
                String role = parts[2];
                String householdId = parts.length > 3 ? parts[3] : "";
                client.setSessionInfo(user, role, householdId);

                SwingUtilities.invokeLater(() -> {
                    dispose();
                    if ("LEADER".equals(role)) {
                        new LeaderDashboardFrame().setVisible(true);
                    } else {
                        new ResidentDashboardFrame().setVisible(true);
                    }
                });
            } else if (PacketProtocol.LOGIN_ERR.equals(parts[0])) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, parts[1], "Đăng nhập thất bại", JOptionPane.WARNING_MESSAGE);
                    client.close();
                });
            }
        });

        client.sendRequest(PacketProtocol.build(PacketProtocol.LOGIN, user, pass));
    }

    private void performRegister() {
        String ip = txtServerIp.getText().trim();
        int port = getServerPort();
        String hk = txtRegHouseholdId.getText().trim().toUpperCase();
        String user = txtRegUser.getText().trim();
        String pass = new String(txtRegPass.getPassword()).trim();
        String confirm = new String(txtRegConfirmPass.getPassword()).trim();

        if (hk.isEmpty() || user.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng điền đầy đủ Mã số hộ khẩu, Tên đăng nhập và Mật khẩu!", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (pass.length() < 6) {
            JOptionPane.showMessageDialog(this, "Mật khẩu phải có tối thiểu 6 ký tự!", "Mật khẩu yếu", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!pass.equals(confirm)) {
            JOptionPane.showMessageDialog(this, "Mật khẩu xác nhận không khớp!", "Lỗi xác nhận", JOptionPane.WARNING_MESSAGE);
            return;
        }

        ClientSocketManager client = ClientSocketManager.getInstance();
        if (!client.connect(ip, port)) {
            JOptionPane.showMessageDialog(this, "Không thể kết nối tới Server (" + ip + ":" + port + ")!", "Lỗi kết nối TCP", JOptionPane.ERROR_MESSAGE);
            return;
        }

        client.setMessageListener(raw -> {
            String[] parts = PacketProtocol.parse(raw);
            SwingUtilities.invokeLater(() -> {
                if (PacketProtocol.REGISTER_OK.equals(parts[0])) {
                    JOptionPane.showMessageDialog(this, parts[1] + "\nBạn có thể đăng nhập ngay bây giờ.", "Đăng ký thành công", JOptionPane.INFORMATION_MESSAGE);
                    client.close();
                    txtLoginUser.setText(user);
                    txtLoginPass.setText("");
                    switchTab(true);
                } else if (PacketProtocol.REGISTER_ERR.equals(parts[0])) {
                    JOptionPane.showMessageDialog(this, parts[1], "Đăng ký thất bại", JOptionPane.ERROR_MESSAGE);
                    client.close();
                }
            });
        });

        client.sendRequest(PacketProtocol.build(PacketProtocol.REGISTER, user, pass, hk));
    }

    // ==================== CUSTOM PANEL BO GÓC ====================
    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bgColor;
        private final Color borderColor;

        public RoundedPanel(int radius, Color bgColor, Color borderColor) {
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