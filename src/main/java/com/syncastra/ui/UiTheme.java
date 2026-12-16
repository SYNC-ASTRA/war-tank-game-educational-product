package com.syncastra.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.LayoutManager;

/**
 * Paleta visual y utilidades de diseño moderno sobre Java Swing + FlatLaf.
 *
 * <p>Centraliza colores, tipografías y estilos de botones/tarjetas para evitar código repetido
 * y eliminar por completo la dependencia de {@code AbsoluteLayout} y archivos {@code .form}.
 */
public final class UiTheme {

    public static final Color BG_DARK = new Color(15, 23, 42);
    public static final Color BG_CARD = new Color(30, 41, 59);
    public static final Color BG_ELEVATED = new Color(51, 65, 85);
    public static final Color BORDER_SUBTLE = new Color(71, 85, 105);

    public static final Color TEXT_PRIMARY = new Color(248, 250, 252);
    public static final Color TEXT_SECONDARY = new Color(148, 163, 184);

    public static final Color ACCENT_PRIMARY = new Color(56, 189, 248);
    public static final Color ACCENT_SUCCESS = new Color(34, 197, 94);
    public static final Color ACCENT_WARNING = new Color(245, 158, 11);
    public static final Color ACCENT_DANGER = new Color(239, 68, 68);
    public static final Color ACCENT_PURPLE = new Color(168, 85, 247);

    public static final Font FONT_SUBTITLE = new Font("SansSerif", Font.BOLD, 16);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font FONT_BODY_BOLD = new Font("SansSerif", Font.BOLD, 14);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 12);

    private UiTheme() {
    }

    /**
     * Crea una tarjeta visual (JPanel) con fondo oscuro elevado y margen interno uniforme.
     */
    public static JPanel createCard(LayoutManager layout, int padding) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(BG_CARD);
        Border line = BorderFactory.createLineBorder(BORDER_SUBTLE, 1, true);
        Border pad = BorderFactory.createEmptyBorder(padding, padding, padding, padding);
        panel.setBorder(BorderFactory.createCompoundBorder(line, pad));
        return panel;
    }

    /**
     * Crea un botón moderno estilizado compatible con FlatLaf.
     */
    public static JButton createButton(String text, Color bgColor, Color fgColor, int minWidth, int height) {
        JButton button = new JButton(text);
        button.setFont(FONT_BODY_BOLD);
        button.setBackground(bgColor);
        button.setForeground(fgColor);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(minWidth, height));
        button.putClientProperty("JButton.buttonType", "roundRect");
        return button;
    }

    public static JButton createPrimaryButton(String text) {
        return createButton(text, ACCENT_PRIMARY, new Color(15, 23, 42), 200, 42);
    }

    public static JButton createSuccessButton(String text) {
        return createButton(text, ACCENT_SUCCESS, new Color(15, 23, 42), 220, 46);
    }

    public static JButton createSecondaryButton(String text) {
        return createButton(text, BG_ELEVATED, TEXT_PRIMARY, 180, 40);
    }

    public static JButton createDangerButton(String text) {
        return createButton(text, ACCENT_DANGER, TEXT_PRIMARY, 160, 40);
    }

    public static JLabel createSectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_SUBTITLE);
        label.setForeground(TEXT_PRIMARY);
        return label;
    }

    public static JLabel createMutedLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_SMALL);
        label.setForeground(TEXT_SECONDARY);
        return label;
    }
}
