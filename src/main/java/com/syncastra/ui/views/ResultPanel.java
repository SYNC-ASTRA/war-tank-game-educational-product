package com.syncastra.ui.views;

import com.syncastra.assets.AssetManager;
import com.syncastra.core.GameSession;
import com.syncastra.patterns.gamemode.GameModeType;
import com.syncastra.ui.MainWindow;
import com.syncastra.ui.ScreenId;
import com.syncastra.ui.UiTheme;
import com.syncastra.ui.components.TankPreviewCanvas;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;

/**
 * Pantalla unificada de resultados finales (Victoria, Empate o Fin de Supervivencia).
 *
 * <p>Reemplaza {@code WinnerScreen2} y {@code EmpateScreen} eliminando código duplicado.
 */
public class ResultPanel extends JPanel {

    private final GameSession session;
    private final JLabel headlineLabel;
    private final JLabel winnerLabel;
    private final JLabel statsLabel;
    private final TankPreviewCanvas winnerTankPreview;

    public ResultPanel(MainWindow window, GameSession session) {
        this.session = session;
        setLayout(new GridBagLayout());
        setBackground(UiTheme.BG_DARK);

        JPanel card = UiTheme.createCard(new BorderLayout(0, 18), 32);
        card.setPreferredSize(new Dimension(560, 460));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        headlineLabel = new JLabel("¡VICTORIA!", SwingConstants.CENTER);
        headlineLabel.setFont(AssetManager.getInstance().getArcadeFont(30f));
        headlineLabel.setForeground(UiTheme.ACCENT_WARNING);
        headlineLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        winnerLabel = new JLabel("", SwingConstants.CENTER);
        winnerLabel.setFont(UiTheme.FONT_SUBTITLE);
        winnerLabel.setForeground(UiTheme.TEXT_PRIMARY);
        winnerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        statsLabel = new JLabel("", SwingConstants.CENTER);
        statsLabel.setFont(UiTheme.FONT_BODY);
        statsLabel.setForeground(UiTheme.TEXT_SECONDARY);
        statsLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        top.add(headlineLabel);
        top.add(Box.createVerticalStrut(10));
        top.add(winnerLabel);
        top.add(Box.createVerticalStrut(6));
        top.add(statsLabel);
        card.add(top, BorderLayout.NORTH);

        JPanel previewHolder = new JPanel(new FlowLayout(FlowLayout.CENTER));
        previewHolder.setOpaque(false);
        winnerTankPreview = new TankPreviewCanvas(180, 180);
        winnerTankPreview.setPreviewVariant(true, AssetManager.SHEET_CANNON_ROCKET);
        previewHolder.add(winnerTankPreview);
        card.add(previewHolder, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        actions.setOpaque(false);

        JButton btnRematch = UiTheme.createSuccessButton("Revancha");
        btnRematch.setPreferredSize(new Dimension(150, 42));
        JButton btnSetup = UiTheme.createPrimaryButton("Configurar");
        btnSetup.setPreferredSize(new Dimension(150, 42));
        JButton btnMenu = UiTheme.createSecondaryButton("Menú Principal");
        btnMenu.setPreferredSize(new Dimension(160, 42));

        btnRematch.addActionListener(e -> window.startMatch());
        btnSetup.addActionListener(e -> window.navigateTo(ScreenId.MATCH_SETUP));
        btnMenu.addActionListener(e -> window.navigateTo(ScreenId.MAIN_MENU));

        actions.add(btnRematch);
        actions.add(btnSetup);
        actions.add(btnMenu);
        card.add(actions, BorderLayout.SOUTH);

        add(card);
    }

    /**
     * Actualiza los textos y el tanque destacado a partir de los resultados de {@link GameSession}.
     */
    public void refreshResults() {
        GameModeType mode = session.getConfig().getGameMode();
        if (mode == GameModeType.SURVIVAL) {
            headlineLabel.setText("FIN DE OLEADA");
            headlineLabel.setForeground(UiTheme.ACCENT_PRIMARY);
            winnerLabel.setText(session.getPlayer1().getName());
            statsLabel.setText("Oleada alcanzada: " + session.getSurvivalWave()
                    + " · Bots destruidos: " + session.getSurvivalKills());
            winnerTankPreview.setColors(session.getPlayer1().getBaseColor(), session.getPlayer1().getCannonColor());
            return;
        }

        if (mode == GameModeType.DEATHMATCH) {
            headlineLabel.setText("¡FIN DE DEATHMATCH!");
            headlineLabel.setForeground(UiTheme.ACCENT_PURPLE);
            winnerLabel.setText("Campeón: " + session.getMatchWinnerName());
            statsLabel.setText("Tus bajas: " + session.getPlayer1Score()
                    + " · Bots en arena: " + session.getConfig().getDeathmatchBotCount());
            winnerTankPreview.setColors(session.getPlayer1().getBaseColor(), session.getPlayer1().getCannonColor());
            return;
        }

        if (mode == GameModeType.CAPTURE_THE_FLAG || mode == GameModeType.TEAM_BATTLE) {
            headlineLabel.setText("¡VICTORIA DE EQUIPO!");
            headlineLabel.setForeground(UiTheme.ACCENT_WARNING);
            winnerLabel.setText(session.getMatchWinnerName());
            statsLabel.setText(String.format("Marcador final: Equipo Rojo (%d) - (%d) Equipo Azul",
                    session.getPlayer1Score(), session.getPlayer2Score()));
            boolean redWon = session.getPlayer1Score() >= session.getPlayer2Score();
            winnerTankPreview.setColors(
                    redWon ? new java.awt.Color(239, 68, 68) : new java.awt.Color(56, 189, 248),
                    redWon ? new java.awt.Color(250, 204, 21) : new java.awt.Color(186, 230, 253)
            );
            return;
        }

        if (session.isDrawMatch()) {
            headlineLabel.setText("¡EMPATE!");
            headlineLabel.setForeground(UiTheme.ACCENT_PRIMARY);
            winnerLabel.setText(session.getPlayer1().getName() + " vs " + session.getPlayer2().getName());
        } else {
            headlineLabel.setText("¡GANADOR!");
            headlineLabel.setForeground(UiTheme.ACCENT_WARNING);
            winnerLabel.setText(session.getMatchWinnerName());
            boolean p1Won = session.getPlayer1Score() >= session.getPlayer2Score();
            var profile = p1Won ? session.getPlayer1() : session.getPlayer2();
            winnerTankPreview.setColors(profile.getBaseColor(), profile.getCannonColor());
        }

        statsLabel.setText(String.format("Marcador final: %s (%d) - (%d) %s",
                session.getPlayer1().getName(), session.getPlayer1Score(),
                session.getPlayer2Score(), session.getPlayer2().getName()));
    }
}
