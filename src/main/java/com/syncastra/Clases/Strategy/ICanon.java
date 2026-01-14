package com.syncastra.Clases.Strategy;

import com.syncastra.Clases.Composite.Maze;
import com.syncastra.Clases.Tank;

import java.awt.*;
import java.util.List;

// Interfaz que define lo que debe hacer un cañón del tanque
public interface ICanon {
    // Dibuja el cañón en pantalla según su posición y ángulo del tanque
    void draw(Graphics2D g, int x, int y, double tankAngle);
    // Devuelve la lista de balas disparadas por este cañón
    List<IBullet> getBullets();
    // Actualiza el estado de todas las balas (mover, borrar si caducan)
    void updateBullets();
    // Dispara una bala desde la posición y ángulo indicados
    void shoot(double x, double y, double angle, Maze maze, Tank owner);
}
