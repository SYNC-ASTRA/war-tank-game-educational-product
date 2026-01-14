package com.syncastra.Clases.State;

import com.syncastra.Clases.Tank;

import java.awt.*;

public interface IBase {
    int getCurrentHealth(); //Retorna valor de la vida de la base
    void manageState(Tank tank); //Modifica las velocidades del tanque dependiendo de su base
    void drawHealthBar(Graphics2D g, double x, double y, String playerName); //Dibuja la barra de vida del tanque y el nombre del jugador
    void takeDamage(int damage, Tank tank); //Hace cálculo del daño que recibe
}