package com.neighborhood.client.ui;

import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.common.PacketProtocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class PollPanel extends JPanel {
    private static final Color DARK_GREEN = new Color(7, 62, 35);
    private static final Color MAIN_BG = new Color(250, 251, 250);
    private static final Color BORDER_GRAY = new Color(224, 228, 232);
    private static final Color TEXT_DARK = new Color(24, 30, 36);
    private static final Color TEXT_MUTED = new Color(108, 117, 125);

    private final boolean isLeaderMode;
    private JTextField txtQuestion, txtOptions;
    private JPanel pollsListContainer;

    public PollPanel(boolean isLeaderMode) {
        this.isLeaderMode = isLeaderMode;
        setLayout(new BorderLayout(0, 14));
        setBackground(MAIN_BG);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        add(createHeader(), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        if (isLeaderMode) {
            center.add(createPollCreatorCard(), BorderLayout.NORTH);
        }

        pollsListContainer = new JPanel();
        pollsListContainer.setLayout(new BoxLayout(pollsListContainer, BoxLayout.Y_AXIS));
        pollsListContainer.setOpaque(false);

        JScrollPane scroll = new JScrollPane(pollsListContainer);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(MAIN_BG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        center.add(scroll, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    public void reloadPolls() {
        ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.GET_POLLS));
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel lblTitle = new JLabel("Khảo sát & Biểu quyết Ý kiến Cộng đồng");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));
        lblTitle.setForeground(TEXT_DARK);

        JLabel lblSub = new JLabel("Lấy ý kiến đóng góp của các hộ gia đình về công việc chung của Tổ dân phố theo thời gian thực");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(TEXT_MUTED);

        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(lblSub);

        header.add(titleBox, BorderLayout.WEST);
        return header;
    }

    private JPanel createPollCreatorCard() {
        JPanel card = new JPanel(new BorderLayout(12, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(16, 18, 16, 18)
        ));

        JLabel lblTop = new JLabel("📊 Tạo cuộc khảo sát ý kiến mới");
        lblTop.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblTop.setForeground(TEXT_DARK);

        JPanel inputs = new JPanel(new GridLayout(1, 2, 12, 0));
        inputs.setOpaque(false);

        txtQuestion = new JTextField();
        txtQuestion.putClientProperty("JTextField.placeholderText", "Câu hỏi khảo sát (VD: Thống nhất lắp thêm 4 camera an ninh ngõ 3?)");

        txtOptions = new JTextField("Đồng ý; Không đồng ý; Cần bàn thêm tại cuộc họp");
        txtOptions.putClientProperty("JTextField.placeholderText", "Các phương án cách nhau bởi dấu chấm phẩy (;)");

        inputs.add(txtQuestion);
        inputs.add(txtOptions);

        JButton btnCreate = new JButton("Phát hành khảo sát");
        btnCreate.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnCreate.setBackground(DARK_GREEN);
        btnCreate.setForeground(Color.WHITE);
        btnCreate.setFocusPainted(false);
        btnCreate.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCreate.setPreferredSize(new Dimension(170, 36));
        btnCreate.addActionListener(e -> handleCreatePoll());

        card.add(lblTop, BorderLayout.NORTH);
        card.add(inputs, BorderLayout.CENTER);
        card.add(btnCreate, BorderLayout.EAST);
        return card;
    }

    private void handleCreatePoll() {
        String q = txtQuestion.getText().trim();
        String rawOpts = txtOptions.getText().trim();
        if (q.isEmpty() || rawOpts.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập câu hỏi và ít nhất 2 phương án!", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String[] parts = rawOpts.split(";");
        List<String> valid = new ArrayList<>();
        for (String p : parts) {
            if (!p.trim().isEmpty()) valid.add(p.trim());
        }
        if (valid.size() < 2) {
            JOptionPane.showMessageDialog(this, "Cần nhập ít nhất 2 phương án cách nhau bởi dấu chấm phẩy (;)", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ClientSocketManager.getInstance().sendRequest(
                PacketProtocol.build(PacketProtocol.CREATE_POLL, q, String.join(";;", valid))
        );
        txtQuestion.setText("");
    }

    public void updatePolls(String rowsData) {
        SwingUtilities.invokeLater(() -> {
            pollsListContainer.removeAll();
            if (rowsData == null || rowsData.isEmpty()) {
                JLabel lblEmpty = new JLabel("Hiện chưa có cuộc khảo sát ý kiến nào.");
                lblEmpty.setFont(new Font("Segoe UI", Font.ITALIC, 13));
                lblEmpty.setForeground(TEXT_MUTED);
                pollsListContainer.add(lblEmpty);
            } else {
                for (String r : rowsData.split(Pattern.quote(PacketProtocol.ROW_SEP))) {
                    if (r.isEmpty()) continue;
                    String[] c = r.split(Pattern.quote(PacketProtocol.COL_SEP), -1);
                    if (c.length < 7) continue;
                    pollsListContainer.add(buildSinglePollCard(c[0], c[1], c[2], c[3], c[4], Integer.parseInt(c[5]), c[6]));
                    pollsListContainer.add(Box.createVerticalStrut(12));
                }
            }
            pollsListContainer.add(Box.createVerticalGlue());
            pollsListContainer.revalidate();
            pollsListContainer.repaint();
        });
    }

    private JPanel buildSinglePollCard(String pollId, String question, String createdBy,
                                       String status, String createdFmt, int myVotedOptId, String encodedOptions) {
        boolean isOpen = "OPEN".equalsIgnoreCase(status);
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(isOpen ? new Color(167, 224, 190) : BORDER_GRAY, 1, true),
                new EmptyBorder(16, 18, 16, 18)
        ));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JPanel qBox = new JPanel();
        qBox.setLayout(new BoxLayout(qBox, BoxLayout.Y_AXIS));
        qBox.setOpaque(false);

        JLabel lblQ = new JLabel(question);
        lblQ.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblQ.setForeground(TEXT_DARK);

        JLabel lblMeta = new JLabel("Người tạo: " + createdBy + "  •  " + createdFmt + (isOpen ? "  •  🟢 Đang mở bình chọn" : "  •  🔒 Đã chốt kết quả"));
        lblMeta.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblMeta.setForeground(TEXT_MUTED);

        qBox.add(lblQ);
        qBox.add(Box.createVerticalStrut(3));
        qBox.add(lblMeta);
        top.add(qBox, BorderLayout.CENTER);

        if (isLeaderMode && isOpen) {
            JButton btnClose = new JButton("Chốt khảo sát");
            btnClose.setFont(new Font("Segoe UI", Font.BOLD, 11));
            btnClose.setBackground(Color.WHITE);
            btnClose.setForeground(new Color(220, 38, 38));
            btnClose.addActionListener(e -> ClientSocketManager.getInstance().sendRequest(
                    PacketProtocol.build(PacketProtocol.CLOSE_POLL, pollId)
            ));
            top.add(btnClose, BorderLayout.EAST);
        }

        // Tính tổng số phiếu
        String[] opts = encodedOptions.split(";;");
        int totalVotes = 0;
        for (String o : opts) {
            String[] p = o.split("::");
            if (p.length >= 3) totalVotes += Integer.parseInt(p[2]);
        }

        JPanel optionsList = new JPanel();
        optionsList.setLayout(new BoxLayout(optionsList, BoxLayout.Y_AXIS));
        optionsList.setOpaque(false);

        for (String o : opts) {
            String[] p = o.split("::");
            if (p.length < 3) continue;
            int optId = Integer.parseInt(p[0]);
            String optText = p[1];
            int count = Integer.parseInt(p[2]);
            int percent = totalVotes > 0 ? Math.round((count * 100f) / totalVotes) : 0;

            JPanel optRow = new JPanel(new BorderLayout(10, 0));
            optRow.setOpaque(false);
            optRow.setBorder(new EmptyBorder(4, 0, 4, 0));

            JRadioButton rb = new JRadioButton(optText, optId == myVotedOptId);
            rb.setFont(new Font("Segoe UI", optId == myVotedOptId ? Font.BOLD : Font.PLAIN, 13));
            rb.setOpaque(false);
            rb.setEnabled(isOpen);
            rb.setPreferredSize(new Dimension(290, 26));
            rb.addActionListener(e -> ClientSocketManager.getInstance().sendRequest(
                    PacketProtocol.build(PacketProtocol.VOTE_POLL, pollId, String.valueOf(optId))
            ));

            JProgressBar bar = new JProgressBar(0, 100);
            bar.setValue(percent);
            bar.setStringPainted(true);
            bar.setString(percent + "% (" + count + " phiếu)");
            bar.setForeground(optId == myVotedOptId ? DARK_GREEN : new Color(59, 130, 246));

            optRow.add(rb, BorderLayout.WEST);
            optRow.add(bar, BorderLayout.CENTER);
            optionsList.add(optRow);
        }

        card.add(top, BorderLayout.NORTH);
        card.add(optionsList, BorderLayout.CENTER);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130 + opts.length * 36));
        return card;
    }
}