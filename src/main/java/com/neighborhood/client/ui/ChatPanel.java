package com.neighborhood.client.ui;

import com.neighborhood.client.network.AudioRecorderHelper;
import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.client.ui.chat.ChatBubbleFactory;
import com.neighborhood.client.ui.chat.ChatMediaHelper;
import com.neighborhood.client.ui.chat.ChatModels;
import com.neighborhood.client.ui.chat.ChatModels.AvatarPanel;
import com.neighborhood.client.ui.chat.ChatModels.ChannelInfo;
import com.neighborhood.client.ui.chat.ChatModels.ChatMessageItem;
import com.neighborhood.client.ui.chat.ChatModels.RoundedPanel;
import com.neighborhood.common.PacketProtocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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

    private JPanel pinnedBannerPanel;
    private JLabel lblPinnedContent;
    private String pinnedByCache = "", pinnedTextCache = "", pinnedAtCache = "";

    private JPanel messagesFeedPanel;
    private JScrollPane messagesScrollPane;
    private JButton btnRecordVoice, btnAttachFile, btnPinInput, btnSend;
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

    private boolean isLeaderUser() {
        String role = ClientSocketManager.getInstance().getCurrentRole();
        return "LEADER".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
    }

    public void reloadInitialHistory() {
        initializedHistoryChannels.clear();
        messageHistory.computeIfAbsent(selectedChannelId, k -> new ArrayList<>()).clear();
        ClientSocketManager client = ClientSocketManager.getInstance();
        client.sendRequest(PacketProtocol.build(PacketProtocol.GET_RECENT_CHATS));
        client.sendRequest(PacketProtocol.build(PacketProtocol.GET_PINNED));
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

        JLabel lblSub = new JLabel("Trao đổi nhóm chung Tổ dân phố, nhắn tin riêng 1-1 (Online & Offline), gửi ảnh, tài liệu và thoại");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(TEXT_MUTED);

        titleBox.add(lblTitle);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(lblSub);
        header.add(titleBox, BorderLayout.WEST);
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
        txtSearchConversation.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true), new EmptyBorder(4, 10, 4, 10)));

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
            public void insertUpdate(DocumentEvent e) { renderConversationList(); searchDebounceTimer.restart(); }
            public void removeUpdate(DocumentEvent e) { renderConversationList(); searchDebounceTimer.restart(); }
            public void changedUpdate(DocumentEvent e) { renderConversationList(); searchDebounceTimer.restart(); }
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

        Map<String, ChannelInfo> displayMap = new LinkedHashMap<>();
        for (ChannelInfo ch : channels.values()) {
            if (!ch.isGroup && ch.id.equals(me)) continue;
            if (keyword.isEmpty() || ch.displayName.toLowerCase().contains(keyword) || ch.id.toLowerCase().contains(keyword)) {
                ch.isOnline = ch.isGroup || onlineUsernames.contains(ch.id);
                displayMap.put(ch.id, ch);
            }
        }
        if (!keyword.isEmpty()) {
            for (ChannelInfo sCh : searchResultChannels) {
                if (!sCh.id.equals(me)) {
                    sCh.isOnline = onlineUsernames.contains(sCh.id);
                    displayMap.putIfAbsent(sCh.id, sCh);
                }
            }
        }

        if (displayMap.isEmpty()) {
            JLabel lblEmpty = new JLabel("Không tìm thấy tài khoản phù hợp");
            lblEmpty.setFont(new Font("Segoe UI", Font.ITALIC, 12));
            lblEmpty.setForeground(TEXT_MUTED);
            lblEmpty.setBorder(new EmptyBorder(16, 16, 16, 16));
            conversationListContainer.add(lblEmpty);
        } else {
            for (ChannelInfo ch : displayMap.values()) {
                conversationListContainer.add(createConversationRowItem(ch));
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
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(240, 242, 244)), new EmptyBorder(10, 14, 10, 14)));
        row.setCursor(new Cursor(Cursor.HAND_CURSOR));

        AvatarPanel avatar = new AvatarPanel(
                ch.isGroup ? "👥" : ChatMediaHelper.getInitials(ch.displayName),
                ch.isGroup ? DARK_GREEN : new Color(228, 232, 236),
                ch.isGroup ? Color.WHITE : TEXT_DARK, ch.isGroup, !ch.isGroup, ch.isOnline);

        JPanel textCol = new JPanel();
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        textCol.setOpaque(false);

        JPanel nameTimeRow = new JPanel(new BorderLayout(4, 0));
        nameTimeRow.setOpaque(false);
        JLabel lblName = new JLabel(ch.displayName);
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 13));

        String rightTag = ch.isGroup ? ch.lastTime : (ch.isOnline ? "● Online" : ch.lastTime);
        JLabel lblTime = new JLabel(rightTag);
        lblTime.setFont(new Font("Segoe UI", ch.isOnline && !ch.isGroup ? Font.BOLD : Font.PLAIN, 11));
        lblTime.setForeground(ch.isOnline && !ch.isGroup ? ChatModels.ONLINE_GREEN : TEXT_MUTED);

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

        JPanel topWrapper = new JPanel();
        topWrapper.setLayout(new BoxLayout(topWrapper, BoxLayout.Y_AXIS));
        topWrapper.setOpaque(false);

        JPanel chatHeader = new JPanel(new BorderLayout(12, 0));
        chatHeader.setBackground(Color.WHITE);
        chatHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_GRAY), new EmptyBorder(12, 18, 12, 18)));

        activeHeaderAvatar = new AvatarPanel("👥", DARK_GREEN, Color.WHITE, true, false, true);

        JPanel headerInfo = new JPanel();
        headerInfo.setLayout(new BoxLayout(headerInfo, BoxLayout.Y_AXIS));
        headerInfo.setOpaque(false);
        lblActiveChannelTitle = new JLabel(GROUP_CHANNEL_NAME);
        lblActiveChannelTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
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

        topWrapper.add(chatHeader);
        topWrapper.add(createPinnedBanner());

        messagesFeedPanel = new JPanel();
        messagesFeedPanel.setLayout(new BoxLayout(messagesFeedPanel, BoxLayout.Y_AXIS));
        messagesFeedPanel.setBackground(CHAT_AREA_BG);
        messagesFeedPanel.setBorder(new EmptyBorder(16, 20, 16, 20));

        messagesScrollPane = new JScrollPane(messagesFeedPanel);
        messagesScrollPane.setBorder(BorderFactory.createEmptyBorder());
        messagesScrollPane.getViewport().setBackground(CHAT_AREA_BG);
        messagesScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        card.add(topWrapper, BorderLayout.NORTH);
        card.add(messagesScrollPane, BorderLayout.CENTER);
        card.add(createInputFooter(), BorderLayout.SOUTH);
        return card;
    }

    private JPanel createInputFooter() {
        JPanel inputFooter = new JPanel(new BorderLayout(8, 0));
        inputFooter.setBackground(Color.WHITE);
        inputFooter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_GRAY), new EmptyBorder(12, 16, 12, 16)));

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        leftActions.setOpaque(false);
        btnRecordVoice = createToolBtn("🎤  Ghi âm", 105);
        btnAttachFile = createToolBtn("📎  Ảnh / File", 115);
        leftActions.add(btnRecordVoice);
        leftActions.add(btnAttachFile);

        txtMessageInput = new JTextField();
        txtMessageInput.putClientProperty("JTextField.placeholderText", "Nhập nội dung tin nhắn gửi tới toàn tổ dân phố...");
        txtMessageInput.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtMessageInput.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true), new EmptyBorder(6, 12, 6, 12)));

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightActions.setOpaque(false);

        if (isLeaderUser()) {
            btnPinInput = new JButton("📌 Ghim");
            btnPinInput.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnPinInput.setBackground(new Color(254, 249, 195));
            btnPinInput.setForeground(new Color(133, 77, 14));
            btnPinInput.setPreferredSize(new Dimension(88, 38));
            btnPinInput.setFocusPainted(false);
            btnPinInput.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnPinInput.addActionListener(e -> pinCurrentInputOrDialog());
            rightActions.add(btnPinInput);
        }

        btnSend = new JButton("Gửi tin nhắn");
        btnSend.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnSend.setBackground(DARK_GREEN);
        btnSend.setForeground(Color.WHITE);
        btnSend.setPreferredSize(new Dimension(112, 38));
        btnSend.setFocusPainted(false);
        btnSend.setCursor(new Cursor(Cursor.HAND_CURSOR));
        rightActions.add(btnSend);

        inputFooter.add(leftActions, BorderLayout.WEST);
        inputFooter.add(txtMessageInput, BorderLayout.CENTER);
        inputFooter.add(rightActions, BorderLayout.EAST);

        btnSend.addActionListener(e -> sendTextMessage());
        txtMessageInput.addActionListener(e -> sendTextMessage());
        btnRecordVoice.addActionListener(e -> toggleVoiceRecording());
        btnAttachFile.addActionListener(e -> sendAttachment());
        return inputFooter;
    }

    private JButton createToolBtn(String text, int width) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(Color.WHITE);
        btn.setForeground(TEXT_DARK);
        btn.setPreferredSize(new Dimension(width, 38));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true), new EmptyBorder(6, 10, 6, 10)));
        return btn;
    }

    private JPanel createPinnedBanner() {
        pinnedBannerPanel = new JPanel(new BorderLayout(10, 0));
        pinnedBannerPanel.setBackground(new Color(254, 249, 195));
        pinnedBannerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(253, 224, 71)), new EmptyBorder(8, 16, 8, 16)));
        pinnedBannerPanel.setVisible(false);

        lblPinnedContent = new JLabel();
        lblPinnedContent.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblPinnedContent.setForeground(new Color(133, 77, 14));
        lblPinnedContent.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblPinnedContent.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!pinnedTextCache.isEmpty()) {
                    JOptionPane.showMessageDialog(ChatPanel.this,
                            "Người ghim: " + pinnedByCache + "\nThời gian: " + pinnedAtCache + "\n\nNội dung:\n" + pinnedTextCache,
                            "📌 Thông báo quan trọng", JOptionPane.INFORMATION_MESSAGE);
                }
            }
        });
        pinnedBannerPanel.add(lblPinnedContent, BorderLayout.CENTER);

        if (isLeaderUser()) {
            JButton btnUnpin = new JButton("Bỏ ghim");
            btnUnpin.setFont(new Font("Segoe UI", Font.BOLD, 11));
            btnUnpin.setBackground(Color.WHITE);
            btnUnpin.setForeground(new Color(133, 77, 14));
            btnUnpin.addActionListener(e -> ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.UNPIN_MESSAGE)));
            pinnedBannerPanel.add(btnUnpin, BorderLayout.EAST);
        }
        return pinnedBannerPanel;
    }

    private void pinCurrentInputOrDialog() {
        String content = txtMessageInput.getText().trim();
        if (content.isEmpty()) {
            content = JOptionPane.showInputDialog(this, "Nhập nội dung thông báo quan trọng muốn ghim:", "Ghim tin nhắn", JOptionPane.PLAIN_MESSAGE);
            if (content == null || content.trim().isEmpty()) return;
            content = content.trim();
        }
        ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.PIN_MESSAGE, content));
        txtMessageInput.setText("");
    }

    public void updatePinnedBanner(String pinnedBy, String content, String pinnedAt) {
        SwingUtilities.invokeLater(() -> {
            this.pinnedByCache = pinnedBy != null ? pinnedBy : "";
            this.pinnedTextCache = content != null ? content : "";
            this.pinnedAtCache = pinnedAt != null ? pinnedAt : "";
            boolean show = GROUP_CHANNEL_ID.equals(selectedChannelId) && !pinnedTextCache.trim().isEmpty();
            if (show) {
                lblPinnedContent.setText("📌 GHIM (" + pinnedByCache + " • " + pinnedAtCache + "): " + pinnedTextCache.replace("\n", " "));
            }
            pinnedBannerPanel.setVisible(show);
        });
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
            if (btnPinInput != null) btnPinInput.setVisible(true);
        } else {
            boolean isOnl = onlineUsernames.contains(info.id);
            activeHeaderAvatar.updateAvatar(ChatMediaHelper.getInitials(info.displayName), new Color(224, 240, 231), DARK_GREEN, false, true, isOnl);
            lblActiveChannelSub.setText(isOnl ? "Trò chuyện riêng 1-1 • Đang trực tuyến" : "Trò chuyện riêng 1-1 • Ngoại tuyến");
            lblChannelProtocolBadge.setText("CHAT_PRIVATE");
            if (btnPinInput != null) btnPinInput.setVisible(false);
        }

        pinnedBannerPanel.setVisible(info.isGroup && !pinnedTextCache.trim().isEmpty());

        if (!initializedHistoryChannels.contains(channelId)) {
            initializedHistoryChannels.add(channelId);
            requestHistoryPage(channelId, 0);
        }
        renderConversationList();
        renderMessagesFeed(true);
    }

    private void requestHistoryPage(String channelId, int offset) {
        boolean isGroup = GROUP_CHANNEL_ID.equals(channelId);
        ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(
                PacketProtocol.GET_HISTORY, isGroup ? "GROUP" : "PRIVATE", isGroup ? "GROUP" : channelId,
                String.valueOf(offset), String.valueOf(PAGE_SIZE)));
    }

    private void renderMessagesFeed(boolean scrollToBottom) {
        JScrollBar vertical = messagesScrollPane.getVerticalScrollBar();
        int prevMax = vertical.getMaximum(), prevVal = vertical.getValue();
        messagesFeedPanel.removeAll();

        if (channelHasMoreHistory.getOrDefault(selectedChannelId, false)) {
            JButton btnLoadMore = new JButton("↑  Tải thêm 20 tin nhắn cũ hơn");
            btnLoadMore.setFont(new Font("Segoe UI", Font.BOLD, 11));
            btnLoadMore.setForeground(DARK_GREEN);
            btnLoadMore.setBackground(MINT_BADGE_BG);
            btnLoadMore.addActionListener(e -> requestHistoryPage(selectedChannelId,
                    messageHistory.getOrDefault(selectedChannelId, Collections.emptyList()).size()));
            JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER));
            bar.setOpaque(false);
            bar.add(btnLoadMore);
            bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            messagesFeedPanel.add(bar);
        }

        List<ChatMessageItem> list = messageHistory.getOrDefault(selectedChannelId, Collections.emptyList());
        String myUsername = ClientSocketManager.getInstance().getCurrentUsername();
        boolean allowPin = isLeaderUser() && GROUP_CHANNEL_ID.equals(selectedChannelId);

        for (ChatMessageItem msg : list) {
            boolean isMine = msg.senderName.equals(myUsername) || msg.senderName.startsWith("Bạn");
            messagesFeedPanel.add(ChatBubbleFactory.createMessageBubbleRow(this, msg, isMine, allowPin,
                    text -> ClientSocketManager.getInstance().sendRequest(PacketProtocol.build(PacketProtocol.PIN_MESSAGE, text))));
            messagesFeedPanel.add(Box.createVerticalStrut(10));
        }
        messagesFeedPanel.add(Box.createVerticalGlue());
        messagesFeedPanel.revalidate();
        messagesFeedPanel.repaint();

        SwingUtilities.invokeLater(() -> vertical.setValue(scrollToBottom ? vertical.getMaximum() : Math.max(0, prevVal + vertical.getMaximum() - prevMax)));
    }

    private void sendAttachment() {
        ChatMediaHelper.AttachmentPayload payload = ChatMediaHelper.chooseAttachment(this);
        if (payload == null) return;

        boolean isGroup = GROUP_CHANNEL_ID.equals(selectedChannelId);
        ClientSocketManager client = ClientSocketManager.getInstance();
        client.sendRequest(PacketProtocol.build(PacketProtocol.FILE_MSG, isGroup ? "GROUP" : "PRIVATE",
                isGroup ? "GROUP" : selectedChannelId, payload.fileType, payload.fileName, payload.base64Data));

        if (!isGroup) {
            String now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            recordMessageToChannel(selectedChannelId, new ChatMessageItem(
                    client.getCurrentUsername(), now, payload.fileType, payload.fileName, payload.fileName, payload.base64Data, null));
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
            recordMessageToChannel(selectedChannelId, new ChatMessageItem(client.getCurrentUsername(), now, "TEXT", text, null, null, null));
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
                JOptionPane.showMessageDialog(this, "Không thể truy cập Micro: " + ex.getMessage());
            }
        } else {
            String base64 = recorder.stopAndEncodeBase64();
            long sec = Math.max(1, (System.currentTimeMillis() - recordStartTimeMs) / 1000);
            isRecording = false;
            btnRecordVoice.setText("🎤  Ghi âm");
            btnRecordVoice.setBackground(Color.WHITE);
            btnRecordVoice.setForeground(TEXT_DARK);

            if (base64 != null && !base64.isEmpty()) {
                boolean isGroup = GROUP_CHANNEL_ID.equals(selectedChannelId);
                client.sendRequest(PacketProtocol.build(PacketProtocol.VOICE_MSG, isGroup ? "GROUP" : "PRIVATE",
                        isGroup ? "GROUP" : selectedChannelId, base64));
                if (!isGroup) {
                    String now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                    recordMessageToChannel(selectedChannelId, new ChatMessageItem(
                            client.getCurrentUsername(), now, "VOICE", "Tin nhắn thoại", null, base64, String.format("00:%02d", sec)));
                }
            }
        }
    }

    // ==================== NHẬN DỮ LIỆU & LỊCH SỬ TỪ SERVER ====================
    public void loadRecentConversations(String rowsData) {
        SwingUtilities.invokeLater(() -> {
            String me = ClientSocketManager.getInstance().getCurrentUsername();
            if (rowsData != null && !rowsData.isEmpty()) {
                for (String r : rowsData.split(Pattern.quote(PacketProtocol.ROW_SEP))) {
                    String[] c = r.split(Pattern.quote(PacketProtocol.COL_SEP), -1);
                    if (c.length < 3 || c[0].trim().isEmpty() || c[0].trim().equals(me)) continue;
                    String partner = c[0].trim();
                    channels.put(partner, new ChannelInfo(partner, partner, c[1], c[2].isEmpty() ? "--:--" : c[2], false, onlineUsernames.contains(partner)));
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
                for (String r : rowsData.split(Pattern.quote(PacketProtocol.ROW_SEP))) {
                    String[] c = r.split(Pattern.quote(PacketProtocol.COL_SEP), -1);
                    if (c.length >= 2 && !c[0].trim().isEmpty() && !c[0].trim().equals(me)) {
                        searchResultChannels.add(new ChannelInfo(c[0].trim(), c[0].trim(), c[1], "Nhắn tin", false, onlineUsernames.contains(c[0].trim())));
                    }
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
                    String clean = u.trim();
                    if (!clean.isEmpty()) {
                        onlineUsernames.add(clean);
                        if (!clean.equals(me)) {
                            channels.putIfAbsent(clean, new ChannelInfo(clean, clean, "Đang trực tuyến", "Online", false, true));
                            messageHistory.putIfAbsent(clean, new ArrayList<>());
                        }
                    }
                }
            }
            this.onlineCount = Math.max(count, 1);
            lblOnlineBadge.setText(this.onlineCount + " trực tuyến");
            if (GROUP_CHANNEL_ID.equals(selectedChannelId)) {
                lblActiveChannelSub.setText("Kênh phát quảng bá TCP • " + this.onlineCount + " thành viên đang trực tuyến");
            }
            renderConversationList();
        });
    }

    public void appendIncomingMessage(String channelKey, String formattedLine, String voiceBase64) {
        SwingUtilities.invokeLater(() -> {
            String me = ClientSocketManager.getInstance().getCurrentUsername();
            String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            String sender = channelKey, content = formattedLine;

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
            String targetId = isGroup ? GROUP_CHANNEL_ID : sender;
            channels.putIfAbsent(targetId, new ChannelInfo(targetId, targetId, "", "", false, onlineUsernames.contains(targetId)));
            recordMessageToChannel(targetId, new ChatMessageItem(sender, time, voiceBase64 != null ? "VOICE" : "TEXT", content, null, voiceBase64, null));
        });
    }

    public void appendIncomingFileOrImage(String channelKey, String sender, String time, String fileType, String fileName, String base64Data) {
        SwingUtilities.invokeLater(() -> {
            String me = ClientSocketManager.getInstance().getCurrentUsername();
            boolean isGroup = "NHÓM CHUNG TỔ DÂN PHỐ".equals(channelKey);
            if (!isGroup && sender.equals(me)) return;
            String targetId = isGroup ? GROUP_CHANNEL_ID : sender;
            channels.putIfAbsent(targetId, new ChannelInfo(targetId, targetId, "", "", false, onlineUsernames.contains(targetId)));
            recordMessageToChannel(targetId, new ChatMessageItem(sender, time, fileType, fileName, fileName, base64Data, null));
        });
    }

    public void appendHistoryBatch(String channelKey, boolean hasMore, String rowsData) {
        SwingUtilities.invokeLater(() -> {
            channelHasMoreHistory.put(channelKey, hasMore);
            channels.putIfAbsent(channelKey, new ChannelInfo(channelKey, channelKey, "", "", GROUP_CHANNEL_ID.equals(channelKey), onlineUsernames.contains(channelKey)));
            List<ChatMessageItem> targetList = messageHistory.computeIfAbsent(channelKey, k -> new ArrayList<>());
            boolean wasEmpty = targetList.isEmpty();

            if (rowsData != null && !rowsData.isEmpty()) {
                List<ChatMessageItem> older = new ArrayList<>();
                for (String r : rowsData.split(Pattern.quote(PacketProtocol.ROW_SEP))) {
                    String[] c = r.split(Pattern.quote(PacketProtocol.COL_SEP), -1);
                    if (c.length < 6) continue;
                    String type = Set.of("VOICE", "IMAGE", "FILE").contains(c[1]) ? c[1] : "TEXT";
                    older.add(new ChatMessageItem(c[0], c[5].isEmpty() ? "Lịch sử" : c[5], type, c[2], c[3], c[4].isEmpty() ? null : c[4], null));
                }
                targetList.addAll(0, older);
                if (!targetList.isEmpty()) {
                    ChatMessageItem last = targetList.get(targetList.size() - 1);
                    ChannelInfo ch = channels.get(channelKey);
                    if (ch != null) {
                        ch.lastPreview = getPreviewText(last);
                        ch.lastTime = last.time;
                    }
                }
            }
            renderConversationList();
            if (channelKey.equals(selectedChannelId)) renderMessagesFeed(wasEmpty);
        });
    }

    private void recordMessageToChannel(String channelId, ChatMessageItem item) {
        messageHistory.computeIfAbsent(channelId, k -> new ArrayList<>()).add(item);
        ChannelInfo ch = channels.get(channelId);
        if (ch != null) {
            String me = ClientSocketManager.getInstance().getCurrentUsername();
            String prefix = item.senderName.equals(me) ? "Bạn: " : (ch.isGroup ? item.senderName + ": " : "");
            ch.lastPreview = prefix + getPreviewText(item);
            ch.lastTime = item.time;
        }
        renderConversationList();
        if (channelId.equals(selectedChannelId)) renderMessagesFeed(true);
    }

    private String getPreviewText(ChatMessageItem item) {
        return switch (item.msgType) {
            case "VOICE" -> "[Tin nhắn thoại]";
            case "IMAGE" -> "[Hình ảnh] " + item.fileName;
            case "FILE" -> "[Tệp] " + item.fileName;
            default -> item.text;
        };
    }
}