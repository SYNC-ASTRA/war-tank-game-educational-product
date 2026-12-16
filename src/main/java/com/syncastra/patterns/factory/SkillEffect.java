package com.syncastra.patterns.factory;

import com.syncastra.domain.Tank;

import java.awt.image.BufferedImage;

/**
 * Producto creado por las fábricas de habilidades ({@link SkillCreator}).
 *
 * <p>Reemplaza la jerarquía redundante de {@code Bridge} anterior por una interfaz cohesiva
 * que aplica su efecto directamente al tanque sin necesidad de {@code instanceof}.
 */
public interface SkillEffect {

    SkillType getType();

    String getDisplayName();

    BufferedImage getIcon();

    void applyTo(Tank tank);
}
