import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * MainFrame  —  the top-level JFrame that assembles every panel.
 *
 * Layout (BorderLayout):
 *
 *   NORTH  : title / branding bar
 *   CENTER : GridBagLayout holding OscillatorPanel, EnvelopePanel,
 *             FilterPanel, PresetPanel (2×2 grid)
 *   SOUTH  : KeyboardPanel (two-octave piano)
 */
public class MainFrame extends JFrame {

    private final SynthController  controller;
    private final OscillatorPanel  oscillatorPanel;
    private final EnvelopePanel    envelopePanel;
    private final FilterPanel      filterPanel;
    private final PresetPanel      presetPanel;
    private final KeyboardPanel    keyboardPanel;

    public MainFrame(SynthController controller) {
        super("SYNTH-J  —  Java Synthesizer");
        this.controller = controller;

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setBackground(SynthTheme.BG_DARK);
        getContentPane().setBackground(SynthTheme.BG_DARK);

        // ── Instantiate all panels ────────────────────────────────
        oscillatorPanel = new OscillatorPanel(controller);
        envelopePanel   = new EnvelopePanel(controller);
        filterPanel     = new FilterPanel(controller);
        presetPanel     = new PresetPanel(controller);
        keyboardPanel   = new KeyboardPanel(controller);

        // Wire PresetPanel so it can propagate loaded presets to siblings
        presetPanel.setSiblingPanels(oscillatorPanel, envelopePanel, filterPanel);

        // ── Assemble layout ───────────────────────────────────────
        setLayout(new BorderLayout(0, 0));
        add(buildTitleBar(),   BorderLayout.NORTH);
        add(buildCenterGrid(), BorderLayout.CENTER);
        add(buildSouthBar(),   BorderLayout.SOUTH);

        // ── Window close: drain audio before exit ─────────────────
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                controller.shutdown();
                dispose();
                System.exit(0);
            }
        });

        pack();
        setMinimumSize(new Dimension(760, 560));
        setLocationRelativeTo(null);   // centre on screen

        // Give the keyboard panel focus so key bindings work immediately
        SwingUtilities.invokeLater(keyboardPanel::requestFocusInWindow);
    }

    // ── Title bar ─────────────────────────────────────────────────
    private JPanel buildTitleBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(12, 13, 18));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, SynthTheme.BORDER));

        JLabel title = new JLabel("  Noted");
        title.setFont(new Font("Monospaced", Font.BOLD, 16));
        title.setForeground(SynthTheme.ACCENT);
        title.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 0));

        JLabel sub = new JLabel("Java Synthesizer  ·  javax.sound.sampled  ·  Swing  ");
        sub.setFont(SynthTheme.FONT_MONO_S);
        sub.setForeground(SynthTheme.TEXT_OFF);

        bar.add(title, BorderLayout.WEST);
        bar.add(sub,   BorderLayout.EAST);
        return bar;
    }

    // ── 2×2 centre grid ───────────────────────────────────────────
    private JPanel buildCenterGrid() {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setBackground(SynthTheme.BG_DARK);
        grid.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        GridBagConstraints g = new GridBagConstraints();
        g.fill    = GridBagConstraints.BOTH;
        g.insets  = new Insets(4, 4, 4, 4);
        g.weightx = 1.0;
        g.weighty = 1.0;

        g.gridx = 0; g.gridy = 0; grid.add(oscillatorPanel, g);
        g.gridx = 1; g.gridy = 0; grid.add(envelopePanel,   g);
        g.gridx = 0; g.gridy = 1; grid.add(filterPanel,     g);
        g.gridx = 1; g.gridy = 1; grid.add(presetPanel,     g);

        return grid;
    }

    // South: keyboard + hint bar
    private JPanel buildSouthBar() {
        JPanel south = new JPanel(new BorderLayout(0, 4));
        south.setBackground(SynthTheme.BG_DARK);
        south.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, SynthTheme.BORDER),
            BorderFactory.createEmptyBorder(6, 8, 8, 8)));

        // Keyboard centred horizontally
        JPanel kbWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        kbWrap.setBackground(SynthTheme.BG_DARK);
        kbWrap.add(keyboardPanel);

        // Hint strip
        JLabel hint = new JLabel(
            "  LOWER OCTAVE: Z S X D C  V G B H N J M     " +
            "UPPER OCTAVE: Q 2 W 3 E  R 5 T 6 Y 7 U     " +
            "Click a key to focus keyboard input");
        hint.setFont(SynthTheme.FONT_MONO_S);
        hint.setForeground(SynthTheme.TEXT_OFF);

        south.add(kbWrap, BorderLayout.CENTER);
        south.add(hint,   BorderLayout.SOUTH);
        return south;
    }
}
