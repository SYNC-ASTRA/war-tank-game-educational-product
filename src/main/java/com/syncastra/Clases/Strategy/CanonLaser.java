package com.syncastra.Clases.Strategy;

import com.syncastra.Clases.Composite.Maze;
import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Singleton.SoundController;
import com.syncastra.Clases.Tank;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class CanonLaser implements ICanon {
    private BufferedImage image; // Imagen del cañón láser
    private Color color; // Color del cañón
    private List<IBullet> bullets = new ArrayList<>(); // Lista de balas disparadas

    private long lastShotTime = 0; // Tiempo del último disparo
    private final long shotCooldown = 0; // Tiempo de espera entre disparos (sin retraso)
    private final int maxBullets = 20; // Máximo número de balas permitidas activas

    // Constructor que aplica el color al cañón láser
    public CanonLaser(Color color) {
        this.color = color;
        this.image = GameEngine.getInstance().ApplyColor(GameEngine.getInstance().getImageCanonLaser(), color);
    }

    // Dibuja el cañón en la posición (x, y) con la rotación del tanque
    @Override
    public void draw(Graphics2D g, int x, int y, double tankAngle) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.translate(x, y); // Mueve el origen al centro del tanque
        g2d.rotate(tankAngle); // Rota el cañón según el ángulo del tanque
        g2d.drawImage(image, 16, -image.getHeight()/2, null); // Dibuja el cañón con un desplazamiento hacia delante
        g2d.dispose(); // Libera el gráfico temporal
    }

    // Devuelve la lista de balas disparadas
    @Override
    public List<IBullet> getBullets() {
        return bullets;
    }

    // Actualiza todas las balas y elimina las que deben ser removidas
    @Override
    public void updateBullets() {
        bullets.forEach(IBullet::update); // Actualiza cada bala
        bullets.removeIf(IBullet::shouldRemove); // Elimina las que deben desaparecer
    }

    // Dispara una nueva bala láser si no se ha excedido el límite y se cumple el cooldown
    @Override
    public void shoot(double x, double y, double angle, Maze maze, Tank owner) {
        long currentTime = System.currentTimeMillis(); // Tiempo actual

        // Verifica si puede disparar según cooldown y cantidad de balas activas
        if (currentTime - lastShotTime >= shotCooldown && bullets.size() < maxBullets) {
            SoundController.getInstance().playSound("shot_Laser"); // Sonido de disparo láser

            double offset = 25; // Distancia para evitar que la bala aparezca dentro del tanque
            double bx = x + Math.cos(angle) * offset; // Posición inicial X de la bala
            double by = y + Math.sin(angle) * offset; // Posición inicial Y de la bala
            bullets.add(new Bullet_Laser(bx, by, angle, maze, owner)); // Crea y agrega la nueva bala

            lastShotTime = currentTime; // Actualiza el tiempo del último disparo
        } else {
            SoundController.getInstance().playSound("shot_Recharge"); // Sonido de recarga si no puede disparar
        }
    }
}
