package com.syncastra.ui.views;

import com.syncastra.assets.AssetManager;
import com.syncastra.core.GameSession;
import com.syncastra.patterns.gamemode.GameModeType;
import com.syncastra.ui.MainWindow;
import com.syncastra.ui.ScreenId;
import com.syncastra.ui.UiTheme;
import com.syncastra.ui.components.TankPreviewCanvas;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;

/**
 * Pantalla principal moderna de <b>WarTankGame Educational</b>.
 */
public class MainMenuPanel extends JPanel {

    public MainMenuPanel(MainWindow window, GameSession session) {
        setLayout(new GridBagLayout());
        setBackground(UiTheme.BG_DARK);

        JPanel container = UiTheme.createCard(new BorderLayout(0, 22), 34);
        container.setPreferredSize(new java.awt.Dimension(640, 560));

        // Encabezado con título arcade y vitrina de los nuevos sprites pixel-art
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel title = new JLabel("WAR TANK", SwingConstants.CENTER);
        title.setFont(AssetManager.getInstance().getArcadeFont(42f));
        title.setForeground(UiTheme.ACCENT_PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("SYNC-ASTRA · Proyecto Educativo de Java y Patrones de Diseño", SwingConstants.CENTER);
        subtitle.setFont(UiTheme.FONT_BODY);
        subtitle.setForeground(UiTheme.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel showcase = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 6));
        showcase.setOpaque(false);

        TankPreviewCanvas leftTank = new TankPreviewCanvas(110, 110);
        leftTank.setColors(new Color(56, 189, 108), new Color(250, 204, 21));
        leftTank.setPreviewVariant(false, AssetManager.CANNON_LASER);
        leftTank.setPreviewAngle(-Math.PI / 6.0);

        TankPreviewCanvas centerTank = new TankPreviewCanvas(124, 124);
        centerTank.setColors(new Color(56, 189, 248), new Color(245, 158, 11));
        centerTank.setPreviewVariant(true, AssetManager.SHEET_CANNON_ROCKET);
        centerTank.setPreviewAngle(-Math.PI / 2.0);

        TankPreviewCanvas rightTank = new TankPreviewCanvas(110, 110);
        rightTank.setColors(new Color(239, 68, 68), new Color(251, 146, 60));
        rightTank.setPreviewVariant(false, AssetManager.SHEET_CANNON_MINE);
        rightTank.setPreviewAngle(-5.0 * Math.PI / 6.0);

        showcase.add(leftTank);
        showcase.add(centerTank);
        showcase.add(rightTank);

        header.add(title);
        header.add(Box.createVerticalStrut(6));
        header.add(subtitle);
        header.add(Box.createVerticalStrut(14));
        header.add(showcase);
        container.add(header, BorderLayout.NORTH);

        // Botones de navegación principal
        JPanel buttons = new JPanel();
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS));
        buttons.setOpaque(false);

        JButton btnPlay = UiTheme.createSuccessButton("Configurar Partida (PvP / PvE / Modos)");
        JButton btnQuickBot = UiTheme.createPrimaryButton("Duelo Rápido vs IA");
        JButton btnSurvival = UiTheme.createButton("Modo Supervivencia (Oleadas)", UiTheme.ACCENT_WARNING, new Color(15, 23, 42), 260, 40);
        JButton btnSettings = UiTheme.createSecondaryButton("Ajustes de Audio y Controles");
        JButton btnPatterns = UiTheme.createSecondaryButton("Mapa Educativo de Patrones");
        JButton btnCredits = UiTheme.createSecondaryButton("Créditos SYNC-ASTRA");
        JButton btnExit = UiTheme.createDangerButton("Salir");

        JButton[] allButtons = {btnPlay, btnQuickBot, btnSurvival, btnSettings, btnPatterns, btnCredits, btnExit};
        for (JButton b : allButtons) {
            b.setAlignmentX(Component.CENTER_ALIGNMENT);
            b.setMaximumSize(new java.awt.Dimension(340, 42));
            buttons.add(b);
            buttons.add(Box.createVerticalStrut(8));
        }

        btnPlay.addActionListener(e -> window.navigateTo(ScreenId.MATCH_SETUP));
        btnQuickBot.addActionListener(e -> {
            session.getConfig().setGameMode(GameModeType.PVE_DUEL);
            session.getConfig().setMapNumber(0);
            window.startMatch();
        });
        btnSurvival.addActionListener(e -> {
            session.getConfig().setGameMode(GameModeType.SURVIVAL);
            session.getConfig().setMapNumber(0);
            window.startMatch();
        });
        btnSettings.addActionListener(e -> window.navigateTo(ScreenId.SETTINGS));
        btnPatterns.addActionListener(e -> showPatternsGuideDialog());
        btnCredits.addActionListener(e -> showCreditsDialog());
        btnExit.addActionListener(e -> System.exit(0));

        container.add(buttons, BorderLayout.CENTER);

        JLabel footer = new JLabel("Atajos en combate: ESC = Pausa · F1 = Hitboxes · F2 = Inspector de Patrones en vivo", SwingConstants.CENTER);
        footer.setFont(UiTheme.FONT_SMALL);
        footer.setForeground(UiTheme.TEXT_SECONDARY);
        footer.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        container.add(footer, BorderLayout.SOUTH);

        add(container);
    }

    private void showPatternsGuideDialog() {
        String html = """
                <html><body style='width: 470px; font-family: SansSerif;'>
                <h2 style='color:#38BDF8;'>Patrones de Diseño en WarTankGame</h2>
                <ul>
                  <li><b>State:</b> <code>GameStateMachine</code> (Menú/Jugando/Pausa/Fin) y <code>TankBaseState</code> (Normal vs Blindada).</li>
                  <li><b>Strategy:</b> <code>WeaponStrategy</code> (Estándar, Escopeta, Láser, Cohete, Minas), <code>TankAiStrategy</code> y <code>GameMode</code>.</li>
                  <li><b>Factory Method:</b> <code>WeightedSkillFactory</code>, <code>EnemyFactory</code> y <code>GameModeFactory</code>.</li>
                  <li><b>Observer:</b> <code>GameEventBus</code>, <code>AudioEventObserver</code> y <code>PatternEventLog</code> (F2 en vivo).</li>
                  <li><b>Composite:</b> <code>MapGroup</code>, <code>ImageMazeLayer</code>, <code>DestructibleWallElement</code> y <code>ControlZoneElement</code>.</li>
                  <li><b>Builder:</b> <code>TankBuilder</code> para ensamblar tanques humanos y bots.</li>
                  <li><b>Command:</b> <code>MoveCommand</code>, <code>RotateCommand</code>, <code>FireCommand</code> (teclado e IA unificados).</li>
                  <li><b>Flyweight + Singleton:</b> <code>AssetManager</code> comparte sprites y cachés recoloreados en memoria.</li>
                </ul>
                <p>Pulsa <b>F2</b> durante cualquier partida para ver cada patrón activarse en tiempo real.</p>
                </body></html>
                """;
        JOptionPane.showMessageDialog(this, html, "Arquitectura Educativa · Patrones", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showCreditsDialog() {
        JOptionPane.showMessageDialog(
                this,
                """
                        Equipo SYNC-ASTRA · WarTankGame Educational (GPLv3)

                        Colaboradores:
                        - Italo Vasquez
                        - Victor Chung
                        - Gabriela Espinoza
                        - Noemi Cusquisiban
                        - Omar Aquino
                        - Renzo Sandoval

                        ¡Haz un fork y contribuye en GitHub!
                        """,
                "Créditos del Proyecto",
                JOptionPane.INFORMATION_MESSAGE
        );
    }
}
