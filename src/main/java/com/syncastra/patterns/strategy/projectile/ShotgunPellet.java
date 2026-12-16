package com.syncastra.patterns.strategy.projectile;

import com.syncastra.domain.Tank;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Perdigón de corto alcance disparado en abanico por la escopeta.
 */
public class ShotgunPellet extends AbstractProjectile {

    public ShotgunPellet(double x, double y, double angle, Tank owner) {
        super(x, y, angle, 310.0, 26, 1.4, 44.0, 3.5, owner);
    }

    @Override
    public void render(Graphics2D g2d) {
        int ix = (int) Math.round(x);
        int iy = (int) Math.round(y);
        g2d.setColor(new Color(180, 83, 9));
        g2d.fillOval(ix - 4, iy - 4, 8, 8);
        g2d.setColor(new Color(253, 224, 71));
        g2d.fillOval(ix - 2, iy - 2, 4, 4);
    }
}
