package com.syncastra.patterns.strategy.projectile;

import com.syncastra.domain.Tank;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Proyectil estándar con rebote en paredes y vida útil de 7 segundos.
 */
public class StandardBullet extends AbstractProjectile {

    public StandardBullet(double x, double y, double angle, Tank owner) {
        super(x, y, angle, 260.0, 55, 7.0, 48.0, 5.0, owner);
    }

    @Override
    public void render(Graphics2D g2d) {
        int ix = (int) Math.round(x);
        int iy = (int) Math.round(y);
        g2d.setColor(new Color(20, 24, 31));
        g2d.fillOval(ix - 5, iy - 5, 10, 10);
        g2d.setColor(new Color(250, 204, 21));
        g2d.fillOval(ix - 2, iy - 2, 4, 4);
    }
}
