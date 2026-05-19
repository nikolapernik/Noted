import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;

/**
 * PresetPanel  —  full CRUD UI for synth presets.
 *
 * Layout (top to bottom):
 *  ┌─────────────────────────────────┐
 *  │  [ Name field ................] │   ← text input for save / rename
 *  │  [SAVE]  [LOAD]                 │
 *  │  [RENAME]  [DELETE]             │
 *  │  ┌──────────────────────────┐   │
 *  │  │  Preset combo box ▼      │   │   ← selects which preset to act on
 *  │  └──────────────────────────┘   │
 *  │  status text…                   │
 *  └─────────────────────────────────┘
 *
 * SAVE   — writes current synth state under the name in the text field.
 *           Asks for confirmation if a preset with that name already exists.
 * LOAD   — applies the selected combo preset to the engine and all sibling panels.
 * RENAME — renames the selected preset to whatever is in the name field.
 *           Disallows blank names or names already taken (shows error).
 * DELETE — asks "Are you sure?" then permanently removes the selected preset file.
 */
public class PresetPanel extends JPanel {

    private final SynthController controller;

    // Sibling panels updated after LOAD
    private OscillatorPanel oscillatorPanel;
    private EnvelopePanel   envelopePanel;
    private FilterPanel     filterPanel;

    private final JTextField     nameField;
    private final JComboBox<String> presetCombo;
    private final JButton        saveBtn, loadBtn, renameBtn, deleteBtn;
    private final JLabel         statusLabel;

    // ── Constructor ──────────────────────────────────────────────
    public PresetPanel(SynthController controller) {
        this.controller = controller;
        setBackground(SynthTheme.BG_SECTION);
        setBorder(OscillatorPanel.titledBorder("PRESETS"));
        setLayout(new GridBagLayout());

        GridBagConstraints g = new GridBagConstraints();
        g.insets  = new Insets(3, 5, 3, 5);
        g.fill    = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        // ── Name field ────────────────────────────────────────────
        nameField = styledTextField("My Preset");
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        add(nameField, g);

        // ── Row 1: SAVE / LOAD ────────────────────────────────────
        saveBtn = actionButton("SAVE",   SynthTheme.ACCENT_ORANGE);
        loadBtn = actionButton("LOAD",   SynthTheme.ACCENT_BLUE);

        g.gridy = 1; g.gridwidth = 1; g.weightx = 0.5;
        g.gridx = 0; add(saveBtn, g);
        g.gridx = 1; add(loadBtn, g);

        // ── Row 2: RENAME / DELETE ────────────────────────────────
        renameBtn = actionButton("RENAME", SynthTheme.ACCENT);
        deleteBtn = actionButton("DELETE", SynthTheme.TEXT_DIM);
        // Give DELETE a red tint to signal danger
        deleteBtn.setForeground(new Color(220, 60, 60));
        deleteBtn.setBorder(BorderFactory.createLineBorder(new Color(120, 30, 30)));

        g.gridy = 2; g.weightx = 0.5;
        g.gridx = 0; add(renameBtn, g);
        g.gridx = 1; add(deleteBtn, g);

        // ── Separator ─────────────────────────────────────────────
        JSeparator sep = new JSeparator();
        sep.setForeground(SynthTheme.BORDER);
        g.gridy = 3; g.gridx = 0; g.gridwidth = 2; g.weightx = 1;
        g.insets = new Insets(4, 5, 4, 5);
        add(sep, g);
        g.insets = new Insets(3, 5, 3, 5);

        // ── Preset combo ──────────────────────────────────────────
        presetCombo = new JComboBox<>();
        OscillatorPanel.styleCombo(presetCombo);
        // Selecting an item copies its name into the text field for convenience
        presetCombo.addActionListener(e -> {
            String sel = selectedPreset();
            if (sel != null) nameField.setText(sel);
        });

        g.gridy = 4; g.gridwidth = 2; g.weightx = 1;
        add(presetCombo, g);

        // ── Status label ──────────────────────────────────────────
        statusLabel = new JLabel(" ");
        statusLabel.setFont(SynthTheme.FONT_MONO_S);
        statusLabel.setForeground(SynthTheme.TEXT_DIM);
        g.gridy = 5;
        add(statusLabel, g);

        // ── Wire actions ──────────────────────────────────────────
        saveBtn.addActionListener(e   -> doSave());
        loadBtn.addActionListener(e   -> doLoad());
        renameBtn.addActionListener(e -> doRename());
        deleteBtn.addActionListener(e -> doDelete());

        refreshPresetList(null);
        updateButtonStates();
    }

    // ── Sibling panel injection ───────────────────────────────────
    public void setSiblingPanels(OscillatorPanel op, EnvelopePanel ep, FilterPanel fp) {
        oscillatorPanel = op;
        envelopePanel   = ep;
        filterPanel     = fp;
    }

    // ══════════════════════════════════════════════════════════════
    // Actions
    // ══════════════════════════════════════════════════════════════

    // ── SAVE ─────────────────────────────────────────────────────
    private void doSave() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) { status("Enter a name to save.", false); return; }

        // Confirm overwrite if a preset with this name already exists
        if (controller.presetExists(name)) {
            int choice = JOptionPane.showConfirmDialog(
                this,
                "A preset named \"" + name + "\" already exists.\nOverwrite it?",
                "Overwrite Preset",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) return;
        }

        try {
            controller.savePreset(name);
            refreshPresetList(name);
            status("Saved: " + name, true);
        } catch (Exception ex) {
            status("Save failed: " + ex.getMessage(), false);
        }
    }

    // ── LOAD ─────────────────────────────────────────────────────
    private void doLoad() {
        String name = selectedPreset();
        if (name == null) { status("Select a preset to load.", false); return; }

        try {
            SynthPreset p = controller.loadPreset(name);
            if (oscillatorPanel != null) oscillatorPanel.loadFromPreset(p);
            if (envelopePanel   != null) envelopePanel.loadFromPreset(p);
            if (filterPanel     != null) filterPanel.loadFromPreset(p);
            nameField.setText(name);
            status("Loaded: " + name, true);
        } catch (Exception ex) {
            status("Load failed: " + ex.getMessage(), false);
        }
    }

    // ── RENAME ───────────────────────────────────────────────────
    private void doRename() {
        String oldName = selectedPreset();
        if (oldName == null) { status("Select a preset to rename.", false); return; }

        String newName = nameField.getText().trim();
        if (newName.isEmpty()) { status("Enter the new name in the text field.", false); return; }
        if (newName.equals(oldName)) { status("New name is the same as the current name.", false); return; }

        // Guard: reject if target name is already taken
        if (controller.presetExists(newName)) {
            status("\"" + newName + "\" already exists. Choose a different name.", false);
            return;
        }

        // Show a clear confirmation dialog so the action is never accidental
        int choice = JOptionPane.showConfirmDialog(
            this,
            "Rename \"" + oldName + "\"\n  →  \"" + newName + "\"?",
            "Rename Preset",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;

        try {
            controller.renamePreset(oldName, newName);
            refreshPresetList(newName);   // select the renamed preset in the combo
            status("Renamed: \"" + oldName + "\" → \"" + newName + "\"", true);
        } catch (IllegalArgumentException ex) {
            // e.g. blank name or collision — show inline, no dialog needed
            status(ex.getMessage(), false);
        } catch (Exception ex) {
            status("Rename failed: " + ex.getMessage(), false);
        }
    }

    // ── DELETE ───────────────────────────────────────────────────
    private void doDelete() {
        String name = selectedPreset();
        if (name == null) { status("Select a preset to delete.", false); return; }

        // Require explicit confirmation — deletion is irreversible
        int choice = JOptionPane.showConfirmDialog(
            this,
            "Permanently delete preset \"" + name + "\"?\nThis cannot be undone.",
            "Delete Preset",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;

        try {
            controller.deletePreset(name);
            refreshPresetList(null);          // clear selection after delete
            nameField.setText("My Preset");   // reset the name field
            status("Deleted: " + name, false);
        } catch (Exception ex) {
            status("Delete failed: " + ex.getMessage(), false);
        }
    }

    // ══════════════════════════════════════════════════════════════
    // Helpers
    // ══════════════════════════════════════════════════════════════

    /**
     * Repopulate the combo box from disk and optionally re-select a named preset.
     * Pass null to leave the selection wherever Swing lands it (usually item 0).
     */
    private void refreshPresetList(String selectName) {
        String[] names = controller.listPresets();
        presetCombo.removeAllItems();
        if (names.length == 0) {
            presetCombo.addItem("(no presets saved)");
        } else {
            for (String n : names) presetCombo.addItem(n);
            if (selectName != null) {
                for (int i = 0; i < presetCombo.getItemCount(); i++) {
                    if (selectName.equals(presetCombo.getItemAt(i))) {
                        presetCombo.setSelectedIndex(i);
                        break;
                    }
                }
            }
        }
        updateButtonStates();
    }

    /**
     * Enable/disable LOAD, RENAME, DELETE based on whether a real preset is selected.
     */
    private void updateButtonStates() {
        boolean hasPreset = selectedPreset() != null;
        loadBtn.setEnabled(hasPreset);
        renameBtn.setEnabled(hasPreset);
        deleteBtn.setEnabled(hasPreset);
    }

    /** Returns the currently selected preset name, or null if the combo is empty / placeholder. */
    private String selectedPreset() {
        String sel = (String) presetCombo.getSelectedItem();
        if (sel == null || sel.startsWith("(")) return null;
        return sel;
    }

    /** Display a status message; green for success, dim for errors/info. */
    private void status(String msg, boolean success) {
        statusLabel.setText(msg);
        statusLabel.setForeground(success ? SynthTheme.ACCENT : SynthTheme.TEXT_DIM);
    }

    // ── Widget factories ──────────────────────────────────────────
    private static JTextField styledTextField(String placeholder) {
        JTextField f = new JTextField(placeholder);
        f.setBackground(SynthTheme.BG_CONTROL);
        f.setForeground(SynthTheme.TEXT_BRIGHT);
        f.setCaretColor(SynthTheme.ACCENT);
        f.setFont(SynthTheme.FONT_MONO);
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(SynthTheme.BORDER),
            BorderFactory.createEmptyBorder(2, 4, 2, 4)));
        return f;
    }

    private static JButton actionButton(String label, Color accent) {
        JButton b = new JButton(label);
        b.setFont(SynthTheme.FONT_LABEL);
        b.setBackground(SynthTheme.BG_CONTROL);
        b.setForeground(accent);
        b.setFocusable(false);
        b.setBorder(BorderFactory.createLineBorder(accent.darker()));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                if (b.isEnabled())
                    b.setBackground(new Color(
                        accent.getRed() / 5, accent.getGreen() / 5, accent.getBlue() / 5));
            }
            public void mouseExited(MouseEvent e) {
                b.setBackground(SynthTheme.BG_CONTROL);
            }
        });
        return b;
    }
}
