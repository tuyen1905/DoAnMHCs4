package com.neighborhood.client.ui;

import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.common.PacketProtocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class ResidencePanel extends JPanel {
    private static final Color DARK_GREEN = new Color(7, 62, 35);
    private static final Color MAIN_BG = new Color(250, 251, 250);
    private static final Color BORDER_GRAY = new Color(224, 228, 232);
    private static final Color TEXT_DARK = new Color(24, 30, 36);
    private static final Color TEXT_MUTED = new Color(108, 117, 125);
    private static final Color MINT_BADGE_BG = new Color(212, 245, 224);
    private static final Color DANGER_RED = new Color(220, 38, 38);

    private final boolean isLeader;
    private DefaultTableModel tableModel;
    private JTable tblResidences;
    private JLabel lblListTitle;
    private final List<ResidenceRecord> currentRecords = new ArrayList<>();

    public ResidencePanel(boolean isLeader) {
        this.isLeader = isLeader;
        setLayout(new BorderLayout(0, 16));
        setBackground(MAIN_BG);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        add(createHeader(), BorderLayout.NORTH);
        add(createTableCard(), BorderLayout.CENTER);
    }

    public void reloadData() {
        String hkFilter = isLeader ? "" : ClientSocketManager.getInstance().getCurrentHouseholdId();
        ClientSocketManager.getInstance().sendRequest(
                PacketProtocol.build(PacketProtocol.GET_RESIDENCES, hkFilter != null ? hkFilter : "")
        );
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel lblTitle = new JLabel(isLeader
                ? "Quản lý & Phê duyệt Khai báo Tạm trú / Tạm vắng"
                : "Khai báo Tạm trú / Tạm vắng của Hộ gia đình");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));
        lblTitle.setForeground(TEXT_DARK);

        JLabel lblSub = new JLabel(isLeader
                ? "Bấm đúp chuột vào đơn của công dân để xem chi tiết phiếu báo cáo như bản xuất và duyệt / không duyệt"
                : "Gửi đơn khai báo tạm trú / tạm vắng trực tuyến tới Tổ trưởng và theo dõi kết quả phê duyệt");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(TEXT_MUTED);

        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(lblSub);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);

        JButton btnRefresh = new JButton("🔄  Làm mới");
        btnRefresh.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnRefresh.setBackground(Color.WHITE);
        btnRefresh.setForeground(TEXT_DARK);
        btnRefresh.setFocusPainted(false);
        btnRefresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRefresh.setPreferredSize(new Dimension(110, 36));
        btnRefresh.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        btnRefresh.addActionListener(e -> reloadData());
        rightActions.add(btnRefresh);

        if (!isLeader) {
            JButton btnNewRequest = new JButton("➕  Gửi khai báo mới");
            btnNewRequest.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnNewRequest.setBackground(DARK_GREEN);
            btnNewRequest.setForeground(Color.WHITE);
            btnNewRequest.setFocusPainted(false);
            btnNewRequest.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnNewRequest.setPreferredSize(new Dimension(165, 36));
            btnNewRequest.addActionListener(e -> openCreateResidenceDialog());
            rightActions.add(btnNewRequest);
        }

        header.add(titleBox, BorderLayout.WEST);
        header.add(rightActions, BorderLayout.EAST);
        return header;
    }

    private JPanel createTableCard() {
        RoundedPanel card = new RoundedPanel(14, Color.WHITE, BORDER_GRAY);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        lblListTitle = new JLabel(isLeader
                ? "Danh sách đơn khai báo của công dân (0 đơn)"
                : "Danh sách đơn khai báo của hộ tôi (0 đơn)");
        lblListTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblListTitle.setForeground(TEXT_DARK);

        JLabel lblHint = new JLabel(isLeader
                ? "💡 Bấm đúp vào một dòng để xem chi tiết phiếu báo cáo & Duyệt / Không duyệt"
                : "💡 Bấm đúp vào dòng bất kỳ để xem lại chi tiết đơn đã gửi");
        lblHint.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblHint.setForeground(new Color(15, 118, 68));

        topBar.add(lblListTitle, BorderLayout.WEST);
        topBar.add(lblHint, BorderLayout.EAST);

        tableModel = new DefaultTableModel(
                new String[]{"Mã đơn", "Mã hộ", "Loại khai báo", "Họ và tên", "Số CCCD", "Từ ngày", "Đến ngày", "Trạng thái"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        tblResidences = new JTable(tableModel);
        styleModernTable(tblResidences);

        tblResidences.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int viewRow = tblResidences.getSelectedRow();
                    if (viewRow >= 0) {
                        int modelRow = tblResidences.convertRowIndexToModel(viewRow);
                        if (modelRow >= 0 && modelRow < currentRecords.size()) {
                            openReportDetailDialog(currentRecords.get(modelRow));
                        }
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(tblResidences);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_GRAY, 1, true));
        scroll.getViewport().setBackground(Color.WHITE);

        card.add(topBar, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    // ==================== DIALOG XEM CHI TIẾT BÁO CÁO NHƯ BẢN IN XUẤT RA ====================
    private void openReportDetailDialog(ResidenceRecord rec) {
        Window parentWindow = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parentWindow, "Chi tiết Phiếu Khai Báo #" + rec.regId, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(680, 670);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(new Color(241, 245, 249));

        JPanel paperWrapper = new JPanel(new BorderLayout());
        paperWrapper.setOpaque(false);
        paperWrapper.setBorder(new EmptyBorder(18, 22, 12, 22));

        JPanel paper = new JPanel();
        paper.setLayout(new BoxLayout(paper, BoxLayout.Y_AXIS));
        paper.setBackground(Color.WHITE);
        paper.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225), 1),
                new EmptyBorder(24, 30, 24, 30)
        ));

        JLabel lblQuocHieu = new JLabel("CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM", SwingConstants.CENTER);
        lblQuocHieu.setFont(new Font("Serif", Font.BOLD, 14));
        lblQuocHieu.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblTieuNgu = new JLabel("Độc lập - Tự do - Hạnh phúc", SwingConstants.CENTER);
        lblTieuNgu.setFont(new Font("Serif", Font.BOLD, 13));
        lblTieuNgu.setAlignmentX(Component.CENTER_ALIGNMENT);

        JSeparator sepTop = new JSeparator();
        sepTop.setMaximumSize(new Dimension(220, 2));

        JLabel lblDocTitle = new JLabel("PHIẾU KHAI BÁO " + rec.regType.toUpperCase(), SwingConstants.CENTER);
        lblDocTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblDocTitle.setForeground(DARK_GREEN);
        lblDocTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblDocTitle.setBorder(new EmptyBorder(14, 0, 4, 0));

        JLabel lblDocCode = new JLabel("Mã hồ sơ điện tử: #" + rec.regId + "   •   Thời gian nộp: " + rec.createdFmt, SwingConstants.CENTER);
        lblDocCode.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblDocCode.setForeground(TEXT_MUTED);
        lblDocCode.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblDocCode.setBorder(new EmptyBorder(0, 0, 16, 0));

        paper.add(lblQuocHieu);
        paper.add(Box.createVerticalStrut(2));
        paper.add(lblTieuNgu);
        paper.add(Box.createVerticalStrut(4));
        paper.add(sepTop);
        paper.add(lblDocTitle);
        paper.add(lblDocCode);

        paper.add(buildReportFieldRow("Kính gửi:", "Ban điều hành Tổ dân phố Số 3 - Phường Lê Lợi"));
        paper.add(buildReportFieldRow("Hộ gia đình khai báo:", "Mã hộ " + rec.householdId));
        paper.add(buildReportFieldRow("Họ và tên công dân:", rec.fullName));
        paper.add(buildReportFieldRow("Ngày tháng năm sinh:", rec.dob));
        paper.add(buildReportFieldRow("Số định danh / CCCD:", rec.citizenId));
        paper.add(buildReportFieldRow("Hình thức khai báo:", rec.regType));
        paper.add(buildReportFieldRow("Thời hạn đăng ký:", "Từ ngày " + rec.fromDate + "  đến ngày  " + rec.toDate));
        paper.add(buildReportFieldRow("Địa chỉ tạm trú / Nơi đến:", rec.addressDetail));
        paper.add(Box.createVerticalStrut(8));

        JLabel lblReasonTitle = new JLabel("Nội dung / Lý do chi tiết:");
        lblReasonTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblReasonTitle.setForeground(TEXT_DARK);
        lblReasonTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        paper.add(lblReasonTitle);
        paper.add(Box.createVerticalStrut(6));

        JTextArea txtReasonView = new JTextArea(rec.reason.isEmpty() ? "(Không ghi chú thêm)" : rec.reason);
        txtReasonView.setEditable(false);
        txtReasonView.setLineWrap(true);
        txtReasonView.setWrapStyleWord(true);
        txtReasonView.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtReasonView.setBackground(new Color(248, 250, 252));
        txtReasonView.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1),
                new EmptyBorder(10, 12, 10, 12)
        ));
        txtReasonView.setAlignmentX(Component.LEFT_ALIGNMENT);
        paper.add(txtReasonView);
        paper.add(Box.createVerticalStrut(14));

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        statusRow.setOpaque(false);
        statusRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblStatusCaption = new JLabel("Trạng thái phê duyệt:   ");
        lblStatusCaption.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JLabel lblStatusVal = new JLabel(formatStatusLabel(rec.status));
        lblStatusVal.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblStatusVal.setForeground(getStatusColor(rec.status));
        statusRow.add(lblStatusCaption);
        statusRow.add(lblStatusVal);
        paper.add(statusRow);

        if (!rec.leaderNote.isEmpty()) {
            paper.add(Box.createVerticalStrut(6));
            paper.add(buildReportFieldRow("Ý kiến Tổ trưởng:", rec.leaderNote));
        }

        JScrollPane paperScroll = new JScrollPane(paper);
        paperScroll.setBorder(BorderFactory.createEmptyBorder());
        paperScroll.getVerticalScrollBar().setUnitIncrement(14);
        paperWrapper.add(paperScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_GRAY),
                new EmptyBorder(12, 22, 12, 22)
        ));

        JButton btnClose = new JButton("Đóng");
        btnClose.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnClose.setBackground(Color.WHITE);
        btnClose.setForeground(TEXT_DARK);
        btnClose.setPreferredSize(new Dimension(95, 36));
        btnClose.setFocusPainted(false);
        btnClose.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnClose.addActionListener(e -> dialog.dispose());
        footer.add(btnClose, BorderLayout.WEST);

        if (isLeader) {
            JPanel decisionBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            decisionBtns.setOpaque(false);

            JButton btnReject = new JButton("❌  Không duyệt");
            btnReject.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnReject.setBackground(new Color(254, 226, 226));
            btnReject.setForeground(DANGER_RED);
            btnReject.setPreferredSize(new Dimension(135, 36));
            btnReject.setFocusPainted(false);
            btnReject.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnReject.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(252, 165, 165), 1, true),
                    new EmptyBorder(6, 12, 6, 12)
            ));

            JButton btnApprove = new JButton("✅  Duyệt đơn");
            btnApprove.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnApprove.setBackground(DARK_GREEN);
            btnApprove.setForeground(Color.WHITE);
            btnApprove.setPreferredSize(new Dimension(135, 36));
            btnApprove.setFocusPainted(false);
            btnApprove.setCursor(new Cursor(Cursor.HAND_CURSOR));

            btnApprove.addActionListener(e -> {
                int cf = JOptionPane.showConfirmDialog(dialog,
                        "Xác nhận DUYỆT phiếu khai báo #" + rec.regId + " của công dân " + rec.fullName + "?",
                        "Xác nhận phê duyệt", JOptionPane.YES_NO_OPTION);
                if (cf == JOptionPane.YES_OPTION) {
                    ClientSocketManager.getInstance().sendRequest(
                            PacketProtocol.build(PacketProtocol.REVIEW_RESIDENCE, String.valueOf(rec.regId), "APPROVED", "Đã được Tổ trưởng phê duyệt")
                    );
                    dialog.dispose();
                }
            });

            btnReject.addActionListener(e -> {
                String note = JOptionPane.showInputDialog(dialog,
                        "Nhập lý do không duyệt đơn #" + rec.regId + ":",
                        "Từ chối phê duyệt", JOptionPane.WARNING_MESSAGE);
                if (note == null) return;
                ClientSocketManager.getInstance().sendRequest(
                        PacketProtocol.build(PacketProtocol.REVIEW_RESIDENCE, String.valueOf(rec.regId), "REJECTED",
                                note.trim().isEmpty() ? "Hồ sơ chưa đạt yêu cầu" : note.trim())
                );
                dialog.dispose();
            });

            decisionBtns.add(btnReject);
            decisionBtns.add(btnApprove);
            footer.add(decisionBtns, BorderLayout.EAST);
        }

        dialog.add(paperWrapper, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private JPanel buildReportFieldRow(String label, String value) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(new EmptyBorder(3, 0, 3, 0));

        JLabel lblCap = new JLabel(label);
        lblCap.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblCap.setForeground(TEXT_MUTED);
        lblCap.setPreferredSize(new Dimension(170, 22));

        JLabel lblVal = new JLabel(value);
        lblVal.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblVal.setForeground(TEXT_DARK);

        row.add(lblCap, BorderLayout.WEST);
        row.add(lblVal, BorderLayout.CENTER);
        return row;
    }

    // ==================== DIALOG CƯ DÂN GỬI KHAI BÁO MỚI ====================
    private void openCreateResidenceDialog() {
        Window parentWindow = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parentWindow, "Gửi khai báo Tạm trú / Tạm vắng", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(480, 520);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(18, 22, 18, 22));

        JComboBox<String> cbType = new JComboBox<>(new String[]{"Tạm trú", "Tạm vắng"});
        JTextField txtName = new JTextField();
        JTextField txtCccd = new JTextField();
        JTextField txtDob = new JTextField("1995-01-01");
        JTextField txtFrom = new JTextField("2026-12-10");
        JTextField txtTo = new JTextField("2027-06-10");
        JTextField txtAddr = new JTextField();
        JTextArea txtReason = new JTextArea(3, 20);
        txtReason.setLineWrap(true);
        txtReason.setWrapStyleWord(true);
        txtReason.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));

        form.add(makeField("Loại khai báo:", cbType));
        form.add(makeField("Họ và tên công dân:", txtName));
        form.add(makeField("Số CCCD:", txtCccd));
        form.add(makeField("Ngày sinh (YYYY-MM-DD):", txtDob));
        form.add(makeField("Từ ngày (YYYY-MM-DD):", txtFrom));
        form.add(makeField("Đến ngày (YYYY-MM-DD):", txtTo));
        form.add(makeField("Địa chỉ tạm trú / Nơi đến:", txtAddr));
        form.add(makeField("Lý do chi tiết:", new JScrollPane(txtReason)));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(new Color(248, 250, 252));
        JButton btnCancel = new JButton("Hủy");
        btnCancel.addActionListener(e -> dialog.dispose());

        JButton btnSubmit = new JButton("Gửi đơn chờ duyệt");
        btnSubmit.setBackground(DARK_GREEN);
        btnSubmit.setForeground(Color.WHITE);
        btnSubmit.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnSubmit.addActionListener(e -> {
            if (txtName.getText().trim().isEmpty() || txtCccd.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Vui lòng nhập đầy đủ Họ tên và Số CCCD!");
                return;
            }
            ClientSocketManager client = ClientSocketManager.getInstance();
            client.sendRequest(PacketProtocol.build(
                    PacketProtocol.SUBMIT_RESIDENCE,
                    client.getCurrentHouseholdId(),
                    cbType.getSelectedItem().toString(),
                    txtName.getText().trim(),
                    txtCccd.getText().trim(),
                    txtDob.getText().trim(),
                    txtFrom.getText().trim(),
                    txtTo.getText().trim(),
                    txtAddr.getText().trim(),
                    txtReason.getText().trim()
            ));
            dialog.dispose();
        });

        footer.add(btnCancel);
        footer.add(btnSubmit);

        dialog.add(new JScrollPane(form), BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private JPanel makeField(String label, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(0, 0, 8, 0));
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(TEXT_DARK);
        p.add(lbl, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    // ==================== NHẬN DỮ LIỆU 13 CỘT TỪ CommunityFeatureDAO ====================
    public void updateResidences(String rowsData) {
        SwingUtilities.invokeLater(() -> {
            tableModel.setRowCount(0);
            currentRecords.clear();
            String myHousehold = ClientSocketManager.getInstance().getCurrentHouseholdId();

            if (rowsData != null && !rowsData.isEmpty()) {
                for (String r : rowsData.split(Pattern.quote(PacketProtocol.ROW_SEP))) {
                    if (r.isEmpty()) continue;
                    String[] c = r.split(Pattern.quote(PacketProtocol.COL_SEP), -1);
                    if (c.length < 13) continue;

                    // Cư dân chỉ xem các báo cáo thuộc hộ của chính mình
                    if (!isLeader && myHousehold != null && !myHousehold.equalsIgnoreCase(c[1])) {
                        continue;
                    }

                    ResidenceRecord rec = new ResidenceRecord(
                            Integer.parseInt(c[0]), c[1], c[2], c[3], c[4], c[5],
                            c[6], c[7], c[8], c[9], c[10], c[11], c[12]
                    );
                    currentRecords.add(rec);

                    tableModel.addRow(new Object[]{
                            "#" + rec.regId, rec.householdId, rec.regType, rec.fullName,
                            rec.citizenId, rec.fromDate, rec.toDate, formatStatusLabel(rec.status)
                    });
                }
            }

            lblListTitle.setText(isLeader
                    ? "Danh sách đơn khai báo của công dân (" + currentRecords.size() + " đơn)"
                    : "Danh sách đơn khai báo của hộ tôi (" + currentRecords.size() + " đơn)");
        });
    }

    private String formatStatusLabel(String rawStatus) {
        if ("APPROVED".equalsIgnoreCase(rawStatus)) return "Đã phê duyệt";
        if ("REJECTED".equalsIgnoreCase(rawStatus)) return "Không duyệt";
        return "Đang chờ phê duyệt";
    }

    private Color getStatusColor(String rawStatus) {
        if ("APPROVED".equalsIgnoreCase(rawStatus)) return new Color(21, 128, 61);
        if ("REJECTED".equalsIgnoreCase(rawStatus)) return DANGER_RED;
        return new Color(180, 83, 9);
    }

    private void styleModernTable(JTable table) {
        table.setRowHeight(38);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setSelectionBackground(MINT_BADGE_BG);
        table.setSelectionForeground(TEXT_DARK);
        table.setGridColor(new Color(238, 240, 242));
        table.setShowVerticalLines(false);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(244, 246, 248));
        table.getTableHeader().setForeground(TEXT_MUTED);
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));

        table.getColumnModel().getColumn(7).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFocus, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, isSel, hasFocus, r, c);
                String st = val != null ? val.toString() : "";
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
                if ("Đã phê duyệt".equals(st)) {
                    lbl.setForeground(new Color(21, 128, 61));
                } else if ("Không duyệt".equals(st)) {
                    lbl.setForeground(DANGER_RED);
                } else {
                    lbl.setForeground(new Color(180, 83, 9));
                }
                return lbl;
            }
        });
    }

    private static class ResidenceRecord {
        final int regId;
        final String householdId, regType, fullName, citizenId, dob, fromDate, toDate, addressDetail, reason, status, leaderNote, createdFmt;

        ResidenceRecord(int regId, String householdId, String regType, String fullName, String citizenId, String dob,
                        String fromDate, String toDate, String addressDetail, String reason, String status, String leaderNote, String createdFmt) {
            this.regId = regId;
            this.householdId = householdId;
            this.regType = regType;
            this.fullName = fullName;
            this.citizenId = citizenId;
            this.dob = dob;
            this.fromDate = fromDate;
            this.toDate = toDate;
            this.addressDetail = addressDetail;
            this.reason = reason;
            this.status = status;
            this.leaderNote = leaderNote;
            this.createdFmt = createdFmt;
        }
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