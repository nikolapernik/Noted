import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;

/**
 * EnvelopePanel  —  four vertical JSliders for ADSR.
 * Every slider change fires a single bundled call to SynthController.setEnvelope().
 */
public class EnvelopePanel extends JPanel {

    private static final int ATK_MIN = 1,    ATK_MAX = 5000,  ATK_INIT = 50;
    private static final int DEC_MIN = 1,    DEC_MAX = 3000,  DEC_INIT = 200;
    private static final int SUS_MIN = 0,    SUS_MAX = 100,   SUS_INIT = 70;
    private static final int REL_MIN = 1,    REL_MAX = 8000,  REL_INIT = 400;

    private final SynthController controller;

    private final JSlider atkSlider, decSlider, susSlider, relSlider;
    private final JLabel  atkLabel,  decLabel,  susLabel,  relLabel;

    public EnvelopePanel(SynthController controller) {
        this.controller = controller;
        setBackground(SynthTheme.BG_SECTION);
        setBorder(OscillatorPanel.titledBorder("ENVELOPE  ADSR"));
        setLayout(new GridLayout(1, 4, 6, 0));

        atkSlider = vSlider(ATK_MIN, ATK_MAX, ATK_INIT);
        decSlider = vSlider(DEC_MIN, DEC_MAX, DEC_INIT);
        susSlider = vSlider(SUS_MIN, SUS_MAX, SUS_INIT);
        relSlider = vSlider(REL_MIN, REL_MAX, REL_INIT);

        atkLabel  = valueLabel("50ms");
        decLabel  = valueLabel("200ms");
        susLabel  = valueLabel("70 %");
        relLabel  = valueLabel("400ms");

        atkSlider.addChangeListener(e -> { atkLabel.setText(fmtMs(atkSlider.getValue())); push(); });
        decSlider.addChangeListener(e -> { decLabel.setText(fmtMs(decSlider.getValue())); push(); });
        susSlider.addChangeListener(e -> { susLabel.setText(susSlider.getValue() + " %");  push(); });
        relSlider.addChangeListener(e -> { relLabel.setText(fmtMs(relSlider.getValue())); push(); });

        add(column("A", atkSlider, atkLabel, SynthTheme.ACCENT_ORANGE));
        add(column("D", decSlider, decLabel, SynthTheme.ACCENT_ORANGE));
        add(column("S", susSlider, susLabel, SynthTheme.ACCENT_ORANGE));
        add(column("R", relSlider, relLabel, SynthTheme.ACCENT_ORANGE));
    }

    private void push() {
        controller.setEnvelope(
            atkSlider.getValue() / 1000f,
            decSlider.getValue() / 1000f,
            susSlider.getValue() / 100f,
            relSlider.getValue() / 1000f);
    }

    public void loadFromPreset(SynthPreset p) {
        atkSlider.setValue((int)(p.getAttack()  * 1000));
        decSlider.setValue((int)(p.getDecay()   * 1000));
        susSlider.setValue((int)(p.getSustain() * 100));
        relSlider.setValue((int)(p.getRelease() * 1000));
        push();
    }

    // ── Helpers ───────────────────────────────────────────────────
    private static JSlider vSlider(int min, int max, int init) {
        JSlider s = new JSlider(JSlider.VERTICAL, min, max, init);
        s.setBackground(SynthTheme.BG_SECTION);
        s.setPaintTicks(true);
        s.setMajorTickSpacing((max - min) / 4);
        s.setMinorTickSpacing((max - min) / 16);
        s.setFocusable(false);
        s.setPreferredSize(new Dimension(36, 120));
        return s;
    }

    private static JLabel valueLabel(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(SynthTheme.FONT_MONO_S);
        l.setForeground(SynthTheme.ACCENT_ORANGE);
        return l;
    }

    private static JPanel column(String name, JSlider slider, JLabel val, Color nameColor) {
        JPanel p = new JPanel(new BorderLayout(0, 3));
        p.setBackground(SynthTheme.BG_SECTION);
        p.setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));

        JLabel nameLabel = new JLabel(name, SwingConstants.CENTER);
        nameLabel.setFont(SynthTheme.FONT_TITLE);
        nameLabel.setForeground(nameColor);

        p.add(nameLabel, BorderLayout.NORTH);
        p.add(slider,    BorderLayout.CENTER);
        p.add(val,       BorderLayout.SOUTH);
        return p;
    }

    private static String fmtMs(int ms) {
        return ms >= 1000 ? String.format("%.1fs", ms / 1000f) : ms + "ms";
    }
}
