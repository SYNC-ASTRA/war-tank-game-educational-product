package com.syncastra.ui.views;

import com.syncastra.assets.AssetManager;
import com.syncastra.core.GameSession;
import com.syncastra.patterns.gamemode.GameModeType;
import com.syncastra.ui.MainWindow;
import com.syncastra.ui.ScreenId;
import com.syncastra.ui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Pantalla intermedia con tarjetas interactivas (tarjetitas) para elegir cualquiera
 * de los 7 modos de juego antes de pasar a la personalización de tanques.
 */
public class ModeSelectPanel extends JPanel {

    private final MainWindow window;
    private final GameSession session;

    public ModeSelectPanel(MainWindow window, GameSession session) {
        this.window = window;
        this.session = session;

        setLayout(new BorderLayout(16, 18));
        setBackground(UiTheme.BG_DARK);
        setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));

        // Encabezado
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel title = new JLabel("ELIGE UN MODO DE JUEGO");
        title.setFont(AssetManager.getInstance().getArcadeFont(24f));
        title.setForeground(UiTheme.ACCENT_PRIMARY);

        JLabel subtitle = UiTheme.createMutedLabel("Selecciona una tarjeta para configurar tu tanque, mapa y opciones de batalla.");

        header.add(title);
        header.add(Box.createVerticalStrut(6));
        header.add(subtitle);
        add(header, BorderLayout.NORTH);

        // Cuadrícula de tarjetas (4 arriba + 3 abajo con espacio equilibrado)
        JPanel cardsGrid = new JPanel(new GridLayout(2, 4, 16, 16));
        cardsGrid.setOpaque(false);

        for (GameModeType mode : GameModeType.values()) {
            cardsGrid.add(createModeCard(mode));
        }

        // Octava tarjeta informativa rápida sobre atajos y herramientas educativas
        cardsGrid.add(createTipsCard());
        add(cardsGrid, BorderLayout.CENTER);

        // Pie de navegación
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        footer.setOpaque(false);
        JButton btnBack = UiTheme.createSecondaryButton("← Volver al Menú Principal");
        btnBack.setPreferredSize(new Dimension(240, 42));
        btnBack.addActionListener(e -> window.navigateTo(ScreenId.MAIN_MENU));
        footer.add(btnBack);
        add(footer, BorderLayout.SOUTH);
    }

    private JPanel createModeCard(GameModeType mode) {
        Color accent = accentForMode(mode);

        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(UiTheme.BG_CARD);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE, 2, true),
                BorderFactory.createEmptyBorder(0, 0, 14, 0)
        ));

        // Franja superior de color distintivo del modo
        JPanel topStrip = new JPanel(new BorderLayout());
        topStrip.setBackground(accent);
        topStrip.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JLabel badge = new JLabel(mode.getBadgeText().toUpperCase());
        badge.setFont(UiTheme.FONT_SMALL.deriveFont(java.awt.Font.BOLD));
        badge.setForeground(UiTheme.BG_DARK);
        topStrip.add(badge, BorderLayout.WEST);
        card.add(topStrip, BorderLayout.NORTH);

        // Contenido central: título + descripción
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(8, 14, 4, 14));

        JLabel nameLabel = new JLabel(mode.getDisplayName());
        nameLabel.setFont(UiTheme.FONT_SUBTITLE);
        nameLabel.setForeground(UiTheme.TEXT_PRIMARY);

        JLabel descLabel = new JLabel("<html><body style='width:190px;'>" + mode.getDescription() + "</body></html>");
        descLabel.setFont(UiTheme.FONT_SMALL);
        descLabel.setForeground(UiTheme.TEXT_SECONDARY);

        body.add(nameLabel);
        body.add(Box.createVerticalStrut(8));
        body.add(descLabel);
        card.add(body, BorderLayout.CENTER);

        // Botón inferior de selección
        JPanel actionHolder = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        actionHolder.setOpaque(false);
        JButton selectBtn = UiTheme.createButton("Jugar este modo →", UiTheme.BG_ELEVATED, accent, 185, 34);
        selectBtn.setFont(UiTheme.FONT_SMALL.deriveFont(java.awt.Font.BOLD));
        selectBtn.addActionListener(e -> chooseMode(mode));
        actionHolder.add(selectBtn);
        card.add(actionHolder, BorderLayout.SOUTH);

        // Efecto hover en toda la tarjeta y clic directo
        MouseAdapter cardInteraction = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                card.setBackground(new Color(38, 52, 74));
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(accent, 2, true),
                        BorderFactory.createEmptyBorder(0, 0, 14, 0)
                ));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setBackground(UiTheme.BG_CARD);
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE, 2, true),
                        BorderFactory.createEmptyBorder(0, 0, 14, 0)
                ));
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                chooseMode(mode);
            }
        };
        card.addMouseListener(cardInteraction);
        body.addMouseListener(cardInteraction);
        topStrip.addMouseListener(cardInteraction);

        return card;
    }

    private JPanel createTipsCard() {
        JPanel card = UiTheme.createCard(new BorderLayout(0, 8), 16);
        JLabel title = new JLabel("LABORATORIO EDUCATIVO", SwingConstants.LEFT);
        title.setFont(UiTheme.FONT_BODY_BOLD);
        title.setForeground(UiTheme.ACCENT_WARNING);

        JLabel info = new JLabel("""
                <html><body style='width:190px;'>
                <b>Atajos en batalla:</b><br><br>
                • <b>ESC</b>: Pausar partida<br>
                • <b>F1</b>: Ver contornos reales de colisión (chasis + cañón + minas ocultas)<br>
                • <b>F2</b>: Inspector de Patrones en vivo<br><br>
                <i>Incluye Cohete Perseguidor, Minas Ocultas e IA A*.</i>
                </body></html>
                """);
        info.setFont(UiTheme.FONT_SMALL);
        info.setForeground(UiTheme.TEXT_SECONDARY);

        card.add(title, BorderLayout.NORTH);
        card.add(info, BorderLayout.CENTER);
        return card;
    }

    private void chooseMode(GameModeType mode) {
        session.getConfig().setGameMode(mode);
        window.navigateTo(ScreenId.MATCH_SETUP);
    }

    private Color accentForMode(GameModeType mode) {
        return switch (mode) {
            case PVP_CLASSIC -> UiTheme.ACCENT_SUCCESS;
            case PVE_DUEL -> UiTheme.ACCENT_PRIMARY;
            case SURVIVAL -> UiTheme.ACCENT_WARNING;
            case KING_OF_THE_HILL -> new Color(250, 204, 21);
            case CAPTURE_THE_FLAG -> new Color(244, 63, 94);
            case DEATHMATCH -> UiTheme.ACCENT_PURPLE;
            case TEAM_BATTLE -> new Color(239, 68, 68);
        };
    }
}
