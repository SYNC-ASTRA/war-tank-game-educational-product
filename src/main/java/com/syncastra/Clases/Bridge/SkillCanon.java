package com.syncastra.Clases.Bridge;

import com.syncastra.Clases.Tank;
import java.awt.image.BufferedImage;

public abstract class SkillCanon implements ISkill {
    protected BufferedImage image;

    // Toda habilidad de tipo Cañon debe de contar con una imagen
    @Override
    public BufferedImage getImage() {
        return image;
    }

    // Toda habilidad de tipo Cañon tendrá que aplicar el cambio de cañon respectivamente
    protected abstract void applyEffect(Tank tank);

    // Toda habilidad de tipo Cañon tendrá que aplicar el cambio de cañon respectivamente
    @Override
    public void apply(Tank tank) {
        applyEffect(tank);
    }
}