package com.neighborhood.client;

import com.formdev.flatlaf.FlatLightLaf;
import com.neighborhood.client.ui.LoginFrame;
import javax.swing.*;

public class MainClient {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}