import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * FilterPanel  —  filter type buttons, cutoff and resonance sliders, plus LFO controls.
 */
public class FilterPanel extends JPanel {

    private final SynthController controller;

    private final JToggleButton lpBtn, hpBtn, bpBtn;
    private FilterType currentType = FilterType.LOW_PASS;

    private final JSlider cutoffSlider;
    private final JSlider resonanceSlider;
    private final JSlider lfoRateSlider;
    private final JSlider lfoDepthSlider;

    private final JLabel cutoffLabel, resonanceLabel, lfoRateLabel, lfoDepthLabel;

    public FilterPanel(SynthController controller) {
        this.controller = controller;
        setBackground(SynthTheme.BG_SECTION);
        setBorder(OscillatorPanel.titledBorder("FILTER  &  LFO"));
        setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(3, 5, 3, 5);
        g.fill   = GridBagConstraints.HORIZONTAL;

        // ── Filter type buttons ────────────────────────────────────
        lpBtn = typeBtn("LP"); hpBtn = typeBtn("HP"); bpBtn = typeBtn("BP");
        lpBtn.setSelected(true);

        ActionListener typeListener = e -> {
            if (lpBtn.isSelected()) currentType = FilterType.LOW_PASS;
            else if (hpBtn.isSelected()) currentType = FilterType.HIGH_PASS;
            else currentType = FilterType.BAND_PASS;
            pushFilter();
        };
        ButtonGroup bg = new ButtonGroup();
        for (JToggleButton b : new JToggleButton[]{lpBtn, hpBtn, bpBtn}) {
            bg.add(b); b.addActionListener(typeListener);
        }
        JPanel typePanel = new JPanel(new GridLayout(1, 3, 4, 0));
        typePanel.setBackground(SynthTheme.BG_SECTION);
        typePanel.add(lpBtn); typePanel.add(hpBtn); typePanel.add(bpBtn);

        g.gridx = 0; g.gridy = 0; g.gridwidth = 3;
        add(typePanel, g);

        // ── Cutoff ────────────────────────────────────────────────
        // Use logarithmic-ish mapping via integer 20–200 representing 10^(x/40)
        cutoffSlider = hSlider(20, 200, 152);   // 152 ≈ log scale for 8 kHz
        cutoffLabel  = OscillatorPanel.styledValueLabel(" 8.0kHz");
        cutoffSlider.addChangeListener(e -> {
            float hz = sliderToCutoff(cutoffSlider.getValue());
            cutoffLabel.setText(fmtHz(hz));
            pushFilter();
        });

        g.gridy = 1; g.gridwidth = 1; g.gridx = 0; g.weightx = 0;
        add(OscillatorPanel.styledLabel("CUTOFF"), g);
        g.gridx = 1; g.weightx = 1;
        add(cutoffSlider, g);
        g.gridx = 2; g.weightx = 0;
        add(cutoffLabel, g);

        // ── Resonance ─────────────────────────────────────────────
        resonanceSlider = hSlider(1, 40, 10);   // 1→0.1 Q, 40→4.0 Q
        resonanceLabel  = OscillatorPanel.styledValueLabel("Q 1.0");
        resonanceSlider.addChangeListener(e -> {
            float q = resonanceSlider.getValue() / 10f;
            resonanceLabel.setText(String.format("Q %.1f", q));
            pushFilter();
        });

        g.gridy = 2; g.gridx = 0; g.weightx = 0;
        add(OscillatorPanel.styledLabel("RESONANCE"), g);
        g.gridx = 1; g.weightx = 1;
        add(resonanceSlider, g);
        g.gridx = 2; g.weightx = 0;
        add(resonanceLabel, g);

        // ── Separator ─────────────────────────────────────────────
        JSeparator sep = new JSeparator();
        sep.setForeground(SynthTheme.BORDER);
        g.gridy = 3; g.gridx = 0; g.gridwidth = 3; g.weightx = 1;
        g.insets = new Insets(6, 5, 2, 5);
        add(sep, g);
        g.insets = new Insets(3, 5, 3, 5);

        JLabel lfoHead = OscillatorPanel.styledLabel("LFO → CUTOFF");
        lfoHead.setForeground(SynthTheme.ACCENT_BLUE);
        g.gridy = 4; g.gridwidth = 3;
        add(lfoHead, g);

        // ── LFO Rate ──────────────────────────────────────────────
        lfoRateSlider = hSlider(0, 200, 0);   // 0→0 Hz, 200→20 Hz
        lfoRateLabel  = OscillatorPanel.styledValueLabel(" 0.0Hz");
        lfoRateSlider.addChangeListener(e -> {
            float rate = lfoRateSlider.getValue() / 10f;
            lfoRateLabel.setText(String.format("%4.1fHz", rate));
            pushLfo();
        });

        g.gridy = 5; g.gridwidth = 1; g.gridx = 0; g.weightx = 0;
        add(OscillatorPanel.styledLabel("LFO RATE"), g);
        g.gridx = 1; g.weightx = 1;
        add(lfoRateSlider, g);
        g.gridx = 2; g.weightx = 0;
        add(lfoRateLabel, g);

        // ── LFO Depth ─────────────────────────────────────────────
        lfoDepthSlider = hSlider(0, 200, 0);   // 0→0 Hz, 200→2000 Hz depth
        lfoDepthLabel  = OscillatorPanel.styledValueLabel("   0Hz");
        lfoDepthSlider.addChangeListener(e -> {
            float depth = lfoDepthSlider.getValue() * 10f;
            lfoDepthLabel.setText(Math.round(depth) + "Hz");
            pushLfo();
        });

        g.gridy = 6; g.gridx = 0; g.weightx = 0;
        add(OscillatorPanel.styledLabel("LFO DEPTH"), g);
        g.gridx = 1; g.weightx = 1;
        add(lfoDepthSlider, g);
        g.gridx = 2; g.weightx = 0;
        add(lfoDepthLabel, g);
    }

    private void pushFilter() {
        controller.setFilter(
            sliderToCutoff(cutoffSlider.getValue()),
            resonanceSlider.getValue() / 10f,
            currentType);
    }

    private void pushLfo() {
        controller.setLfo(
            lfoRateSlider.getValue() / 10f,
            lfoDepthSlider.getValue() * 10f);
    }

    public void loadFromPreset(SynthPreset p) {
        // Restore filter type buttons
        currentType = p.getFilterType();
        lpBtn.setSelected(currentType == FilterType.LOW_PASS);
        hpBtn.setSelected(currentType == FilterType.HIGH_PASS);
        bpBtn.setSelected(currentType == FilterType.BAND_PASS);
        // Restore cutoff (reverse of sliderToCutoff)
        cutoffSlider.setValue(cutoffToSlider(p.getCutoff()));
        resonanceSlider.setValue(Math.round(p.getResonance() * 10));
        lfoRateSlider.setValue(Math.round(p.getLfoRate() * 10));
        lfoDepthSlider.setValue(Math.round(p.getLfoDepth() / 10));
        pushFilter(); pushLfo();
    }

    // ── Helpers ───────────────────────────────────────────────────
    private static JSlider hSlider(int min, int max, int init) {
        JSlider s = new JSlider(min, max, init);
        s.setBackground(SynthTheme.BG_SECTION);
        s.setFocusable(false);
        return s;
    }

    // Logarithmic mapping: slider 20–200 → frequency 20–20000 Hz
    private static float sliderToCutoff(int v) {
        return (float)(20.0 * Math.pow(1000.0, (v - 20.0) / 180.0));
    }
    private static int cutoffToSlider(float hz) {
        return (int) Math.round(20 + 180 * Math.log(hz / 20.0) / Math.log(1000.0));
    }

    private static String fmtHz(float hz) {
        return hz >= 1000 ? String.format("%.1fkHz", hz / 1000f) : Math.round(hz) + "Hz";
    }

    private static JToggleButton typeBtn(String label) {
        JToggleButton b = new JToggleButton(label);
        b.setFont(SynthTheme.FONT_LABEL);
        b.setBackground(SynthTheme.BG_CONTROL);
        b.setForeground(SynthTheme.TEXT_DIM);
        b.setFocusable(false);
        b.setBorder(BorderFactory.createLineBorder(SynthTheme.BORDER));
        b.addChangeListener(e -> {
            b.setForeground(b.isSelected() ? SynthTheme.ACCENT_BLUE : SynthTheme.TEXT_DIM);
            b.setBackground(b.isSelected() ? new Color(20, 55, 80) : SynthTheme.BG_CONTROL);
        });
        return b;
    }
}
