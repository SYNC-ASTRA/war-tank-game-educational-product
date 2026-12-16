package com.syncastra.ui.components;

import com.syncastra.core.GameWorld;
import com.syncastra.core.PatternEventLog;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.ui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;

/**
 * Panel lateral educativo (<b>Inspector de Patrones - F2</b>).
 *
 * <p>Muestra en tiempo real qué estado ({@code State}) y arma ({@code Strategy}) tiene cada tanque,
 * junto con un flujo en vivo de los patrones de diseño ejecutados durante la partida gracias al
 * bus de eventos ({@code Observer}).
 */
public class PatternInspectorPanel extends JPanel {

    private final PatternEventLog eventLog;
    private final JLabel stateSummaryLabel;
    private final JTextPane logPane;

    public PatternInspectorPanel(PatternEventLog eventLog) {
        this.eventLog = eventLog;
        setLayout(new BorderLayout(0, 8));
        setPreferredSize(new Dimension(320, 0));
        setBackground(UiTheme.BG_CARD);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, UiTheme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel title = new JLabel("Inspector de Patrones (F2)");
        title.setFont(UiTheme.FONT_SUBTITLE);
        title.setForeground(UiTheme.ACCENT_PRIMARY);

        JLabel subtitle = UiTheme.createMutedLabel("Observa en vivo los patrones ejecutándose:");

        stateSummaryLabel = new JLabel("<html><i>Esperando partida...</i></html>");
        stateSummaryLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));
        stateSummaryLabel.setForeground(UiTheme.TEXT_PRIMARY);
        stateSummaryLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE, 1, true),
                BorderFactory.createEmptyBorder(6, 6, 6, 6)
        ));

        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(subtitle);
        header.add(Box.createVerticalStrut(8));
        header.add(stateSummaryLabel);
        add(header, BorderLayout.NORTH);

        logPane = new JTextPane();
        logPane.setEditable(false);
        logPane.setBackground(UiTheme.BG_DARK);
        logPane.setForeground(UiTheme.TEXT_PRIMARY);
        logPane.setFont(new Font("Monospaced", Font.PLAIN, 11));

        JScrollPane scroll = new JScrollPane(logPane);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE));
        add(scroll, BorderLayout.CENTER);
    }

    /**
     * Refresca el estado vivo de los tanques y los eventos recientes de patrones.
     */
    public void refresh(GameWorld world) {
        if (world != null) {
            StringBuilder sb = new StringBuilder("<html>");
            sb.append("<b>GameState:</b> ").append(world.getStateMachine().getCurrentState().getDisplayName()).append("<br>");
            for (Tank tank : world.getTanks()) {
                sb.append("<b>").append(tank.getName()).append(":</b> ")
                        .append(tank.getBaseState().getStateName()).append(" | ")
                        .append(tank.getWeaponStrategy().getDisplayName()).append("<br>");
            }
            sb.append("</html>");
            stateSummaryLabel.setText(sb.toString());
        }

        List<GameEvent> events = eventLog.getRecentEvents();
        StyledDocument doc = logPane.getStyledDocument();
        try {
            doc.remove(0, doc.getLength());
            int count = Math.min(24, events.size());
            for (int i = 0; i < count; i++) {
                GameEvent evt = events.get(i);
                appendStyled(doc, "[" + evt.patternName() + "] ", colorForPattern(evt.patternName()), true);
                appendStyled(doc, evt.sourceClass() + "\n", UiTheme.TEXT_SECONDARY, false);
                appendStyled(doc, "  " + evt.message() + "\n", UiTheme.TEXT_PRIMARY, false);
            }
        } catch (Exception ignored) {
            // Evitar interrumpir la UI
        }
    }

    private void appendStyled(StyledDocument doc, String text, Color color, boolean bold) throws Exception {
        Style style = logPane.addStyle("s", null);
        StyleConstants.setForeground(style, color);
        StyleConstants.setBold(style, bold);
        doc.insertString(doc.getLength(), text, style);
    }

    private Color colorForPattern(String pattern) {
        return switch (pattern) {
            case "Strategy" -> UiTheme.ACCENT_PRIMARY;
            case "State" -> UiTheme.ACCENT_WARNING;
            case "Factory" -> UiTheme.ACCENT_SUCCESS;
            case "Observer" -> UiTheme.ACCENT_PURPLE;
            case "Composite" -> new Color(244, 114, 182);
            case "Builder" -> new Color(45, 212, 191);
            default -> UiTheme.TEXT_PRIMARY;
        };
    }
}
