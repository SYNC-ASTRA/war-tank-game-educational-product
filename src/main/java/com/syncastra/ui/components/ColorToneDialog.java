package com.syncastra.ui.components;

import com.syncastra.ui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * Selector moderno de color y tono (HSB + espectro interactivo + código HEX + vista previa en vivo).
 *
 * <p>Permite al jugador elegir libremente cualquier color y ajustar su matiz, saturación y brillo
 * mientras observa el tanque pixel-art actualizarse al instante.
 */
public class ColorToneDialog extends JDialog {

    private static final Color[] CURATED_SWATCHES = {
            new Color(56, 189, 108),  // Verde táctico
            new Color(101, 134, 62),  // Verde militar oliva
            new Color(56, 189, 248),  // Cian neón
            new Color(59, 130, 246),  // Azul acero
            new Color(239, 68, 68),   // Rojo carmesí
            new Color(249, 115, 22),  // Naranja fuego
            new Color(250, 204, 21),  // Dorado / Amarillo
            new Color(194, 168, 120), // Arena desierto
            new Color(168, 85, 247),  // Púrpura plasma
            new Color(236, 72, 153),  // Magenta
            new Color(226, 232, 240), // Plata claro
            new Color(100, 116, 139)  // Gris blindado
    };

    private float hue;
    private float saturation;
    private float brightness;
    private Color selectedColor;
    private boolean confirmed = false;

    private final JSlider hueSlider;
    private final JSlider satSlider;
    private final JSlider briSlider;
    private final JTextField hexField;
    private final JPanel swatchPreview;
    private final SpectrumPad spectrumPad;
    private final TankPreviewCanvas liveTankPreview;
    private final boolean editingBase;
    private final Color otherPartColor;
    private boolean updatingUi = false;

    private ColorToneDialog(Window owner, String title, Color initialColor,
                            boolean editingBase, Color otherPartColor,
                            boolean armored, String weaponKey) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        this.editingBase = editingBase;
        this.otherPartColor = otherPartColor;
        this.selectedColor = initialColor != null ? initialColor : Color.CYAN;

        float[] hsb = Color.RGBtoHSB(selectedColor.getRed(), selectedColor.getGreen(), selectedColor.getBlue(), null);
        this.hue = hsb[0];
        this.saturation = hsb[1];
        this.brightness = Math.max(0.20f, hsb[2]);

        setSize(580, 470);
        setResizable(false);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(14, 14));
        root.setBackground(UiTheme.BG_DARK);
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        // --- Centro izquierdo: Espectro interactivo + Sliders HSB ---
        JPanel leftPanel = UiTheme.createCard(new BorderLayout(0, 10), 12);

        spectrumPad = new SpectrumPad();
        leftPanel.add(spectrumPad, BorderLayout.NORTH);

        JPanel slidersPanel = new JPanel(new GridLayout(3, 1, 4, 6));
        slidersPanel.setOpaque(false);

        hueSlider = new JSlider(0, 360, Math.round(hue * 360));
        satSlider = new JSlider(0, 100, Math.round(saturation * 100));
        briSlider = new JSlider(20, 100, Math.round(brightness * 100));

        hueSlider.addChangeListener(e -> onSliderChanged());
        satSlider.addChangeListener(e -> onSliderChanged());
        briSlider.addChangeListener(e -> onSliderChanged());

        slidersPanel.add(labeledSlider("Tono:", hueSlider));
        slidersPanel.add(labeledSlider("Saturación:", satSlider));
        slidersPanel.add(labeledSlider("Brillo:", briSlider));
        leftPanel.add(slidersPanel, BorderLayout.CENTER);

        // Paleta rápida de 12 tonos
        JPanel swatchesGrid = new JPanel(new GridLayout(2, 6, 6, 6));
        swatchesGrid.setOpaque(false);
        for (Color preset : CURATED_SWATCHES) {
            JButton btn = new JButton();
            btn.setBackground(preset);
            btn.setPreferredSize(new Dimension(28, 22));
            btn.setFocusPainted(false);
            btn.addActionListener(e -> setColorFromRgb(preset));
            swatchesGrid.add(btn);
        }
        leftPanel.add(swatchesGrid, BorderLayout.SOUTH);

        // --- Centro derecho: Vista previa en vivo del tanque + HEX ---
        JPanel rightPanel = UiTheme.createCard(new BorderLayout(0, 10), 12);
        rightPanel.setPreferredSize(new Dimension(200, 0));

        JLabel previewTitle = UiTheme.createSectionLabel("Vista Previa");
        previewTitle.setHorizontalAlignment(JLabel.CENTER);
        rightPanel.add(previewTitle, BorderLayout.NORTH);

        liveTankPreview = new TankPreviewCanvas(168, 168);
        liveTankPreview.setPreviewVariant(armored, weaponKey);
        rightPanel.add(liveTankPreview, BorderLayout.CENTER);

        JPanel hexPanel = new JPanel();
        hexPanel.setLayout(new BoxLayout(hexPanel, BoxLayout.Y_AXIS));
        hexPanel.setOpaque(false);

        swatchPreview = new JPanel();
        swatchPreview.setPreferredSize(new Dimension(160, 26));
        swatchPreview.setMaximumSize(new Dimension(180, 26));
        swatchPreview.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE));

        JPanel hexRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        hexRow.setOpaque(false);
        JLabel hexLbl = UiTheme.createMutedLabel("HEX:");
        hexField = new JTextField(7);
        hexField.setHorizontalAlignment(JTextField.CENTER);
        hexField.addActionListener(e -> applyHexField());
        hexRow.add(hexLbl);
        hexRow.add(hexField);

        hexPanel.add(swatchPreview);
        hexPanel.add(Box.createVerticalStrut(8));
        hexPanel.add(hexRow);
        rightPanel.add(hexPanel, BorderLayout.SOUTH);

        root.add(leftPanel, BorderLayout.CENTER);
        root.add(rightPanel, BorderLayout.EAST);

        // --- Botones inferiores ---
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        JButton btnCancel = UiTheme.createSecondaryButton("Cancelar");
        btnCancel.setPreferredSize(new Dimension(120, 36));
        JButton btnApply = UiTheme.createSuccessButton("Aplicar Color");
        btnApply.setPreferredSize(new Dimension(150, 36));

        btnCancel.addActionListener(e -> dispose());
        btnApply.addActionListener(e -> {
            applyHexField();
            confirmed = true;
            dispose();
        });

        footer.add(btnCancel);
        footer.add(btnApply);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        syncAllViews();
    }

    /**
     * Abre el diálogo modal y entrega el color elegido si el usuario confirma.
     */
    public static void showPicker(
            Component parent,
            String title,
            Color initialColor,
            boolean editingBase,
            Color otherPartColor,
            boolean armored,
            String weaponKey,
            Consumer<Color> onConfirmed
    ) {
        Window owner = javax.swing.SwingUtilities.getWindowAncestor(parent);
        ColorToneDialog dialog = new ColorToneDialog(owner, title, initialColor, editingBase, otherPartColor, armored, weaponKey);
        dialog.setVisible(true);
        if (dialog.confirmed && dialog.selectedColor != null && onConfirmed != null) {
            onConfirmed.accept(dialog.selectedColor);
        }
    }

    private JPanel labeledSlider(String text, JSlider slider) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        JLabel lbl = new JLabel(text);
        lbl.setFont(UiTheme.FONT_SMALL);
        lbl.setForeground(UiTheme.TEXT_PRIMARY);
        lbl.setPreferredSize(new Dimension(72, 22));
        slider.setOpaque(false);
        p.add(lbl, BorderLayout.WEST);
        p.add(slider, BorderLayout.CENTER);
        return p;
    }

    private void onSliderChanged() {
        if (updatingUi) {
            return;
        }
        hue = hueSlider.getValue() / 360.0f;
        saturation = satSlider.getValue() / 100.0f;
        brightness = briSlider.getValue() / 100.0f;
        selectedColor = Color.getHSBColor(hue, saturation, brightness);
        syncAllViews();
    }

    private void setColorFromRgb(Color color) {
        if (color == null) {
            return;
        }
        float[] hsb = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
        this.hue = hsb[0];
        this.saturation = hsb[1];
        this.brightness = Math.max(0.20f, hsb[2]);
        this.selectedColor = Color.getHSBColor(hue, saturation, brightness);
        syncAllViews();
    }

    private void applyHexField() {
        String text = hexField.getText().trim().replace("#", "");
        if (text.length() == 6) {
            try {
                int rgb = Integer.parseInt(text, 16);
                setColorFromRgb(new Color(rgb));
            } catch (NumberFormatException ignored) {
                syncAllViews();
            }
        }
    }

    private void syncAllViews() {
        updatingUi = true;
        hueSlider.setValue(Math.round(hue * 360));
        satSlider.setValue(Math.round(saturation * 100));
        briSlider.setValue(Math.round(brightness * 100));
        swatchPreview.setBackground(selectedColor);
        hexField.setText(String.format("#%02X%02X%02X",
                selectedColor.getRed(), selectedColor.getGreen(), selectedColor.getBlue()));

        if (editingBase) {
            liveTankPreview.setColors(selectedColor, otherPartColor);
        } else {
            liveTankPreview.setColors(otherPartColor, selectedColor);
        }
        spectrumPad.repaint();
        updatingUi = false;
    }

    /**
     * Panel interactivo de espectro continuo (Eje X = Tono 0..360°, Eje Y = Saturación/Brillo).
     */
    private final class SpectrumPad extends JPanel {

        private static final int PAD_W = 310;
        private static final int PAD_H = 135;
        private final BufferedImage spectrumImage;

        SpectrumPad() {
            setPreferredSize(new Dimension(PAD_W, PAD_H));
            setBorder(BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE));
            spectrumImage = buildSpectrumImage();

            MouseAdapter adapter = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    pickAt(e.getX(), e.getY());
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    pickAt(e.getX(), e.getY());
                }
            };
            addMouseListener(adapter);
            addMouseMotionListener(adapter);
        }

        private BufferedImage buildSpectrumImage() {
            BufferedImage img = new BufferedImage(PAD_W, PAD_H, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < PAD_H; y++) {
                float ny = (float) y / (PAD_H - 1);
                // Mitad superior: saturación de 0.15 a 1.0 con brillo 1.0; mitad inferior: brillo de 1.0 a 0.25
                float s = ny <= 0.5f ? (0.15f + (ny * 2.0f) * 0.85f) : 1.0f;
                float b = ny <= 0.5f ? 1.0f : (1.0f - ((ny - 0.5f) * 2.0f) * 0.75f);
                for (int x = 0; x < PAD_W; x++) {
                    float h = (float) x / (PAD_W - 1);
                    img.setRGB(x, y, Color.HSBtoRGB(h, s, b));
                }
            }
            return img;
        }

        private void pickAt(int mx, int my) {
            int cx = Math.max(0, Math.min(PAD_W - 1, mx));
            int cy = Math.max(0, Math.min(PAD_H - 1, my));
            setColorFromRgb(new Color(spectrumImage.getRGB(cx, cy)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.drawImage(spectrumImage, 0, 0, getWidth(), getHeight(), null);
            int markerX = Math.round(hue * (getWidth() - 1));
            g2d.setColor(Color.WHITE);
            g2d.drawLine(markerX, 0, markerX, getHeight());
            g2d.dispose();
        }
    }
}
