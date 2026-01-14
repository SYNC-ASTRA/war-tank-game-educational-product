package com.syncastra.Clases.State;

import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Tank;

import java.awt.*;
import java.awt.image.BufferedImage;

public class Base_Protect implements IBase {
    private BufferedImage image;
    private Color color;
    private int currentHealth;//Vida actual del tanque
    private final int maxHealth = 200;//Definición de la vida de la base

    public Base_Protect(Color color) {
        this.color = color;//La vida actual del tanque se actualiza con la vida de la base
        this.currentHealth = maxHealth;//La vida actual del tanque se actualiza con la vida de la base
        this.image = GameEngine.getInstance().ApplyColor(
                GameEngine.getInstance().getImageBaseProtected(),
                color
        ); //Obtiene la imagen de la base y se aplica el color
    }

    @Override
    public int getCurrentHealth() {
        return currentHealth;
    }//Obtiene la vida actual de la base

    @Override
    public void takeDamage(int damage, Tank tank) {
        double effectiveDamage = damage * 0.75;// Se define la resistencia de la base, en este caso un 20%
        currentHealth = Math.max(0, currentHealth - (int)effectiveDamage);//Se hace el cálulo para aplicar el daño
    }

    @Override
    public void manageState(Tank tank) {
        tank.setVelocidad(4);//Se actualiza la velocidad del tanque (aumentado de 3 a 4)
        tank.setResistencia(0.12);//Y tambien se actualiza su resistencia
    }

    @Override
    public void drawHealthBar(Graphics2D g, double x, double y, String playerName) {
        // Barra de salud más grande para la base protegida
        int barWidth = 80;
        g.setColor(Color.RED);// Fondo rojo que representa la salud perdida
        g.fillRect((int)x - barWidth/2, (int)y - 30, barWidth, 5);

        g.setColor(Color.GREEN);// Dibujamos la barra de salud actual encima del fondo
        g.fillRect((int)x - barWidth/2, (int)y - 30,
                (int)(barWidth * ((double)currentHealth / maxHealth)), 5);

        // Dibujar el nombre del jugador encima de la barra de salud
        if (playerName != null && !playerName.isEmpty()) {
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 10));
            FontMetrics fm = g.getFontMetrics();
            int textWidth = fm.stringWidth(playerName);
            g.drawString(playerName, (int)x - textWidth/2, (int)y - 35);
        }
    }
}