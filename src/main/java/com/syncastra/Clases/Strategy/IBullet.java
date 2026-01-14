package com.syncastra.Clases.Strategy;

import com.syncastra.Clases.Tank;

import java.awt.*;
// Interfaz que define el comportamiento común de todos los tipos de balas (proyectiles)
public interface IBullet {
    void update();// Actualiza la posición y lógica de la bala (colisiones, rebotes, distancia, etc.)
    void draw(Graphics2D g) ;//Dibuja visualmente la bala en pantalla usando el contexto gráfico
    boolean shouldRemove();// Indica si la bala debe eliminarse (por ejemplo, por tiempo de vida expirado)
    boolean collidesWith(Tank tank);// Verifica si esta bala colisiona con un tanque dado
    int getDamage();// Devuelve el daño que inflige esta bala al impactar
}