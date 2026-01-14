package com.syncastra.Clases.Bridge;

import com.syncastra.Clases.Tank;
import java.awt.*;

public class Skill {
    private ISkill skill;
    private double x, y;
    private boolean active = true;

    public Skill(double x, double y, ISkill skill) {
        this.x = x;
        this.y = y;
        this.skill = skill;
    }

    //Dibuja la Habilidad (Icono)
    public void draw(Graphics2D g) {
        if (active) {
            g.drawImage(skill.getImage(),
                    (int)x - skill.getImage().getWidth()/2,
                    (int)y - skill.getImage().getHeight()/2,
                    null);
        }
    }

    // Se asigna un area para que se pueda obtener dicha habilidad cuando pase el tanque
    public boolean collisionWith(Tank tank) {
        double distance = Math.sqrt(Math.pow(x - tank.getX(), 2) +
                Math.pow(y - tank.getY(), 2));
        return distance < 20;
    }

    // Método para obtener la habilidad (Clases.Bridge.ISkill)
    public ISkill getSkill() {
        return this.skill;
    }

    // Metodo que verifica si esta activa o no dicha habilidad
    public boolean isActive() {
        return active;
    }
}