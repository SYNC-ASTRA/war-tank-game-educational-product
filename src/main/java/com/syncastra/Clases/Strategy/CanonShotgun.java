package com.syncastra.Clases.Strategy;

import com.syncastra.Clases.Composite.Maze;
import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Singleton.SoundController;
import com.syncastra.Clases.Tank;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class CanonShotgun implements ICanon {
    private BufferedImage image; // Imagen del cañón tipo escopeta
    private Color color; // Color del cañón
    private List<IBullet> bullets = new ArrayList<>(); // Lista de balas disparadas

    private long lastShotTime = 0; // Tiempo del último disparo
    private final long shotCooldown = 500; // 500 ms de espera entre disparos
    private final int maxBullets = 6; // Máximo de balas permitidas activas

    // Constructor que aplica color al cañón y carga su imagen
    public CanonShotgun(Color color) {
        this.color = color;
        this.image = GameEngine.getInstance().ApplyColor(GameEngine.getInstance().getImageCanonShotgun(), color);
    }

    // Dibuja el cañón en la posición (x, y) y con la rotación del tanque
    @Override
    public void draw(Graphics2D g, int x, int y, double tankAngle) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.translate(x, y); // Mueve al centro del tanque
        g2d.rotate(tankAngle); // Rota según el ángulo del tanque
        g2d.drawImage(image, 16, -image.getHeight()/2, null); // Dibuja el cañón desplazado hacia adelante
        g2d.dispose(); // Libera los recursos gráficos
    }

    // Devuelve la lista de balas disparadas
    @Override
    public List<IBullet> getBullets() {
        return bullets;
    }

    // Actualiza todas las balas y elimina las que deben desaparecer
    @Override
    public void updateBullets() {
        bullets.forEach(IBullet::update); // Actualiza cada bala
        bullets.removeIf(IBullet::shouldRemove); // Elimina las balas que ya deben desaparecer
    }

    // Dispara varias balas en forma de abanico si se permite por cooldown y cantidad
    @Override
    public void shoot(double x, double y, double angle, Maze maze, Tank owner) {
        long currentTime = System.currentTimeMillis(); // Tiempo actual
        // Verifica cooldown y cantidad de balas activas
        if (currentTime - lastShotTime >= shotCooldown && bullets.size() < maxBullets) {
            SoundController.getInstance().playSound("shot_Shotgun"); // Sonido de disparo de escopeta
            double offset = 25; // Distancia desde el tanque

            // Dispara 9 balas con ángulos ligeramente diferentes para simular el abanico
            for (int i = -4; i <= 4; i++) {
                double spreadAngle = angle + (i * 0.15); // Ajuste del ángulo
                double bx = x + Math.cos(spreadAngle) * offset; // Posición X de la bala
                double by = y + Math.sin(spreadAngle) * offset; // Posición Y de la bala
                bullets.add(new Bullet_Shotgun(bx, by, spreadAngle, maze, owner)); // Crea y agrega la bala
            }

            lastShotTime = currentTime; // Actualiza el tiempo del último disparo
        }
    }
}
