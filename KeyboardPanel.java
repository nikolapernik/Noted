import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * KeyboardPanel  —  two-octave custom-painted piano keyboard with full polyphony.
 *
 * Polyphony changes vs. monophonic version
 * ─────────────────────────────────────────
 * • pressedNotes (Set<Integer>) replaces the boolean[] pressed array so
 *   any number of simultaneous notes can be tracked.
 * • pressNote(note) no longer calls releaseAll() first — each note is
 *   independent.
 * • releaseNote(note) calls controller.noteOff(note) for that note only.
 * • Mouse dragging across keys triggers new notes without releasing held
 *   keyboard notes.
 * • Each keyboard key independently tracks its own note; releasing key A
 *   while key B is still held does not silence key B.
 *
 * Computer keyboard layout:
 *   Lower octave C3–B3: Z S X D C  V G B H N J M
 *   Upper octave C4–B4: Q 2 W 3 E  R 5 T 6 Y 7 U
 */
public class KeyboardPanel extends JPanel {

    private static final int BASE_NOTE  = 48;   // C3
    private static final int WHITE_W    = 38;
    private static final int WHITE_H    = 110;
    private static final int BLACK_W    = 22;
    private static final int BLACK_H    = 68;
    private static final int NUM_WHITE  = 14;   // 2 octaves

    // Colours
    private static final Color WHITE_KEY  = new Color(220, 225, 235);
    private static final Color WHITE_DOWN = new Color(130, 185, 255);
    private static final Color BLACK_KEY  = new Color( 22,  24,  32);
    private static final Color BLACK_DOWN = new Color( 40,  80, 160);
    private static final Color KEY_BORDER = new Color( 80,  85, 100);
    private static final Color LABEL_COL  = new Color(100, 110, 130);
    private static final Font  LABEL_FONT = new Font("Monospaced", Font.PLAIN, 8);

    // Semitone offsets of white keys within one octave (C D E F G A B)
    private static final int[] WHITE_SEMITONE = {0, 2, 4, 5, 7, 9, 11};
    // +1 if a black key follows this white key position, -1 if not
    private static final int[] HAS_BLACK      = {1, 1,-1, 1, 1, 1,-1};

    private final SynthController controller;

    // ── Polyphonic state ─────────────────────────────────────────
    /** MIDI notes currently sounding (from mouse OR keyboard). */
    private final Set<Integer> pressedNotes = new HashSet<>();
    /** Keyboard key-code → MIDI note map. */
    private final Map<Integer, Integer> keyMap = new HashMap<>();
    /** Key-codes currently held down (prevents repeat-fire from OS key-repeat). */
    private final Set<Integer> heldKeys = new HashSet<>();
    /** MIDI note that the mouse pressed (so drag/release can target it). */
    private int mousePressedNote = -1;

    // ── Constructor ──────────────────────────────────────────────
    public KeyboardPanel(SynthController controller) {
        this.controller = controller;
        setBackground(SynthTheme.BG_PANEL);
        setFocusable(true);
        buildKeyMap();

        // ── Mouse: press ──────────────────────────────────────────
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                int note = noteAtPoint(e.getX(), e.getY());
                if (note >= 0) {
                    mousePressedNote = note;
                    pressNote(note);
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (mousePressedNote >= 0) {
                    releaseNote(mousePressedNote);
                    mousePressedNote = -1;
                }
            }
        });

        // ── Mouse: drag across keys ───────────────────────────────
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                int note = noteAtPoint(e.getX(), e.getY());
                if (note >= 0 && note != mousePressedNote) {
                    // Release previous mouse note, press new one
                    if (mousePressedNote >= 0) releaseNote(mousePressedNote);
                    mousePressedNote = note;
                    pressNote(note);
                }
            }
        });

        // ── Computer keyboard ─────────────────────────────────────
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                // Skip OS key-repeat events for the same key
                if (heldKeys.contains(e.getKeyCode())) return;
                Integer note = keyMap.get(e.getKeyCode());
                if (note != null) {
                    heldKeys.add(e.getKeyCode());
                    pressNote(note);
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                Integer note = keyMap.get(e.getKeyCode());
                if (note != null) {
                    heldKeys.remove(e.getKeyCode());
                    releaseNote(note);
                }
            }
        });
    }

    // ── Key map ──────────────────────────────────────────────────
    private void buildKeyMap() {
        // Lower octave: C3–B3 (12 semitones)
        int[] lower = { KeyEvent.VK_Z, KeyEvent.VK_S, KeyEvent.VK_X,
                         KeyEvent.VK_D, KeyEvent.VK_C, KeyEvent.VK_V,
                         KeyEvent.VK_G, KeyEvent.VK_B, KeyEvent.VK_H,
                         KeyEvent.VK_N, KeyEvent.VK_J, KeyEvent.VK_M };
        for (int i = 0; i < lower.length; i++) keyMap.put(lower[i], BASE_NOTE + i);

        // Upper octave: C4–B4 (12 semitones)
        int[] upper = { KeyEvent.VK_Q, KeyEvent.VK_2, KeyEvent.VK_W,
                         KeyEvent.VK_3, KeyEvent.VK_E, KeyEvent.VK_R,
                         KeyEvent.VK_5, KeyEvent.VK_T, KeyEvent.VK_6,
                         KeyEvent.VK_Y, KeyEvent.VK_7, KeyEvent.VK_U };
        for (int i = 0; i < upper.length; i++) keyMap.put(upper[i], BASE_NOTE + 12 + i);
    }

    // ── Note helpers ─────────────────────────────────────────────
    private void pressNote(int midiNote) {
        if (pressedNotes.add(midiNote)) {   // add() returns false if already present
            controller.noteOn(midiNote);
            repaint();
        }
    }

    private void releaseNote(int midiNote) {
        if (pressedNotes.remove(midiNote)) {
            controller.noteOff(midiNote);
            repaint();
        }
    }

    // ── Hit-test ─────────────────────────────────────────────────
    private int noteAtPoint(int x, int y) {
        final int startX = 1;
        // Black keys on top — check first
        for (int oct = 0; oct < 2; oct++) {
            for (int w = 0; w < 7; w++) {
                if (HAS_BLACK[w] < 0) continue;
                int bx = startX + (oct * 7 + w) * WHITE_W + WHITE_W - BLACK_W / 2;
                if (x >= bx && x < bx + BLACK_W && y < BLACK_H)
                    return BASE_NOTE + oct * 12 + WHITE_SEMITONE[w] + 1;
            }
        }
        // White keys
        int wi = (x - startX) / WHITE_W;
        if (wi < 0 || wi >= NUM_WHITE) return -1;
        return BASE_NOTE + (wi / 7) * 12 + WHITE_SEMITONE[wi % 7];
    }

    // ── Painting ─────────────────────────────────────────────────
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        final int startX = 1;

        // White keys
        for (int wi = 0; wi < NUM_WHITE; wi++) {
            int oct  = wi / 7, pos = wi % 7;
            int note = BASE_NOTE + oct * 12 + WHITE_SEMITONE[pos];
            boolean down = pressedNotes.contains(note);

            int kx = startX + wi * WHITE_W;
            g2.setColor(down ? WHITE_DOWN : WHITE_KEY);
            g2.fillRect(kx, 0, WHITE_W - 1, WHITE_H);
            g2.setColor(KEY_BORDER);
            g2.drawRect(kx, 0, WHITE_W - 1, WHITE_H);

            // Note label at bottom
            g2.setColor(LABEL_COL);
            g2.setFont(LABEL_FONT);
            String lbl = noteLabel(note);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(lbl, kx + (WHITE_W - fm.stringWidth(lbl)) / 2, WHITE_H + 12);
        }

        // Black keys (drawn on top)
        for (int wi = 0; wi < NUM_WHITE; wi++) {
            int oct = wi / 7, pos = wi % 7;
            if (HAS_BLACK[pos] < 0) continue;

            int note = BASE_NOTE + oct * 12 + WHITE_SEMITONE[pos] + 1;
            boolean down = pressedNotes.contains(note);

            int bx = startX + wi * WHITE_W + WHITE_W - BLACK_W / 2;
            g2.setColor(down ? BLACK_DOWN : BLACK_KEY);
            g2.fillRect(bx, 0, BLACK_W, BLACK_H);
            g2.setColor(KEY_BORDER);
            g2.drawRect(bx, 0, BLACK_W, BLACK_H);
        }
    }

    private static String noteLabel(int midi) {
        String[] names = {"C","C#","D","D#","E","F","F#","G","G#","A","A#","B"};
        return names[midi % 12] + (midi / 12 - 1);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(NUM_WHITE * WHITE_W + 2, WHITE_H + 22);
    }
}
