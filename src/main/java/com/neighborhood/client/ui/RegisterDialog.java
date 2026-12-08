package com.neighborhood.client.ui;

import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.common.PacketProtocol;
import javax.swing.*;
import java.awt.*;

public class RegisterDialog extends JDialog {
    private JTextField txtUser, txtHouseholdId;
    private JPasswordField txtPass, txtConfirm;
    private final String serverIp;

    public RegisterDialog(JFrame parent, String serverIp) {
        super(parent, "ĐĂNG KÝ TÀI KHOẢN HỘ GIA ĐÌNH", true);
        this.serverIp = serverIp;
        setSize(380, 270);
        setLocationRelativeTo(parent);

        JPanel panel = new JPanel(new GridLayout(5, 2, 8, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        panel.add(new JLabel("Tên đăng nhập:"));
        txtUser = new JTextField();
        panel.add(txtUser);

        panel.add(new JLabel("Mật khẩu:"));
        txtPass = new JPasswordField();
        panel.add(txtPass);

        panel.add(new JLabel("Nhập lại mật khẩu:"));
        txtConfirm = new JPasswordField();
        panel.add(txtConfirm);

        panel.add(new JLabel("Mã hộ khẩu (VD: HK001):"));
        txtHouseholdId = new JTextField();
        panel.add(txtHouseholdId);

        JButton btnCancel = new JButton("Hủy");
        JButton btnSubmit = new JButton("Đăng ký");
        panel.add(btnCancel);
        panel.add(btnSubmit);

        add(panel);

        btnCancel.addActionListener(e -> dispose());
        btnSubmit.addActionListener(e -> submitRegister());
    }

    private void submitRegister() {
        String u = txtUser.getText().trim();
        String p = new String(txtPass.getPassword()).trim();
        String c = new String(txtConfirm.getPassword()).trim();
        String hk = txtHouseholdId.getText().trim().toUpperCase();

        if (u.isEmpty() || p.isEmpty() || hk.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng điền đủ tất cả các trường!");
            return;
        }
        if (!p.equals(c)) {
            JOptionPane.showMessageDialog(this, "Mật khẩu xác nhận không khớp!");
            return;
        }

        ClientSocketManager client = ClientSocketManager.getInstance();
        if (!client.connect(serverIp, 8888)) {
            JOptionPane.showMessageDialog(this, "Không kết nối được tới Server!");
            return;
        }

        client.setMessageListener(raw -> {
            String[] parts = PacketProtocol.parse(raw);
            SwingUtilities.invokeLater(() -> {
                if (PacketProtocol.REGISTER_OK.equals(parts[0])) {
                    JOptionPane.showMessageDialog(this, parts[1]);
                    client.close();
                    dispose();
                } else if (PacketProtocol.REGISTER_ERR.equals(parts[0])) {
                    JOptionPane.showMessageDialog(this, parts[1], "Lỗi đăng ký", JOptionPane.ERROR_MESSAGE);
                    client.close();
                }
            });
        });

        client.sendRequest(PacketProtocol.build(PacketProtocol.REGISTER, u, p, hk));
    }
}