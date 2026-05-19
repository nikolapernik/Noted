import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

/**
 * OscillatorPanel  —  waveform selector + detune + master volume.
 */
public class OscillatorPanel extends JPanel {

    private final SynthController controller;

    private final JComboBox<WaveformType> waveBox;
    private final JSlider detuneSlider;
    private final JSlider volumeSlider;
    private final JLabel  detuneLabel;
    private final JLabel  volumeLabel;

    public OscillatorPanel(SynthController controller) {
        this.controller = controller;
        setBackground(SynthTheme.BG_SECTION);
        setBorder(titledBorder("OSCILLATOR"));
        setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.fill   = GridBagConstraints.HORIZONTAL;

        // ── Waveform combo ─────────────────────────────────────────
        JLabel waveLabel = styledLabel("WAVE");
        waveBox = new JComboBox<>(WaveformType.values());
        styleCombo(waveBox);
        waveBox.addActionListener(e ->
            controller.setWaveform((WaveformType) waveBox.getSelectedItem()));

        g.gridx = 0; g.gridy = 0; g.gridwidth = 1; g.weightx = 0;
        add(waveLabel, g);
        g.gridx = 1; g.weightx = 1;
        add(waveBox, g);

        // ── Detune ─────────────────────────────────────────────────
        detuneSlider = new JSlider(-100, 100, 0);
        styleSlider(detuneSlider);
        detuneLabel  = styledValueLabel("  0 ct");
        detuneSlider.addChangeListener(e -> {
            int v = detuneSlider.getValue();
            detuneLabel.setText(String.format("%+3d ct", v));
            controller.setDetune(v);
        });

        g.gridx = 0; g.gridy = 1; g.weightx = 0;
        add(styledLabel("DETUNE"), g);
        g.gridx = 1; g.weightx = 1;
        add(detuneSlider, g);
        g.gridx = 2; g.weightx = 0;
        add(detuneLabel, g);

        // ── Master volume ──────────────────────────────────────────
        volumeSlider = new JSlider(0, 100, 80);
        styleSlider(volumeSlider);
        volumeLabel  = styledValueLabel("80 %");
        volumeSlider.addChangeListener(e -> {
            int v = volumeSlider.getValue();
            volumeLabel.setText(String.format("%2d %%", v));
            controller.setMasterVolume(v / 100f);
        });

        g.gridx = 0; g.gridy = 2; g.weightx = 0;
        add(styledLabel("VOLUME"), g);
        g.gridx = 1; g.weightx = 1;
        add(volumeSlider, g);
        g.gridx = 2; g.weightx = 0;
        add(volumeLabel, g);
    }

    public void loadFromPreset(SynthPreset p) {
        waveBox.setSelectedItem(p.getWaveform());
        detuneSlider.setValue((int) p.getDetune());
        volumeSlider.setValue((int)(p.getVolume() * 100));
    }

    // ── Style helpers ─────────────────────────────────────────────
    static TitledBorder titledBorder(String title) {
        TitledBorder b = BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(SynthTheme.BORDER, 1), " " + title + " ");
        b.setTitleFont(SynthTheme.FONT_TITLE);
        b.setTitleColor(SynthTheme.ACCENT);
        return b;
    }

    static JLabel styledLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(SynthTheme.FONT_LABEL);
        l.setForeground(SynthTheme.TEXT_DIM);
        return l;
    }

    static JLabel styledValueLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(SynthTheme.FONT_MONO);
        l.setForeground(SynthTheme.ACCENT);
        l.setPreferredSize(new Dimension(52, 18));
        return l;
    }

    static void styleSlider(JSlider s) {
        s.setBackground(SynthTheme.BG_SECTION);
        s.setForeground(SynthTheme.ACCENT_DIM);
        s.setOpaque(true);
        s.setFocusable(false);
    }

    static <T> void styleCombo(JComboBox<T> c) {
        c.setBackground(SynthTheme.BG_CONTROL);
        c.setForeground(SynthTheme.ACCENT);
        c.setFont(SynthTheme.FONT_MONO);
        c.setFocusable(false);
        c.setBorder(BorderFactory.createLineBorder(SynthTheme.BORDER));
    }
}
