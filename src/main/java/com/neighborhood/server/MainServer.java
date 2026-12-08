package com.neighborhood.server;

import com.formdev.flatlaf.FlatLightLaf;
import com.neighborhood.server.ui.ServerAdminFrame;
import javax.swing.*;

public class MainServer {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> new ServerAdminFrame().setVisible(true));
    }
}