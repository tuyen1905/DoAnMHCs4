package com.neighborhood.client.ui.chat;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

public class ChatModels {
    public static final Color ONLINE_GREEN = new Color(22, 163, 74);
    public static final Color OFFLINE_GRAY = new Color(156, 163, 175);

    public static class ChannelInfo {
        public final String id;
        public final String displayName;
        public String lastPreview;
        public String lastTime;
        public final boolean isGroup;
        public boolean isOnline;

        public ChannelInfo(String id, String displayName, String lastPreview, String lastTime, boolean isGroup, boolean isOnline) {
            this.id = id;
            this.displayName = displayName;
            this.lastPreview = lastPreview;
            this.lastTime = lastTime;
            this.isGroup = isGroup;
            this.isOnline = isOnline;
        }
    }

    public static class ChatMessageItem {
        public final String senderName;
        public final String time;
        public final String msgType; // TEXT, VOICE, IMAGE, FILE
        public final String text;
        public final String fileName;
        public final String base64Data;
        public final String extraInfo;

        public ChatMessageItem(String senderName, String time, String msgType, String text, String fileName, String base64Data, String extraInfo) {
            this.senderName = senderName;
            this.time = time;
            this.msgType = msgType;
            this.text = text;
            this.fileName = fileName;
            this.base64Data = base64Data;
            this.extraInfo = extraInfo;
        }
    }

    public static class AvatarPanel extends JPanel {
        private String label;
        private Color bg;
        private Color fg;
        private boolean isIcon;
        private boolean showStatusDot;
        private boolean isOnline;

        public AvatarPanel(String label, Color bg, Color fg, boolean isIcon, boolean showStatusDot, boolean isOnline) {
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

        public void updateAvatar(String label, Color bg, Color fg, boolean isIcon, boolean showStatusDot, boolean isOnline) {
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

    public static class RoundedPanel extends JPanel {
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