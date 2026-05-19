import java.io.IOException;
import java.util.logging.*;

/**
 * SynthController  —  central hub between the Swing GUI and the audio/IO layers.
 *
 * Preset operations exposed (full CRUD):
 *   savePreset(name)              — create / overwrite
 *   loadPreset(name)              — read and apply to engine
 *   renamePreset(oldName,newName) — delegates to PresetManager.rename()
 *   deletePreset(name)            — delegates to PresetManager.delete()
 *   listPresets()                 — sorted name array for the combo box
 */
public class SynthController {

    private static final Logger LOG = Logger.getLogger(SynthController.class.getName());

    private final AudioEngine   audioEngine;
    private final PresetManager presetManager;

    // ── Live parameter snapshot ──────────────────────────────────
    private WaveformType currentWaveform   = WaveformType.SINE;
    private float        currentDetune     = 0f;
    private float        currentVolume     = 0.8f;
    private float        currentAttack     = 0.05f;
    private float        currentDecay      = 0.20f;
    private float        currentSustain    = 0.70f;
    private float        currentRelease    = 0.40f;
    private float        currentCutoff     = 8000f;
    private float        currentResonance  = 1.0f;
    private FilterType   currentFilterType = FilterType.LOW_PASS;
    private float        currentLfoRate    = 0f;
    private float        currentLfoDepth   = 0f;

    // ── Constructor ──────────────────────────────────────────────
    public SynthController() {
        presetManager = new PresetManager();
        audioEngine   = new AudioEngine();
        syncEngineWithSnapshot();
        audioEngine.start();
        LOG.info("SynthController ready  (" + AudioEngine.VOICE_COUNT + " voices).");
    }

    // ── Note control ─────────────────────────────────────────────
    public void noteOn(int midiNote) {
        float freq = midiToHz(midiNote);
        audioEngine.allocateVoice(midiNote, freq);
    }

    public void noteOff(int midiNote) {
        audioEngine.releaseVoice(midiNote);
    }

    public void allNotesOff() {
        audioEngine.allNotesOff();
    }

    // ── Oscillator ───────────────────────────────────────────────
    public void setWaveform(WaveformType wf) {
        currentWaveform = wf;
        audioEngine.setWaveform(wf);
    }

    public void setDetune(float cents) {
        currentDetune = cents;
        audioEngine.setDetune(cents);
    }

    public void setMasterVolume(float v) {
        currentVolume = v;
        audioEngine.setMasterVolume(v);
    }

    // ── Envelope ─────────────────────────────────────────────────
    public void setEnvelope(float attackSec, float decaySec,
                            float sustainLevel, float releaseSec) {
        currentAttack  = attackSec;
        currentDecay   = decaySec;
        currentSustain = sustainLevel;
        currentRelease = releaseSec;
        audioEngine.setEnvelopeParams(attackSec, decaySec, sustainLevel, releaseSec);
    }

    // ── Filter ───────────────────────────────────────────────────
    public void setFilter(float cutoffHz, float resonance, FilterType type) {
        currentCutoff     = cutoffHz;
        currentResonance  = resonance;
        currentFilterType = type;
        audioEngine.getFilter().setType(type);
        audioEngine.getFilter().setResonance(resonance);
        audioEngine.setBaseCutoff(cutoffHz);
    }

    // ── LFO ──────────────────────────────────────────────────────
    public void setLfo(float rate, float depth) {
        currentLfoRate  = rate;
        currentLfoDepth = depth;
        audioEngine.getLFO().setRate(rate);
        audioEngine.getLFO().setDepth(depth);
    }

    // ── Preset CRUD ──────────────────────────────────────────────

    /**
     * Capture the current engine state and write it to disk.
     * If a preset with this name already exists it is overwritten silently
     * (the UI confirms overwrites before calling this).
     */
    public void savePreset(String name) throws IOException {
        presetManager.save(buildSnapshot(name));
        LOG.info("Saved preset: " + name);
    }

    /**
     * Read a preset file, apply all its parameters to the audio engine,
     * and return the object so GUI panels can sync their controls.
     */
    public SynthPreset loadPreset(String name) throws IOException, ClassNotFoundException {
        SynthPreset p = presetManager.load(name);
        applyPreset(p);
        LOG.info("Loaded preset: " + name);
        return p;
    }

    /**
     * Rename an existing preset.
     * Fails with IllegalArgumentException if newName is blank or already taken.
     *
     * @param oldName  the current preset name
     * @param newName  the desired new name
     */
    public void renamePreset(String oldName, String newName)
            throws IOException, ClassNotFoundException {
        presetManager.rename(oldName, newName);
        LOG.info("Renamed preset: \"" + oldName + "\" → \"" + newName + "\"");
    }

    /**
     * Permanently delete a preset file from disk.
     *
     * @param name  the preset name to delete
     */
    public void deletePreset(String name) throws IOException {
        presetManager.delete(name);
        LOG.info("Deleted preset: " + name);
    }

    /** Sorted list of all saved preset names — used to populate the combo box. */
    public String[] listPresets() { return presetManager.listNames(); }

    /** True if a preset with this name is already saved on disk. */
    public boolean presetExists(String name) { return presetManager.exists(name); }

    // ── Lifecycle ────────────────────────────────────────────────
    public void shutdown() {
        audioEngine.stop();
        LOG.info("SynthController shut down.");
    }

    // ── Private helpers ──────────────────────────────────────────
    private void syncEngineWithSnapshot() {
        audioEngine.setWaveform(currentWaveform);
        audioEngine.setDetune(currentDetune);
        audioEngine.setMasterVolume(currentVolume);
        audioEngine.setEnvelopeParams(currentAttack, currentDecay,
                                      currentSustain, currentRelease);
        audioEngine.getFilter().setType(currentFilterType);
        audioEngine.getFilter().setResonance(currentResonance);
        audioEngine.setBaseCutoff(currentCutoff);
        audioEngine.getLFO().setRate(currentLfoRate);
        audioEngine.getLFO().setDepth(currentLfoDepth);
    }

    private SynthPreset buildSnapshot(String name) {
        SynthPreset p = new SynthPreset();
        p.setName(name);
        p.setWaveform(currentWaveform);
        p.setFrequency(440f);
        p.setDetune(currentDetune);
        p.setVolume(currentVolume);
        p.setAttack(currentAttack);
        p.setDecay(currentDecay);
        p.setSustain(currentSustain);
        p.setRelease(currentRelease);
        p.setCutoff(currentCutoff);
        p.setResonance(currentResonance);
        p.setFilterType(currentFilterType);
        p.setLfoRate(currentLfoRate);
        p.setLfoDepth(currentLfoDepth);
        return p;
    }

    private void applyPreset(SynthPreset p) {
        allNotesOff();
        setWaveform(p.getWaveform());
        setDetune(p.getDetune());
        setMasterVolume(p.getVolume());
        setEnvelope(p.getAttack(), p.getDecay(), p.getSustain(), p.getRelease());
        setFilter(p.getCutoff(), p.getResonance(), p.getFilterType());
        setLfo(p.getLfoRate(), p.getLfoDepth());
    }

    private static float midiToHz(int midiNote) {
        return (float)(440.0 * Math.pow(2.0, (midiNote - 69) / 12.0));
    }
}
