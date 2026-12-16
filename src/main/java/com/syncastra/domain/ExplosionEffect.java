package com.syncastra.domain;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SpriteAnimation;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Efecto visual de explosión animada usando el nuevo spritesheet de 14 fotogramas.
 */
public class ExplosionEffect {

    private final double x;
    private final double y;
    private final int renderSize;
    private final SpriteAnimation animation;

    public ExplosionEffect(double x, double y, int renderSize) {
        this.x = x;
        this.y = y;
        this.renderSize = renderSize;
        this.animation = new SpriteAnimation(
                AssetManager.getInstance().getSpriteSheet(AssetManager.SHEET_EXPLOSION),
                0.045,
                false
        );
    }

    public void update(double deltaSeconds) {
        animation.update(deltaSeconds);
    }

    public void render(Graphics2D g2d) {
        if (animation.isFinished()) {
            return;
        }
        BufferedImage frame = animation.getCurrentFrame();
        if (frame != null) {
            int half = renderSize / 2;
            g2d.drawImage(frame, (int) Math.round(x) - half, (int) Math.round(y) - half, renderSize, renderSize, null);
        }
    }

    public boolean isFinished() {
        return animation.isFinished();
    }
}
