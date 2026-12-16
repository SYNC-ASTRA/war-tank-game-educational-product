package com.syncastra.ui.components;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SpriteSheet;
import com.syncastra.ui.UiTheme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Componente reutilizable que dibuja una vista previa en tiempo real del tanque pixel-art
 * con los colores seleccionados y permite previsualizar los distintos chasis y cañones.
 */
public class TankPreviewCanvas extends JPanel {

    private Color baseColor = new Color(56, 189, 108);
    private Color cannonColor = new Color(250, 204, 21);
    private boolean armoredPreview = false;
    private String weaponAssetKey = AssetManager.CANNON_DEFAULT;
    private double previewAngle = -Math.PI / 4.0;

    public TankPreviewCanvas(int width, int height) {
        setPreferredSize(new Dimension(width, height));
        setMinimumSize(new Dimension(width, height));
        setBackground(UiTheme.BG_DARK);
        setOpaque(true);
    }

    public void setColors(Color baseColor, Color cannonColor) {
        if (baseColor != null) {
            this.baseColor = baseColor;
        }
        if (cannonColor != null) {
            this.cannonColor = cannonColor;
        }
        repaint();
    }

    public void setPreviewVariant(boolean armored, String weaponAssetKey) {
        this.armoredPreview = armored;
        this.weaponAssetKey = weaponAssetKey != null ? weaponAssetKey : AssetManager.CANNON_DEFAULT;
        repaint();
    }

    public void setPreviewAngle(double angle) {
        this.previewAngle = angle;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();

        // Fondo de cuadrícula táctica
        g2d.setColor(new Color(30, 41, 59));
        int step = 20;
        for (int x = 0; x < getWidth(); x += step) {
            g2d.drawLine(x, 0, x, getHeight());
        }
        for (int y = 0; y < getHeight(); y += step) {
            g2d.drawLine(0, y, getWidth(), y);
        }

        // Suavizado bicúbico + antialiasing para conservar todos los detalles al escalar sprites 128x128
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        AssetManager assets = AssetManager.getInstance();
        String baseKey = armoredPreview ? AssetManager.BASE_ARMORED : AssetManager.BASE_DEFAULT;
        BufferedImage baseImg = assets.getTintedSprite(baseKey, baseColor);
        BufferedImage cannonImg = resolveCannonSprite(assets);

        int drawSize = Math.min(getWidth(), getHeight()) - 38;
        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        g2d.translate(cx, cy);
        g2d.rotate(previewAngle);

        if (baseImg != null) {
            g2d.drawImage(baseImg, -drawSize / 2, -drawSize / 2, drawSize, drawSize, null);
        }
        if (cannonImg != null) {
            int offsetX = (int) Math.round(drawSize * AssetManager.getCannonPivotOffsetRatio(weaponAssetKey));
            g2d.drawImage(cannonImg, -drawSize / 2 + offsetX, -drawSize / 2, drawSize, drawSize, null);
        }

        g2d.dispose();
    }

    private BufferedImage resolveCannonSprite(AssetManager assets) {
        if (AssetManager.SHEET_CANNON_ROCKET.equals(weaponAssetKey)
                || AssetManager.SHEET_CANNON_MINE.equals(weaponAssetKey)) {
            SpriteSheet sheet = assets.getTintedSpriteSheet(weaponAssetKey, cannonColor);
            return sheet != null ? sheet.getFrame(0) : null;
        }
        return assets.getTintedSprite(weaponAssetKey, cannonColor);
    }
}
