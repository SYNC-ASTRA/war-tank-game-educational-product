package com.synastra.Clases.FactoryMethod;

import com.synastra.Clases.Bridge.SkillBase;
import com.synastra.Clases.Singleton.GameEngine;
import com.synastra.Clases.State.Base_Protect;
import com.synastra.Clases.Tank;

public class Skill_Base_Armor extends SkillBase {
    public Skill_Base_Armor() {
        // Se carga la imagen de la Base Armadura
        this.image = GameEngine.getInstance().getImageSkillsArmor();
    }

    // Cambia el estado del tanque a estado Armadura y con el color correspondiente del usuario
    @Override
    protected void applyEffect(Tank tank) {
        tank.changeState(new Base_Protect(tank.getColorBase()));
    }
}