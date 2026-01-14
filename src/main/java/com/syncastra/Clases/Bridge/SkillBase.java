package com.syncastra.Clases.Bridge;

import com.syncastra.Clases.Tank;
import java.awt.image.BufferedImage;

public abstract class SkillBase implements ISkill {
    protected BufferedImage image;

    // Toda habilidad de tipo Base debe de contar con una imagen
    @Override
    public BufferedImage getImage() {
        return image;
    }

    // Toda habilidad de tipo Base tendrá que aplicar el cambio de base respectivamente
    protected abstract void applyEffect(Tank tank);

    // Toda habilidad de tipo Base tendrá que aplicar el cambio de base respectivamente
    @Override
    public void apply(Tank tank) {
        applyEffect(tank);
    }
}
