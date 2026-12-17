package com.syncastra.ui.views;

import com.syncastra.assets.AssetManager;
import com.syncastra.core.GameConfig;
import com.syncastra.core.GameSession;
import com.syncastra.domain.PlayerProfile;
import com.syncastra.patterns.gamemode.GameModeType;
import com.syncastra.ui.MainWindow;
import com.syncastra.ui.ScreenId;
import com.syncastra.ui.UiTheme;
import com.syncastra.ui.components.ColorToneDialog;
import com.syncastra.ui.components.MapPickerDialog;
import com.syncastra.ui.components.TankPreviewCanvas;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * Pantalla unificada de configuración de partida y personalización de tanques.
 *
 * <p>Reemplaza las 3 ventanas rígidas anteriores ({@code ChooseColorPlayer1}, {@code ChooseColorPlayer2}
 * y {@code VersusScreen}) en una sola vista limpia con vista previa pixel-art en tiempo real.
 */
public class MatchSetupPanel extends JPanel {

    private static final Color[] QUICK_PALETTE = {
            new Color(56, 189, 108),
            new Color(101, 134, 62),
            new Color(56, 189, 248),
            new Color(59, 130, 246),
            new Color(239, 68, 68),
            new Color(245, 158, 11),
            new Color(168, 85, 247),
            new Color(236, 72, 153),
            new Color(226, 232, 240)
    };

    private static final String[] PREVIEW_WEAPONS = {
            AssetManager.CANNON_DEFAULT,
            AssetManager.CANNON_SHOTGUN,
            AssetManager.CANNON_LASER,
            AssetManager.SHEET_CANNON_ROCKET,
            AssetManager.SHEET_CANNON_MINE
    };

    private final GameSession session;
    private final JComboBox<GameModeType> modeCombo;
    private final JComboBox<String> mapCombo;
    private final JComboBox<Integer> roundsCombo;
    private final JComboBox<Integer> botsCombo;
    private final JPanel botsPairPanel;
    private final JCheckBox hardAiCheck;
    private final JCheckBox destructibleWallsCheck;
    private final JCheckBox classicMapStyleCheck;

    private final PlayerCard p1Card;
    private final PlayerCard p2Card;
    private final JLabel modeDescLabel;

    public MatchSetupPanel(MainWindow window, GameSession session) {
        this.session = session;
        setLayout(new BorderLayout(16, 16));
        setBackground(UiTheme.BG_DARK);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // --- Barra superior: Modo, Mapa, Rondas, Opciones ---
        JPanel topCard = UiTheme.createCard(new BorderLayout(10, 10), 16);

        JPanel topTitleRow = new JPanel(new BorderLayout());
        topTitleRow.setOpaque(false);
        JLabel title = new JLabel("CONFIGURAR BATALLA");
        title.setFont(AssetManager.getInstance().getArcadeFont(20f));
        title.setForeground(UiTheme.ACCENT_PRIMARY);
        modeDescLabel = UiTheme.createMutedLabel("");
        topTitleRow.add(title, BorderLayout.WEST);
        topTitleRow.add(modeDescLabel, BorderLayout.EAST);
        topCard.add(topTitleRow, BorderLayout.NORTH);

        JPanel controlsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 4));
        controlsRow.setOpaque(false);

        modeCombo = new JComboBox<>(GameModeType.values());
        mapCombo = new JComboBox<>();
        mapCombo.addItem("Mapa Aleatorio");
        for (int i = 1; i <= AssetManager.TOTAL_MAPS; i++) {
            mapCombo.addItem(String.format("Laberinto #%02d", i));
        }
        roundsCombo = new JComboBox<>(new Integer[]{1, 3, 5, 7});
        botsCombo = new JComboBox<>(new Integer[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10});
        botsPairPanel = labelPair("Bots (1-10):", botsCombo);

        hardAiCheck = new JCheckBox("IA Difícil (Cazador)");
        hardAiCheck.setOpaque(false);
        hardAiCheck.setForeground(UiTheme.TEXT_PRIMARY);

        destructibleWallsCheck = new JCheckBox("Muros Destructibles", true);
        destructibleWallsCheck.setOpaque(false);
        destructibleWallsCheck.setForeground(UiTheme.TEXT_PRIMARY);

        classicMapStyleCheck = new JCheckBox("Mapa Clásico B/N", false);
        classicMapStyleCheck.setOpaque(false);
        classicMapStyleCheck.setForeground(UiTheme.TEXT_PRIMARY);

        JButton btnMapGallery = UiTheme.createButton("Ver 12 Mapas", UiTheme.BG_ELEVATED, UiTheme.ACCENT_PRIMARY, 118, 28);
        btnMapGallery.setFont(UiTheme.FONT_SMALL.deriveFont(java.awt.Font.BOLD));
        btnMapGallery.addActionListener(e -> MapPickerDialog.showPicker(this, mapCombo.getSelectedIndex(), selected -> {
            mapCombo.setSelectedIndex(selected);
        }));

        controlsRow.add(labelPair("Modo:", modeCombo));
        controlsRow.add(labelPair("Mapa:", mapCombo));
        controlsRow.add(btnMapGallery);
        controlsRow.add(labelPair("Rondas:", roundsCombo));
        controlsRow.add(botsPairPanel);
        controlsRow.add(hardAiCheck);
        controlsRow.add(destructibleWallsCheck);
        controlsRow.add(classicMapStyleCheck);
        topCard.add(controlsRow, BorderLayout.CENTER);
        add(topCard, BorderLayout.NORTH);

        // --- Centro: Tarjetas lado a lado de Jugador 1 y Jugador 2 / Bot ---
        JPanel playersGrid = new JPanel(new GridLayout(1, 2, 20, 0));
        playersGrid.setOpaque(false);

        p1Card = new PlayerCard("JUGADOR 1", session.getPlayer1(), false);
        p2Card = new PlayerCard("JUGADOR 2 / RIVAL", session.getPlayer2(), true);

        playersGrid.add(p1Card);
        playersGrid.add(p2Card);
        add(playersGrid, BorderLayout.CENTER);

        // --- Pie: Volver e Iniciar ---
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);

        JButton btnBack = UiTheme.createSecondaryButton("← Cambiar Modo");
        JButton btnStart = UiTheme.createSuccessButton("¡INICIAR BATALLA! →");

        btnBack.addActionListener(e -> window.navigateTo(ScreenId.MODE_SELECT));
        btnStart.addActionListener(e -> {
            if (applyFormToSession()) {
                window.startMatch();
            }
        });

        footer.add(btnBack, BorderLayout.WEST);
        footer.add(btnStart, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        modeCombo.addActionListener(e -> syncModeUi());
        refreshFromSession();
    }

    /**
     * Sincroniza los controles visuales con los datos actuales de {@link GameSession}.
     */
    public void refreshFromSession() {
        GameConfig cfg = session.getConfig();
        modeCombo.setSelectedItem(cfg.getGameMode());
        mapCombo.setSelectedIndex(cfg.getMapNumber());
        roundsCombo.setSelectedItem(cfg.getTargetRoundsToWin());
        botsCombo.setSelectedItem(cfg.getDeathmatchBotCount());
        hardAiCheck.setSelected(cfg.isHardAi());
        destructibleWallsCheck.setSelected(cfg.isDestructibleWallsEnabled());
        classicMapStyleCheck.setSelected(cfg.isClassicMapStyle());

        p1Card.refresh(session.getPlayer1(), session.getConfig().getPlayer1Controls().formatSummary());
        p2Card.refresh(session.getPlayer2(), session.getConfig().getPlayer2Controls().formatSummary());
        syncModeUi();
    }

    private void syncModeUi() {
        GameModeType mode = (GameModeType) modeCombo.getSelectedItem();
        if (mode == null) {
            return;
        }
        modeDescLabel.setText(mode.getDescription());

        boolean usesRounds = (mode != GameModeType.SURVIVAL);
        roundsCombo.setEnabled(usesRounds);

        botsPairPanel.setVisible(mode == GameModeType.DEATHMATCH);

        boolean usesAi = (mode != GameModeType.PVP_CLASSIC);
        hardAiCheck.setEnabled(usesAi);

        switch (mode) {
            case SURVIVAL -> p2Card.setModeState(false, "En Supervivencia enfrentarás oleadas progresivas de bots.");
            case DEATHMATCH -> p2Card.setModeState(false, "Arena FFA: hasta 10 bots, cada uno con color único.");
            case TEAM_BATTLE -> p2Card.setModeState(false, "5 Tanques Rojos (tú + 4 bots) vs 5 Tanques Azules.");
            case CAPTURE_THE_FLAG -> p2Card.setModeState(false, "3 vs 3: Equipo Rojo vs Equipo Azul por la bandera.");
            case PVE_DUEL -> p2Card.setModeState(true, "Controlado por IA (puedes personalizar su color).");
            default -> p2Card.setModeState(true, "Controles: " + session.getConfig().getPlayer2Controls().formatSummary());
        }
    }

    private boolean applyFormToSession() {
        String p1Name = p1Card.getEnteredName();
        if (p1Name.isEmpty() || p1Name.length() > 14) {
            JOptionPane.showMessageDialog(this, "El nombre del Jugador 1 debe tener entre 1 y 14 caracteres.");
            return false;
        }
        GameModeType mode = (GameModeType) modeCombo.getSelectedItem();
        boolean needsP2Name = (mode == GameModeType.PVP_CLASSIC || mode == GameModeType.PVE_DUEL || mode == GameModeType.KING_OF_THE_HILL);
        String p2Name = p2Card.getEnteredName();
        if (needsP2Name && (p2Name.isEmpty() || p2Name.length() > 14)) {
            JOptionPane.showMessageDialog(this, "El nombre del Jugador 2 debe tener entre 1 y 14 caracteres.");
            return false;
        }

        GameConfig cfg = session.getConfig();
        cfg.setGameMode(mode);
        cfg.setMapNumber(mapCombo.getSelectedIndex());
        Integer rounds = (Integer) roundsCombo.getSelectedItem();
        cfg.setTargetRoundsToWin(rounds != null ? rounds : 3);
        Integer bots = (Integer) botsCombo.getSelectedItem();
        cfg.setDeathmatchBotCount(bots != null ? bots : 6);
        cfg.setHardAi(hardAiCheck.isSelected());
        cfg.setDestructibleWallsEnabled(destructibleWallsCheck.isSelected());
        cfg.setClassicMapStyle(classicMapStyleCheck.isSelected());

        session.getPlayer1().setName(p1Name);
        session.getPlayer1().setBot(false);

        session.getPlayer2().setName(p2Name.isEmpty() ? "Bot IA" : p2Name);
        session.getPlayer2().setBot(mode == GameModeType.PVE_DUEL);
        session.getPlayer2().setHardAi(hardAiCheck.isSelected());
        return true;
    }

    private JPanel labelPair(String text, java.awt.Component comp) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        p.setOpaque(false);
        JLabel lbl = new JLabel(text);
        lbl.setFont(UiTheme.FONT_BODY_BOLD);
        lbl.setForeground(UiTheme.TEXT_PRIMARY);
        p.add(lbl);
        p.add(comp);
        return p;
    }

    /**
     * Tarjeta reutilizable de personalización de tanque para cada jugador.
     */
    private static final class PlayerCard extends JPanel {

        private final PlayerProfile profile;
        private final JTextField nameField;
        private final TankPreviewCanvas previewCanvas;
        private final JLabel infoLabel;
        private int weaponPreviewIdx = 0;
        private boolean armoredPreview = false;

        PlayerCard(String heading, PlayerProfile profile, boolean flipPreview) {
            this.profile = profile;
            setLayout(new BorderLayout(10, 12));
            setBackground(UiTheme.BG_CARD);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE, 1, true),
                    BorderFactory.createEmptyBorder(16, 18, 16, 18)
            ));

            // Cabecera y campo de nombre
            JPanel top = new JPanel();
            top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
            top.setOpaque(false);

            JLabel title = UiTheme.createSectionLabel(heading);
            nameField = new JTextField(profile.getName());
            nameField.setFont(UiTheme.FONT_SUBTITLE);
            nameField.setHorizontalAlignment(JTextField.CENTER);
            nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

            top.add(title);
            top.add(Box.createVerticalStrut(8));
            top.add(nameField);
            add(top, BorderLayout.NORTH);

            // Centro: Vista previa pixel-art interactiva
            JPanel center = new JPanel(new BorderLayout(0, 8));
            center.setOpaque(false);

            previewCanvas = new TankPreviewCanvas(210, 180);
            previewCanvas.setPreviewAngle(flipPreview ? (-3.0 * Math.PI / 4.0) : (-Math.PI / 4.0));
            previewCanvas.setColors(profile.getBaseColor(), profile.getCannonColor());

            JPanel previewTools = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
            previewTools.setOpaque(false);
            JButton btnCycleWeapon = UiTheme.createButton("Probar Arma", UiTheme.BG_ELEVATED, UiTheme.TEXT_PRIMARY, 125, 30);
            JButton btnToggleArmor = UiTheme.createButton("Ver Blindaje", UiTheme.BG_ELEVATED, UiTheme.TEXT_PRIMARY, 125, 30);

            btnCycleWeapon.addActionListener(e -> {
                weaponPreviewIdx = (weaponPreviewIdx + 1) % PREVIEW_WEAPONS.length;
                previewCanvas.setPreviewVariant(armoredPreview, PREVIEW_WEAPONS[weaponPreviewIdx]);
            });
            btnToggleArmor.addActionListener(e -> {
                armoredPreview = !armoredPreview;
                previewCanvas.setPreviewVariant(armoredPreview, PREVIEW_WEAPONS[weaponPreviewIdx]);
            });

            previewTools.add(btnCycleWeapon);
            previewTools.add(btnToggleArmor);

            center.add(previewCanvas, BorderLayout.CENTER);
            center.add(previewTools, BorderLayout.SOUTH);
            add(center, BorderLayout.CENTER);

            // Parte inferior: Paletas rápidas + Selector completo de color
            JPanel bottom = new JPanel();
            bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
            bottom.setOpaque(false);

            bottom.add(createPaletteRow("Color Base:", true));
            bottom.add(Box.createVerticalStrut(6));
            bottom.add(createPaletteRow("Color Cañón:", false));
            bottom.add(Box.createVerticalStrut(8));

            infoLabel = UiTheme.createMutedLabel("");
            bottom.add(infoLabel);
            add(bottom, BorderLayout.SOUTH);
        }

        private JPanel createPaletteRow(String labelText, boolean forBase) {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            row.setOpaque(false);

            JLabel lbl = new JLabel(labelText);
            lbl.setFont(UiTheme.FONT_SMALL);
            lbl.setForeground(UiTheme.TEXT_PRIMARY);
            lbl.setPreferredSize(new Dimension(85, 24));
            row.add(lbl);

            for (Color swatch : QUICK_PALETTE) {
                JButton btn = new JButton();
                btn.setPreferredSize(new Dimension(22, 22));
                btn.setBackground(swatch);
                btn.setFocusPainted(false);
                btn.addActionListener(e -> applyColor(forBase, swatch));
                row.add(btn);
            }

            JButton customBtn = UiTheme.createButton("Tono...", UiTheme.ACCENT_PRIMARY, UiTheme.BG_DARK, 76, 26);
            customBtn.setFont(UiTheme.FONT_SMALL);
            customBtn.addActionListener(e -> {
                Color initial = forBase ? profile.getBaseColor() : profile.getCannonColor();
                Color other = forBase ? profile.getCannonColor() : profile.getBaseColor();
                ColorToneDialog.showPicker(
                        this,
                        "Elegir " + labelText,
                        initial,
                        forBase,
                        other,
                        armoredPreview,
                        PREVIEW_WEAPONS[weaponPreviewIdx],
                        chosen -> applyColor(forBase, chosen)
                );
            });
            row.add(customBtn);
            return row;
        }

        private void applyColor(boolean forBase, Color color) {
            if (forBase) {
                profile.setBaseColor(color);
            } else {
                profile.setCannonColor(color);
            }
            previewCanvas.setColors(profile.getBaseColor(), profile.getCannonColor());
        }

        void refresh(PlayerProfile p, String controlsSummary) {
            nameField.setText(p.getName());
            previewCanvas.setColors(p.getBaseColor(), p.getCannonColor());
            infoLabel.setText("Controles: " + controlsSummary);
        }

        void setModeState(boolean editable, String message) {
            nameField.setEnabled(editable);
            infoLabel.setText(message);
        }

        String getEnteredName() {
            return nameField.getText().trim();
        }
    }
}
