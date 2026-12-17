package com.syncastra.ui.components;

import com.syncastra.assets.AssetManager;
import com.syncastra.patterns.composite.MapTheme;
import com.syncastra.ui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.util.function.IntConsumer;

/**
 * Galería visual con miniaturas de los <b>12 laberintos originales</b> integrados en el proyecto
 * ({@code maze_01.png} a {@code maze_12.png}), permitiendo elegir un mapa específico o modo aleatorio.
 */
public class MapPickerDialog extends JDialog {

    private int selectedMapNumber;
    private boolean confirmed = false;

    private MapPickerDialog(Window owner, int currentMapNumber) {
        super(owner, "Galería de los 12 Laberintos Originales", ModalityType.APPLICATION_MODAL);
        this.selectedMapNumber = currentMapNumber;

        setSize(860, 620);
        setResizable(false);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(UiTheme.BG_DARK);
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel title = UiTheme.createSectionLabel("Selecciona uno de los 12 diseños de laberinto integrados:");
        root.add(title, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(3, 4, 12, 12));
        grid.setOpaque(false);

        AssetManager assets = AssetManager.getInstance();
        for (int i = 1; i <= AssetManager.TOTAL_MAPS; i++) {
            final int mapNum = i;
            BufferedImage raw = assets.getMapImage(mapNum);
            MapTheme theme = MapTheme.forMapNumber(mapNum);
            JButton tile = new JButton(String.format("#%02d · %s", mapNum, theme.getDisplayName()));
            tile.setHorizontalTextPosition(SwingConstants.CENTER);
            tile.setVerticalTextPosition(SwingConstants.BOTTOM);
            tile.setFont(UiTheme.FONT_SMALL.deriveFont(java.awt.Font.BOLD));
            tile.setBackground(UiTheme.BG_CARD);
            tile.setForeground(UiTheme.TEXT_PRIMARY);
            tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tile.setFocusPainted(false);

            if (raw != null) {
                Image scaled = raw.getScaledInstance(175, 98, Image.SCALE_SMOOTH);
                tile.setIcon(new ImageIcon(scaled));
            }
            if (mapNum == currentMapNumber) {
                tile.setBorder(BorderFactory.createLineBorder(UiTheme.ACCENT_PRIMARY, 3, true));
            } else {
                tile.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE, 1, true));
            }

            tile.addActionListener(e -> {
                selectedMapNumber = mapNum;
                confirmed = true;
                dispose();
            });
            grid.add(tile);
        }
        root.add(grid, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);

        JButton btnRandom = UiTheme.createPrimaryButton("Elegir Aleatorio (1–12)");
        btnRandom.setPreferredSize(new Dimension(210, 38));
        btnRandom.addActionListener(e -> {
            selectedMapNumber = 0;
            confirmed = true;
            dispose();
        });

        JButton btnCancel = UiTheme.createSecondaryButton("Cancelar");
        btnCancel.setPreferredSize(new Dimension(120, 38));
        btnCancel.addActionListener(e -> dispose());

        footer.add(btnRandom);
        footer.add(btnCancel);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    public static void showPicker(Component parent, int currentMapNumber, IntConsumer onSelected) {
        Window owner = javax.swing.SwingUtilities.getWindowAncestor(parent);
        MapPickerDialog dialog = new MapPickerDialog(owner, currentMapNumber);
        dialog.setVisible(true);
        if (dialog.confirmed && onSelected != null) {
            onSelected.accept(dialog.selectedMapNumber);
        }
    }
}
