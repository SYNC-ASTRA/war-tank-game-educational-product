package com.syncastra.ui.views;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SoundManager;
import com.syncastra.core.GameSession;
import com.syncastra.core.GameWorld;
import com.syncastra.core.PatternEventLog;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.patterns.state.game.GameStateType;
import com.syncastra.ui.MainWindow;
import com.syncastra.ui.ScreenId;
import com.syncastra.ui.UiTheme;
import com.syncastra.ui.components.PatternInspectorPanel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Vista principal del combate en tiempo real.
 *
 * <p><b>Mejoras clave frente al antiguo {@code GamePanel}:</b>
 * <ul>
 *   <li>Bucle basado en {@code deltaSeconds} reales (independiente de los FPS).</li>
 *   <li>Detiene correctamente el {@link Timer} al salir de la pantalla (cero fugas de CPU).</li>
 *   <li>Usa {@code Set<Integer>} en lugar de {@code boolean[256]} para evitar desbordamientos de teclas.</li>
 *   <li>Integra HUD moderno, Pausa ({@code ESC}), Hitboxes ({@code F1}) e Inspector de Patrones ({@code F2}).</li>
 * </ul>
 */
public class GameViewPanel extends JPanel {

    private final MainWindow window;
    private final GameWorld world;
    private final PatternEventLog patternLog;
    private final Set<Integer> pressedKeys = ConcurrentHashMap.newKeySet();

    private final JLabel p1HudLabel;
    private final JLabel centerHudLabel;
    private final JLabel p2HudLabel;
    private final JPanel actionOverlayBar;
    private final JLabel overlayMessageLabel;
    private final JButton primaryActionButton;
    private final JButton secondaryActionButton;
    private final JButton menuActionButton;

    private final GameCanvas canvas;
    private final PatternInspectorPanel inspectorPanel;

    private Timer gameTimer;
    private long lastFrameNanos;
    private int hudRefreshCounter = 0;
    private boolean navigatedToResults = false;

    public GameViewPanel(MainWindow window, GameSession session, GameEventBus eventBus, PatternEventLog patternLog) {
        this.window = window;
        this.patternLog = patternLog;
        this.world = new GameWorld(session, eventBus);

        setLayout(new BorderLayout());
        setBackground(UiTheme.BG_DARK);

        // --- HUD Superior ---
        JPanel hudBar = new JPanel(new BorderLayout(12, 0));
        hudBar.setBackground(UiTheme.BG_CARD);
        hudBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));

        p1HudLabel = new JLabel("Jugador 1");
        p1HudLabel.setFont(UiTheme.FONT_BODY_BOLD);
        p1HudLabel.setForeground(UiTheme.ACCENT_SUCCESS);

        centerHudLabel = new JLabel("WAR TANK", SwingConstants.CENTER);
        centerHudLabel.setFont(UiTheme.FONT_SUBTITLE);
        centerHudLabel.setForeground(UiTheme.ACCENT_WARNING);

        JPanel rightHud = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightHud.setOpaque(false);
        p2HudLabel = new JLabel("Jugador 2");
        p2HudLabel.setFont(UiTheme.FONT_BODY_BOLD);
        p2HudLabel.setForeground(UiTheme.ACCENT_DANGER);

        JButton btnInspector = UiTheme.createButton("Patrones (F2)", UiTheme.BG_ELEVATED, UiTheme.ACCENT_PRIMARY, 128, 30);
        btnInspector.setFont(UiTheme.FONT_SMALL);
        btnInspector.setFocusable(false);
        btnInspector.addActionListener(e -> toggleInspector());

        JButton btnPause = UiTheme.createButton("Pausa (ESC)", UiTheme.BG_ELEVATED, UiTheme.TEXT_PRIMARY, 110, 30);
        btnPause.setFont(UiTheme.FONT_SMALL);
        btnPause.setFocusable(false);
        btnPause.addActionListener(e -> togglePause());

        rightHud.add(p2HudLabel);
        rightHud.add(btnInspector);
        rightHud.add(btnPause);

        hudBar.add(p1HudLabel, BorderLayout.WEST);
        hudBar.add(centerHudLabel, BorderLayout.CENTER);
        hudBar.add(rightHud, BorderLayout.EAST);
        add(hudBar, BorderLayout.NORTH);

        // --- Lienzo central + Inspector lateral F2 ---
        canvas = new GameCanvas();
        add(canvas, BorderLayout.CENTER);

        inspectorPanel = new PatternInspectorPanel(patternLog);
        inspectorPanel.setVisible(false);
        add(inspectorPanel, BorderLayout.EAST);

        // --- Barra inferior contextual (solo visible en PAUSA o FIN DE RONDA) ---
        actionOverlayBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 8));
        actionOverlayBar.setBackground(new Color(15, 23, 42));
        actionOverlayBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.ACCENT_PRIMARY));
        actionOverlayBar.setVisible(false);

        overlayMessageLabel = new JLabel("");
        overlayMessageLabel.setFont(UiTheme.FONT_SUBTITLE);
        overlayMessageLabel.setForeground(UiTheme.ACCENT_WARNING);

        primaryActionButton = UiTheme.createSuccessButton("Continuar");
        primaryActionButton.setPreferredSize(new Dimension(180, 36));
        primaryActionButton.setFocusable(false);

        secondaryActionButton = UiTheme.createPrimaryButton("Reiniciar Ronda");
        secondaryActionButton.setPreferredSize(new Dimension(160, 36));
        secondaryActionButton.setFocusable(false);

        menuActionButton = UiTheme.createDangerButton("Salir al Menú");
        menuActionButton.setPreferredSize(new Dimension(150, 36));
        menuActionButton.setFocusable(false);

        actionOverlayBar.add(overlayMessageLabel);
        actionOverlayBar.add(primaryActionButton);
        actionOverlayBar.add(secondaryActionButton);
        actionOverlayBar.add(menuActionButton);
        add(actionOverlayBar, BorderLayout.SOUTH);

        primaryActionButton.addActionListener(e -> handlePrimaryOverlayAction());
        secondaryActionButton.addActionListener(e -> {
            pressedKeys.clear();
            world.startRound();
            syncOverlayState();
            canvas.requestFocusInWindow();
        });
        menuActionButton.addActionListener(e -> {
            stopLoop();
            window.navigateTo(ScreenId.MAIN_MENU);
        });

        setupKeyboardHandling();
    }

    private void setupKeyboardHandling() {
        canvas.setFocusable(true);
        canvas.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                if (code == KeyEvent.VK_ESCAPE) {
                    togglePause();
                    return;
                }
                if (code == KeyEvent.VK_F1) {
                    world.toggleDebugMode();
                    canvas.repaint();
                    return;
                }
                if (code == KeyEvent.VK_F2) {
                    toggleInspector();
                    return;
                }
                if (code == KeyEvent.VK_ENTER && world.getStateMachine().getCurrentType() == GameStateType.ROUND_OVER) {
                    handlePrimaryOverlayAction();
                    return;
                }
                pressedKeys.add(code);
            }

            @Override
            public void keyReleased(KeyEvent e) {
                pressedKeys.remove(e.getKeyCode());
            }
        });
    }

    /**
     * Inicia una nueva partida y arranca el game loop.
     */
    public void startNewMatch() {
        stopLoop();
        pressedKeys.clear();
        patternLog.clear();
        navigatedToResults = false;
        SoundManager.getInstance().stopMusic();

        world.startNewMatch();
        syncOverlayState();
        refreshHud();

        lastFrameNanos = System.nanoTime();
        gameTimer = new Timer(16, e -> onTick());
        gameTimer.start();
        canvas.requestFocusInWindow();
    }

    /**
     * Detiene limpiamente el {@link Timer} para evitar fugas de recursos al cambiar de pantalla.
     */
    public void stopLoop() {
        if (gameTimer != null && gameTimer.isRunning()) {
            gameTimer.stop();
        }
        pressedKeys.clear();
        SoundManager.getInstance().stopAllMovementSounds();
    }

    private void onTick() {
        long now = System.nanoTime();
        double deltaSeconds = (now - lastFrameNanos) / 1_000_000_000.0;
        lastFrameNanos = now;

        world.update(deltaSeconds, pressedKeys);
        updatePlayerMovementAudio();
        canvas.repaint();

        GameStateType currentType = world.getStateMachine().getCurrentType();
        if (currentType == GameStateType.MATCH_OVER && !navigatedToResults) {
            navigatedToResults = true;
            stopLoop();
            window.showResults();
            return;
        }

        syncOverlayState();

        hudRefreshCounter++;
        if (hudRefreshCounter >= 5) {
            hudRefreshCounter = 0;
            refreshHud();
            if (inspectorPanel.isVisible()) {
                inspectorPanel.refresh(world);
            }
        }
    }

    private void updatePlayerMovementAudio() {
        if (world.getStateMachine().getCurrentType() != GameStateType.PLAYING) {
            SoundManager.getInstance().stopAllMovementSounds();
            return;
        }
        boolean p1Moving = false;
        boolean p2Moving = false;
        for (Tank tank : world.getTanks()) {
            if (!tank.isBot() && tank.isAlive()) {
                boolean moved = tank.consumeMovingAudioFlag();
                if (tank.getPlayerId() == 1) {
                    p1Moving = moved;
                } else if (tank.getPlayerId() == 2) {
                    p2Moving = moved;
                }
            }
        }
        SoundManager.getInstance().setPlayerMovementSound(1, p1Moving);
        SoundManager.getInstance().setPlayerMovementSound(2, p2Moving);
    }

    private void togglePause() {
        GameStateType type = world.getStateMachine().getCurrentType();
        if (type == GameStateType.PLAYING || type == GameStateType.PAUSED) {
            world.getStateMachine().togglePause();
            pressedKeys.clear();
            syncOverlayState();
            if (world.getStateMachine().getCurrentType() == GameStateType.PLAYING) {
                lastFrameNanos = System.nanoTime();
                canvas.requestFocusInWindow();
            }
            canvas.repaint();
        }
    }

    private void toggleInspector() {
        inspectorPanel.setVisible(!inspectorPanel.isVisible());
        if (inspectorPanel.isVisible()) {
            inspectorPanel.refresh(world);
        }
        revalidate();
        canvas.requestFocusInWindow();
    }

    private void handlePrimaryOverlayAction() {
        GameStateType type = world.getStateMachine().getCurrentType();
        if (type == GameStateType.PAUSED) {
            togglePause();
        } else if (type == GameStateType.ROUND_OVER) {
            pressedKeys.clear();
            world.nextRound();
            syncOverlayState();
            canvas.requestFocusInWindow();
        }
    }

    private void syncOverlayState() {
        GameStateType type = world.getStateMachine().getCurrentType();
        if (type == GameStateType.PAUSED) {
            overlayMessageLabel.setText("JUEGO EN PAUSA");
            primaryActionButton.setText("Reanudar (ESC)");
            secondaryActionButton.setVisible(true);
            actionOverlayBar.setVisible(true);
        } else if (type == GameStateType.ROUND_OVER) {
            overlayMessageLabel.setText(world.getSession().getLastRoundSummary());
            primaryActionButton.setText("Siguiente Ronda (ENTER)");
            secondaryActionButton.setVisible(false);
            actionOverlayBar.setVisible(true);
        } else {
            actionOverlayBar.setVisible(false);
        }
    }

    private void refreshHud() {
        GameSession s = world.getSession();
        List<Tank> tanks = world.getTanks();

        if (!tanks.isEmpty()) {
            Tank t1 = tanks.get(0);
            p1HudLabel.setText(String.format("%s: %d pts · %s (%d HP)",
                    t1.getName(), s.getPlayer1Score(),
                    t1.getWeaponStrategy().getDisplayName(),
                    t1.getBaseState().getCurrentHealth()));
        }

        if (world.getGameMode() != null) {
            String mapLabel = world.getMap() != null
                    ? String.format(" · Mapa #%02d (%s)", world.getMap().getMapNumber(), world.getMap().getTheme().getDisplayName())
                    : "";
            centerHudLabel.setText(world.getGameMode().getHudStatusText(world) + mapLabel);
        }

        com.syncastra.patterns.gamemode.GameModeType modeType = s.getConfig().getGameMode();
        if (modeType == com.syncastra.patterns.gamemode.GameModeType.PVP_CLASSIC
                || modeType == com.syncastra.patterns.gamemode.GameModeType.PVE_DUEL
                || modeType == com.syncastra.patterns.gamemode.GameModeType.KING_OF_THE_HILL) {
            if (tanks.size() >= 2) {
                Tank t2 = tanks.get(1);
                p2HudLabel.setText(String.format("%s: %d pts · %s (%d HP)",
                        t2.getName(), s.getPlayer2Score(),
                        t2.getWeaponStrategy().getDisplayName(),
                        t2.getBaseState().getCurrentHealth()));
            }
        } else if (modeType == com.syncastra.patterns.gamemode.GameModeType.TEAM_BATTLE
                || modeType == com.syncastra.patterns.gamemode.GameModeType.CAPTURE_THE_FLAG) {
            long redAlive = tanks.stream().filter(t -> t.getTeamId() == 1 && t.isAlive()).count();
            long blueAlive = tanks.stream().filter(t -> t.getTeamId() == 2 && t.isAlive()).count();
            p2HudLabel.setText("Rojo: " + redAlive + " vivos · Azul: " + blueAlive + " vivos");
        } else {
            long botsAlive = tanks.stream().filter(t -> t.isBot() && t.isAlive()).count();
            p2HudLabel.setText("Bots vivos: " + botsAlive);
        }
    }

    /**
     * Lienzo 2D escalado automáticamente que mantiene la relación de aspecto del laberinto.
     */
    private final class GameCanvas extends JPanel {

        GameCanvas() {
            setBackground(new Color(22, 28, 40));
            setDoubleBuffered(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (world.getMap() == null) {
                return;
            }
            Graphics2D g2d = (Graphics2D) g.create();
            // Renderizado bilineal + antialiasing: evita el serrucho/aliasing al reducir y rotar sprites 128x128
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            double mapW = world.getMap().getWidth();
            double mapH = world.getMap().getHeight();
            double scale = Math.min(getWidth() / mapW, getHeight() / mapH);
            double tx = (getWidth() - mapW * scale) / 2.0;
            double ty = (getHeight() - mapH * scale) / 2.0;

            g2d.translate(tx, ty);
            g2d.scale(scale, scale);

            world.render(g2d);
            g2d.dispose();

            // Contador gigante centrado mientras la barrera de inicio (5v5 o CTF) está cerrada
            double gateCountdown = world.getGameMode() != null ? world.getGameMode().getGateCountdownSeconds() : 0.0;
            if (gateCountdown > 0.0) {
                Graphics2D cd = (Graphics2D) g.create();
                int secs = (int) Math.ceil(gateCountdown);
                String text = "¡BATALLA EN " + secs + "!";
                cd.setFont(AssetManager.getInstance().getArcadeFont(34f));
                int sw = cd.getFontMetrics().stringWidth(text);
                int cx = (getWidth() - sw) / 2;
                int cy = getHeight() / 2;
                cd.setColor(new Color(15, 23, 42, 200));
                cd.fillRoundRect(cx - 24, cy - 44, sw + 48, 64, 16, 16);
                cd.setColor(UiTheme.ACCENT_WARNING);
                cd.drawString(text, cx, cy);
                cd.dispose();
            }

            // Velo semitransparente cuando está pausado o terminó la ronda
            GameStateType stateType = world.getStateMachine().getCurrentType();
            if (stateType == GameStateType.PAUSED || stateType == GameStateType.ROUND_OVER) {
                Graphics2D overlay = (Graphics2D) g.create();
                overlay.setColor(new Color(15, 23, 42, 145));
                overlay.fillRect(0, 0, getWidth(), getHeight());
                overlay.setFont(AssetManager.getInstance().getArcadeFont(28f));
                overlay.setColor(UiTheme.TEXT_PRIMARY);
                String banner = (stateType == GameStateType.PAUSED) ? "PAUSA" : world.getSession().getLastRoundSummary();
                int sw = overlay.getFontMetrics().stringWidth(banner);
                overlay.drawString(banner, (getWidth() - sw) / 2, getHeight() / 2);
                overlay.dispose();
            }
        }
    }
}
