package com.syncastra.Clases;

import com.syncastra.Clases.Composite.Maze;
import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Singleton.SoundController;
import com.syncastra.Clases.Strategy.IBullet;
import com.syncastra.GUI.EmpateScreen;
import com.syncastra.GUI.TankColorData;
import com.syncastra.GUI.WinnerScreen2;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

public class GamePanel extends JPanel {
    private Maze maze;
    private Tank tank1, tank2;
    private boolean[] keys = new boolean[256];
    private JButton restartButton;
    private JButton exitButton;
    private boolean gameOver = false;
    private boolean DEBUG_MODE = false;
    private ImageIcon[] explosionFrames;
    private int explosionIndex = 0;
    private boolean showExplosion = false;
    private Timer explosionTimer;
    private Point explosionPosition;

    // Resource Caching: Fuentes cargadas una sola vez
    private static final Font SCORE_FONT = new Font("Verdana", Font.BOLD, 20);
    private static final Font WINNER_FONT = new Font("Verdana", Font.BOLD, 15);

    // Cachear valores de transformación para evitar recalcular en cada frame
    private double cachedScale = 1.0;
    private double cachedTx = 0;
    private double cachedTy = 0;
    private int lastWidth = -1;
    private int lastHeight = -1;

    // Se cargan la animacion de explosiones
    private void loadExplosionFrames() {
        explosionFrames = new ImageIcon[28];
        explosionFrames[0] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion1.png"));
        explosionFrames[1] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion2.png"));
        explosionFrames[2] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion3.png"));
        explosionFrames[3] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion4.png"));
        explosionFrames[4] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion5.png"));
        explosionFrames[5] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion6.png"));
        explosionFrames[6] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion7.png"));
        explosionFrames[7] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion8.png"));
        explosionFrames[8] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion9.png"));
        explosionFrames[9] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion10.png"));
        explosionFrames[10] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion11.png"));
        explosionFrames[11] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion12.png"));
        explosionFrames[12] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion13.png"));
        explosionFrames[13] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion14.png"));
        explosionFrames[14] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion15.png"));
        explosionFrames[15] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion16.png"));
        explosionFrames[16] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion17.png"));
        explosionFrames[17] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion18.png"));
        explosionFrames[18] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion19.png"));
        explosionFrames[19] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion20.png"));
        explosionFrames[20] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion21.png"));
        explosionFrames[21] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion22.png"));
        explosionFrames[22] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion23.png"));
        explosionFrames[23] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion24.png"));
        explosionFrames[24] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion25.png"));
        explosionFrames[25] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion26.png"));
        explosionFrames[26] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion27.png"));
        explosionFrames[27] = new ImageIcon(getClass().getResource("/ResourcesClases/Explosion/Explosion28.png"));
    }

    // Inicia el juego con todo lo necesario
    public GamePanel() {
        SoundController.getInstance().stopBackgroundMusic();
        loadExplosionFrames();
        initializeGame();
        setupUI();

        setBackground(Color.white);
        setFocusable(true);
        requestFocusInWindow();

        // Habilitar renderizado acelerado por hardware
        setDoubleBuffered(true);
        setIgnoreRepaint(false);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                keys[e.getKeyCode()] = true;
                // Añade esto para toggle del debug mode
                if (e.getKeyCode() == KeyEvent.VK_F1) {
                    DEBUG_MODE = !DEBUG_MODE;
                    repaint(); // Forzar redibujado para ver cambios inmediatos
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                keys[e.getKeyCode()] = false;
            }
        });

        Timer timer = new Timer(16, e -> {
            update();
            repaint();
        });
        timer.start();
    }

    // Al iniciar el juego esto es lo primero que hará
    private void initializeGame() {
        //Se crea el laberinto
        maze = new Maze();

        //Se obtiene las posiciones Libres dentro del Laberinto
        Point p1 = maze.getRandomFreePosition();
        Point p2 = maze.getRandomFreePosition();

        GameEngine ge = GameEngine.getInstance();
        //Se crean los tanques, con sus colores y posiciones respectivas
        tank1 = new Tank(p1.x, p1.y, ge.getPlayer1BodyColor(), ge.getPlayer1CannonColor(), maze, ge.getPlayer1Name());
        tank2 = new Tank(p2.x, p2.y, ge.getPlayer2BodyColor(), ge.getPlayer2CannonColor(), maze, ge.getPlayer2Name());
    }

    //Se prepara la ventana de opciones
    private void setupUI() {
        setLayout(new OverlayLayout(this));

        // Se crean los botones de reiniciar y salir, pero no serán visibles hasta que la partida se termine
        // Asignamos lo que hará el boton de REINICIAR
        restartButton = new JButton("Reiniciar");
        restartButton.setVisible(false);
        restartButton.addActionListener(e -> {
            SoundController.getInstance().stopBackgroundMusic();
            if (tank1 != null && tank1.getMoveClip() != null) {
                tank1.getMoveClip().stop();
                tank1.getMoveClip().close();
            }
            if (tank2 != null && tank2.getMoveClip() != null) {
                tank2.getMoveClip().stop();
                tank2.getMoveClip().close();
            }
            initializeGame();
            gameOver = false;
            restartButton.setVisible(false);
            exitButton.setVisible(false);
            requestFocusInWindow();
        });

        // Asignamos lo que hará el boton de SALIR
        exitButton = new JButton("Salir");
        exitButton.setVisible(false);
        exitButton.addActionListener(e -> {
            // Cierra solo el GameFrame (no toda la app)
            SwingUtilities.getWindowAncestor(GamePanel.this).dispose();

            SoundController.getInstance().stopBackgroundMusic();
            // Abre GameOverScreen dependiendo del evento (EMPATE/GANADOR)
            GameEngine ge = GameEngine.getInstance();
            if (ge.getPlayer1Score()>ge.getPlayer2Score()){
                String NameWinner = ge.getPlayer1Name();
                int PointsWinner = ge.getPlayer1Score();
                TankColorData.NameWinner = NameWinner;
                TankColorData.PointsWinner = PointsWinner;
                WinnerScreen2 obj = new WinnerScreen2();
                obj.setVisible(true);
            } else if (ge.getPlayer2Score()>ge.getPlayer1Score()) {
                String NameWinner = ge.getPlayer2Name();
                int PointsWinner = ge.getPlayer2Score();
                TankColorData.NameWinner = NameWinner;
                TankColorData.PointsWinner = PointsWinner;
                WinnerScreen2 obj = new WinnerScreen2();
                obj.setVisible(true);
            } else{
                EmpateScreen obj = new EmpateScreen();
                obj.setVisible(true);
            }
        });
        add(restartButton);
        add(exitButton);
    }

    private void update() {
        if (!gameOver) {
            List<Tank> allTanks = Arrays.asList(tank1, tank2);

            // Declaramos los movimientos del Tanque 1
            if (tank1.isLive()) {
                tank1.update(
                        keys[KeyEvent.VK_A],
                        keys[KeyEvent.VK_D],
                        keys[KeyEvent.VK_W],
                        keys[KeyEvent.VK_S],
                        keys[KeyEvent.VK_Q],
                        allTanks
                );
            }

            // Declaramos los movimientos del Tanque 2
            if (tank2.isLive()) {
                tank2.update(
                        keys[KeyEvent.VK_LEFT],
                        keys[KeyEvent.VK_RIGHT],
                        keys[KeyEvent.VK_UP],
                        keys[KeyEvent.VK_DOWN],
                        keys[KeyEvent.VK_M],
                        allTanks
                );
            }

            // Verificar colisiones de balas
            checkBulletCollisions(tank1, tank2);
            checkBulletCollisions(tank2, tank1);

            //El laberinto genera habilidades y verifica si uno de los tanques tiene una habilidad
            maze.upgradeSkills();
            maze.CheckCollisionsSkills(tank1, tank2);

            //Verifica si uno de los tanques ya no tiene vida
            if (!tank1.isLive() || !tank2.isLive()) {
                GameEngine ge = GameEngine.getInstance();

                if (!tank1.isLive() && tank2.isLive()) {
                    ge.addPointToPlayer2();
                } else if (!tank2.isLive() && tank1.isLive()) {
                    ge.addPointToPlayer1();
                }

                // Forzar detención de sonidos de movimiento
                if (tank1.getMoveClip() != null) tank1.getMoveClip().stop();
                if (tank2.getMoveClip() != null) tank2.getMoveClip().stop();

                // Determinar la posición de la explosión
                explosionPosition = !tank1.isLive() ? new Point((int)tank1.getX(), (int)tank1.getY()) : new Point((int)tank2.getX(), (int)tank2.getY());

                // Iniciar la animación
                explosionIndex = 0;
                showExplosion = true;
                gameOver = true;

                // Cuando termina la animacion aparecen los botones finales del juego
                explosionTimer = new Timer(50, evt -> {
                    explosionIndex++;
                    if (explosionIndex >= explosionFrames.length) {
                        explosionTimer.stop();
                        showExplosion = false;
                        SoundController.getInstance().playBackgroundMusic();
                        restartButton.setVisible(true);
                        exitButton.setVisible(true);
                    }
                    repaint();
                });
                explosionTimer.start();
            }
        }
    }

    // Lógica del disparo de un tanque al impactar
    private void checkBulletCollisions(Tank shooter, Tank target) {
        // Usamos un Iterator para evitar ConcurrentModificationException
        Iterator<IBullet> bulletIterator = shooter.getCanon().getBullets().iterator();

        while (bulletIterator.hasNext()) {
            IBullet bullet = bulletIterator.next();

            boolean hasCollided = false;

            // Colisión con el tanque objetivo
            if (bullet.collidesWith(target)) {
                target.getDamage(bullet.getDamage());
                hasCollided = true;
            }

            // Colisión con el tanque que disparó (rebote)
            if (bullet.collidesWith(shooter)) {
                shooter.getDamage(bullet.getDamage());
                hasCollided = true;
            }

            // Si colisionó con alguien, se elimina la bala
            if (hasCollided) {
                bulletIterator.remove();
            }
        }
    }

    //Lógica de la Interfaz Gráfica de Usuario
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();

        // Activar renderizado de calidad optimizado
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // --- 1. Bloque blanco superior (fondo para los puntajes) ---
        int scorePanelHeight = 50; // Altura fija del bloque
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, getWidth(), scorePanelHeight); // Bloque de ancho completo

        // --- 2. Texto de los jugadores (Arial, centrado en el bloque) ---
        GameEngine ge = GameEngine.getInstance();
        g2d.setFont(SCORE_FONT); // Usar fuente cacheada
        g2d.setColor(Color.orange);

        // Margen horizontal para los textos
        int margin = 160;

        // Jugador 1 (alineado a la izquierda)
        String player1Text = ge.getPlayer1Name() + ": " + ge.getPlayer1Score();
        g2d.drawString(player1Text, margin, 45); //desde el borde superior

        // Jugador 2 (alineado a la derecha)
        String player2Text = ge.getPlayer2Name() + ": " + ge.getPlayer2Score();
        int player2TextWidth = g2d.getFontMetrics().stringWidth(player2Text);
        g2d.drawString(player2Text, getWidth() - player2TextWidth - margin, 45);

        // --- 3. Área de juego (debajo del bloque blanco) ---
        int gameAreaY = scorePanelHeight; // Empieza después del bloque de puntajes
        int gameAreaHeight = getHeight() - scorePanelHeight;

        // Cachear escala y transformaciones si el tamaño de ventana no cambió
        if (lastWidth != getWidth() || lastHeight != getHeight()) {
            double scaleX = getWidth() / (double) maze.getWidth();
            double scaleY = gameAreaHeight / (double) maze.getHigh();
            cachedScale = Math.min(scaleX, scaleY);
            cachedTx = (getWidth() - maze.getWidth() * cachedScale) / 2;
            cachedTy = gameAreaY + (gameAreaHeight - maze.getHigh() * cachedScale) / 2;
            lastWidth = getWidth();
            lastHeight = getHeight();
        }

        g2d.translate(cachedTx, cachedTy);
        g2d.scale(cachedScale, cachedScale);

        // Dibujar laberinto y tanques
        maze.draw(g2d);
        maze.drawSkills(g2d);
        tank1.draw(g2d);
        tank2.draw(g2d);

        if (showExplosion && explosionPosition != null && explosionIndex < explosionFrames.length) {
            Image img = explosionFrames[explosionIndex].getImage();

            // Escalar la posición al sistema del laberinto
            double scaledX = explosionPosition.x;
            double scaledY = explosionPosition.y;

            int imgWidth = img.getWidth(null);
            int imgHeight = img.getHeight(null);

            g2d.drawImage(
                    img,
                    (int)(scaledX - imgWidth / 2.0),
                    (int)(scaledY - imgHeight / 2.0),
                    null
            );
        }

        // --- 4. Modo debug (si está activo) ---
        if (DEBUG_MODE) {
            tank1.drawDebug(g2d);
            tank2.drawDebug(g2d);
        }

        g2d.dispose();

        // --- 5. Mensaje de "Ganador" (centrado en el área de juego) ---
        if (!tank1.isLive() || !tank2.isLive()) {
            drawCenteredString(
                    (Graphics2D) g,
                    !tank1.isLive() ? "¡Jugador "+ ge.getPlayer2Name()+" Gana!" : "¡Jugador " +ge.getPlayer1Name()+ " Gana!",
                    new Rectangle(0, scorePanelHeight, getWidth(), gameAreaHeight)
            );
        }

        // --- 6. Posicionar botones de reinicio/salida ---
        if (gameOver) {
            int buttonY = getHeight() / 2 + 60;
            restartButton.setBounds(getWidth() / 2 - 100, buttonY, 90, 30);
            exitButton.setBounds(getWidth() / 2 + 10, buttonY, 90, 30);
        }
    }

    //Personalizar la ventana después de que se acaba la partida
    private void drawCenteredString(Graphics2D g, String text, Rectangle rect) {
        // Diseñar Texto en la ventana del juego terminado
        g.setFont(WINNER_FONT); // Usar fuente cacheada

        // Se posiciona los mensajes en el centro de la ventana
        FontMetrics metrics = g.getFontMetrics(WINNER_FONT);
        int x = rect.x + (rect.width - metrics.stringWidth(text)) / 2;
        int y = rect.y - 10 + ((rect.height - metrics.getHeight()) / 2) + metrics.getAscent();

        // Se le agrega un color al mensaje y se le ubica en el centro
        g.setColor(Color.ORANGE);
        g.drawString(text, x, y);
    }
}
