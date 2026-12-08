package com.neighborhood.client.ui;

import com.neighborhood.client.network.AudioRecorderHelper;
import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.common.PacketProtocol;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Files;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.regex.Pattern;

public class ChatPanel extends JPanel {
    private static final Color DARK_GREEN = new Color(7, 62, 35);
    private static final Color ACTIVE_ITEM_BG = new Color(218, 232, 223);
    private static final Color MAIN_BG = new Color(250, 251, 250);
    private static final Color CHAT_AREA_BG = new Color(243, 245, 244);
    private static final Color BORDER_GRAY = new Color(224, 228, 232);
    private static final Color TEXT_DARK = new Color(24, 30, 36);
    private static final Color TEXT_MUTED = new Color(108, 117, 125);
    private static final Color MINT_BADGE_BG = new Color(212, 245, 224);
    private static final Color ONLINE_GREEN = new Color(22, 163, 74);
    private static final Color OFFLINE_GRAY = new Color(156, 163, 175);

    private static final String GROUP_CHANNEL_ID = "GROUP_ALL";
    private static final String GROUP_CHANNEL_NAME = "Nhóm chung Tổ dân phố 3";
    private static final int PAGE_SIZE = 20;

    private final Map<String, ChannelInfo> channels = new LinkedHashMap<>();
    private final Map<String, List<ChatMessageItem>> messageHistory = new HashMap<>();
    private final Map<String, Boolean> channelHasMoreHistory = new HashMap<>();
    private final Set<String> initializedHistoryChannels = new HashSet<>();
    private final Set<String> onlineUsernames = new HashSet<>();
    private final List<ChannelInfo> searchResultChannels = new ArrayList<>();

    private String selectedChannelId = GROUP_CHANNEL_ID;
    private int onlineCount = 1;

    private JLabel lblOnlineBadge;
    private JTextField txtSearchConversation;
    private JPanel conversationListContainer;
    private javax.swing.Timer searchDebounceTimer;

    private AvatarPanel activeHeaderAvatar;
    private JLabel lblActiveChannelTitle, lblActiveChannelSub, lblChannelProtocolBadge;
    private JPanel messagesFeedPanel;
    private JScrollPane messagesScrollPane;
    private JButton btnRecordVoice, btnAttachFile, btnSend;
    private JTextField txtMessageInput;

    private final AudioRecorderHelper recorder = new AudioRecorderHelper();
    private boolean isRecording = false;
    private long recordStartTimeMs = 0;

    public ChatPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(MAIN_BG);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        channels.put(GROUP_CHANNEL_ID, new ChannelInfo(GROUP_CHANNEL_ID, GROUP_CHANNEL_NAME, "Đang tải lịch sử...", "--:--", true, true));
        messageHistory.put(GROUP_CHANNEL_ID, new ArrayList<>());

        add(createTopHeader(), BorderLayout.NORTH);
        add(createSplitContent(), BorderLayout.CENTER);

        renderConversationList();
    }

    // Gọi ngay sau setupServerListener() ở DashboardFrame khi đăng nhập thành công
    public void reloadInitialHistory() {
        initializedHistoryChannels.clear();
        messageHistory.computeIfAbsent(selectedChannelId, k -> new ArrayList<>()).clear();
        ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.GET_RECENT_CHATS));
        switchChannel(selectedChannelId);
    }

    private JPanel createTopHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel lblTitle = new JLabel("Giao tiếp Cộng đồng & Tin nhắn Thoại");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));
        lblTitle.setForeground(TEXT_DARK);

        JLabel lblSub = new JLabel("Trao đổi nhóm chung Tổ dân phố, nhắn tin riêng 1-1 (cả Online & Offline), gửi ảnh, tài liệu và thoại");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(TEXT_MUTED);

        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(lblSub);

        JButton btnMeeting = new JButton("📹  Tạo phòng họp trực tuyến");
        btnMeeting.setBackground(DARK_GREEN);
        btnMeeting.setForeground(Color.WHITE);
        btnMeeting.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnMeeting.setFocusPainted(false);
        btnMeeting.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnMeeting.setPreferredSize(new Dimension(205, 38));
        btnMeeting.addActionListener(e -> {
            ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.START_MEETING));
            new MeetingRoomFrame().setVisible(true);
        });

        header.add(titleBox, BorderLayout.WEST);
        header.add(btnMeeting, BorderLayout.EAST);
        return header;
    }

    private JPanel createSplitContent() {
        JPanel split = new JPanel(new BorderLayout(16, 0));
        split.setOpaque(false);

        split.add(createLeftConversationSidebar(), BorderLayout.WEST);
        split.add(createRightChatCard(), BorderLayout.CENTER);
        return split;
    }

    private JPanel createLeftConversationSidebar() {
        RoundedPanel card = new RoundedPanel(14, Color.WHITE, BORDER_GRAY);
        card.setPreferredSize(new Dimension(310, 0));
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(14, 0, 10, 0));

        JPanel topBox = new JPanel();
        topBox.setLayout(new BoxLayout(topBox, BoxLayout.Y_AXIS));
        topBox.setOpaque(false);
        topBox.setBorder(new EmptyBorder(0, 14, 4, 14));

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        JLabel lblListTitle = new JLabel("Danh sách hội thoại");
        lblListTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblListTitle.setForeground(TEXT_DARK);

        RoundedPanel badgeOnline = new RoundedPanel(10, MINT_BADGE_BG, null);
        badgeOnline.setLayout(new FlowLayout(FlowLayout.CENTER, 8, 2));
        lblOnlineBadge = new JLabel("1 trực tuyến");
        lblOnlineBadge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblOnlineBadge.setForeground(DARK_GREEN);
        badgeOnline.add(lblOnlineBadge);

        titleRow.add(lblListTitle, BorderLayout.WEST);
        titleRow.add(badgeOnline, BorderLayout.EAST);

        txtSearchConversation = new JTextField();
        txtSearchConversation.putClientProperty("JTextField.placeholderText", "🔍  Nhập username tìm người nhắn tin...");
        txtSearchConversation.setPreferredSize(new Dimension(280, 34));
        txtSearchConversation.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        txtSearchConversation.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtSearchConversation.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(4, 10, 4, 10)
        ));

        searchDebounceTimer = new javax.swing.Timer(250, e -> {
            String kw = txtSearchConversation.getText().trim();
            if (kw.isEmpty()) {
                searchResultChannels.clear();
                renderConversationList();
            } else {
                ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.SEARCH_USERS, kw));
            }
        });
        searchDebounceTimer.setRepeats(false);

        txtSearchConversation.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { triggerSearch(); }
            public void removeUpdate(DocumentEvent e) { triggerSearch(); }
            public void changedUpdate(DocumentEvent e) { triggerSearch(); }
            private void triggerSearch() {
                renderConversationList();
                searchDebounceTimer.restart();
            }
        });

        topBox.add(titleRow);
        topBox.add(Box.createVerticalStrut(10));
        topBox.add(txtSearchConversation);

        conversationListContainer = new JPanel();
        conversationListContainer.setLayout(new BoxLayout(conversationListContainer, BoxLayout.Y_AXIS));
        conversationListContainer.setOpaque(false);

        JScrollPane listScroll = new JScrollPane(conversationListContainer);
        listScroll.setBorder(BorderFactory.createEmptyBorder());
        listScroll.getViewport().setBackground(Color.WHITE);
        listScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        card.add(topBox, BorderLayout.NORTH);
        card.add(listScroll, BorderLayout.CENTER);
        return card;
    }

    private void renderConversationList() {
        conversationListContainer.removeAll();
        String me = ClientSocketManager.getInstance().getCurrentUsername();
        String keyword = txtSearchConversation != null ? txtSearchConversation.getText().trim().toLowerCase() : "";

        if (keyword.isEmpty()) {
            // Chế độ mặc định: Hiện Nhóm chung + Danh sách người đã chat trước đó + Người đang online
            for (ChannelInfo ch : channels.values()) {
                if (!ch.isGroup && ch.id.equals(me)) continue;
                ch.isOnline = ch.isGroup || onlineUsernames.contains(ch.id);
                conversationListContainer.add(createConversationRowItem(ch));
            }
        } else {
            // Chế độ tìm kiếm: Gộp kết quả tìm từ Server + danh sách hiện có khớp từ khóa
            Map<String, ChannelInfo> merged = new LinkedHashMap<>();
            for (ChannelInfo ch : channels.values()) {
                if (!ch.isGroup && ch.id.equals(me)) continue;
                if (ch.displayName.toLowerCase().contains(keyword) || ch.id.toLowerCase().contains(keyword)) {
                    ch.isOnline = ch.isGroup || onlineUsernames.contains(ch.id);
                    merged.put(ch.id, ch);
                }
            }
            for (ChannelInfo sCh : searchResultChannels) {
                if (sCh.id.equals(me)) continue;
                sCh.isOnline = onlineUsernames.contains(sCh.id);
                merged.putIfAbsent(sCh.id, sCh);
            }

            if (merged.isEmpty()) {
                JLabel lblEmpty = new JLabel("Không tìm thấy tài khoản \"" + txtSearchConversation.getText().trim() + "\"");
                lblEmpty.setFont(new Font("Segoe UI", Font.ITALIC, 12));
                lblEmpty.setForeground(TEXT_MUTED);
                lblEmpty.setBorder(new EmptyBorder(16, 16, 16, 16));
                conversationListContainer.add(lblEmpty);
            } else {
                for (ChannelInfo ch : merged.values()) {
                    conversationListContainer.add(createConversationRowItem(ch));
                }
            }
        }

        conversationListContainer.revalidate();
        conversationListContainer.repaint();
    }

    private JPanel createConversationRowItem(ChannelInfo ch) {
        boolean isSelected = ch.id.equals(selectedChannelId);
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        row.setPreferredSize(new Dimension(304, 66));
        row.setBackground(isSelected ? ACTIVE_ITEM_BG : Color.WHITE);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(240, 242, 244)),
                new EmptyBorder(10, 14, 10, 14)
        ));
        row.setCursor(new Cursor(Cursor.HAND_CURSOR));

        AvatarPanel avatar = new AvatarPanel(
                ch.isGroup ? "👥" : getInitials(ch.displayName),
                ch.isGroup ? DARK_GREEN : new Color(228, 232, 236),
                ch.isGroup ? Color.WHITE : TEXT_DARK,
                ch.isGroup,
                !ch.isGroup,
                ch.isOnline
        );

        JPanel textCol = new JPanel();
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        textCol.setOpaque(false);

        JPanel nameTimeRow = new JPanel(new BorderLayout(4, 0));
        nameTimeRow.setOpaque(false);
        JLabel lblName = new JLabel(ch.displayName);
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblName.setForeground(TEXT_DARK);

        String rightTag = ch.isGroup ? ch.lastTime : (ch.isOnline ? "● Online" : ch.lastTime);
        JLabel lblTime = new JLabel(rightTag);
        lblTime.setFont(new Font("Segoe UI", ch.isOnline && !ch.isGroup ? Font.BOLD : Font.PLAIN, 11));
        lblTime.setForeground(ch.isOnline && !ch.isGroup ? ONLINE_GREEN : TEXT_MUTED);

        nameTimeRow.add(lblName, BorderLayout.CENTER);
        nameTimeRow.add(lblTime, BorderLayout.EAST);

        JLabel lblPreview = new JLabel(ch.lastPreview);
        lblPreview.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblPreview.setForeground(isSelected ? DARK_GREEN : TEXT_MUTED);
        lblPreview.setBorder(new EmptyBorder(3, 0, 0, 0));

        textCol.add(nameTimeRow);
        textCol.add(lblPreview);

        row.add(avatar, BorderLayout.WEST);
        row.add(textCol, BorderLayout.CENTER);

        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                // Nếu chọn từ kết quả tìm kiếm -> đưa vào danh sách hội thoại chính thức
                channels.putIfAbsent(ch.id, ch);
                messageHistory.putIfAbsent(ch.id, new ArrayList<>());
                switchChannel(ch.id);
            }
        });

        return row;
    }

    private JPanel createRightChatCard() {
        RoundedPanel card = new RoundedPanel(14, Color.WHITE, BORDER_GRAY);
        card.setLayout(new BorderLayout());

        JPanel chatHeader = new JPanel(new BorderLayout(12, 0));
        chatHeader.setBackground(Color.WHITE);
        chatHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_GRAY),
                new EmptyBorder(12, 18, 12, 18)
        ));

        activeHeaderAvatar = new AvatarPanel("👥", DARK_GREEN, Color.WHITE, true, false, true);

        JPanel headerInfo = new JPanel();
        headerInfo.setLayout(new BoxLayout(headerInfo, BoxLayout.Y_AXIS));
        headerInfo.setOpaque(false);
        lblActiveChannelTitle = new JLabel(GROUP_CHANNEL_NAME);
        lblActiveChannelTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblActiveChannelTitle.setForeground(TEXT_DARK);

        lblActiveChannelSub = new JLabel("Kênh phát quảng bá TCP • 1 thành viên đang trực tuyến");
        lblActiveChannelSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblActiveChannelSub.setForeground(TEXT_MUTED);

        headerInfo.add(lblActiveChannelTitle);
        headerInfo.add(Box.createVerticalStrut(2));
        headerInfo.add(lblActiveChannelSub);

        RoundedPanel protocolBadge = new RoundedPanel(10, MINT_BADGE_BG, null);
        protocolBadge.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 4));
        lblChannelProtocolBadge = new JLabel("CHAT_GROUP");
        lblChannelProtocolBadge.setFont(new Font("Consolas", Font.BOLD, 11));
        lblChannelProtocolBadge.setForeground(DARK_GREEN);
        protocolBadge.add(lblChannelProtocolBadge);

        JPanel badgeWrapper = new JPanel(new GridBagLayout());
        badgeWrapper.setOpaque(false);
        badgeWrapper.add(protocolBadge);

        chatHeader.add(activeHeaderAvatar, BorderLayout.WEST);
        chatHeader.add(headerInfo, BorderLayout.CENTER);
        chatHeader.add(badgeWrapper, BorderLayout.EAST);

        messagesFeedPanel = new JPanel();
        messagesFeedPanel.setLayout(new BoxLayout(messagesFeedPanel, BoxLayout.Y_AXIS));
        messagesFeedPanel.setBackground(CHAT_AREA_BG);
        messagesFeedPanel.setBorder(new EmptyBorder(16, 20, 16, 20));

        messagesScrollPane = new JScrollPane(messagesFeedPanel);
        messagesScrollPane.setBorder(BorderFactory.createEmptyBorder());
        messagesScrollPane.getViewport().setBackground(CHAT_AREA_BG);
        messagesScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        JPanel inputFooter = new JPanel(new BorderLayout(8, 0));
        inputFooter.setBackground(Color.WHITE);
        inputFooter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_GRAY),
                new EmptyBorder(12, 16, 12, 16)
        ));

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        leftActions.setOpaque(false);

        btnRecordVoice = createActionToolButton("🎤  Ghi âm", 105);
        btnAttachFile = createActionToolButton("📎  Ảnh / File", 115);
        leftActions.add(btnRecordVoice);
        leftActions.add(btnAttachFile);

        txtMessageInput = new JTextField();
        txtMessageInput.putClientProperty("JTextField.placeholderText", "Nhập nội dung tin nhắn gửi tới toàn tổ dân phố...");
        txtMessageInput.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtMessageInput.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));

        btnSend = new JButton("Gửi tin nhắn");
        btnSend.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnSend.setBackground(DARK_GREEN);
        btnSend.setForeground(Color.WHITE);
        btnSend.setFocusPainted(false);
        btnSend.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnSend.setPreferredSize(new Dimension(112, 38));

        inputFooter.add(leftActions, BorderLayout.WEST);
        inputFooter.add(txtMessageInput, BorderLayout.CENTER);
        inputFooter.add(btnSend, BorderLayout.EAST);

        card.add(chatHeader, BorderLayout.NORTH);
        card.add(messagesScrollPane, BorderLayout.CENTER);
        card.add(inputFooter, BorderLayout.SOUTH);

        btnSend.addActionListener(e -> sendTextMessage());
        txtMessageInput.addActionListener(e -> sendTextMessage());
        btnRecordVoice.addActionListener(e -> toggleVoiceRecording());
        btnAttachFile.addActionListener(e -> chooseAndSendAttachment());

        return card;
    }

    private JButton createActionToolButton(String text, int width) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(Color.WHITE);
        btn.setForeground(TEXT_DARK);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(width, 38));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        return btn;
    }

    private void switchChannel(String channelId) {
        this.selectedChannelId = channelId;
        ChannelInfo info = channels.get(channelId);
        if (info == null) return;

        lblActiveChannelTitle.setText(info.displayName);
        if (info.isGroup) {
            activeHeaderAvatar.updateAvatar("👥", DARK_GREEN, Color.WHITE, true, false, true);
            lblActiveChannelSub.setText("Kênh phát quảng bá TCP • " + onlineCount + " thành viên đang trực tuyến");
            lblChannelProtocolBadge.setText("CHAT_GROUP");
            txtMessageInput.putClientProperty("JTextField.placeholderText", "Nhập nội dung tin nhắn gửi tới toàn tổ dân phố...");
        } else {
            boolean isOnl = onlineUsernames.contains(info.id);
            activeHeaderAvatar.updateAvatar(getInitials(info.displayName), new Color(224, 240, 231), DARK_GREEN, false, true, isOnl);
            lblActiveChannelSub.setText(isOnl
                    ? "Trò chuyện riêng 1-1 • Đang trực tuyến"
                    : "Trò chuyện riêng 1-1 • Ngoại tuyến (tin nhắn sẽ được lưu chờ)");
            lblChannelProtocolBadge.setText("CHAT_PRIVATE");
            txtMessageInput.putClientProperty("JTextField.placeholderText", "Nhắn tin riêng cho " + info.displayName + "...");
        }

        if (!initializedHistoryChannels.contains(channelId)) {
            initializedHistoryChannels.add(channelId);
            requestHistoryPage(channelId, 0);
        }

        renderConversationList();
        renderMessagesFeed(true);
    }

    private void requestHistoryPage(String channelId, int offset) {
        boolean isGroup = GROUP_CHANNEL_ID.equals(channelId);
        String targetType = isGroup ? "GROUP" : "PRIVATE";
        String targetId = isGroup ? "GROUP" : channelId;
        ClientSocketManager.getInstance().sendRequest(
                PacketProtocol.build(PacketProtocol.GET_HISTORY, targetType, targetId, String.valueOf(offset), String.valueOf(PAGE_SIZE))
        );
    }

    private void renderMessagesFeed(boolean scrollToBottom) {
        JScrollBar vertical = messagesScrollPane.getVerticalScrollBar();
        int prevMax = vertical.getMaximum();
        int prevVal = vertical.getValue();

        messagesFeedPanel.removeAll();

        if (channelHasMoreHistory.getOrDefault(selectedChannelId, false)) {
            JPanel loadMoreBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            loadMoreBar.setOpaque(false);
            JButton btnLoadMore = new JButton("↑  Tải thêm 20 tin nhắn cũ hơn");
            btnLoadMore.setFont(new Font("Segoe UI", Font.BOLD, 11));
            btnLoadMore.setForeground(DARK_GREEN);
            btnLoadMore.setBackground(MINT_BADGE_BG);
            btnLoadMore.setFocusPainted(false);
            btnLoadMore.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnLoadMore.setBorder(new EmptyBorder(6, 16, 6, 16));
            btnLoadMore.addActionListener(e -> {
                btnLoadMore.setEnabled(false);
                btnLoadMore.setText("Đang tải tin nhắn cũ...");
                int currentOffset = messageHistory.getOrDefault(selectedChannelId, Collections.emptyList()).size();
                requestHistoryPage(selectedChannelId, currentOffset);
            });
            loadMoreBar.add(btnLoadMore);
            loadMoreBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            messagesFeedPanel.add(loadMoreBar);
            messagesFeedPanel.add(Box.createVerticalStrut(12));
        }

        List<ChatMessageItem> list = messageHistory.getOrDefault(selectedChannelId, Collections.emptyList());
        String myUsername = ClientSocketManager.getInstance().getCurrentUsername();

        for (ChatMessageItem msg : list) {
            boolean isMine = msg.senderName.equals(myUsername) || msg.senderName.startsWith("Bạn");
            JPanel bubbleRow = createMessageBubbleRow(msg, isMine);
            messagesFeedPanel.add(bubbleRow);
            messagesFeedPanel.add(Box.createVerticalStrut(10));
        }
        messagesFeedPanel.add(Box.createVerticalGlue());

        messagesFeedPanel.revalidate();
        messagesFeedPanel.repaint();

        SwingUtilities.invokeLater(() -> {
            if (scrollToBottom) {
                vertical.setValue(vertical.getMaximum());
            } else {
                int addedHeight = vertical.getMaximum() - prevMax;
                vertical.setValue(Math.max(0, prevVal + addedHeight));
            }
        });
    }

    private JPanel createMessageBubbleRow(ChatMessageItem msg, boolean isMine) {
        JPanel wrapper = new JPanel(new FlowLayout(isMine ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        wrapper.setOpaque(false);

        JPanel bubbleCol = new JPanel();
        bubbleCol.setLayout(new BoxLayout(bubbleCol, BoxLayout.Y_AXIS));
        bubbleCol.setOpaque(false);

        String senderLabel = isMine ? "Bạn • " + msg.time : msg.senderName + " • " + msg.time;
        JLabel lblMeta = new JLabel(senderLabel);
        lblMeta.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblMeta.setForeground(TEXT_MUTED);
        lblMeta.setAlignmentX(isMine ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);
        lblMeta.setBorder(new EmptyBorder(0, 4, 4, 4));
        bubbleCol.add(lblMeta);

        switch (msg.msgType) {
            case "VOICE" -> bubbleCol.add(createVoiceBubble(msg, isMine));
            case "IMAGE" -> bubbleCol.add(createImageBubble(msg, isMine));
            case "FILE" -> bubbleCol.add(createZaloFileBubble(msg, isMine));
            default -> bubbleCol.add(createTextBubble(msg, isMine));
        }

        wrapper.add(bubbleCol);
        Dimension pref = wrapper.getPreferredSize();
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, pref.height));
        return wrapper;
    }

    private JComponent createTextBubble(ChatMessageItem msg, boolean isMine) {
        RoundedPanel textBubble = new RoundedPanel(14, isMine ? DARK_GREEN : Color.WHITE, isMine ? DARK_GREEN : BORDER_GRAY);
        textBubble.setLayout(new BorderLayout());
        textBubble.setBorder(new EmptyBorder(9, 14, 9, 14));
        textBubble.setAlignmentX(isMine ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);

        String safeHtml = msg.text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>");
        JLabel lblContent = new JLabel("<html><body style='width: auto; max-width: 400px;'>" + safeHtml + "</body></html>");
        lblContent.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblContent.setForeground(isMine ? Color.WHITE : TEXT_DARK);

        textBubble.add(lblContent, BorderLayout.CENTER);
        return textBubble;
    }

    private JComponent createVoiceBubble(ChatMessageItem msg, boolean isMine) {
        RoundedPanel voiceCard = new RoundedPanel(14, isMine ? DARK_GREEN : Color.WHITE, isMine ? DARK_GREEN : BORDER_GRAY);
        voiceCard.setLayout(new BorderLayout(12, 0));
        voiceCard.setBorder(new EmptyBorder(9, 14, 9, 16));
        voiceCard.setAlignmentX(isMine ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);

        JButton btnPlay = new JButton("▶");
        btnPlay.setFont(new Font("Segoe UI Symbol", Font.BOLD, 13));
        btnPlay.setForeground(isMine ? DARK_GREEN : Color.WHITE);
        btnPlay.setBackground(isMine ? Color.WHITE : DARK_GREEN);
        btnPlay.setPreferredSize(new Dimension(34, 34));
        btnPlay.setFocusPainted(false);
        btnPlay.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnPlay.addActionListener(e -> {
            btnPlay.setText("🔊");
            new Thread(() -> {
                AudioRecorderHelper.playBase64Audio(msg.base64Data);
                SwingUtilities.invokeLater(() -> btnPlay.setText("▶"));
            }).start();
        });

        JPanel voiceInfo = new JPanel();
        voiceInfo.setLayout(new BoxLayout(voiceInfo, BoxLayout.Y_AXIS));
        voiceInfo.setOpaque(false);
        JLabel lblVoiceTitle = new JLabel("Tin nhắn thoại — Bấm để nghe");
        lblVoiceTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblVoiceTitle.setForeground(isMine ? Color.WHITE : TEXT_DARK);

        JLabel lblVoiceSub = new JLabel((msg.extraInfo != null ? msg.extraInfo : "Audio") + "  •  VOICE_MSG");
        lblVoiceSub.setFont(new Font("Consolas", Font.PLAIN, 11));
        lblVoiceSub.setForeground(isMine ? new Color(185, 246, 202) : TEXT_MUTED);

        voiceInfo.add(lblVoiceTitle);
        voiceInfo.add(Box.createVerticalStrut(2));
        voiceInfo.add(lblVoiceSub);

        voiceCard.add(btnPlay, BorderLayout.WEST);
        voiceCard.add(voiceInfo, BorderLayout.CENTER);
        return voiceCard;
    }

    private JComponent createImageBubble(ChatMessageItem msg, boolean isMine) {
        RoundedPanel imgCard = new RoundedPanel(14, Color.WHITE, isMine ? DARK_GREEN : BORDER_GRAY);
        imgCard.setLayout(new BorderLayout(0, 6));
        imgCard.setBorder(new EmptyBorder(6, 6, 6, 6));
        imgCard.setAlignmentX(isMine ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);

        try {
            byte[] bytes = Base64.getDecoder().decode(msg.base64Data);
            BufferedImage rawImg = ImageIO.read(new ByteArrayInputStream(bytes));
            if (rawImg != null) {
                int maxW = 280;
                int maxH = 220;
                double scale = Math.min(1.0, Math.min((double) maxW / rawImg.getWidth(), (double) maxH / rawImg.getHeight()));
                int scaledW = Math.max(60, (int) (rawImg.getWidth() * scale));
                int scaledH = Math.max(60, (int) (rawImg.getHeight() * scale));

                Image scaled = rawImg.getScaledInstance(scaledW, scaledH, Image.SCALE_SMOOTH);
                JLabel lblImg = new JLabel(new ImageIcon(scaled));
                lblImg.setCursor(new Cursor(Cursor.HAND_CURSOR));
                lblImg.setToolTipText("Bấm để xem ảnh gốc (" + msg.fileName + ")");
                lblImg.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        showFullImagePreview(msg.fileName, rawImg, bytes);
                    }
                });
                imgCard.add(lblImg, BorderLayout.CENTER);

                JLabel lblCaption = new JLabel(msg.fileName + " (" + formatFileSize(bytes.length) + ")");
                lblCaption.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                lblCaption.setForeground(TEXT_MUTED);
                lblCaption.setBorder(new EmptyBorder(0, 4, 2, 4));
                imgCard.add(lblCaption, BorderLayout.SOUTH);
                return imgCard;
            }
        } catch (Exception ignored) {}

        return createTextBubble(new ChatMessageItem(msg.senderName, msg.time, "TEXT", "[Ảnh lỗi hiển thị: " + msg.fileName + "]", null, null, null), isMine);
    }

    private JComponent createZaloFileBubble(ChatMessageItem msg, boolean isMine) {
        RoundedPanel fileCard = new RoundedPanel(14, Color.WHITE, isMine ? DARK_GREEN : BORDER_GRAY);
        fileCard.setLayout(new BorderLayout(12, 0));
        fileCard.setBorder(new EmptyBorder(10, 12, 10, 12));
        fileCard.setAlignmentX(isMine ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);
        fileCard.setPreferredSize(new Dimension(310, 62));

        String ext = getFileExtension(msg.fileName).toUpperCase();
        Color badgeColor = getExtensionColor(ext);

        RoundedPanel extBadge = new RoundedPanel(10, badgeColor, null);
        extBadge.setPreferredSize(new Dimension(42, 42));
        extBadge.setLayout(new GridBagLayout());
        JLabel lblExt = new JLabel(ext.isEmpty() ? "FILE" : ext);
        lblExt.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblExt.setForeground(Color.WHITE);
        extBadge.add(lblExt);

        JPanel fileMeta = new JPanel();
        fileMeta.setLayout(new BoxLayout(fileMeta, BoxLayout.Y_AXIS));
        fileMeta.setOpaque(false);

        JLabel lblFileName = new JLabel(msg.fileName);
        lblFileName.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblFileName.setForeground(TEXT_DARK);

        long byteLen = msg.base64Data != null ? (msg.base64Data.length() * 3L) / 4L : 0;
        JLabel lblSize = new JLabel(formatFileSize(byteLen) + "  •  Tệp đính kèm");
        lblSize.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSize.setForeground(TEXT_MUTED);

        fileMeta.add(lblFileName);
        fileMeta.add(Box.createVerticalStrut(3));
        fileMeta.add(lblSize);

        JButton btnDownload = new JButton("⬇");
        btnDownload.setToolTipText("Tải tệp về máy");
        btnDownload.setFont(new Font("Segoe UI Symbol", Font.BOLD, 14));
        btnDownload.setBackground(MINT_BADGE_BG);
        btnDownload.setForeground(DARK_GREEN);
        btnDownload.setPreferredSize(new Dimension(36, 36));
        btnDownload.setFocusPainted(false);
        btnDownload.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnDownload.addActionListener(e -> saveBase64ToFile(msg.fileName, msg.base64Data));

        fileCard.add(extBadge, BorderLayout.WEST);
        fileCard.add(fileMeta, BorderLayout.CENTER);
        fileCard.add(btnDownload, BorderLayout.EAST);
        return fileCard;
    }

    private void showFullImagePreview(String title, BufferedImage img, byte[] rawBytes) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), title, true);
        dialog.setLayout(new BorderLayout());
        int w = Math.min(900, img.getWidth());
        int h = Math.min(680, img.getHeight());
        Image scaled = img.getScaledInstance(w, h, Image.SCALE_SMOOTH);
        dialog.add(new JScrollPane(new JLabel(new ImageIcon(scaled))), BorderLayout.CENTER);

        JButton btnSave = new JButton("⬇  Lưu ảnh về máy");
        btnSave.setBackground(DARK_GREEN);
        btnSave.setForeground(Color.WHITE);
        btnSave.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnSave.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File(title));
            if (chooser.showSaveDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                try {
                    Files.write(chooser.getSelectedFile().toPath(), rawBytes);
                    JOptionPane.showMessageDialog(dialog, "Đã lưu ảnh thành công!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialog, "Lỗi lưu ảnh: " + ex.getMessage());
                }
            }
        });
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(btnSave);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void saveBase64ToFile(String defaultName, String base64Data) {
        if (base64Data == null || base64Data.isEmpty()) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(defaultName));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                byte[] bytes = Base64.getDecoder().decode(base64Data);
                Files.write(chooser.getSelectedFile().toPath(), bytes);
                JOptionPane.showMessageDialog(this, "Tải tệp xuống thành công!", "Hoàn tất", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Lỗi lưu tệp: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void chooseAndSendAttachment() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Chọn ảnh hoặc tài liệu gửi qua hội thoại");
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("Hình ảnh (PNG, JPG, JPEG, GIF)", "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File selectedFile = chooser.getSelectedFile();
        if (selectedFile.length() > 8 * 1024 * 1024) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn tệp có dung lượng nhỏ hơn 8 MB.", "Tệp quá lớn", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            byte[] bytes = Files.readAllBytes(selectedFile.toPath());
            String base64 = Base64.getEncoder().encodeToString(bytes);
            String fileName = selectedFile.getName();
            String ext = getFileExtension(fileName).toLowerCase();
            boolean isImage = Set.of("png", "jpg", "jpeg", "gif", "bmp").contains(ext);
            String fileType = isImage ? "IMAGE" : "FILE";

            boolean isGroup = GROUP_CHANNEL_ID.equals(selectedChannelId);
            String targetType = isGroup ? "GROUP" : "PRIVATE";
            String receiver = isGroup ? "GROUP" : selectedChannelId;

            ClientSocketManager client = ClientSocketManager.getInstance();
            client.sendRequest(PacketProtocol.build(PacketProtocol.FILE_MSG, targetType, receiver, fileType, fileName, base64));

            if (!isGroup) {
                String now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                recordMessageToChannel(selectedChannelId, new ChatMessageItem(
                        client.getCurrentUsername(), now, fileType, fileName, fileName, base64, null
                ), false);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không thể đọc tệp: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void sendTextMessage() {
        String text = txtMessageInput.getText().trim();
        if (text.isEmpty()) return;

        ClientSocketManager client = ClientSocketManager.getInstance();
        String now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));

        if (GROUP_CHANNEL_ID.equals(selectedChannelId)) {
            client.sendRequest(PacketProtocol.build(PacketProtocol.CHAT_GROUP, text));
        } else {
            client.sendRequest(PacketProtocol.build(PacketProtocol.CHAT_PRIVATE, selectedChannelId, text));
            recordMessageToChannel(selectedChannelId, new ChatMessageItem(
                    client.getCurrentUsername(), now, "TEXT", text, null, null, null
            ), false);
        }
        txtMessageInput.setText("");
    }

    private void toggleVoiceRecording() {
        ClientSocketManager client = ClientSocketManager.getInstance();
        if (!isRecording) {
            try {
                recorder.startRecording();
                isRecording = true;
                recordStartTimeMs = System.currentTimeMillis();
                btnRecordVoice.setText("⏹  Dừng & Gửi");
                btnRecordVoice.setBackground(new Color(220, 38, 38));
                btnRecordVoice.setForeground(Color.WHITE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Không thể truy cập Micro: " + ex.getMessage(), "Lỗi thiết bị âm thanh", JOptionPane.ERROR_MESSAGE);
            }
        } else {
            String base64 = recorder.stopAndEncodeBase64();
            long elapsedSec = Math.max(1, (System.currentTimeMillis() - recordStartTimeMs) / 1000);
            String durationStr = String.format("00:%02d", elapsedSec);

            isRecording = false;
            btnRecordVoice.setText("🎤  Ghi âm");
            btnRecordVoice.setBackground(Color.WHITE);
            btnRecordVoice.setForeground(TEXT_DARK);

            if (base64 != null && !base64.isEmpty()) {
                boolean isGroup = GROUP_CHANNEL_ID.equals(selectedChannelId);
                String type = isGroup ? "GROUP" : "PRIVATE";
                String receiver = isGroup ? "GROUP" : selectedChannelId;
                client.sendRequest(PacketProtocol.build(PacketProtocol.VOICE_MSG, type, receiver, base64));

                if (!isGroup) {
                    String now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                    recordMessageToChannel(selectedChannelId, new ChatMessageItem(
                            client.getCurrentUsername(), now, "VOICE", "Tin nhắn thoại", null, base64, durationStr
                    ), false);
                }
            }
        }
    }

    // ==================== NHẬN DỮ LIỆU & LỊCH SỬ TỪ SERVER ====================
    public void loadRecentConversations(String rowsData) {
        SwingUtilities.invokeLater(() -> {
            String me = ClientSocketManager.getInstance().getCurrentUsername();
            if (rowsData != null && !rowsData.isEmpty()) {
                String[] rows = rowsData.split(Pattern.quote(PacketProtocol.ROW_SEP));
                for (String r : rows) {
                    if (r.isEmpty()) continue;
                    String[] c = r.split(Pattern.quote(PacketProtocol.COL_SEP), -1);
                    if (c.length < 3) continue;
                    String partner = c[0].trim();
                    String lastPreview = c[1];
                    String lastTime = c[2].isEmpty() ? "--:--" : c[2];
                    if (partner.isEmpty() || partner.equals(me)) continue;

                    ChannelInfo existing = channels.get(partner);
                    if (existing == null) {
                        channels.put(partner, new ChannelInfo(partner, partner, lastPreview, lastTime, false, onlineUsernames.contains(partner)));
                    } else {
                        existing.lastPreview = lastPreview;
                        existing.lastTime = lastTime;
                    }
                    messageHistory.putIfAbsent(partner, new ArrayList<>());
                }
            }
            renderConversationList();
        });
    }

    public void updateSearchUserResults(String rowsData) {
        SwingUtilities.invokeLater(() -> {
            searchResultChannels.clear();
            String me = ClientSocketManager.getInstance().getCurrentUsername();
            if (rowsData != null && !rowsData.isEmpty()) {
                String[] rows = rowsData.split(Pattern.quote(PacketProtocol.ROW_SEP));
                for (String r : rows) {
                    if (r.isEmpty()) continue;
                    String[] c = r.split(Pattern.quote(PacketProtocol.COL_SEP), -1);
                    if (c.length < 2) continue;
                    String uname = c[0].trim();
                    String desc = c[1];
                    if (uname.isEmpty() || uname.equals(me)) continue;
                    searchResultChannels.add(new ChannelInfo(uname, uname, desc, "Nhắn tin", false, onlineUsernames.contains(uname)));
                }
            }
            renderConversationList();
        });
    }

    public void updateOnlineUsers(String csvUsers) {
        SwingUtilities.invokeLater(() -> {
            String me = ClientSocketManager.getInstance().getCurrentUsername();
            onlineUsernames.clear();
            int count = 1;
            if (csvUsers != null && !csvUsers.isEmpty()) {
                String[] users = csvUsers.split(",");
                count = users.length;
                for (String u : users) {
                    String cleanUser = u.trim();
                    if (!cleanUser.isEmpty()) {
                        onlineUsernames.add(cleanUser);
                        if (!cleanUser.equals(me)) {
                            channels.putIfAbsent(cleanUser, new ChannelInfo(cleanUser, cleanUser, "Đang trực tuyến", "Online", false, true));
                            messageHistory.putIfAbsent(cleanUser, new ArrayList<>());
                        }
                    }
                }
            }

            for (ChannelInfo ch : channels.values()) {
                if (!ch.isGroup) {
                    ch.isOnline = onlineUsernames.contains(ch.id);
                }
            }

            this.onlineCount = Math.max(count, 1);
            lblOnlineBadge.setText(this.onlineCount + " trực tuyến");
            if (GROUP_CHANNEL_ID.equals(selectedChannelId)) {
                lblActiveChannelSub.setText("Kênh phát quảng bá TCP • " + this.onlineCount + " thành viên đang trực tuyến");
            } else {
                boolean isOnl = onlineUsernames.contains(selectedChannelId);
                activeHeaderAvatar.updateAvatar(getInitials(selectedChannelId), new Color(224, 240, 231), DARK_GREEN, false, true, isOnl);
                lblActiveChannelSub.setText(isOnl
                        ? "Trò chuyện riêng 1-1 • Đang trực tuyến"
                        : "Trò chuyện riêng 1-1 • Ngoại tuyến (tin nhắn sẽ được lưu chờ)");
            }
            renderConversationList();
        });
    }

    public void appendIncomingMessage(String channelKey, String formattedLine, String voiceBase64) {
        SwingUtilities.invokeLater(() -> {
            String me = ClientSocketManager.getInstance().getCurrentUsername();
            String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            String sender = channelKey;
            String content = formattedLine;

            if (formattedLine.startsWith("[") && formattedLine.contains("] ")) {
                int closeIdx = formattedLine.indexOf("] ");
                time = formattedLine.substring(1, closeIdx);
                String rest = formattedLine.substring(closeIdx + 2);
                int colonIdx = rest.indexOf(": ");
                if (colonIdx > 0) {
                    sender = rest.substring(0, colonIdx);
                    content = rest.substring(colonIdx + 2);
                } else if (rest.contains(" đã gửi một tin nhắn thoại")) {
                    sender = rest.substring(0, rest.indexOf(" đã gửi một tin nhắn thoại"));
                    content = "Tin nhắn thoại";
                }
            }

            boolean isGroup = "NHÓM CHUNG TỔ DÂN PHỐ".equals(channelKey);
            if (!isGroup && sender.equals(me)) return;

            String targetChannelId = isGroup ? GROUP_CHANNEL_ID : sender;
            channels.putIfAbsent(targetChannelId, new ChannelInfo(targetChannelId, targetChannelId, "", "", false, onlineUsernames.contains(targetChannelId)));
            messageHistory.putIfAbsent(targetChannelId, new ArrayList<>());

            String type = voiceBase64 != null ? "VOICE" : "TEXT";
            recordMessageToChannel(targetChannelId, new ChatMessageItem(
                    sender, time, type, content, null, voiceBase64, voiceBase64 != null ? "Voice" : null
            ), false);
        });
    }

    public void appendIncomingFileOrImage(String channelKey, String sender, String time, String fileType, String fileName, String base64Data) {
        SwingUtilities.invokeLater(() -> {
            String me = ClientSocketManager.getInstance().getCurrentUsername();
            boolean isGroup = "NHÓM CHUNG TỔ DÂN PHỐ".equals(channelKey);
            if (!isGroup && sender.equals(me)) return;

            String targetChannelId = isGroup ? GROUP_CHANNEL_ID : sender;
            channels.putIfAbsent(targetChannelId, new ChannelInfo(targetChannelId, targetChannelId, "", "", false, onlineUsernames.contains(targetChannelId)));
            messageHistory.putIfAbsent(targetChannelId, new ArrayList<>());

            recordMessageToChannel(targetChannelId, new ChatMessageItem(
                    sender, time, fileType, fileName, fileName, base64Data, null
            ), false);
        });
    }

    public void appendHistoryBatch(String channelKey, boolean hasMore, String rowsData) {
        SwingUtilities.invokeLater(() -> {
            channelHasMoreHistory.put(channelKey, hasMore);
            channels.putIfAbsent(channelKey, new ChannelInfo(channelKey, channelKey, "", "", GROUP_CHANNEL_ID.equals(channelKey), onlineUsernames.contains(channelKey)));
            List<ChatMessageItem> targetList = messageHistory.computeIfAbsent(channelKey, k -> new ArrayList<>());

            boolean wasEmpty = targetList.isEmpty();
            if (rowsData != null && !rowsData.isEmpty()) {
                String[] rows = rowsData.split(Pattern.quote(PacketProtocol.ROW_SEP));
                List<ChatMessageItem> olderItems = new ArrayList<>();
                for (String r : rows) {
                    if (r.isEmpty()) continue;
                    String[] c = r.split(Pattern.quote(PacketProtocol.COL_SEP), -1);
                    if (c.length < 6) continue;
                    String sender = c[0];
                    String rawType = c[1];
                    String content = c[2];
                    String fileName = c[3];
                    String fileData = c[4];
                    String time = c[5].isEmpty() ? "Lịch sử" : c[5];

                    String mappedType = switch (rawType) {
                        case "VOICE" -> "VOICE";
                        case "IMAGE" -> "IMAGE";
                        case "FILE" -> "FILE";
                        default -> "TEXT";
                    };
                    olderItems.add(new ChatMessageItem(sender, time, mappedType, content, fileName, fileData.isEmpty() ? null : fileData, null));
                }
                targetList.addAll(0, olderItems);

                if (!targetList.isEmpty()) {
                    ChatMessageItem last = targetList.get(targetList.size() - 1);
                    ChannelInfo ch = channels.get(channelKey);
                    if (ch != null) {
                        ch.lastPreview = getPreviewText(last);
                        ch.lastTime = last.time;
                    }
                }
            } else if (wasEmpty && GROUP_CHANNEL_ID.equals(channelKey)) {
                ChannelInfo ch = channels.get(channelKey);
                if (ch != null) ch.lastPreview = "Chưa có tin nhắn nào";
            }

            renderConversationList();
            if (channelKey.equals(selectedChannelId)) {
                renderMessagesFeed(wasEmpty);
            }
        });
    }

    private void recordMessageToChannel(String channelId, ChatMessageItem item, boolean prepend) {
        List<ChatMessageItem> list = messageHistory.computeIfAbsent(channelId, k -> new ArrayList<>());
        if (prepend) {
            list.add(0, item);
        } else {
            list.add(item);
        }

        ChannelInfo ch = channels.get(channelId);
        if (ch != null && !prepend) {
            String me = ClientSocketManager.getInstance().getCurrentUsername();
            String prefix = item.senderName.equals(me) ? "Bạn: " : (ch.isGroup ? item.senderName + ": " : "");
            ch.lastPreview = prefix + getPreviewText(item);
            ch.lastTime = item.time;
        }

        renderConversationList();
        if (channelId.equals(selectedChannelId)) {
            renderMessagesFeed(!prepend);
        }
    }

    private String getPreviewText(ChatMessageItem item) {
        return switch (item.msgType) {
            case "VOICE" -> "[Tin nhắn thoại]";
            case "IMAGE" -> "[Hình ảnh] " + item.fileName;
            case "FILE" -> "[Tệp] " + item.fileName;
            default -> item.text;
        };
    }

    private String getInitials(String name) {
        if (name == null || name.isEmpty()) return "CD";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    private String getFileExtension(String fileName) {
        if (fileName == null) return "";
        int dot = fileName.lastIndexOf('.');
        return (dot >= 0 && dot < fileName.length() - 1) ? fileName.substring(dot + 1) : "";
    }

    private Color getExtensionColor(String ext) {
        return switch (ext) {
            case "PDF" -> new Color(220, 38, 38);
            case "DOC", "DOCX" -> new Color(37, 99, 235);
            case "XLS", "XLSX", "CSV" -> new Color(22, 163, 74);
            case "ZIP", "RAR", "7Z" -> new Color(217, 119, 6);
            default -> new Color(71, 85, 105);
        };
    }

    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
    }

    private static class ChannelInfo {
        final String id;
        final String displayName;
        String lastPreview;
        String lastTime;
        final boolean isGroup;
        boolean isOnline;

        ChannelInfo(String id, String displayName, String lastPreview, String lastTime, boolean isGroup, boolean isOnline) {
            this.id = id;
            this.displayName = displayName;
            this.lastPreview = lastPreview;
            this.lastTime = lastTime;
            this.isGroup = isGroup;
            this.isOnline = isOnline;
        }
    }

    private static class ChatMessageItem {
        final String senderName;
        final String time;
        final String msgType; // TEXT, VOICE, IMAGE, FILE
        final String text;
        final String fileName;
        final String base64Data;
        final String extraInfo;

        ChatMessageItem(String senderName, String time, String msgType, String text, String fileName, String base64Data, String extraInfo) {
            this.senderName = senderName;
            this.time = time;
            this.msgType = msgType;
            this.text = text;
            this.fileName = fileName;
            this.base64Data = base64Data;
            this.extraInfo = extraInfo;
        }
    }

    private static class AvatarPanel extends JPanel {
        private String label;
        private Color bg;
        private Color fg;
        private boolean isIcon;
        private boolean showStatusDot;
        private boolean isOnline;

        AvatarPanel(String label, Color bg, Color fg, boolean isIcon, boolean showStatusDot, boolean isOnline) {
            this.label = label;
            this.bg = bg;
            this.fg = fg;
            this.isIcon = isIcon;
            this.showStatusDot = showStatusDot;
            this.isOnline = isOnline;
            setPreferredSize(new Dimension(40, 40));
            setMaximumSize(new Dimension(40, 40));
            setOpaque(false);
        }

        void updateAvatar(String label, Color bg, Color fg, boolean isIcon, boolean showStatusDot, boolean isOnline) {
            this.label = label;
            this.bg = bg;
            this.fg = fg;
            this.isIcon = isIcon;
            this.showStatusDot = showStatusDot;
            this.isOnline = isOnline;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fill(new Ellipse2D.Float(0, 0, getWidth(), getHeight()));

            g2.setColor(fg);
            g2.setFont(new Font(isIcon ? "Segoe UI Emoji" : "Segoe UI", Font.BOLD, isIcon ? 16 : 13));
            FontMetrics fm = g2.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(label)) / 2;
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(label, x, y);

            if (showStatusDot) {
                int dotSize = 11;
                int dx = getWidth() - dotSize;
                int dy = getHeight() - dotSize;
                g2.setColor(Color.WHITE);
                g2.fill(new Ellipse2D.Float(dx - 1, dy - 1, dotSize + 2, dotSize + 2));
                g2.setColor(isOnline ? ONLINE_GREEN : OFFLINE_GRAY);
                g2.fill(new Ellipse2D.Float(dx, dy, dotSize, dotSize));
            }

            g2.dispose();
            super.paintComponent(g);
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