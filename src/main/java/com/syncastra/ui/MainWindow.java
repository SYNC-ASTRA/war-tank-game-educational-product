package com.syncastra.ui;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SoundManager;
import com.syncastra.core.GameSession;
import com.syncastra.core.PatternEventLog;
import com.syncastra.patterns.observer.AudioEventObserver;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.ui.views.GameViewPanel;
import com.syncastra.ui.views.MainMenuPanel;
import com.syncastra.ui.views.MatchSetupPanel;
import com.syncastra.ui.views.ModeSelectPanel;
import com.syncastra.ui.views.ResultPanel;
import com.syncastra.ui.views.SettingsPanel;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.image.BufferedImage;

/**
 * Ventana única de escritorio (Single-Window Application) gestionada mediante {@link CardLayout}.
 *
 * <p>Elimina la apertura y cierre constante de múltiples {@code JFrame} y conecta limpiamente
 * el {@link GameEventBus} con los observadores de audio ({@link AudioEventObserver}) y el registro
 * educativo ({@link PatternEventLog}).
 */
public class MainWindow extends JFrame {

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel rootContainer = new JPanel(cardLayout);

    private final GameSession session;
    private final GameEventBus eventBus;
    private final PatternEventLog patternLog;

    private final MatchSetupPanel setupPanel;
    private final GameViewPanel gamePanel;
    private final ResultPanel resultPanel;

    public MainWindow() {
        super("WAR TANK - SYNC-ASTRA Educational Edition");
        this.session = new GameSession();
        this.eventBus = new GameEventBus();
        this.patternLog = new PatternEventLog();

        // Suscribir observadores desacoplados (Patrón Observer)
        this.eventBus.subscribe(new AudioEventObserver(SoundManager.getInstance()));
        this.eventBus.subscribe(patternLog);

        MainMenuPanel menuPanel = new MainMenuPanel(this, session);
        ModeSelectPanel modeSelectPanel = new ModeSelectPanel(this, session);
        this.setupPanel = new MatchSetupPanel(this, session);
        SettingsPanel settingsPanel = new SettingsPanel(this, session);
        this.gamePanel = new GameViewPanel(this, session, eventBus, patternLog);
        this.resultPanel = new ResultPanel(this, session);

        rootContainer.add(menuPanel, ScreenId.MAIN_MENU.name());
        rootContainer.add(modeSelectPanel, ScreenId.MODE_SELECT.name());
        rootContainer.add(setupPanel, ScreenId.MATCH_SETUP.name());
        rootContainer.add(settingsPanel, ScreenId.SETTINGS.name());
        rootContainer.add(gamePanel, ScreenId.GAME.name());
        rootContainer.add(resultPanel, ScreenId.RESULTS.name());

        setContentPane(rootContainer);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 660));
        setSize(1240, 780);
        setLocationRelativeTo(null);

        BufferedImage icon = AssetManager.getInstance().getSprite(AssetManager.APP_ICON);
        if (icon != null) {
            setIconImage(icon);
        }

        navigateTo(ScreenId.MAIN_MENU);
    }

    /**
     * Cambia la vista activa en el {@link CardLayout} gestionando música y ciclo de vida.
     */
    public void navigateTo(ScreenId screenId) {
        if (screenId != ScreenId.GAME) {
            gamePanel.stopLoop();
        }
        if (screenId == ScreenId.MAIN_MENU || screenId == ScreenId.MODE_SELECT
                || screenId == ScreenId.MATCH_SETUP || screenId == ScreenId.SETTINGS) {
            SoundManager.getInstance().playMusic(SoundManager.MUSIC_MENU);
        }
        if (screenId == ScreenId.MATCH_SETUP) {
            setupPanel.refreshFromSession();
        }
        cardLayout.show(rootContainer, screenId.name());
    }

    /**
     * Inicia una nueva partida y cambia a la vista de combate.
     */
    public void startMatch() {
        cardLayout.show(rootContainer, ScreenId.GAME.name());
        gamePanel.startNewMatch();
    }

    /**
     * Muestra la pantalla de resultados finales reproduciendo la música de victoria.
     */
    public void showResults() {
        resultPanel.refreshResults();
        SoundManager.getInstance().playMusic(SoundManager.MUSIC_VICTORY);
        cardLayout.show(rootContainer, ScreenId.RESULTS.name());
    }
}
