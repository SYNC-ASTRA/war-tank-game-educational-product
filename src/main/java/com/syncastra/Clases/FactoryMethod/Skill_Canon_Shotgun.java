package com.syncastra.Clases.FactoryMethod;

import com.syncastra.Clases.Bridge.SkillCanon;
import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Tank;
import com.syncastra.Clases.Strategy.CanonShotgun;

public class Skill_Canon_Shotgun extends SkillCanon {
    public Skill_Canon_Shotgun() {
        // Se carga la imagen de Cañon Escopeta
        this.image = GameEngine.getInstance().getImageSkillsShotgun();
    }

    // Se le aplica el Cañon Laser al tanque con el color correspondiente al usuario
    @Override
    protected void applyEffect(Tank tank) {
        tank.setCanon(new CanonShotgun(tank.getColorCanon()));
    }
}