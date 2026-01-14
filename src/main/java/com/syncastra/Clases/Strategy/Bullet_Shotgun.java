package com.syncastra.Clases.Strategy;

import com.syncastra.Clases.Composite.Maze;
import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Tank;
import java.awt.*;
import java.awt.image.BufferedImage;

public class Bullet_Shotgun implements IBullet {
    // Posición actual de la bala
    private double x, y;

    // Dirección del movimiento (calculado con el ángulo)
    private double dx, dy;

    // Velocidad constante de la bala
    private double speed = 3;

    // Referencia al laberinto para detectar colisiones
    private Maze maze;

    // Tiempo de creación para saber cuándo eliminarla
    private long creationTime;

    // Tiempo máximo de vida de la bala (en milisegundos)
    private static final long LIFETIME = 1500;

    // Referencia al tanque que disparó esta bala
    private Tank owner;

    // Imagen visual de la bala (con color del cañón)
    private BufferedImage image;

    // Daño que causa la bala
    private int damage = 30;

    // Distancia mínima que debe recorrer antes de poder dañar al tanque que la disparó
    private double activationDistance = 50;

    // Indicador de si ya recorrió la distancia mínima
    private boolean hasTraveledMinDistance = false;

    // Constructor que inicializa todos los atributos
    public Bullet_Shotgun(double x, double y, double angle, Maze maze, Tank owner) {
        this.x = x;
        this.y = y;
        this.dx = Math.cos(angle) * speed;
        this.dy = Math.sin(angle) * speed;
        this.maze = maze;
        this.creationTime = System.currentTimeMillis();
        this.owner = owner;

        // Obtener imagen del cañón personalizada con el color del tanque
        this.image = GameEngine.getInstance().ApplyColor(
                GameEngine.getInstance().getImageCanonShotgun(),
                owner.getColorCanon()
        );
    }

    @Override
    public void update() {
        // Calcular próxima posición
        double nextX = x + dx;
        double nextY = y + dy;

        // Verificar colisión con muros horizontales
        if (maze.isWall(nextX, y)) {
            dx = -dx; // Rebota horizontalmente
        } else {
            x = nextX;
        }

        // Verificar colisión con muros verticales
        if (maze.isWall(x, nextY)) {
            dy = -dy; // Rebota verticalmente
        } else {
            y = nextY;
        }

        // Si no ha recorrido suficiente distancia, calcularla
        if (!hasTraveledMinDistance) {
            double distance = Math.sqrt(Math.pow(x - owner.getX(), 2) +
                    Math.pow(y - owner.getY(), 2));
            hasTraveledMinDistance = distance > activationDistance;
        }
    }

    @Override
    public void draw(Graphics2D g) {
        // Dibujar bala como un pequeño círculo negro
        g.setColor(Color.BLACK);
        g.fillOval((int)x - 4, (int)y - 4, 4, 4);
    }

    @Override
    public boolean shouldRemove() {
        // Determina si ya pasó su tiempo de vida
        return System.currentTimeMillis() - creationTime > LIFETIME;
    }

    @Override
    public boolean collidesWith(Tank tank) {
        if (tank == null || !tank.isLive()) {
            return false; // No colisiona si el tanque está muerto o es nulo
        }

        // No colisiona con su dueño hasta que haya recorrido cierta distancia
        if (tank == owner && !hasTraveledMinDistance) {
            return false;
        }

        // Transformar posición de la bala al sistema de coordenadas del tanque
        double tx = x - tank.getX();
        double ty = y - tank.getY();

        // Rotar inversamente para alinear con el ángulo del tanque
        double cos = Math.cos(-tank.getAngle());
        double sin = Math.sin(-tank.getAngle());
        double rotatedX = tx * cos - ty * sin;
        double rotatedY = tx * sin + ty * cos;

        // Verificar colisión con el cuerpo (círculo)
        double bodyRadius = 20;
        if (Math.sqrt(rotatedX * rotatedX + rotatedY * rotatedY) <= bodyRadius) {
            return true;
        }

        // Verificar colisión con el cañón (rectángulo)
        double canonLength = 30;
        double canonWidth = 10;
        double canonX = 15; // Inicio del cañón desde el centro del tanque

        if (rotatedX >= canonX && rotatedX <= canonX + canonLength &&
                Math.abs(rotatedY) <= canonWidth / 2) {
            return true;
        }

        return false;
    }

    @Override
    public int getDamage() {
        return damage;
    }
}
