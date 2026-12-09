package com.neighborhood.client.ui;

import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.common.Citizen;
import com.neighborhood.common.PacketProtocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

public class ResidentDashboardFrame extends JFrame {
    // Bảng màu đồng bộ hệ thống (Xanh rêu chủ đạo + nền sáng hiện đại đồng bộ ChatPanel & LeaderDashboard)
    private static final Color DARK_GREEN = new Color(7, 62, 35);
    private static final Color ACTIVE_MENU_BG = new Color(224, 240, 231);
    private static final Color SIDEBAR_BG = new Color(246, 248, 247);
    private static final Color MAIN_BG = new Color(250, 251, 250);
    private static final Color BORDER_GRAY = new Color(224, 228, 232);
    private static final Color TEXT_DARK = new Color(24, 30, 36);
    private static final Color TEXT_MUTED = new Color(108, 117, 125);
    private static final Color MINT_BADGE_BG = new Color(212, 245, 224);
    private static final Color DANGER_RED = new Color(220, 38, 38);

    private final String householdId;
    private final String currentUsername;

    // Điều hướng CardLayout
    private CardLayout contentCardLayout;
    private JPanel contentCardPanel;
    private JButton btnNavFamily, btnNavResidence, btnNavPolls, btnNavChat, btnNavNoticeMeeting;

    // Thẻ thông tin hộ khẩu 4 cột
    private JLabel lblInfoHouseholdId, lblInfoHeadName, lblInfoAddress, lblInfoStatusBadge;

    // Bảng danh sách nhân khẩu trong hộ
    private JLabel lblMemberListTitle;
    private DefaultTableModel familyModel;
    private JTable tblFamily;
    private final List<Citizen> currentMembers = new ArrayList<>();

    // Khung khai báo cập nhật nhanh thông tin thành viên
    private JTextField txtQuickFullName, txtQuickEducation, txtQuickOccupation;
    private Citizen selectedCitizenForQuickEdit;

    // Các Panel chức năng
    private ResidencePanel residencePanel;
    private PollPanel pollPanel;
    private ChatPanel chatPanel;
    private ResidentNoticeMeetingPanel noticeMeetingPanel;

    public ResidentDashboardFrame() {
        ClientSocketManager client = ClientSocketManager.getInstance();
        this.householdId = client.getCurrentHouseholdId() != null ? client.getCurrentHouseholdId() : "HK000";
        this.currentUsername = client.getCurrentUsername() != null ? client.getCurrentUsername() : "Cư dân";

        setTitle("Tổ Dân Phố Số 3 - Cổng thông tin Hộ gia đình (" + householdId + ")");
        setSize(1220, 760);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initUI();
        setupServerListener();
        chatPanel.reloadInitialHistory();
        loadFamilyData();
        noticeMeetingPanel.reloadData();
        residencePanel.reloadData();
        pollPanel.reloadPolls();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.add(createSidebar(), BorderLayout.WEST);

        contentCardLayout = new CardLayout();
        contentCardPanel = new JPanel(contentCardLayout);
        contentCardPanel.setBackground(MAIN_BG);

        contentCardPanel.add(createHouseholdView(), "FAMILY");
        residencePanel = new ResidencePanel(false);
        contentCardPanel.add(residencePanel, "RESIDENCE");
        pollPanel = new PollPanel(false);
        contentCardPanel.add(pollPanel, "POLLS");
        chatPanel = new ChatPanel();
        contentCardPanel.add(chatPanel, "CHAT");
        noticeMeetingPanel = new ResidentNoticeMeetingPanel();
        contentCardPanel.add(noticeMeetingPanel, "NOTICE_MEETING");

        root.add(contentCardPanel, BorderLayout.CENTER);
        setContentPane(root);
    }

    // ==================== 1. SIDEBAR BÊN TRÁI + NÚT ĐĂNG XUẤT ====================
    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_GRAY));

        // Logo phía trên
        JPanel logoHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 16));
        logoHeader.setOpaque(false);

        RoundedPanel iconBox = new RoundedPanel(10, DARK_GREEN, null);
        iconBox.setPreferredSize(new Dimension(38, 38));
        iconBox.setLayout(new GridBagLayout());
        JLabel lblIcon = new JLabel("🏢");
        lblIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 17));
        lblIcon.setForeground(Color.WHITE);
        iconBox.add(lblIcon);

        JPanel brandText = new JPanel();
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        brandText.setOpaque(false);
        JLabel lblName = new JLabel("Tổ Dân Phố 3");
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblName.setForeground(TEXT_DARK);
        JLabel lblWard = new JLabel("Phường Lê Lợi");
        lblWard.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblWard.setForeground(TEXT_MUTED);
        brandText.add(lblName);
        brandText.add(lblWard);

        logoHeader.add(iconBox);
        logoHeader.add(brandText);

        // Menu điều hướng
        JPanel menuList = new JPanel();
        menuList.setLayout(new BoxLayout(menuList, BoxLayout.Y_AXIS));
        menuList.setOpaque(false);
        menuList.setBorder(new EmptyBorder(10, 12, 10, 12));

        btnNavFamily = createNavButton("🏠  Hộ khẩu gia đình tôi", true);
        btnNavResidence = createNavButton("📋  Tạm trú / Tạm vắng", false);
        btnNavPolls = createNavButton("📊  Khảo sát ý kiến", false);
        btnNavChat = createNavButton("💬  Giao tiếp cộng đồng", false);
        btnNavNoticeMeeting = createNavButton("🔔  Thông báo & Cuộc họp", false);

        menuList.add(btnNavFamily);
        menuList.add(Box.createVerticalStrut(6));
        menuList.add(btnNavResidence);
        menuList.add(Box.createVerticalStrut(6));
        menuList.add(btnNavPolls);
        menuList.add(Box.createVerticalStrut(6));
        menuList.add(btnNavChat);
        menuList.add(Box.createVerticalStrut(6));
        menuList.add(btnNavNoticeMeeting);

        // Thẻ thông tin Cư dân + Nút Đăng xuất ở góc dưới
        JPanel bottomUserBox = new JPanel(new BorderLayout(0, 8));
        bottomUserBox.setOpaque(false);
        bottomUserBox.setBorder(new EmptyBorder(12, 12, 16, 12));

        RoundedPanel userCard = new RoundedPanel(12, Color.WHITE, BORDER_GRAY);
        userCard.setLayout(new BorderLayout(0, 6));
        userCard.setBorder(new EmptyBorder(10, 12, 10, 12));

        JPanel userTopRow = new JPanel(new BorderLayout());
        userTopRow.setOpaque(false);
        JLabel lblUser = new JLabel(currentUsername);
        lblUser.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblUser.setForeground(TEXT_DARK);

        RoundedPanel roleBadge = new RoundedPanel(8, MINT_BADGE_BG, null);
        roleBadge.setLayout(new FlowLayout(FlowLayout.CENTER, 7, 1));
        JLabel lblRole = new JLabel("Cư dân");
        lblRole.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblRole.setForeground(DARK_GREEN);
        roleBadge.add(lblRole);

        userTopRow.add(lblUser, BorderLayout.WEST);
        userTopRow.add(roleBadge, BorderLayout.EAST);

        JLabel lblHk = new JLabel("Mã hộ: " + householdId);
        lblHk.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblHk.setForeground(TEXT_MUTED);

        userCard.add(userTopRow, BorderLayout.NORTH);
        userCard.add(lblHk, BorderLayout.SOUTH);

        JButton btnLogout = new JButton("🚪  Đăng xuất");
        btnLogout.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnLogout.setForeground(DANGER_RED);
        btnLogout.setBackground(Color.WHITE);
        btnLogout.setFocusPainted(false);
        btnLogout.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLogout.setPreferredSize(new Dimension(216, 36));
        btnLogout.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(254, 202, 202), 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        btnLogout.addActionListener(e -> handleLogout());

        bottomUserBox.add(userCard, BorderLayout.CENTER);
        bottomUserBox.add(btnLogout, BorderLayout.SOUTH);

        sidebar.add(logoHeader, BorderLayout.NORTH);
        sidebar.add(menuList, BorderLayout.CENTER);
        sidebar.add(bottomUserBox, BorderLayout.SOUTH);

        // Sự kiện chuyển tab
        btnNavFamily.addActionListener(e -> {
            setActiveNav(btnNavFamily);
            contentCardLayout.show(contentCardPanel, "FAMILY");
            loadFamilyData();
        });
        btnNavResidence.addActionListener(e -> {
            setActiveNav(btnNavResidence);
            contentCardLayout.show(contentCardPanel, "RESIDENCE");
            residencePanel.reloadData();
        });
        btnNavPolls.addActionListener(e -> {
            setActiveNav(btnNavPolls);
            contentCardLayout.show(contentCardPanel, "POLLS");
            pollPanel.reloadPolls();
        });
        btnNavChat.addActionListener(e -> {
            setActiveNav(btnNavChat);
            contentCardLayout.show(contentCardPanel, "CHAT");
        });
        btnNavNoticeMeeting.addActionListener(e -> {
            setActiveNav(btnNavNoticeMeeting);
            contentCardLayout.show(contentCardPanel, "NOTICE_MEETING");
            noticeMeetingPanel.reloadData();
        });

        return sidebar;
    }

    private JButton createNavButton(String text, boolean active) {
        JButton btn = new JButton(text);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 13));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setPreferredSize(new Dimension(214, 38));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        styleNavButton(btn, active);
        return btn;
    }

    private void styleNavButton(JButton btn, boolean active) {
        if (active) {
            btn.setBackground(ACTIVE_MENU_BG);
            btn.setForeground(DARK_GREEN);
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(190, 222, 204), 1, true),
                    new EmptyBorder(0, 12, 0, 12)
            ));
        } else {
            btn.setBackground(SIDEBAR_BG);
            btn.setForeground(TEXT_DARK);
            btn.setBorder(new EmptyBorder(0, 12, 0, 12));
        }
    }

    private void setActiveNav(JButton activeBtn) {
        for (JButton b : new JButton[]{btnNavFamily, btnNavResidence, btnNavPolls, btnNavChat, btnNavNoticeMeeting}) {
            styleNavButton(b, b == activeBtn);
        }
    }

    // ==================== 2. MÀN HÌNH HỘ KHẨU GIA ĐÌNH TÔI ====================
    private JPanel createHouseholdView() {
        JPanel main = new JPanel(new BorderLayout(0, 16));
        main.setBackground(MAIN_BG);
        main.setBorder(new EmptyBorder(20, 26, 20, 26));

        // --- Header tiêu đề ---
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);
        JLabel lblTitle = new JLabel("Hộ khẩu gia đình tôi");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));
        lblTitle.setForeground(TEXT_DARK);
        JLabel lblSub = new JLabel("Xem thông tin sổ hộ khẩu, bổ sung nhân khẩu mới hoặc chỉnh sửa thông tin thành viên");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(TEXT_MUTED);
        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(lblSub);

        JButton btnViewMeetings = new JButton("🔔  Xem lịch & Phòng họp");
        btnViewMeetings.setBackground(Color.WHITE);
        btnViewMeetings.setForeground(TEXT_DARK);
        btnViewMeetings.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnViewMeetings.setFocusPainted(false);
        btnViewMeetings.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnViewMeetings.setPreferredSize(new Dimension(200, 38));
        btnViewMeetings.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(6, 14, 6, 14)
        ));
        btnViewMeetings.addActionListener(e -> {
            setActiveNav(btnNavNoticeMeeting);
            contentCardLayout.show(contentCardPanel, "NOTICE_MEETING");
            noticeMeetingPanel.reloadData();
        });

        header.add(titleBox, BorderLayout.WEST);
        header.add(btnViewMeetings, BorderLayout.EAST);

        // --- Vùng nội dung trung tâm ---
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        // 1. Thẻ thông tin hộ khẩu 4 cột
        body.add(createHouseholdSummaryCard());
        body.add(Box.createVerticalStrut(18));

        // 2. Thanh tiêu đề Danh sách nhân khẩu + 2 nút Chỉnh sửa / Thêm thành viên mới
        JPanel tableActionHeader = new JPanel(new BorderLayout());
        tableActionHeader.setOpaque(false);
        tableActionHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        lblMemberListTitle = new JLabel("Danh sách nhân khẩu trong hộ (0 người)");
        lblMemberListTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblMemberListTitle.setForeground(TEXT_DARK);

        JPanel actionBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionBtns.setOpaque(false);

        JButton btnEditMember = new JButton("✏️  Chỉnh sửa");
        btnEditMember.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnEditMember.setBackground(Color.WHITE);
        btnEditMember.setForeground(TEXT_DARK);
        btnEditMember.setFocusPainted(false);
        btnEditMember.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnEditMember.setPreferredSize(new Dimension(115, 34));
        btnEditMember.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(5, 12, 5, 12)
        ));

        JButton btnAddMember = new JButton("➕  Thêm thành viên mới");
        btnAddMember.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnAddMember.setBackground(DARK_GREEN);
        btnAddMember.setForeground(Color.WHITE);
        btnAddMember.setFocusPainted(false);
        btnAddMember.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnAddMember.setPreferredSize(new Dimension(180, 34));

        actionBtns.add(btnEditMember);
        actionBtns.add(btnAddMember);

        tableActionHeader.add(lblMemberListTitle, BorderLayout.WEST);
        tableActionHeader.add(actionBtns, BorderLayout.EAST);

        body.add(tableActionHeader);
        body.add(Box.createVerticalStrut(10));

        // 3. Bảng danh sách nhân khẩu (7 cột giống ảnh thiết kế)
        familyModel = new DefaultTableModel(
                new String[]{"Số CCCD", "Họ và tên", "Ngày sinh", "Giới tính", "Quan hệ", "Trình độ", "Nghề nghiệp"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tblFamily = new JTable(familyModel);
        styleModernTable(tblFamily);

        JScrollPane tableScroll = new JScrollPane(tblFamily);
        tableScroll.setBorder(BorderFactory.createLineBorder(BORDER_GRAY, 1, true));
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableScroll.setPreferredSize(new Dimension(0, 220));
        tableScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));

        body.add(tableScroll);
        body.add(Box.createVerticalStrut(18));

        // 4. Khung Khai báo cập nhật nhanh thông tin thành viên
        body.add(createQuickUpdateCard());

        // Sự kiện bảng & nút
        tblFamily.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateQuickEditFromSelection();
            }
        });

        btnAddMember.addActionListener(e -> new CitizenFormDialog(this, "ADD", householdId, null).setVisible(true));
        btnEditMember.addActionListener(e -> {
            int row = tblFamily.getSelectedRow();
            if (row < 0 || row >= currentMembers.size()) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn thành viên cần chỉnh sửa!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            new CitizenFormDialog(this, "EDIT", householdId, currentMembers.get(row)).setVisible(true);
        });

        main.add(header, BorderLayout.NORTH);
        main.add(body, BorderLayout.CENTER);
        return main;
    }

    private JPanel createHouseholdSummaryCard() {
        RoundedPanel card = new RoundedPanel(12, Color.WHITE, BORDER_GRAY);
        card.setLayout(new GridLayout(1, 4, 16, 0));
        card.setBorder(new EmptyBorder(16, 20, 16, 20));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

        lblInfoHouseholdId = new JLabel(householdId);
        lblInfoHouseholdId.setFont(new Font("Consolas", Font.BOLD, 16));
        lblInfoHouseholdId.setForeground(new Color(15, 118, 68));

        lblInfoHeadName = new JLabel(currentUsername);
        lblInfoHeadName.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblInfoHeadName.setForeground(TEXT_DARK);

        lblInfoAddress = new JLabel("Tổ dân phố 3, Phường Lê Lợi");
        lblInfoAddress.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblInfoAddress.setForeground(TEXT_DARK);

        lblInfoStatusBadge = new JLabel("Bình thường");
        lblInfoStatusBadge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblInfoStatusBadge.setForeground(DARK_GREEN);
        lblInfoStatusBadge.setOpaque(true);
        lblInfoStatusBadge.setBackground(MINT_BADGE_BG);
        lblInfoStatusBadge.setBorder(new EmptyBorder(3, 10, 3, 10));

        JPanel statusWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        statusWrap.setOpaque(false);
        statusWrap.add(lblInfoStatusBadge);

        card.add(buildInfoColumn("Mã hộ khẩu", lblInfoHouseholdId));
        card.add(buildInfoColumn("Chủ hộ", lblInfoHeadName));
        card.add(buildInfoColumn("Địa chỉ cư trú", lblInfoAddress));
        card.add(buildInfoColumn("Phân loại hộ", statusWrap));

        return card;
    }

    private JPanel buildInfoColumn(String caption, JComponent valueComp) {
        JPanel col = new JPanel();
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setOpaque(false);

        JLabel lblCap = new JLabel(caption);
        lblCap.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblCap.setForeground(TEXT_MUTED);
        lblCap.setAlignmentX(Component.LEFT_ALIGNMENT);

        valueComp.setAlignmentX(Component.LEFT_ALIGNMENT);

        col.add(lblCap);
        col.add(Box.createVerticalStrut(6));
        col.add(valueComp);
        return col;
    }

    private JPanel createQuickUpdateCard() {
        RoundedPanel card = new RoundedPanel(12, Color.WHITE, BORDER_GRAY);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 185));

        JLabel lblCardTitle = new JLabel("Khai báo cập nhật nhanh thông tin thành viên");
        lblCardTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblCardTitle.setForeground(TEXT_DARK);

        JPanel fieldsRow = new JPanel(new GridLayout(1, 3, 16, 0));
        fieldsRow.setOpaque(false);

        txtQuickFullName = createStyledInput();
        txtQuickEducation = createStyledInput();
        txtQuickOccupation = createStyledInput();

        fieldsRow.add(createLabeledInput("Họ và tên", txtQuickFullName));
        fieldsRow.add(createLabeledInput("Trình độ học vấn", txtQuickEducation));
        fieldsRow.add(createLabeledInput("Nghề nghiệp hiện tại", txtQuickOccupation));

        JPanel footerRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footerRow.setOpaque(false);

        JButton btnQuickSave = new JButton("Lưu thay đổi qua TCP");
        btnQuickSave.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnQuickSave.setBackground(DARK_GREEN);
        btnQuickSave.setForeground(Color.WHITE);
        btnQuickSave.setFocusPainted(false);
        btnQuickSave.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnQuickSave.setPreferredSize(new Dimension(175, 36));
        btnQuickSave.addActionListener(e -> submitQuickUpdate());

        footerRow.add(btnQuickSave);

        card.add(lblCardTitle, BorderLayout.NORTH);
        card.add(fieldsRow, BorderLayout.CENTER);
        card.add(footerRow, BorderLayout.SOUTH);
        return card;
    }

    private JTextField createStyledInput() {
        JTextField tf = new JTextField();
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tf.setPreferredSize(new Dimension(0, 36));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        return tf;
    }

    private JPanel createLabeledInput(String label, JTextField field) {
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setOpaque(false);

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(TEXT_MUTED);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);

        box.add(lbl);
        box.add(Box.createVerticalStrut(6));
        box.add(field);
        return box;
    }

    private void styleModernTable(JTable table) {
        table.setRowHeight(38);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setSelectionBackground(ACTIVE_MENU_BG);
        table.setSelectionForeground(TEXT_DARK);
        table.setGridColor(new Color(238, 240, 242));
        table.setShowVerticalLines(false);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(244, 246, 248));
        table.getTableHeader().setForeground(TEXT_MUTED);
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));

        // Tô màu xanh nhấn cho cột Số CCCD giống thiết kế
        table.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFocus, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, isSel, hasFocus, r, c);
                lbl.setFont(new Font("Consolas", Font.BOLD, 12));
                lbl.setForeground(new Color(15, 118, 68));
                lbl.setBorder(new EmptyBorder(0, 10, 0, 10));
                return lbl;
            }
        });
    }

    // ==================== 3. NGHIỆP VỤ DỮ LIỆU & ĐĂNG XUẤT ====================
    private void loadFamilyData() {
        ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.GET_FAMILY, householdId));
    }

    private void populateQuickEditFromSelection() {
        int row = tblFamily.getSelectedRow();
        if (row < 0 || row >= currentMembers.size()) return;
        selectedCitizenForQuickEdit = currentMembers.get(row);
        txtQuickFullName.setText(selectedCitizenForQuickEdit.getFullName());
        txtQuickEducation.setText(selectedCitizenForQuickEdit.getEducationLevel() != null ? selectedCitizenForQuickEdit.getEducationLevel() : "");
        txtQuickOccupation.setText(selectedCitizenForQuickEdit.getOccupation() != null ? selectedCitizenForQuickEdit.getOccupation() : "");
    }

    private void submitQuickUpdate() {
        if (selectedCitizenForQuickEdit == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một thành viên trong bảng phía trên để cập nhật!", "Chưa chọn thành viên", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String newName = txtQuickFullName.getText().trim();
        String newEdu = txtQuickEducation.getText().trim();
        String newOcc = txtQuickOccupation.getText().trim();
        if (newName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Họ và tên không được để trống!", "Lỗi nhập liệu", JOptionPane.WARNING_MESSAGE);
            return;
        }

        ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(
                PacketProtocol.SAVE_CITIZEN,
                "EDIT",
                selectedCitizenForQuickEdit.getCitizenId(),
                householdId,
                newName,
                selectedCitizenForQuickEdit.getDob(),
                selectedCitizenForQuickEdit.getGender(),
                selectedCitizenForQuickEdit.getRelationship(),
                newEdu,
                newOcc
        ));
    }

    private void handleLogout() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn đăng xuất khỏi tài khoản \"" + currentUsername + "\"?",
                "Xác nhận đăng xuất",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            ClientSocketManager.getInstance().close();
        } catch (Exception ignored) {}

        dispose();
        new LoginFrame().setVisible(true);
    }

    private void setupServerListener() {
        ClientSocketManager.getInstance().setMessageListener(raw -> {
            String[] parts = PacketProtocol.parse(raw);
            switch (parts[0]) {
                case PacketProtocol.DATA_RES -> SwingUtilities.invokeLater(() -> {
                    String dataType = parts.length > 1 ? parts[1] : "";
                    String rowsData = parts.length > 2 ? parts[2] : "";

                    if ("HOUSEHOLD_INFO".equals(dataType) && !rowsData.isEmpty()) {
                        String[] c = rowsData.split(PacketProtocol.COL_SEP, -1);
                        if (c.length >= 4) {
                            lblInfoHouseholdId.setText(c[0]);
                            lblInfoHeadName.setText(c[1]);
                            lblInfoAddress.setText(c[2]);
                            lblInfoStatusBadge.setText(c[3]);
                        }
                        return;
                    }

                    // Danh sách nhân khẩu trong hộ
                    familyModel.setRowCount(0);
                    currentMembers.clear();
                    if (!rowsData.isEmpty()) {
                        for (String row : rowsData.split(PacketProtocol.ROW_SEP)) {
                            if (row.isEmpty()) continue;
                            String[] c = row.split(PacketProtocol.COL_SEP, -1);
                            if (c.length < 9) continue;

                            Citizen citizen = new Citizen(c[0], c[1], c[2], c[3], c[5], c[6], c[7], c[8]);
                            currentMembers.add(citizen);

                            familyModel.addRow(new Object[]{c[0], c[2], c[3], c[5], c[6], c[7], c[8]});
                            if ("Chủ hộ".equalsIgnoreCase(c[6])) {
                                lblInfoHeadName.setText(c[2]);
                            }
                        }
                    }
                    lblMemberListTitle.setText("Danh sách nhân khẩu trong hộ (" + currentMembers.size() + " người)");
                    if (!currentMembers.isEmpty()) {
                        tblFamily.setRowSelectionInterval(0, 0);
                        populateQuickEditFromSelection();
                    }
                });
                case PacketProtocol.ACTION_RES -> SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, parts[2]);
                    if ("OK".equals(parts[1])) loadFamilyData();
                });
                case PacketProtocol.RESIDENCES_RES -> {
                    residencePanel.updateResidences(parts.length > 1 ? parts[1] : "");
                }
                case PacketProtocol.POLLS_RES -> {
                    pollPanel.updatePolls(parts.length > 1 ? parts[1] : "");
                }
                case PacketProtocol.PINNED_RES -> {
                    chatPanel.updatePinnedBanner(
                            parts.length > 1 ? parts[1] : "",
                            parts.length > 2 ? parts[2] : "",
                            parts.length > 3 ? parts[3] : ""
                    );
                }
                case PacketProtocol.MEETINGS_RES -> {
                    noticeMeetingPanel.updateRoomsList(parts.length > 1 ? parts[1] : "");
                }
                case PacketProtocol.SCHEDULES_RES -> {
                    noticeMeetingPanel.updateSchedulesList(parts.length > 1 ? parts[1] : "");
                }
                case PacketProtocol.ONLINE_LIST -> chatPanel.updateOnlineUsers(parts.length > 1 ? parts[1] : "");
                case PacketProtocol.CHAT_GROUP -> chatPanel.appendIncomingMessage("NHÓM CHUNG TỔ DÂN PHỐ",
                        "[" + parts[2] + "] " + parts[1] + ": " + parts[3], null);
                case PacketProtocol.CHAT_PRIVATE -> chatPanel.appendIncomingMessage(parts[1],
                        "[" + parts[2] + "] " + parts[1] + ": " + parts[3], null);
                case PacketProtocol.VOICE_MSG -> {
                    String channel = "GROUP".equals(parts[1]) ? "NHÓM CHUNG TỔ DÂN PHỐ" : parts[2];
                    chatPanel.appendIncomingMessage(channel, "[" + parts[3] + "] " + parts[2] + " đã gửi một tin nhắn thoại", parts[4]);
                }
                case PacketProtocol.FILE_MSG -> {
                    String channel = "GROUP".equals(parts[1]) ? "NHÓM CHUNG TỔ DÂN PHỐ" : parts[2];
                    chatPanel.appendIncomingFileOrImage(channel, parts[2], parts[3], parts[4], parts[5], parts[6]);
                }
                case PacketProtocol.HISTORY_RES -> {
                    chatPanel.appendHistoryBatch(parts[1], "1".equals(parts[2]), parts.length > 3 ? parts[3] : "");
                }
                case PacketProtocol.RECENT_CHATS_RES -> {
                    chatPanel.loadRecentConversations(parts.length > 1 ? parts[1] : "");
                }
                case PacketProtocol.SEARCH_USERS_RES -> {
                    chatPanel.updateSearchUserResults(parts.length > 1 ? parts[1] : "");
                }
                case PacketProtocol.START_MEETING -> SwingUtilities.invokeLater(() -> {
                    noticeMeetingPanel.reloadData();
                    String roomTitle = parts.length > 2 ? parts[2] : "Họp tổ dân phố";
                    int choice = JOptionPane.showConfirmDialog(this,
                            "Tổ trưởng (" + parts[1] + ") vừa mở phòng họp \"" + roomTitle + "\". Bạn có muốn tham gia ngay?",
                            "Thông báo họp tổ dân phố", JOptionPane.YES_NO_OPTION);
                    if (choice == JOptionPane.YES_OPTION) {
                        new MeetingRoomFrame().setVisible(true);
                    }
                });
                case PacketProtocol.FORCE_BAN -> SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, parts[1], "Thông báo từ Server", JOptionPane.ERROR_MESSAGE);
                    System.exit(0);
                });
            }
        });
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