package com.synastra.Clases.FactoryMethod;

import com.synastra.Clases.Bridge.SkillCanon;
import com.synastra.Clases.Singleton.GameEngine;
import com.synastra.Clases.Tank;
import com.synastra.Clases.Strategy.CanonRocket;

public class Skill_Canon_Rocket extends SkillCanon {
    public Skill_Canon_Rocket() {
        // Se carga la imagen del Cañon Rocket
        this.image = GameEngine.getInstance().getImageSkillsRocket();
    }

    // Se aplica el Cañon Laser al tanque con el color respectivo del usuario
    @Override
    protected void applyEffect(Tank tank) {
        tank.setCanon(new CanonRocket(tank.getColorCanon()));
    }
}
