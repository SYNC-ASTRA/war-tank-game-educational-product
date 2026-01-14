package com.syncastra.Clases.Strategy;

import com.syncastra.Clases.Composite.Maze;
import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Tank;
import java.awt.*;
import java.awt.image.BufferedImage;

// Clase que representa una bala básica (Bullet_Default) que implementa la interfaz IBullet
public class Bullet_Laser implements IBullet {
    private double x, y;                // Posición actual de la bala
    private double dx, dy;              // Dirección del movimiento (componentes en X y Y)
    private double speed = 12;          // Velocidad de la bala
    private Maze maze;                  // Referencia al laberinto para detectar colisiones con paredes
    private long creationTime;          // Momento en que se creó la bala
    private static final long LIFETIME = 2000;// Tiempo de vida de la bala en milisegundos (8 segundos)
    private Tank owner;                 // Tanque que disparó esta bala
    private BufferedImage image;        // Imagen visual de la bala
    private int damage = 35;            // Cantidad de daño que inflige la bala

    private double activationDistance = 50; // Distancia mínima que debe recorrer antes de dañar al dueño
    private boolean hasTraveledMinDistance = false; // Indica si ya recorrió la distancia mínima

    // Constructor que inicializa la bala con posición, ángulo de disparo, laberinto y tanque dueño
    public Bullet_Laser(double x, double y, double angle, Maze maze, Tank owner) {
        this.x = x;
        this.y = y;
        this.dx = Math.cos(angle) * speed; // Cálculo del movimiento horizontal según el ángulo
        this.dy = Math.sin(angle) * speed; // Cálculo del movimiento vertical según el ángulo
        this.maze = maze;
        this.creationTime = System.currentTimeMillis(); // Marca de tiempo al momento de crear la bala
        this.owner = owner; // Asignar dueño
        // Aplicar el color del cañón del tanque dueño a la imagen de la bala
        this.image = GameEngine.getInstance().ApplyColor(
                GameEngine.getInstance().getImageCanonDefault(),
                owner.getColorCanon()
        );
    }

    // Actualiza la posición de la bala y verifica rebotes contra paredes
    @Override
    public void update() {
        double nextX = x + dx;
        double nextY = y + dy;

        // Verificar colisión con pared horizontal
        if (maze.isWall(nextX, y)) {
            dx = -dx; // Rebote horizontal
        } else {
            x = nextX; // Mover en X
        }
        // Verificar colisión con pared vertical
        if (maze.isWall(x, nextY)) {
            dy = -dy; // Rebote vertical
        } else {
            y = nextY; // Mover en Y
        }

        // Verificar si la bala ya recorrió una distancia mínima desde el tanque que la disparó
        if (!hasTraveledMinDistance) {
            double distance = Math.sqrt(Math.pow(x - owner.getX(), 2) +
                    Math.pow(y - owner.getY(), 2));
            hasTraveledMinDistance = distance > activationDistance;
        }
    }

    // Dibuja la bala como un pequeño círculo negro
    @Override
    public void draw(Graphics2D g) {
        g.setColor(Color.BLACK);
        g.fillRect((int) x - 4, (int) y - 4, 8, 8); // Diámetro 8px, centrado en (x, y)
    }

    // Indica si la bala debe eliminarse (si ya superó su tiempo de vida)
    @Override
    public boolean shouldRemove() {
        return System.currentTimeMillis() - creationTime > LIFETIME;
    }

    // Verifica si la bala colisiona con un tanque dado
    @Override
    public boolean collidesWith(Tank tank) {
        if (tank == null || !tank.isLive()) {
            return false; // No hay colisión si el tanque es nulo o está destruido
        }

        // Evitar colisionar con el dueño antes de recorrer la distancia mínima
        if (tank == owner && !hasTraveledMinDistance) {
            return false;
        }

        // Convertir las coordenadas globales de la bala al sistema local del tanque
        double tx = x - tank.getX();
        double ty = y - tank.getY();

        // Rotar la posición de la bala según el ángulo del tanque (transformación inversa)
        double cos = Math.cos(-tank.getAngle());
        double sin = Math.sin(-tank.getAngle());
        double rotatedX = tx * cos - ty * sin;
        double rotatedY = tx * sin + ty * cos;

        // Verificar colisión con el cuerpo del tanque (representado como un círculo)
        double bodyRadius = 20; // Radio aproximado del cuerpo
        if (Math.sqrt(rotatedX * rotatedX + rotatedY * rotatedY) <= bodyRadius) {
            return true;
        }

        // Verificar colisión con el cañón del tanque (representado como un rectángulo)
        double canonLength = 30; // Longitud aproximada del cañón
        double canonWidth = 10;  // Ancho aproximado del cañón
        double canonX = 15;      // Posición X relativa del cañón

        if (rotatedX >= canonX && rotatedX <= canonX + canonLength &&
                Math.abs(rotatedY) <= canonWidth / 2) {
            return true;
        }

        return false;// No hubo colisión con ninguna parte del tanque
    }
    // Devuelve el daño que inflige la bala
    @Override
    public int getDamage() {
        return damage;
    }

}
