package com.syncastra;

import com.formdev.flatlaf.FlatDarkLaf;
import com.syncastra.ui.MainWindow;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Punto de entrada principal de <b>WarTankGame Educational</b>.
 *
 * <p>Configura el tema moderno FlatLaf Dark con bordes redondeados y lanza la ventana única
 * {@link MainWindow} en el hilo de despacho de eventos (EDT) de Swing.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        System.setProperty("sun.java2d.uiScale.enabled", "true");

        try {
            JFrame.setDefaultLookAndFeelDecorated(true);
            FlatDarkLaf.setup();
            UIManager.put("Button.arc", 10);
            UIManager.put("Component.arc", 10);
            UIManager.put("TextComponent.arc", 8);
        } catch (Exception ex) {
            System.err.println("[Main] No se pudo inicializar FlatLaf: " + ex.getMessage());
        }

        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow();
            window.setVisible(true);
        });
    }
}
