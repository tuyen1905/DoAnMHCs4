package com.neighborhood.client.ui.chat;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.Base64;
import java.util.Set;

public class ChatMediaHelper {
    private static final Color DARK_GREEN = new Color(7, 62, 35);

    public static class AttachmentPayload {
        public final String fileType; // IMAGE hoặc FILE
        public final String fileName;
        public final String base64Data;

        public AttachmentPayload(String fileType, String fileName, String base64Data) {
            this.fileType = fileType;
            this.fileName = fileName;
            this.base64Data = base64Data;
        }
    }

    public static AttachmentPayload chooseAttachment(Component parent) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Chọn ảnh hoặc tài liệu gửi qua hội thoại");
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("Hình ảnh (PNG, JPG, JPEG, GIF)", "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) return null;

        File selectedFile = chooser.getSelectedFile();
        if (selectedFile.length() > 8 * 1024 * 1024) {
            JOptionPane.showMessageDialog(parent, "Vui lòng chọn tệp có dung lượng nhỏ hơn 8 MB.", "Tệp quá lớn", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        try {
            byte[] bytes = Files.readAllBytes(selectedFile.toPath());
            String base64 = Base64.getEncoder().encodeToString(bytes);
            String fileName = selectedFile.getName();
            String ext = getFileExtension(fileName).toLowerCase();
            boolean isImage = Set.of("png", "jpg", "jpeg", "gif", "bmp").contains(ext);
            return new AttachmentPayload(isImage ? "IMAGE" : "FILE", fileName, base64);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent, "Không thể đọc tệp: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            return null;
        }
    }

    public static void showFullImagePreview(Component parent, String title, BufferedImage img, byte[] rawBytes) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(parent), title, true);
        dialog.setLayout(new BorderLayout());
        int w = Math.min(900, img.getWidth());
        int h = Math.min(680, img.getHeight());
        Image scaled = img.getScaledInstance(w, h, Image.SCALE_SMOOTH);
        dialog.add(new JScrollPane(new JLabel(new ImageIcon(scaled))), BorderLayout.CENTER);

        JButton btnSave = new JButton("⬇  Lưu ảnh về máy");
        btnSave.setBackground(DARK_GREEN);
        btnSave.setForeground(Color.WHITE);
        btnSave.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnSave.addActionListener(e -> saveBytesToFile(dialog, title, rawBytes));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(btnSave);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    public static void saveBase64ToFile(Component parent, String defaultName, String base64Data) {
        if (base64Data == null || base64Data.isEmpty()) return;
        byte[] bytes = Base64.getDecoder().decode(base64Data);
        saveBytesToFile(parent, defaultName, bytes);
    }

    private static void saveBytesToFile(Component parent, String defaultName, byte[] bytes) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(defaultName));
        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            try {
                Files.write(chooser.getSelectedFile().toPath(), bytes);
                JOptionPane.showMessageDialog(parent, "Lưu tệp thành công!", "Hoàn tất", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(parent, "Lỗi lưu tệp: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public static String getFileExtension(String fileName) {
        if (fileName == null) return "";
        int dot = fileName.lastIndexOf('.');
        return (dot >= 0 && dot < fileName.length() - 1) ? fileName.substring(dot + 1) : "";
    }

    public static Color getExtensionColor(String ext) {
        return switch (ext) {
            case "PDF" -> new Color(220, 38, 38);
            case "DOC", "DOCX" -> new Color(37, 99, 235);
            case "XLS", "XLSX", "CSV" -> new Color(22, 163, 74);
            case "ZIP", "RAR", "7Z" -> new Color(217, 119, 6);
            default -> new Color(71, 85, 105);
        };
    }

    public static String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
    }

    public static String getInitials(String name) {
        if (name == null || name.isEmpty()) return "CD";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }
}