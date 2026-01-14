package com.syncastra.Clases.FactoryMethod;

import com.syncastra.Clases.Bridge.SkillCanon;
import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Tank;
import com.syncastra.Clases.Strategy.CanonLaser;

public class Skill_Canon_Laser extends SkillCanon {
    public Skill_Canon_Laser() {
        // Se carga la imagen del Cañon Laser
        this.image = GameEngine.getInstance().getImageSkillsLaser();
    }

    // Se aplica al tanque el cañon de Laser con el color correspondiente al usuario
    @Override
    protected void applyEffect(Tank tank) {
        tank.setCanon(new CanonLaser(tank.getColorCanon()));
    }
}
