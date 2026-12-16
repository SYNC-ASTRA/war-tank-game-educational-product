package com.syncastra.patterns.strategy.projectile;

import com.syncastra.domain.Tank;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Proyectil de energía láser verde de altísima velocidad, acorde al nuevo diseño {@code cannon_laser.png}.
 */
public class LaserBeamBullet extends AbstractProjectile {

    public LaserBeamBullet(double x, double y, double angle, Tank owner) {
        super(x, y, angle, 640.0, 32, 1.8, 48.0, 4.0, owner);
    }

    @Override
    public void render(Graphics2D g2d) {
        Graphics2D copy = (Graphics2D) g2d.create();
        copy.translate(x, y);
        copy.rotate(angle);

        // Halo verde luminoso exterior
        copy.setColor(new Color(34, 197, 94, 130));
        copy.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        copy.drawLine(-10, 0, 10, 0);

        // Núcleo brillante
        copy.setColor(new Color(187, 247, 208));
        copy.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        copy.drawLine(-8, 0, 8, 0);

        copy.dispose();
    }
}
