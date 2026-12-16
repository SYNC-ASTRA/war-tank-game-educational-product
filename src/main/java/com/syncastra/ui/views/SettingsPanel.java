package com.syncastra.ui.views;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SoundManager;
import com.syncastra.core.GameSession;
import com.syncastra.patterns.command.InputBinding;
import com.syncastra.ui.MainWindow;
import com.syncastra.ui.ScreenId;
import com.syncastra.ui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Pantalla de configuración de audio (volumen/silencio) y remapeo interactivo de controles
 * aprovechando el patrón <b>Command</b> ({@link InputBinding}).
 */
public class SettingsPanel extends JPanel {

    private final GameSession session;
    private final JSlider musicSlider;
    private final JSlider sfxSlider;
    private final JCheckBox muteCheck;
    private final JPanel bindingsContainer;

    public SettingsPanel(MainWindow window, GameSession session) {
        this.session = session;
        setLayout(new BorderLayout(16, 16));
        setBackground(UiTheme.BG_DARK);
        setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

        JLabel title = new JLabel("AJUSTES DE AUDIO Y CONTROLES");
        title.setFont(AssetManager.getInstance().getArcadeFont(20f));
        title.setForeground(UiTheme.ACCENT_PRIMARY);
        add(title, BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setOpaque(false);

        // --- Tarjeta de Audio ---
        JPanel audioCard = UiTheme.createCard(new GridLayout(3, 1, 8, 8), 16);
        SoundManager sound = SoundManager.getInstance();

        musicSlider = new JSlider(0, 100, Math.round(sound.getMusicVolume() * 100));
        sfxSlider = new JSlider(0, 100, Math.round(sound.getSfxVolume() * 100));
        muteCheck = new JCheckBox("Silenciar todo el audio", sound.isMuted());
        muteCheck.setOpaque(false);
        muteCheck.setForeground(UiTheme.TEXT_PRIMARY);
        muteCheck.setFont(UiTheme.FONT_BODY_BOLD);

        musicSlider.addChangeListener(e -> sound.setMusicVolume(musicSlider.getValue() / 100.0f));
        sfxSlider.addChangeListener(e -> sound.setSfxVolume(sfxSlider.getValue() / 100.0f));
        muteCheck.addActionListener(e -> sound.setMuted(muteCheck.isSelected()));

        audioCard.add(sliderRow("Volumen de Música:", musicSlider));
        audioCard.add(sliderRow("Volumen de Efectos (SFX):", sfxSlider));
        audioCard.add(muteCheck);

        center.add(audioCard);
        center.add(Box.createVerticalStrut(16));

        // --- Tarjeta de Controles ---
        bindingsContainer = new JPanel(new GridLayout(1, 2, 16, 0));
        bindingsContainer.setOpaque(false);
        rebuildBindingsCards();
        center.add(bindingsContainer);

        add(center, BorderLayout.CENTER);

        // --- Pie ---
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);

        JButton btnBack = UiTheme.createSecondaryButton("← Volver al Menú");
        JButton btnReset = UiTheme.createButton("Restablecer Teclas", UiTheme.ACCENT_WARNING, UiTheme.BG_DARK, 190, 40);

        btnBack.addActionListener(e -> window.navigateTo(ScreenId.MAIN_MENU));
        btnReset.addActionListener(e -> {
            session.getConfig().setPlayer1Controls(InputBinding.defaultPlayer1());
            session.getConfig().setPlayer2Controls(InputBinding.defaultPlayer2());
            rebuildBindingsCards();
        });

        footer.add(btnBack, BorderLayout.WEST);
        footer.add(btnReset, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
    }

    private JPanel sliderRow(String label, JSlider slider) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(UiTheme.FONT_BODY_BOLD);
        lbl.setForeground(UiTheme.TEXT_PRIMARY);
        lbl.setPreferredSize(new Dimension(210, 28));
        slider.setOpaque(false);
        row.add(lbl, BorderLayout.WEST);
        row.add(slider, BorderLayout.CENTER);
        return row;
    }

    private void rebuildBindingsCards() {
        bindingsContainer.removeAll();
        bindingsContainer.add(createBindingCard("Controles Jugador 1", session.getConfig().getPlayer1Controls()));
        bindingsContainer.add(createBindingCard("Controles Jugador 2", session.getConfig().getPlayer2Controls()));
        bindingsContainer.revalidate();
        bindingsContainer.repaint();
    }

    private JPanel createBindingCard(String heading, InputBinding binding) {
        JPanel card = UiTheme.createCard(new GridLayout(6, 1, 6, 6), 16);
        card.add(UiTheme.createSectionLabel(heading));
        card.add(createKeyRow("Avanzar", binding::getForwardKey, binding::setForwardKey));
        card.add(createKeyRow("Retroceder", binding::getBackwardKey, binding::setBackwardKey));
        card.add(createKeyRow("Girar Izquierda", binding::getRotateLeftKey, binding::setRotateLeftKey));
        card.add(createKeyRow("Girar Derecha", binding::getRotateRightKey, binding::setRotateRightKey));
        card.add(createKeyRow("Disparar / Mina", binding::getFireKey, binding::setFireKey));
        return card;
    }

    private JPanel createKeyRow(String actionName, IntSupplier getter, IntConsumer setter) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);

        JLabel lbl = new JLabel(actionName);
        lbl.setFont(UiTheme.FONT_BODY);
        lbl.setForeground(UiTheme.TEXT_PRIMARY);

        JButton keyButton = UiTheme.createButton(KeyEvent.getKeyText(getter.getAsInt()),
                UiTheme.BG_ELEVATED, UiTheme.ACCENT_PRIMARY, 130, 32);

        keyButton.addActionListener(e -> {
            JDialog capture = new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this), "Asignar tecla");
            capture.setModal(true);
            capture.setSize(320, 130);
            capture.setLocationRelativeTo(this);
            JLabel prompt = new JLabel("Presiona la nueva tecla para: " + actionName, SwingConstants.CENTER);
            prompt.setFont(UiTheme.FONT_BODY_BOLD);
            capture.add(prompt);
            capture.addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent ke) {
                    if (ke.getKeyCode() != KeyEvent.VK_ESCAPE) {
                        setter.accept(ke.getKeyCode());
                        keyButton.setText(KeyEvent.getKeyText(ke.getKeyCode()));
                    }
                    capture.dispose();
                }
            });
            capture.setFocusable(true);
            capture.setVisible(true);
        });

        row.add(lbl, BorderLayout.WEST);
        row.add(keyButton, BorderLayout.EAST);
        return row;
    }
}
