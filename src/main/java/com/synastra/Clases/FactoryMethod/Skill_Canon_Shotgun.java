package com.synastra.Clases.FactoryMethod;

import com.synastra.Clases.Bridge.SkillCanon;
import com.synastra.Clases.Singleton.GameEngine;
import com.synastra.Clases.Tank;
import com.synastra.Clases.Strategy.CanonShotgun;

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