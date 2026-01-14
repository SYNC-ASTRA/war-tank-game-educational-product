package com.syncastra.Clases.Strategy;

import com.syncastra.Clases.Composite.Maze;
import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Singleton.SoundController;
import com.syncastra.Clases.Tank;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class CanonRocket implements ICanon {
    private BufferedImage image; // Imagen del cañón tipo cohete
    private Color color; // Color del cañón
    private List<IBullet> bullets = new ArrayList<>(); // Lista de balas (cohetes) disparadas
    private Tank controllingTank; // Tanque que controla el cohete

    // Constructor que aplica el color al cañón y obtiene la imagen correspondiente
    public CanonRocket(Color color) {
        this.color = color;
        this.image = GameEngine.getInstance().ApplyColor(
                GameEngine.getInstance().getImageCanonRocket(),
                color
        );
    }

    // Dibuja el cañón en la posición y ángulo del tanque
    @Override
    public void draw(Graphics2D g, int x, int y, double tankAngle) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.translate(x, y); // Posiciona en el centro del tanque
        g2d.rotate(tankAngle); // Rota con el ángulo del tanque
        g2d.drawImage(image, 16, -image.getHeight()/2, null); // Dibuja el cañón con desplazamiento
        g2d.dispose(); // Libera recursos gráficos
    }

    // Devuelve la lista de cohetes activos
    @Override
    public List<IBullet> getBullets() {
        return bullets;
    }

    // Actualiza el estado de cada cohete y elimina los que deben desaparecer
    @Override
    public void updateBullets() {
        // Iteración segura eliminando elementos si es necesario
        for (int i = 0; i < bullets.size(); i++) {
            IBullet bullet = bullets.get(i);
            bullet.update(); // Actualiza la posición o comportamiento
            if (bullet.shouldRemove()) { // Si debe eliminarse, se remueve
                bullets.remove(i);
                i--; // Ajusta índice por la eliminación
            }
        }
    }

    // Dispara un cohete si no hay otro activo
    @Override
    public void shoot(double x, double y, double angle, Maze maze, Tank owner) {
        if (!isRocketActive()) { // Solo se permite un cohete activo
            SoundController.getInstance().playSound("shot_Rocket"); // Sonido de disparo
            double offset = 50; // Mayor distancia inicial del cohete
            double bx = x + Math.cos(angle) * offset; // Posición inicial en X
            double by = y + Math.sin(angle) * offset; // Posición inicial en Y
            bullets.add(new Bullet_Rocket(bx, by, angle, maze, owner)); // Crea y agrega el cohete
            this.controllingTank = owner; // Asigna el tanque que lo controla
        }
    }

    // Verifica si hay un cohete activo
    public boolean isRocketActive() {
        return !bullets.isEmpty();
    }

    // Permite controlar la dirección del cohete mientras esté en vuelo
    public void controlRocket(double angleChange) {
        for (IBullet bullet : bullets) {
            if (bullet instanceof Bullet_Rocket) {
                ((Bullet_Rocket) bullet).changeDirection(angleChange); // Cambia la dirección del cohete
            }
        }
    }
}
