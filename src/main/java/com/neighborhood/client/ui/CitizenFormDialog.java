package com.neighborhood.client.ui;

import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.common.Citizen;
import com.neighborhood.common.PacketProtocol;
import javax.swing.*;
import java.awt.*;

public class CitizenFormDialog extends JDialog {
    private JTextField txtCccd, txtName, txtDob, txtRelation, txtJob;
    private JComboBox<String> cbGender, cbEdu;
    private final String mode; // "ADD" hoặc "EDIT"
    private final String householdId;

    public CitizenFormDialog(JFrame parent, String mode, String householdId, Citizen existing) {
        super(parent, "ADD".equals(mode) ? "THÊM NHÂN KHẨU MỚI" : "CẬP NHẬT THÔNG TIN NHÂN KHẨU", true);
        this.mode = mode;
        this.householdId = householdId;
        setSize(420, 360);
        setLocationRelativeTo(parent);

        JPanel p = new JPanel(new GridLayout(8, 2, 8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        p.add(new JLabel("Số CCCD / Định danh:"));
        txtCccd = new JTextField();
        p.add(txtCccd);

        p.add(new JLabel("Họ và tên:"));
        txtName = new JTextField();
        p.add(txtName);

        p.add(new JLabel("Ngày sinh (yyyy-MM-dd):"));
        txtDob = new JTextField("2000-01-01");
        p.add(txtDob);

        p.add(new JLabel("Giới tính:"));
        cbGender = new JComboBox<>(new String[]{"Nam", "Nữ"});
        p.add(cbGender);

        p.add(new JLabel("Quan hệ với chủ hộ:"));
        txtRelation = new JTextField();
        p.add(txtRelation);

        p.add(new JLabel("Trình độ học vấn:"));
        cbEdu = new JComboBox<>(new String[]{"12/12", "Trung cấp", "Cao đẳng", "Đại học", "Sau đại học", "Khác"});
        p.add(cbEdu);

        p.add(new JLabel("Nghề nghiệp:"));
        txtJob = new JTextField();
        p.add(txtJob);

        JButton btnCancel = new JButton("Hủy");
        JButton btnSave = new JButton("Lưu thông tin");
        p.add(btnCancel);
        p.add(btnSave);

        if ("EDIT".equals(mode) && existing != null) {
            txtCccd.setText(existing.getCitizenId());
            txtCccd.setEditable(false);
            txtName.setText(existing.getFullName());
            txtDob.setText(existing.getDob());
            cbGender.setSelectedItem(existing.getGender());
            txtRelation.setText(existing.getRelationship());
            cbEdu.setSelectedItem(existing.getEducationLevel());
            txtJob.setText(existing.getOccupation());
        }

        add(p);
        btnCancel.addActionListener(e -> dispose());
        btnSave.addActionListener(e -> saveCitizen());
    }

    private void saveCitizen() {
        String cccd = txtCccd.getText().trim();
        String name = txtName.getText().trim();
        String dob = txtDob.getText().trim();
        String gender = cbGender.getSelectedItem().toString();
        String rel = txtRelation.getText().trim();
        String edu = cbEdu.getSelectedItem().toString();
        String job = txtJob.getText().trim();

        if (cccd.isEmpty() || name.isEmpty() || dob.isEmpty() || rel.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ thông tin bắt buộc!");
            return;
        }

        ClientSocketManager.getInstance().sendRequest(
                PacketProtocol.build(PacketProtocol.SAVE_CITIZEN, mode, cccd, householdId, name, dob, gender, rel, edu, job)
        );
        dispose();
    }
}