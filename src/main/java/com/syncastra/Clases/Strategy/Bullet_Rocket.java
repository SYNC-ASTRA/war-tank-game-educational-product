package com.syncastra.Clases.Strategy;

import com.syncastra.Clases.Composite.Maze;
import com.syncastra.Clases.Tank;
import java.awt.*;
import java.awt.image.BufferedImage;

// Clase que representa una bala tipo cohete (rocket) que implementa la interfaz IBullet
public class Bullet_Rocket implements IBullet {
    private double x, y; // Posición actual del cohete
    private double dx, dy; // Dirección del movimiento (delta X y Y)
    private final double BASE_SPEED = 3.0; // Velocidad base del cohete
    private double currentSpeed = BASE_SPEED; // Velocidad actual (puede variar si se implementa aceleración)

    private Maze maze; // Referencia al laberinto para detectar colisiones
    private long creationTime; // Tiempo en que se creó el cohete
    private static final long LIFETIME = 7000; // Tiempo de vida del cohete en milisegundos
    private Tank owner; // Tanque que disparó este cohete
    private BufferedImage image; // Imagen que representa gráficamente al cohete
    private int damage = 150; // Daño que inflige el cohete al impactar
    private double angle; // Ángulo de disparo del cohete
    private int width = 20; // Ancho visual del cohete
    private int height = 10; // Alto visual del cohete

    private double activationDistance = 50; // Distancia mínima para activar colisión con el tanque dueño
    private boolean hasTraveledMinDistance = false; // Flag que indica si ya recorrió la distancia mínima

    // Constructor que inicializa el cohete con posición, ángulo, laberinto y tanque dueño
    public Bullet_Rocket(double x, double y, double angle, Maze maze, Tank owner) {
        this.x = x;
        this.y = y;
        this.angle = angle;
        this.maze = maze;
        this.owner = owner;
        this.creationTime = System.currentTimeMillis(); // Se registra el momento de creación
        updateVelocity(); // Calcula los componentes dx y dy según el ángulo y velocidad
        this.image = createRocketImage(owner.getColorCanon()); // Genera la imagen del cohete con el color del cañón
    }

    // Crea la imagen visual del cohete con detalles (cuerpo, punta, aletas, llama)
    private BufferedImage createRocketImage(Color color) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = img.createGraphics();

        // Cuerpo del cohete (rectángulo principal)
        g2d.setColor(color);
        g2d.fillRect(0, height / 4, width - 5, height / 2);

        // Punta del cohete (triángulo frontal)
        int[] xPoints = {width - 5, width, width - 5};
        int[] yPoints = {height / 2, height / 2, 0};
        g2d.fillPolygon(xPoints, yPoints, 3);

        // Aletas traseras
        g2d.fillRect(0, 0, 5, height);

        // Llama del cohete (efecto de fuego)
        g2d.setColor(Color.RED);
        g2d.fillRect(0, height / 3, 5, height / 3);
        g2d.setColor(Color.YELLOW);
        g2d.fillRect(1, height / 3 + 1, 3, height / 3 - 2);

        g2d.dispose(); // Liberar recursos
        return img; // Retorna la imagen del cohete lista para dibujar
    }

    // Actualiza dx y dy según el ángulo y la velocidad actual
    private void updateVelocity() {
        this.dx = Math.cos(angle) * currentSpeed;
        this.dy = Math.sin(angle) * currentSpeed;
    }

    // Permite cambiar la dirección del cohete dinámicamente (puede ser usado para guiado)
    public void changeDirection(double angleChange) {
        this.angle += angleChange; // Se ajusta el ángulo
        updateVelocity(); // Se recalcula la dirección
    }

    // Actualiza la posición y comportamiento del cohete en cada frame
    @Override
    public void update() {
        // Movimiento automático
        x += dx;
        y += dy;

        // Si choca con una pared, se marca para eliminar inmediatamente
        if (maze.isWall(x, y)) {
            creationTime = System.currentTimeMillis() - LIFETIME;
        }

        // Verificar si ya recorrió suficiente distancia para dañar a su propio tanque
        if (!hasTraveledMinDistance) {
            double distance = Math.sqrt(Math.pow(x - owner.getX(), 2) +
                    Math.pow(y - owner.getY(), 2));
            hasTraveledMinDistance = distance > activationDistance;
        }
    }

    // Dibuja el cohete rotado y centrado en su posición actual
    @Override
    public void draw(Graphics2D g) {
        Graphics2D g2d = (Graphics2D) g.create(); // Crear copia del contexto gráfico
        g2d.translate(x, y); // Mover al centro del cohete
        g2d.rotate(angle); // Aplicar rotación
        g2d.drawImage(image, -width / 2, -height / 2, null); // Dibujar imagen centrada
        g2d.dispose(); // Liberar contexto gráfico auxiliar
    }

    // Verifica si el cohete debe eliminarse por tiempo de vida
    @Override
    public boolean shouldRemove() {
        return System.currentTimeMillis() - creationTime > LIFETIME;
    }

    // Verifica si colisiona con un tanque
    @Override
    public boolean collidesWith(Tank tank) {
        if (tank == null || !tank.isLive()) {
            return false; // Si está destruido o nulo, no hay colisión
        }

        // Si el tanque es el dueño y aún no recorrió la distancia mínima, ignorar colisión
        if (tank == owner && !hasTraveledMinDistance) {
            return false;
        }

        // Convertir posición del cohete al sistema de coordenadas local del tanque
        double tx = x - tank.getX();
        double ty = y - tank.getY();

        // Aplicar rotación inversa para alinearlo con el eje del tanque
        double cos = Math.cos(-tank.getAngle());
        double sin = Math.sin(-tank.getAngle());
        double rotatedX = tx * cos - ty * sin;
        double rotatedY = tx * sin + ty * cos;

        // Colisión con el cuerpo del tanque (círculo)
        double bodyRadius = 20;
        if (Math.sqrt(rotatedX * rotatedX + rotatedY * rotatedY) <= bodyRadius) {
            return true;
        }

        // Colisión con el cañón del tanque (rectángulo)
        double canonLength = 30;
        double canonWidth = 10;
        double canonX = 15;

        if (rotatedX >= canonX && rotatedX <= canonX + canonLength &&
                Math.abs(rotatedY) <= canonWidth / 2) {
            return true;
        }

        return false; // No colisionó con ninguna parte del tanque
    }

    // Devuelve el daño que inflige el cohete
    @Override
    public int getDamage() {
        return damage;
    }
}
