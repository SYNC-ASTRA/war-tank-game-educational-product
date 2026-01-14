package com.syncastra.Clases;

import com.syncastra.Clases.Bridge.ISkill;
import com.syncastra.Clases.Bridge.SkillBase;
import com.syncastra.Clases.Bridge.SkillCanon;
import com.syncastra.Clases.Composite.Maze;
import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Singleton.SoundController;
import com.syncastra.Clases.State.Base_Default;
import com.syncastra.Clases.State.Base_Protect;
import com.syncastra.Clases.State.IBase;
import com.syncastra.Clases.Strategy.CanonDefault;
import com.syncastra.Clases.Strategy.CanonRocket;
import com.syncastra.Clases.Strategy.ICanon;
import javax.sound.sampled.Clip;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;

public class Tank {
    private double x, y;
    private double angle;
    private double speedRotation = 0.1; // Aumentado de 0.07 a 0.1 para rotación más rápida
    private double SpeedMove = 4; // Aumentado de 3 a 4 para movimiento más fluido
    private double resistance = 1.0;
    private IBase base;
    private ICanon canon;
    private boolean isLive = true;
    private Color colorBase;
    private Color colorCanon;
    private Maze maze;
    private BufferedImage imageBaseNow;
    private Clip moveClip;
    private String playerName;

    // Cada Tanque tiene una posicion en el mapa y sus colores correspondientes
    public Tank(double x, double y, Color colorBase, Color colorCanon, Maze maze, String playerName) {
        this.x = x;
        this.y = y;
        this.colorBase = colorBase;
        this.colorCanon = colorCanon;
        this.maze = maze;
        this.playerName = playerName;
        this.base = new Base_Default(colorBase);
        this.canon = new CanonDefault(colorCanon);
        this.base.manageState(this);
        this.moveClip = SoundController.getInstance().createIndependentClip(MOVE_SOUND_KEY);
        updateImage();
    }

    // Actualiza la imagen del tanque con habilidades de base
    private void updateImage() {
        GameEngine ge = GameEngine.getInstance();
        imageBaseNow = base instanceof Base_Protect ?
                ge.getImageBaseProtected() : ge.getImageBaseDefault();
        imageBaseNow = GameEngine.getInstance().ApplyColor(imageBaseNow, getColorBase());
    }

    // Cambia el estado del tanque con la nueva base
    public void changeState(IBase newState) {
        this.base = newState;
        this.base.manageState(this);
        updateImage(); // Actualizar la imagen cuando cambia el estado
    }

    // Aplica las habilidades de Cañones en el tanque
    public void applySkills(ISkill skill) {
        try {
            if (skill == null) {
                System.err.println("Intento de aplicar skill nula");
                return;
            }

            // Aplicar la habilidad (polimorfismo en acción)
            skill.apply(this);

            // Reproducir sonido basado en el tipo de habilidad
            playSkillSound(skill);

        } catch (Exception e) {
            System.err.println("Error al aplicar skill: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Dependiendo que tipo de habilidad es agarrado por el tanque tiene su sonido
    private void playSkillSound(ISkill skill) {
        // Mapeo de tipos de skill a sonidos
        if (skill instanceof SkillBase) {
            SoundController.getInstance().playSound("skill_Base");
        } else if (skill instanceof SkillCanon) {
            SoundController.getInstance().playSound("skill_Canon");
        }
    }

    private boolean wasMoving = false;
    private static final String MOVE_SOUND_KEY = "move_Tank";

    // Actualiza los eventos del tanque en todo momento
    public void update(boolean left, boolean right, boolean forward, boolean back, boolean shot, List<Tank> allTanks) {
        if (!isLive) return;

        boolean isMoving = forward || back || left || right;

        // Control del sonido de movimiento
        handleMovementSound(isMoving);

        // Control del cohete (prioritario)
        if (canon instanceof CanonRocket && !canon.getBullets().isEmpty()) {
            double angleChange = 0;
            if (left) angleChange = -0.1;
            if (right) angleChange = 0.1;

            ((CanonRocket) canon).controlRocket(angleChange);
        }

        if (left) angle -= speedRotation;
        if (right) angle += speedRotation;

        if (forward || back) {
            double stepMovement = SpeedMove * (forward ? 1 : -1);
            double newX = x + Math.cos(angle) * stepMovement;
            double newY = y + Math.sin(angle) * stepMovement;

            if (canMoveTo(newX, newY, allTanks)) {
                x = newX;
                y = newY;
            }
        }

        // Dispara la bala desde el tanque
        if (shot) {
            canon.shoot(x, y, angle, maze, this);
        }

        canon.updateBullets();
    }

    // Se aplica el sonido cuando el tanque esta en movimiento
    private void handleMovementSound(boolean isCurrentlyMoving) {
        if (!isLive || moveClip == null) return; // Evita reproducir si está muerto o clip nulo

        if (isCurrentlyMoving) {
            if (!wasMoving) {
                moveClip.setFramePosition(0);
                moveClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        } else {
            if (wasMoving && moveClip.isRunning()) {
                moveClip.stop();
            }
        }
        wasMoving = isCurrentlyMoving;
    }


    // Método auxiliar para colisión con muros
    private boolean willCollideWithWalls(double newX, double newY) {
        double radius = 20;
        int checkPoints = 8; // Reducido de 12 a 8 para mejorar rendimiento

        for (int i = 0; i < checkPoints; i++) {
            double checkAngle = 2 * Math.PI * i / checkPoints;
            double checkX = newX + radius * Math.cos(checkAngle);
            double checkY = newY + radius * Math.sin(checkAngle);

            if (maze.isWall(checkX, checkY)) {
                return true;
            }
        }

        return maze.isWall(newX, newY);
    }

    // Detecta todas las colisiones que pueden haber en el juego
    private boolean canMoveTo(double newX, double newY, List<Tank> allTanks) {
        double radius = 20;
        int steps = 3; // Reducido de 8 a 3 para mejorar rendimiento

        // Verificar colisión con muros
        for (int i = 1; i <= steps; i++) {
            double intermediateX = x + (newX - x) * i / steps;
            double intermediateY = y + (newY - y) * i / steps;

            if (willCollideWithWalls(intermediateX, intermediateY)) {
                return false;
            }
        }

        // Verificar colisión con otros tanques
        Rectangle newBounds = new Rectangle((int)(newX - radius), (int)(newY - radius),
                (int)(radius * 2), (int)(radius * 2));

        for (Tank other : allTanks) {
            if (other != this && other.isLive()) {
                Rectangle otherBounds = new Rectangle((int)(other.x - radius),
                        (int)(other.y - radius),
                        (int)(radius * 2), (int)(radius * 2));
                if (newBounds.intersects(otherBounds)) {
                    return false;
                }
            }
        }

        return true;
    }

    // Logica cuando el tanque recibe daño
    public void getDamage(int dano) {
        base.takeDamage(dano, this);
        if (base.getCurrentHealth() <= 0) {
            isLive = false;

            // Sonido de explosión
            SoundController.getInstance().playSound("explosion");

            // Detener solo el sonido de movimiento de ESTE tanque
            if (moveClip != null) {
                moveClip.stop();
                moveClip.close(); // Detener y liberar recursos
                moveClip = null;  // Prevenir que vuelva a usarse
            }

        } else {
            // Sonido de daño recibido
            SoundController.getInstance().playSound("damage");
        }
    }

    // Dibuaj el tanque con todos los estados que tenga en ese momento
    public void draw(Graphics2D g) {
        if (!isLive) return;

        Graphics2D g2d = (Graphics2D) g.create();
        g2d.translate(x, y);
        g2d.rotate(angle); // Rotación aplicada a ambos

        // Dibujar base
        g2d.drawImage(imageBaseNow, -imageBaseNow.getWidth()/2,
                -imageBaseNow.getHeight()/2, null);

        // Dibujar cañón (posición relativa fija)
        canon.draw(g2d, imageBaseNow.getWidth()/256 - 32, 0, 0);

        g2d.dispose();

        // Dibujar balas
        canon.getBullets().forEach(b -> b.draw(g));

        // Dibujar barra de salud (delegado a la base)
        base.drawHealthBar(g, x, y, playerName);
    }

    // Modo de jeugo en el que se observa las areas que conforma cada tanque
    public void drawDebug(Graphics2D g) {
        if (!isLive) return;

        // Dibujar círculo de colisión del cuerpo
        g.setColor(new Color(255, 0, 0, 150)); // Rojo semitransparente
        g.drawOval((int)(x - 25), (int)(y - 25), 50, 50);

        // Dibujar rectángulo de colisión del cañón
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.translate(x, y);
        g2d.rotate(angle);
        g2d.setColor(new Color(0, 255, 0, 150)); // Verde semitransparente
        g2d.drawRect(15, -5, 15, 10);
        g2d.dispose();

        // Dibujar punto central para referencia
        g.setColor(Color.BLUE);
        g.fillOval((int)x - 2, (int)y - 2, 4, 4);
    }

    // Getters y setters
    public boolean isLive() { return isLive; }
    public ICanon getCanon() { return canon; }
    public void setCanon(ICanon newCanon) {
        this.canon = newCanon;
        updateImage(); // Actualizar apariencia si es necesario
    }
    public Clip getMoveClip() {
        return moveClip;
    }
    public Color getColorBase() { return colorBase; }
    public Color getColorCanon() { return colorCanon; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getAngle(){
        return angle;
    };
    public String getPlayerName() { return playerName; }
    public void setVelocidad(double speed) { this.SpeedMove = speed; }
    public void setResistencia(double resistance) { this.resistance = resistance; }

}