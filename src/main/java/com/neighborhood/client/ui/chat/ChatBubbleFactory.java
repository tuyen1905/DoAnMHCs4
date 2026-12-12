package com.neighborhood.client.ui.chat;

import com.neighborhood.client.network.AudioRecorderHelper;
import com.neighborhood.client.ui.chat.ChatModels.ChatMessageItem;
import com.neighborhood.client.ui.chat.ChatModels.RoundedPanel;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.function.Consumer;

public class ChatBubbleFactory {
    private static final Color DARK_GREEN = new Color(7, 62, 35);
    private static final Color BORDER_GRAY = new Color(224, 228, 232);
    private static final Color TEXT_DARK = new Color(24, 30, 36);
    private static final Color TEXT_MUTED = new Color(108, 117, 125);
    private static final Color MINT_BADGE_BG = new Color(212, 245, 224);

    public static JPanel createMessageBubbleRow(Component parent, ChatMessageItem msg, boolean isMine,
                                                boolean allowPin, Consumer<String> onPinRequested) {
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
            case "IMAGE" -> bubbleCol.add(createImageBubble(parent, msg, isMine));
            case "FILE" -> bubbleCol.add(createFileBubble(parent, msg, isMine));
            default -> bubbleCol.add(createTextBubble(msg, isMine, allowPin, onPinRequested));
        }

        wrapper.add(bubbleCol);
        Dimension pref = wrapper.getPreferredSize();
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, pref.height));
        return wrapper;
    }

    private static JComponent createTextBubble(ChatMessageItem msg, boolean isMine,
                                               boolean allowPin, Consumer<String> onPinRequested) {
        RoundedPanel textBubble = new RoundedPanel(14, isMine ? DARK_GREEN : Color.WHITE, isMine ? DARK_GREEN : BORDER_GRAY);
        textBubble.setLayout(new BorderLayout(8, 0));
        textBubble.setBorder(new EmptyBorder(9, 14, 9, 14));
        textBubble.setAlignmentX(isMine ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);

        String safeHtml = msg.text
                .replace("&", "&")
                .replace("<", "<")
                .replace(">", ">")
                .replace("\n", "<br>");
        JLabel lblContent = new JLabel("<html><body style='width: auto; max-width: 400px;'>" + safeHtml + "</body></html>");
        lblContent.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblContent.setForeground(isMine ? Color.WHITE : TEXT_DARK);
        textBubble.add(lblContent, BorderLayout.CENTER);

        if (allowPin && onPinRequested != null) {
            JLabel lblPinIcon = new JLabel("⚑");
            lblPinIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 12));
            lblPinIcon.setForeground(isMine ? new Color(253, 224, 71) : TEXT_MUTED);
            lblPinIcon.setCursor(new Cursor(Cursor.HAND_CURSOR));
            lblPinIcon.setToolTipText("Ghim tin nhắn này lên đầu nhóm");
            lblPinIcon.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    onPinRequested.accept(msg.text);
                }
            });
            textBubble.add(lblPinIcon, BorderLayout.EAST);
        }

        return textBubble;
    }

    private static JComponent createVoiceBubble(ChatMessageItem msg, boolean isMine) {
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
            btnPlay.setText("♪");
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

    private static JComponent createImageBubble(Component parent, ChatMessageItem msg, boolean isMine) {
        RoundedPanel imgCard = new RoundedPanel(14, Color.WHITE, isMine ? DARK_GREEN : BORDER_GRAY);
        imgCard.setLayout(new BorderLayout(0, 6));
        imgCard.setBorder(new EmptyBorder(6, 6, 6, 6));
        imgCard.setAlignmentX(isMine ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);

        try {
            byte[] bytes = Base64.getDecoder().decode(msg.base64Data);
            BufferedImage rawImg = ImageIO.read(new ByteArrayInputStream(bytes));
            if (rawImg != null) {
                double scale = Math.min(1.0, Math.min(280.0 / rawImg.getWidth(), 220.0 / rawImg.getHeight()));
                int scaledW = Math.max(60, (int) (rawImg.getWidth() * scale));
                int scaledH = Math.max(60, (int) (rawImg.getHeight() * scale));

                JLabel lblImg = new JLabel(new ImageIcon(rawImg.getScaledInstance(scaledW, scaledH, Image.SCALE_SMOOTH)));
                lblImg.setCursor(new Cursor(Cursor.HAND_CURSOR));
                lblImg.setToolTipText("Bấm để xem ảnh gốc (" + msg.fileName + ")");
                lblImg.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        ChatMediaHelper.showFullImagePreview(parent, msg.fileName, rawImg, bytes);
                    }
                });
                imgCard.add(lblImg, BorderLayout.CENTER);

                JLabel lblCaption = new JLabel(msg.fileName + " (" + ChatMediaHelper.formatFileSize(bytes.length) + ")");
                lblCaption.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                lblCaption.setForeground(TEXT_MUTED);
                lblCaption.setBorder(new EmptyBorder(0, 4, 2, 4));
                imgCard.add(lblCaption, BorderLayout.SOUTH);
                return imgCard;
            }
        } catch (Exception ignored) {}

        return createTextBubble(new ChatMessageItem(msg.senderName, msg.time, "TEXT",
                "[Ảnh lỗi hiển thị: " + msg.fileName + "]", null, null, null), isMine, false, null);
    }

    private static JComponent createFileBubble(Component parent, ChatMessageItem msg, boolean isMine) {
        RoundedPanel fileCard = new RoundedPanel(14, Color.WHITE, isMine ? DARK_GREEN : BORDER_GRAY);
        fileCard.setLayout(new BorderLayout(12, 0));
        fileCard.setBorder(new EmptyBorder(10, 12, 10, 12));
        fileCard.setAlignmentX(isMine ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);
        fileCard.setPreferredSize(new Dimension(310, 62));

        String ext = ChatMediaHelper.getFileExtension(msg.fileName).toUpperCase();
        RoundedPanel extBadge = new RoundedPanel(10, ChatMediaHelper.getExtensionColor(ext), null);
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
        JLabel lblSize = new JLabel(ChatMediaHelper.formatFileSize(byteLen) + "  •  Tệp đính kèm");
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
        btnDownload.addActionListener(e -> ChatMediaHelper.saveBase64ToFile(parent, msg.fileName, msg.base64Data));

        fileCard.add(extBadge, BorderLayout.WEST);
        fileCard.add(fileMeta, BorderLayout.CENTER);
        fileCard.add(btnDownload, BorderLayout.EAST);
        return fileCard;
    }
}