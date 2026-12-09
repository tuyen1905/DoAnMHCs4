package com.neighborhood.client.ui;

import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.common.PacketProtocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

public class LeaderDashboardFrame extends JFrame {
    // Bảng màu đồng bộ với LoginFrame
    private static final Color DARK_GREEN = new Color(7, 62, 35);
    private static final Color ACTIVE_MENU_BG = new Color(224, 240, 231);
    private static final Color SIDEBAR_BG = new Color(246, 248, 247);
    private static final Color MAIN_BG = new Color(250, 251, 250);
    private static final Color BORDER_GRAY = new Color(224, 228, 232);
    private static final Color TEXT_DARK = new Color(24, 30, 36);
    private static final Color TEXT_MUTED = new Color(108, 117, 125);

    // CardLayout nội dung chính
    private CardLayout contentCardLayout;
    private JPanel contentCardPanel;
    private JButton btnNavHouseholds, btnNavResidence, btnNavPolls, btnNavChat, btnNavSchedule, btnNavMeeting;
    private MeetingSchedulePanel schedulePanel;
    private LeaderMeetingPanel meetingPanel;
    private ResidencePanel residencePanel;
    private PollPanel pollPanel;

    // 4 thẻ KPI thống kê
    private JLabel lblKpiHouseholds, lblKpiCitizens, lblKpiNvqs, lblKpiPoor;

    // Bộ lọc & Tìm kiếm
    private JButton btnFilterAll, btnFilterNvqs, btnFilterRetire, btnFilterPoor;
    private JTextField txtSearch;
    private String currentFilterCode = "ALL_HOUSEHOLDS";

    // Bảng trên (Danh sách hộ gia đình / Kết quả lọc)
    private JLabel lblTopTableTitle, lblTopTableCount;
    private DefaultTableModel topTableModel;
    private JTable tblTop;
    private TableRowSorter<DefaultTableModel> topSorter;

    // Bảng dưới (Thành viên hộ đang chọn)
    private JPanel bottomSectionPanel;
    private JLabel lblBottomTableTitle, lblBottomTableCount;
    private DefaultTableModel bottomTableModel;
    private JTable tblBottom;

    // Panel Giao tiếp
    private ChatPanel chatPanel;

    // Lưu số liệu thống kê thực từ Server
    private int totalHouseholdsCount = 0;
    private int totalCitizensCount = 0;
    private int totalNvqsCount = 0;
    private int totalPoorCount = 0;

    public LeaderDashboardFrame() {
        setTitle("Tổ Dân Phố Số 3 - Hệ thống Quản lý Hộ khẩu & Thống kê Dân cư");
        setSize(1240, 780);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initUI();
        setupServerListener();
        chatPanel.reloadInitialHistory();
        loadInitialDashboardData();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.add(createSidebar(), BorderLayout.WEST);

        contentCardLayout = new CardLayout();
        contentCardPanel = new JPanel(contentCardLayout);
        contentCardPanel.setBackground(MAIN_BG);

        contentCardPanel.add(createHouseholdManagementView(), "MANAGE");
        residencePanel = new ResidencePanel(true);
        contentCardPanel.add(residencePanel, "RESIDENCE");
        pollPanel = new PollPanel(true);
        contentCardPanel.add(pollPanel, "POLLS");
        chatPanel = new ChatPanel();
        contentCardPanel.add(chatPanel, "CHAT");
        schedulePanel = new MeetingSchedulePanel();
        contentCardPanel.add(schedulePanel, "SCHEDULE");
        meetingPanel = new LeaderMeetingPanel();
        contentCardPanel.add(meetingPanel, "MEETING");

        root.add(contentCardPanel, BorderLayout.CENTER);
        setContentPane(root);
    }

    // ==================== 1. SIDEBAR BÊN TRÁI ====================
    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(235, 0));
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
        JLabel lblName = new JLabel("Tổ Dân Phố Số 3");
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblName.setForeground(TEXT_DARK);
        JLabel lblWard = new JLabel("Phường Lê Lợi");
        lblWard.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblWard.setForeground(TEXT_MUTED);
        brandText.add(lblName);
        brandText.add(lblWard);

        logoHeader.add(iconBox);
        logoHeader.add(brandText);

        // Danh sách Menu điều hướng
        JPanel menuList = new JPanel();
        menuList.setLayout(new BoxLayout(menuList, BoxLayout.Y_AXIS));
        menuList.setOpaque(false);
        menuList.setBorder(new EmptyBorder(10, 12, 10, 12));

        btnNavHouseholds = createNavButton("👥  Hộ khẩu & Dân cư", true);
        btnNavResidence = createNavButton("📋  Tạm trú / Tạm vắng", false);
        btnNavPolls = createNavButton("📊  Khảo sát ý kiến", false);
        btnNavChat = createNavButton("💬  Giao tiếp cộng đồng", false);
        btnNavSchedule = createNavButton("📅  Đặt lịch họp", false);
        btnNavMeeting = createNavButton("📹  Họp tổ dân phố", false);

        menuList.add(btnNavHouseholds);
        menuList.add(Box.createVerticalStrut(6));
        menuList.add(btnNavResidence);
        menuList.add(Box.createVerticalStrut(6));
        menuList.add(btnNavPolls);
        menuList.add(Box.createVerticalStrut(6));
        menuList.add(btnNavChat);
        menuList.add(Box.createVerticalStrut(6));
        menuList.add(btnNavSchedule);
        menuList.add(Box.createVerticalStrut(6));
        menuList.add(btnNavMeeting);

        // Thẻ thông tin Tổ trưởng ở góc dưới
        JPanel bottomUserBox = new JPanel(new BorderLayout());
        bottomUserBox.setOpaque(false);
        bottomUserBox.setBorder(new EmptyBorder(12, 12, 16, 12));

        RoundedPanel userCard = new RoundedPanel(12, Color.WHITE, BORDER_GRAY);
        userCard.setLayout(new BorderLayout(0, 6));
        userCard.setBorder(new EmptyBorder(10, 12, 10, 12));

        JPanel userTopRow = new JPanel(new BorderLayout());
        userTopRow.setOpaque(false);
        String username = ClientSocketManager.getInstance().getCurrentUsername();
        JLabel lblUser = new JLabel(username != null ? username : "Tổ trưởng");
        lblUser.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblUser.setForeground(TEXT_DARK);

        RoundedPanel roleBadge = new RoundedPanel(8, new Color(212, 245, 224), null);
        roleBadge.setLayout(new FlowLayout(FlowLayout.CENTER, 6, 1));
        JLabel lblRole = new JLabel("Tổ trưởng");
        lblRole.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblRole.setForeground(DARK_GREEN);
        roleBadge.add(lblRole);

        userTopRow.add(lblUser, BorderLayout.WEST);
        userTopRow.add(roleBadge, BorderLayout.EAST);

        JLabel lblConn = new JLabel("● TCP 8888 • Đang kết nối");
        lblConn.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblConn.setForeground(new Color(25, 135, 84));

        userCard.add(userTopRow, BorderLayout.NORTH);
        userCard.add(lblConn, BorderLayout.SOUTH);
        bottomUserBox.add(userCard, BorderLayout.CENTER);

        sidebar.add(logoHeader, BorderLayout.NORTH);
        sidebar.add(menuList, BorderLayout.CENTER);
        sidebar.add(bottomUserBox, BorderLayout.SOUTH);

        // Sự kiện chuyển menu
        btnNavHouseholds.addActionListener(e -> {
            setActiveNav(btnNavHouseholds);
            contentCardLayout.show(contentCardPanel, "MANAGE");
            applyFilter("ALL_HOUSEHOLDS", btnFilterAll);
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
        btnNavSchedule.addActionListener(e -> {
            setActiveNav(btnNavSchedule);
            contentCardLayout.show(contentCardPanel, "SCHEDULE");
            schedulePanel.loadMonthSchedules();
        });
        btnNavMeeting.addActionListener(e -> {
            setActiveNav(btnNavMeeting);
            contentCardLayout.show(contentCardPanel, "MEETING");
            meetingPanel.loadMeetings();
        });

        return sidebar;
    }

    private JButton createNavButton(String text, boolean active) {
        JButton btn = new JButton(text);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 13));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setPreferredSize(new Dimension(210, 38));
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
        for (JButton b : new JButton[]{btnNavHouseholds, btnNavResidence, btnNavPolls, btnNavChat, btnNavSchedule, btnNavMeeting}) {
            styleNavButton(b, b == activeBtn);
        }
    }

    // ==================== 2. MÀN HÌNH QUẢN LÝ HỘ KHẨU & THỐNG KÊ ====================
    private JPanel createHouseholdManagementView() {
        JPanel main = new JPanel(new BorderLayout(0, 14));
        main.setBackground(MAIN_BG);
        main.setBorder(new EmptyBorder(20, 24, 20, 24));

        // --- Header tiêu đề ---
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);
        JLabel lblTitle = new JLabel("Quản lý Hộ khẩu & Thống kê Dân cư");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));
        lblTitle.setForeground(TEXT_DARK);
        JLabel lblSub = new JLabel("Tra cứu sổ hộ khẩu, rà soát độ tuổi nghĩa vụ quân sự, nghỉ hưu và diện hộ chính sách");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(TEXT_MUTED);
        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(lblSub);

        header.add(titleBox, BorderLayout.WEST);

        // --- Khối trên: 4 Thẻ KPI + Thanh bộ lọc ---
        JPanel topControls = new JPanel();
        topControls.setLayout(new BoxLayout(topControls, BoxLayout.Y_AXIS));
        topControls.setOpaque(false);

        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 14, 0));
        kpiRow.setOpaque(false);
        kpiRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

        lblKpiHouseholds = new JLabel("0");
        lblKpiCitizens = new JLabel("0");
        lblKpiNvqs = new JLabel("0");
        lblKpiPoor = new JLabel("0");

        kpiRow.add(createKpiCard("Tổng số hộ khẩu", lblKpiHouseholds, TEXT_DARK));
        kpiRow.add(createKpiCard("Tổng nhân khẩu", lblKpiCitizens, TEXT_DARK));
        kpiRow.add(createKpiCard("Độ tuổi NVQS", lblKpiNvqs, new Color(15, 118, 68)));
        kpiRow.add(createKpiCard("Hộ chính sách", lblKpiPoor, new Color(217, 119, 6)));

        // Thanh Filter Pills + Search Box
        RoundedPanel filterBar = new RoundedPanel(12, Color.WHITE, BORDER_GRAY);
        filterBar.setLayout(new BorderLayout(10, 0));
        filterBar.setBorder(new EmptyBorder(10, 14, 10, 14));
        filterBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));

        JPanel pillGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pillGroup.setOpaque(false);
        btnFilterAll = createFilterPill("Tất cả hộ dân", true);
        btnFilterNvqs = createFilterPill("Nghĩa vụ quân sự (18–27)", false);
        btnFilterRetire = createFilterPill("Tuổi nghỉ hưu", false);
        btnFilterPoor = createFilterPill("Hộ nghèo / Cận nghèo", false);

        pillGroup.add(btnFilterAll);
        pillGroup.add(btnFilterNvqs);
        pillGroup.add(btnFilterRetire);
        pillGroup.add(btnFilterPoor);

        txtSearch = new JTextField(18);
        txtSearch.putClientProperty("JTextField.placeholderText", "🔍  Tìm tên, số CCCD, mã hộ...");
        txtSearch.setPreferredSize(new Dimension(220, 32));
        txtSearch.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(4, 10, 4, 10)
        ));

        filterBar.add(pillGroup, BorderLayout.WEST);
        filterBar.add(txtSearch, BorderLayout.EAST);

        topControls.add(kpiRow);
        topControls.add(Box.createVerticalStrut(12));
        topControls.add(filterBar);

        // --- Khối giữa & dưới: 2 Bảng Master - Detail ---
        JPanel tablesContainer = new JPanel();
        tablesContainer.setLayout(new BoxLayout(tablesContainer, BoxLayout.Y_AXIS));
        tablesContainer.setOpaque(false);

        // Bảng 1: Danh sách hộ gia đình (hoặc kết quả lọc)
        JPanel topTableHeader = new JPanel(new BorderLayout());
        topTableHeader.setOpaque(false);
        topTableHeader.setBorder(new EmptyBorder(4, 2, 6, 2));
        lblTopTableTitle = new JLabel("Danh sách hộ gia đình");
        lblTopTableTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblTopTableTitle.setForeground(TEXT_DARK);
        lblTopTableCount = new JLabel("Hiển thị 0 hộ");
        lblTopTableCount.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblTopTableCount.setForeground(TEXT_MUTED);
        topTableHeader.add(lblTopTableTitle, BorderLayout.WEST);
        topTableHeader.add(lblTopTableCount, BorderLayout.EAST);

        topTableModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tblTop = new JTable(topTableModel);
        styleModernTable(tblTop);
        topSorter = new TableRowSorter<>(topTableModel);
        tblTop.setRowSorter(topSorter);

        JScrollPane topScroll = new JScrollPane(tblTop);
        topScroll.setBorder(BorderFactory.createLineBorder(BORDER_GRAY, 1, true));
        topScroll.setPreferredSize(new Dimension(0, 215));

        // Bảng 2: Thành viên hộ đang chọn
        bottomSectionPanel = new JPanel(new BorderLayout());
        bottomSectionPanel.setOpaque(false);
        bottomSectionPanel.setBorder(new EmptyBorder(12, 0, 0, 0));

        JPanel bottomTableHeader = new JPanel(new BorderLayout());
        bottomTableHeader.setOpaque(false);
        bottomTableHeader.setBorder(new EmptyBorder(0, 2, 6, 2));
        lblBottomTableTitle = new JLabel("Thành viên hộ gia đình");
        lblBottomTableTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblBottomTableTitle.setForeground(TEXT_DARK);
        lblBottomTableCount = new JLabel("0 nhân khẩu");
        lblBottomTableCount.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblBottomTableCount.setForeground(TEXT_MUTED);
        bottomTableHeader.add(lblBottomTableTitle, BorderLayout.WEST);
        bottomTableHeader.add(lblBottomTableCount, BorderLayout.EAST);

        bottomTableModel = new DefaultTableModel(
                new String[]{"Số CCCD", "Họ và tên", "Ngày sinh", "Quan hệ", "Trình độ", "Nghề nghiệp"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tblBottom = new JTable(bottomTableModel);
        styleModernTable(tblBottom);

        JScrollPane bottomScroll = new JScrollPane(tblBottom);
        bottomScroll.setBorder(BorderFactory.createLineBorder(BORDER_GRAY, 1, true));
        bottomScroll.setPreferredSize(new Dimension(0, 185));

        bottomSectionPanel.add(bottomTableHeader, BorderLayout.NORTH);
        bottomSectionPanel.add(bottomScroll, BorderLayout.CENTER);

        tablesContainer.add(topTableHeader);
        tablesContainer.add(topScroll);
        tablesContainer.add(bottomSectionPanel);

        JPanel centerBody = new JPanel(new BorderLayout(0, 10));
        centerBody.setOpaque(false);
        centerBody.add(topControls, BorderLayout.NORTH);
        centerBody.add(tablesContainer, BorderLayout.CENTER);

        main.add(header, BorderLayout.NORTH);
        main.add(centerBody, BorderLayout.CENTER);

        // Sự kiện bộ lọc & tìm kiếm
        btnFilterAll.addActionListener(e -> applyFilter("ALL_HOUSEHOLDS", btnFilterAll));
        btnFilterNvqs.addActionListener(e -> applyFilter("NVQS", btnFilterNvqs));
        btnFilterRetire.addActionListener(e -> applyFilter("RETIRE", btnFilterRetire));
        btnFilterPoor.addActionListener(e -> applyFilter("POOR", btnFilterPoor));

        // Bắt sự kiện click chuột & chọn dòng hộ khẩu ở bảng trên -> Tự động tải danh sách thành viên ở bảng dưới
        tblTop.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                loadSelectedHouseholdMembers();
            }
        });
        tblTop.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedHouseholdMembers();
            }
        });

        // Tìm kiếm nhanh theo từ khóa ngay trên bảng
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filterSearch(); }
            public void removeUpdate(DocumentEvent e) { filterSearch(); }
            public void changedUpdate(DocumentEvent e) { filterSearch(); }
            private void filterSearch() {
                String text = txtSearch.getText().trim();
                topSorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + text));
            }
        });

        return main;
    }

    private void loadSelectedHouseholdMembers() {
        int viewRow = tblTop.getSelectedRow();
        if (viewRow < 0 || !bottomSectionPanel.isVisible()) return;
        int modelRow = tblTop.convertRowIndexToModel(viewRow);
        if (topTableModel.getColumnCount() >= 2) {
            String hkId = topTableModel.getValueAt(modelRow, 0).toString();
            String headName = topTableModel.getValueAt(modelRow, 1).toString();
            lblBottomTableTitle.setText("Thành viên hộ " + hkId + " — " + headName);
            ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.GET_FAMILY, hkId));
        }
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, Color valueColor) {
        RoundedPanel card = new RoundedPanel(12, Color.WHITE, BORDER_GRAY);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(14, 18, 14, 18));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblTitle.setForeground(TEXT_MUTED);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        valueLabel.setForeground(valueColor);
        valueLabel.setBorder(new EmptyBorder(6, 0, 0, 0));

        card.add(lblTitle);
        card.add(valueLabel);
        return card;
    }

    private JButton createFilterPill(String text, boolean active) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        styleFilterPill(btn, active);
        return btn;
    }

    private void styleFilterPill(JButton btn, boolean active) {
        if (active) {
            btn.setBackground(DARK_GREEN);
            btn.setForeground(Color.WHITE);
            btn.setBorder(new EmptyBorder(6, 14, 6, 14));
        } else {
            btn.setBackground(Color.WHITE);
            btn.setForeground(TEXT_DARK);
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                    new EmptyBorder(5, 13, 5, 13)
            ));
        }
    }

    private void styleModernTable(JTable table) {
        table.setRowHeight(36);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setSelectionBackground(new Color(218, 232, 223));
        table.setSelectionForeground(TEXT_DARK);
        table.setGridColor(new Color(238, 240, 242));
        table.setShowVerticalLines(false);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(244, 246, 248));
        table.getTableHeader().setForeground(TEXT_MUTED);
        table.getTableHeader().setPreferredSize(new Dimension(0, 36));
    }

    // ==================== 3. GIAO TIẾP MẠNG & ĐỔ DỮ LIỆU ====================
    private void loadInitialDashboardData() {
        ClientSocketManager client = ClientSocketManager.getInstance();
        client.sendRequest(PacketProtocol.build(PacketProtocol.FILTER_DATA, "ALL"));
        client.sendRequest(PacketProtocol.build(PacketProtocol.FILTER_DATA, "NVQS"));
        client.sendRequest(PacketProtocol.build(PacketProtocol.FILTER_DATA, "POOR"));
        client.sendRequest(PacketProtocol.build(PacketProtocol.FILTER_DATA, "ALL_HOUSEHOLDS"));
        schedulePanel.loadMonthSchedules();
        meetingPanel.loadMeetings();
        residencePanel.reloadData();
        pollPanel.reloadPolls();
    }

    private void applyFilter(String filterCode, JButton activePill) {
        this.currentFilterCode = filterCode;
        for (JButton b : new JButton[]{btnFilterAll, btnFilterNvqs, btnFilterRetire, btnFilterPoor}) {
            styleFilterPill(b, b == activePill);
        }
        ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.FILTER_DATA, filterCode));
    }

    private void setupServerListener() {
        ClientSocketManager.getInstance().setMessageListener(raw -> {
            String[] parts = PacketProtocol.parse(raw);
            switch (parts[0]) {
                case PacketProtocol.DATA_RES -> handleDataResponse(parts[1], parts.length > 2 ? parts[2] : "");
                case PacketProtocol.ACTION_RES -> SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, parts[2]);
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
                case PacketProtocol.SCHEDULES_RES -> {
                    schedulePanel.updateSchedulesFromServer(parts.length > 1 ? parts[1] : "");
                }
                case PacketProtocol.MEETINGS_RES -> {
                    meetingPanel.updateRoomsList(parts.length > 1 ? parts[1] : "");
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
                case PacketProtocol.FORCE_BAN -> SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, parts[1], "Thông báo từ Server", JOptionPane.ERROR_MESSAGE);
                    System.exit(0);
                });
            }
        });
    }

    private void handleDataResponse(String type, String rowsData) {
        SwingUtilities.invokeLater(() -> {
            String[] rows = rowsData.isEmpty() ? new String[0] : rowsData.split(PacketProtocol.ROW_SEP);

            switch (type) {
                case "FAMILY_MEMBERS" -> {
                    bottomTableModel.setRowCount(0);
                    for (String r : rows) {
                        String[] c = r.split(PacketProtocol.COL_SEP, -1);
                        bottomTableModel.addRow(new Object[]{c[0], c[2], c[3], c[6], c[7], c[8]});
                    }
                    lblBottomTableCount.setText(rows.length + " nhân khẩu");
                }

                case "ALL_CITIZENS" -> {
                    totalCitizensCount = rows.length;
                    lblKpiCitizens.setText(String.valueOf(totalCitizensCount));
                }

                case "ALL_HOUSEHOLDS" -> {
                    totalHouseholdsCount = rows.length;
                    lblKpiHouseholds.setText(String.valueOf(totalHouseholdsCount));
                    if ("ALL_HOUSEHOLDS".equals(currentFilterCode)) {
                        renderHouseholdsTable("Danh sách tất cả hộ gia đình", rows);
                    }
                }

                case "POOR_HOUSEHOLDS", "HOUSEHOLDS" -> {
                    totalPoorCount = rows.length;
                    lblKpiPoor.setText(String.valueOf(totalPoorCount));
                    if ("POOR".equals(currentFilterCode)) {
                        renderHouseholdsTable("Danh sách Hộ nghèo / Hộ cận nghèo", rows);
                    }
                }

                case "NVQS_CITIZENS" -> {
                    totalNvqsCount = rows.length;
                    lblKpiNvqs.setText(String.valueOf(totalNvqsCount));
                    if ("NVQS".equals(currentFilterCode)) {
                        renderCitizensFilterTable("Danh sách công dân độ tuổi Nghĩa vụ quân sự (18–27)", rows);
                    }
                }

                case "RETIRE_CITIZENS" -> {
                    if ("RETIRE".equals(currentFilterCode)) {
                        renderCitizensFilterTable("Danh sách công dân đến tuổi Nghỉ hưu", rows);
                    }
                }
            }
        });
    }

    private void renderHouseholdsTable(String title, String[] rows) {
        lblTopTableTitle.setText(title);
        topTableModel.setRowCount(0);
        topTableModel.setColumnIdentifiers(new String[]{"Mã hộ", "Chủ hộ", "Địa chỉ cư trú", "Diện hộ khẩu", "Nhân khẩu"});
        for (String r : rows) {
            topTableModel.addRow(r.split(PacketProtocol.COL_SEP, -1));
        }
        applyHouseholdBadgeRenderer();
        lblTopTableCount.setText("Hiển thị " + rows.length + " / " + totalHouseholdsCount + " hộ");
        bottomSectionPanel.setVisible(true);

        if (rows.length > 0) {
            tblTop.setRowSelectionInterval(0, 0);
            loadSelectedHouseholdMembers();
        } else {
            bottomTableModel.setRowCount(0);
            lblBottomTableCount.setText("0 nhân khẩu");
        }
    }

    private void renderCitizensFilterTable(String title, String[] rows) {
        lblTopTableTitle.setText(title);
        topTableModel.setRowCount(0);
        topTableModel.setColumnIdentifiers(new String[]{"Số CCCD", "Mã hộ", "Họ và tên", "Ngày sinh", "Tuổi", "Giới tính", "Học vấn", "Nghề nghiệp"});
        for (String r : rows) {
            String[] c = r.split(PacketProtocol.COL_SEP, -1);
            topTableModel.addRow(new Object[]{c[0], c[1], c[2], c[3], c[4], c[5], c[7], c[8]});
        }
        lblTopTableCount.setText("Tìm thấy " + rows.length + " công dân");
        bottomSectionPanel.setVisible(false);
    }

    // Tô màu nhãn (Badge) cho cột Diện hộ khẩu giống thiết kế
    private void applyHouseholdBadgeRenderer() {
        tblTop.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
                String status = value != null ? value.toString() : "";
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
                if ("Hộ nghèo".equalsIgnoreCase(status) || "Nghèo".equalsIgnoreCase(status)) {
                    lbl.setForeground(new Color(185, 28, 28));
                } else if ("Cận nghèo".equalsIgnoreCase(status)) {
                    lbl.setForeground(new Color(180, 83, 9));
                } else {
                    lbl.setForeground(new Color(21, 128, 61));
                }
                return lbl;
            }
        });
    }

    // Custom Panel bo góc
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
