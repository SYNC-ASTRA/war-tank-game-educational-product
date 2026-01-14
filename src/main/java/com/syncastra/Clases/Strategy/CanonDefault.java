package com.syncastra.Clases.Strategy;

import com.syncastra.Clases.Composite.Maze;
import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Singleton.SoundController;
import com.syncastra.Clases.Tank;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class CanonDefault implements ICanon {
    private BufferedImage image; // Imagen del cañón
    private Color color; // Color del cañón
    private List<IBullet> bullets = new ArrayList<>(); // Lista de balas disparadas

    private long lastShotTime = 0; // Tiempo del último disparo
    private final long shotCooldown = 500; // 500 ms de retraso entre disparos (cooldown)
    private final int maxBullets = 5; // Máximo número de balas permitidas activas

    // Constructor que aplica un color al cañón
    public CanonDefault(Color color) {
        this.color = color;
        this.image = GameEngine.getInstance().ApplyColor(GameEngine.getInstance().getImageCanonDefault(), color);
    }

    // Dibuja el cañón en la posición (x, y) y con la rotación del tanque
    @Override
    public void draw(Graphics2D g, int x, int y, double tankAngle) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.translate(x, y); // Mueve el origen al centro del tanque
        g2d.rotate(tankAngle); // Rota el cañón según el ángulo del tanque
        g2d.drawImage(image, 16, -image.getHeight()/2, null); // Dibuja la imagen con un pequeño desplazamiento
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

    // Dispara una nueva bala si el cooldown lo permite y no se excede el límite
    @Override
    public void shoot(double x, double y, double angle, Maze maze, Tank owner) {
        long currentTime = System.currentTimeMillis(); // Tiempo actual
        // Verifica si ha pasado suficiente tiempo desde el último disparo y si no hay demasiadas balas activas
        if (currentTime - lastShotTime >= shotCooldown && bullets.size() < maxBullets) {
            SoundController.getInstance().playSound("shot_Default"); // Reproduce sonido de disparo

            double offset = 25; // Distancia desde el tanque para que la bala no aparezca dentro del mismo
            double bx = x + Math.cos(angle) * offset; // Calcula posición X inicial de la bala
            double by = y + Math.sin(angle) * offset; // Calcula posición Y inicial de la bala
            bullets.add(new Bullet_Default(bx, by, angle, maze, owner)); // Crea y agrega la nueva bala

            lastShotTime = currentTime; // Actualiza el tiempo del último disparo
        }
    }
}
