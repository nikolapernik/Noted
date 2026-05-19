import java.io.*;
import java.util.Arrays;

/**
 * PresetManager  —  persists SynthPreset objects to disk via Java Object Serialization.
 *
 * Presets are stored as binary .preset files inside a "presets/" subdirectory.
 *
 * New operations vs. original:
 *   delete(name)              — removes the .preset file from disk.
 *   rename(oldName, newName)  — renames the file and updates the embedded name
 *                               field inside the SynthPreset object so they stay
 *                               in sync.  Fails atomically if the target name
 *                               already exists.
 */
public class PresetManager {

    private static final String DIR       = "presets";
    private static final String EXTENSION = ".preset";

    public PresetManager() {
        File dir = new File(DIR);
        if (!dir.exists() && !dir.mkdirs())
            System.err.println("Warning: could not create presets directory: "
                               + dir.getAbsolutePath());
    }

    // ── Save ─────────────────────────────────────────────────────
    public void save(SynthPreset preset) throws IOException {
        File file = presetFile(preset.getName());
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new BufferedOutputStream(new FileOutputStream(file)))) {
            oos.writeObject(preset);
        }
    }

    // ── Load ─────────────────────────────────────────────────────
    public SynthPreset load(String name) throws IOException, ClassNotFoundException {
        File file = requireExists(name);
        try (ObjectInputStream ois = new ObjectInputStream(
                new BufferedInputStream(new FileInputStream(file)))) {
            return (SynthPreset) ois.readObject();
        }
    }

    // ── Delete ───────────────────────────────────────────────────
    /**
     * Permanently remove a preset file from disk.
     *
     * @param name  the preset name (without extension)
     * @throws IOException if the file does not exist or cannot be deleted
     */
    public void delete(String name) throws IOException {
        File file = requireExists(name);
        if (!file.delete())
            throw new IOException("Could not delete preset file: " + file.getAbsolutePath());
    }

    // ── Rename ───────────────────────────────────────────────────
    /**
     * Rename a preset on disk and update its embedded name field.
     *
     * Steps:
     *   1. Verify the old file exists.
     *   2. Verify the new name is not already taken (no silent overwrites).
     *   3. Load the preset, update its name field, save to the new file.
     *   4. Delete the old file only after the new one is confirmed written.
     *
     * @param oldName  existing preset name
     * @param newName  desired new name
     * @throws IOException            if I/O fails at any step
     * @throws ClassNotFoundException if the serialized class cannot be resolved
     * @throws IllegalArgumentException if newName is blank or already exists
     */
    public void rename(String oldName, String newName)
            throws IOException, ClassNotFoundException {

        newName = newName.trim();
        if (newName.isEmpty())
            throw new IllegalArgumentException("New preset name must not be blank.");
        if (oldName.equals(newName))
            return;   // no-op
        if (exists(newName))
            throw new IllegalArgumentException(
                "A preset named \"" + newName + "\" already exists.");

        // Load, mutate, save to new location
        SynthPreset preset = load(oldName);
        preset.setName(newName);
        save(preset);   // writes to new file path

        // Old file removed only after new file is confirmed written
        File oldFile = presetFile(oldName);
        if (!oldFile.delete())
            System.err.println("Warning: could not remove old preset file: "
                               + oldFile.getAbsolutePath());
    }

    // ── List ─────────────────────────────────────────────────────
    public String[] listNames() {
        File dir = new File(DIR);
        String[] files = dir.list((d, n) -> n.endsWith(EXTENSION));
        if (files == null) return new String[0];
        return Arrays.stream(files)
                .map(f -> f.substring(0, f.length() - EXTENSION.length()))
                .sorted()
                .toArray(String[]::new);
    }

    public boolean exists(String name) { return presetFile(name).exists(); }

    // ── Internal helpers ─────────────────────────────────────────
    private File presetFile(String name) {
        String safe = name.replaceAll("[^a-zA-Z0-9_\\-. ]", "_").trim();
        if (safe.isEmpty()) safe = "preset";
        return new File(DIR, safe + EXTENSION);
    }

    private File requireExists(String name) throws IOException {
        File f = presetFile(name);
        if (!f.exists())
            throw new IOException("Preset not found: \"" + name + "\"");
        return f;
    }
}
