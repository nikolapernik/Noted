/**
 * Voice  —  one polyphonic voice: a single Oscillator + Envelope pair.
 *
 * The AudioEngine keeps a fixed pool of these. When a note-on arrives,
 * a free (or stolen) voice is configured and triggered. When note-off
 * arrives the envelope moves to release; once the envelope reaches idle
 * the voice is automatically free again.
 *
 * All methods except nextSample() are called from the EDT.
 * nextSample() is called exclusively from the AudioEngine render thread.
 * Fields shared between the two threads are volatile.
 */
public class Voice {

    // ── Identity ─────────────────────────────────────────────────
    /** MIDI note currently assigned to this voice, or -1 if free. */
    private volatile int     midiNote    = -1;
    /**
     * Monotonically increasing allocation counter set by AudioEngine.
     * Used for voice stealing: the voice with the smallest stamp is oldest.
     */
    volatile long            allocStamp  = 0;

    // ── Signal components (render thread owns after note-on) ────
    private final Oscillator oscillator;
    private final Envelope   envelope;

    // ── Constructor ──────────────────────────────────────────────
    public Voice(float sampleRate) {
        oscillator = new Oscillator();
        envelope   = new Envelope(sampleRate);
    }

    // ── Activation (EDT) ─────────────────────────────────────────
    /**
     * Assign this voice to a new note and begin the attack phase.
     * Safe to call while the voice is still in its previous release tail.
     */
    public void noteOn(int midiNote, float freqHz,
                       WaveformType waveform, float detuneCents,
                       float attack, float decay, float sustain, float release) {
        // Configure oscillator
        oscillator.setWaveform(waveform);
        oscillator.setDetune(detuneCents);
        oscillator.setFrequency(freqHz);
        oscillator.resetPhase();

        // Borrow the envelope's ADSR params from current global settings
        envelope.setAttack(attack);
        envelope.setDecay(decay);
        envelope.setSustain(sustain);
        envelope.setRelease(release);

        this.midiNote = midiNote;
        envelope.triggerAttack();          // starts ATTACK phase
    }

    /** Move to release phase; envelope decays to silence then voice is idle. */
    public void noteOff() {
        envelope.triggerRelease();
    }

    // ── Parameter updates applied to a live voice (EDT) ──────────
    public void setWaveform(WaveformType w)  { oscillator.setWaveform(w); }
    public void setDetune(float cents)        { oscillator.setDetune(cents); }

    /** Re-apply ADSR params (e.g. user moved a slider while note is held). */
    public void setEnvelopeParams(float a, float d, float s, float r) {
        envelope.setAttack(a);
        envelope.setDecay(d);
        envelope.setSustain(s);
        envelope.setRelease(r);
    }

    // ── Render (audio thread) ────────────────────────────────────
    /**
     * Advance the oscillator and envelope by one sample.
     * Returns 0 when the voice is idle (envelope fully decayed).
     */
    public float nextSample(float sampleRate) {
        float envGain = envelope.nextSample();
        if (envelope.isIdle()) {
            midiNote = -1;          // mark free as soon as envelope finishes
            return 0f;
        }
        return oscillator.nextSample(sampleRate) * envGain;
    }

    // ── State queries ─────────────────────────────────────────────
    /** True when the envelope has fully decayed and the voice can be reused. */
    public boolean isFree()             { return midiNote == -1 && envelope.isIdle(); }

    /** True when the envelope is in the release or idle phase. */
    public boolean isReleasing()        { return envelope.getStage() == Envelope.Stage.RELEASE
                                              || envelope.isIdle(); }

    public int     getMidiNote()        { return midiNote; }
    public float   getEnvelopeLevel()   { return envelope.getLevel(); }
    public Envelope.Stage getStage()    { return envelope.getStage(); }
}
