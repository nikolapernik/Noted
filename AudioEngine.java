import javax.sound.sampled.*;

/**
 * AudioEngine  —  polyphonic real-time audio renderer using javax.sound.sampled.
 *
 * Signal chain (per sample):
 *   Voice[0..7]  (each: Oscillator → Envelope)
 *       │
 *       └─► mix (normalised sum)
 *               │
 *               └─► Filter (biquad, shared)  →  Master volume  →  SourceDataLine
 *
 * Voice allocation strategy
 * ─────────────────────────
 *  1. Use the first idle voice.
 *  2. If none idle, steal the voice furthest into its release phase
 *     (lowest envelope level while releasing).
 *  3. If none releasing, steal the oldest active voice (smallest allocStamp).
 *
 * Thread safety
 * ─────────────
 * All public setters write volatile fields and are safe to call from the EDT.
 * allocateVoice() / releaseVoice() synchronize on the voices array.
 * The render loop reads voices[] under the same lock only when scanning for
 * samples; individual Voice fields accessed there are volatile.
 */
public class AudioEngine {

    // ── Audio format ─────────────────────────────────────────────
    static final float   SAMPLE_RATE    = 44100f;
    private static final int   SAMPLE_BITS    = 16;
    private static final int   CHANNELS       = 1;
    private static final boolean SIGNED       = true;
    private static final boolean BIG_ENDIAN   = false;
    private static final int   BUFFER_SAMPLES = 512;      // ~12 ms latency
    private static final int   BUFFER_BYTES   = BUFFER_SAMPLES * 2;

    // ── Polyphony ────────────────────────────────────────────────
    public  static final int   VOICE_COUNT    = 8;
    private static final int   LFO_INTERVAL   = (int)(SAMPLE_RATE / LFO.getLfoRate());

    // ── Infrastructure ───────────────────────────────────────────
    private final AudioFormat    format;
    private       SourceDataLine line;
    private       Thread         renderThread;

    // ── Voice pool (access guarded by synchronized(voices)) ──────
    private final Voice[] voices = new Voice[VOICE_COUNT];
    private long allocCounter = 0;   // monotonic stamp for voice-stealing order

    // ── Shared filter + LFO (one per engine, post-mix) ───────────
    private final Filter filter;
    private final LFO    lfo;

    // ── Global ADSR defaults (applied when a new voice is triggered) ─
    private volatile float gAttack   = 0.05f;
    private volatile float gDecay    = 0.20f;
    private volatile float gSustain  = 0.70f;
    private volatile float gRelease  = 0.40f;

    // ── Global oscillator defaults ────────────────────────────────
    private volatile WaveformType gWaveform = WaveformType.SINE;
    private volatile float        gDetune   = 0f;

    // ── Master volume + LFO base cutoff (volatile: EDT → render) ─
    private volatile float   masterVolume = 0.8f;
    private volatile float   baseCutoff   = 8000f;
    private volatile boolean running      = false;

    // ── Render-thread locals ──────────────────────────────────────
    private int   lfoCounter    = 0;
    private float currentLfoMod = 0f;

    // ── Constructor ──────────────────────────────────────────────
    public AudioEngine() {
        format = new AudioFormat(SAMPLE_RATE, SAMPLE_BITS, CHANNELS, SIGNED, BIG_ENDIAN);
        filter = new Filter(SAMPLE_RATE);
        lfo    = new LFO();
        for (int i = 0; i < VOICE_COUNT; i++)
            voices[i] = new Voice(SAMPLE_RATE);
    }

    // ── Lifecycle ────────────────────────────────────────────────
    public void start() {
        try {
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
            if (!AudioSystem.isLineSupported(info))
                throw new RuntimeException("SourceDataLine not supported.");
            line = (SourceDataLine) AudioSystem.getLine(info);
            line.open(format, BUFFER_BYTES * 4);
            line.start();

            running      = true;
            renderThread = new Thread(this::renderLoop, "AudioRenderThread");
            renderThread.setPriority(Thread.MAX_PRIORITY);
            renderThread.setDaemon(true);
            renderThread.start();
        } catch (LineUnavailableException e) {
            throw new RuntimeException("Cannot open audio line: " + e.getMessage(), e);
        }
    }

    public void stop() {
        running = false;
        if (line != null) { line.drain(); line.stop(); line.close(); }
        if (renderThread != null) {
            try { renderThread.join(3000); } catch (InterruptedException ignored) {}
        }
    }

    // ── Voice allocation (EDT) ───────────────────────────────────
    /**
     * Trigger a new note. Finds a free voice (or steals one) and calls noteOn().
     */
    public synchronized void allocateVoice(int midiNote, float freqHz) {
        Voice v = findFreeVoice();
        v.allocStamp = ++allocCounter;
        v.noteOn(midiNote, freqHz, gWaveform, gDetune,
                 gAttack, gDecay, gSustain, gRelease);
    }

    /**
     * Release the voice currently playing the given MIDI note.
     * If the same note is playing on multiple voices (rare), releases all of them.
     */
    public synchronized void releaseVoice(int midiNote) {
        for (Voice v : voices) {
            if (v.getMidiNote() == midiNote) v.noteOff();
        }
    }

    /** Release ALL active voices immediately (used for panic / shutdown). */
    public synchronized void allNotesOff() {
        for (Voice v : voices) {
            if (!v.isFree()) v.noteOff();
        }
    }

    /**
     * Voice selection priority:
     *   1. Any fully idle voice.
     *   2. The releasing voice with the lowest envelope level.
     *   3. The oldest active voice (smallest allocStamp).
     */
    private Voice findFreeVoice() {
        // 1 – idle
        for (Voice v : voices) if (v.isFree()) return v;

        // 2 – quietest releasing voice
        Voice best = null;
        float lowestLevel = Float.MAX_VALUE;
        for (Voice v : voices) {
            if (v.isReleasing() && v.getEnvelopeLevel() < lowestLevel) {
                lowestLevel = v.getEnvelopeLevel();
                best = v;
            }
        }
        if (best != null) return best;

        // 3 – oldest active voice (steal)
        best = voices[0];
        for (Voice v : voices) {
            if (v.allocStamp < best.allocStamp) best = v;
        }
        return best;
    }

    // ── Render loop (daemon thread) ──────────────────────────────
    private void renderLoop() {
        byte[] buffer = new byte[BUFFER_BYTES];

        while (running) {
            for (int i = 0; i < BUFFER_SAMPLES; i++) {

                // LFO tick at reduced rate
                if (++lfoCounter >= LFO_INTERVAL) {
                    lfoCounter    = 0;
                    currentLfoMod = lfo.tick();
                    float modCut  = Math.max(20f, Math.min(20000f, baseCutoff + currentLfoMod));
                    filter.setCutoff(modCut);
                }

                // Mix all active voices
                float mix = 0f;
                int   activeVoices = 0;
                // We read voices[] without a lock here for performance.
                // Individual Voice fields are volatile; worst case we see
                // a voice one sample late—inaudible.
                for (Voice v : voices) {
                    if (!v.isFree()) {
                        mix += v.nextSample(SAMPLE_RATE);
                        activeVoices++;
                    }
                }

                // Normalise to prevent clipping as voice count grows.
                // Divide by sqrt(n) rather than n to preserve perceived loudness.
                if (activeVoices > 1)
                    mix /= (float) Math.sqrt(activeVoices);

                // Post-mix filter → master gain → soft clip
                mix  = filter.process(mix);
                mix *= masterVolume;
                mix  = softClip(mix);

                // float → 16-bit little-endian PCM
                short s16 = (short)(mix * 32767f);
                buffer[i * 2]     = (byte)( s16       & 0xFF);
                buffer[i * 2 + 1] = (byte)((s16 >> 8) & 0xFF);
            }

            if (running) line.write(buffer, 0, buffer.length);
        }
    }

    // ── Soft clipper ─────────────────────────────────────────────
    private static float softClip(float x) {
        if (x >  1f) return  1f;
        if (x < -1f) return -1f;
        return x * (27f + x * x) / (27f + 9f * x * x);
    }

    // ── Global parameter setters (EDT) ───────────────────────────

    /** Waveform: applies to all currently active voices and new ones. */
    public synchronized void setWaveform(WaveformType w) {
        gWaveform = w;
        for (Voice v : voices) if (!v.isFree()) v.setWaveform(w);
    }

    /** Detune: applies to all currently active voices and new ones. */
    public synchronized void setDetune(float cents) {
        gDetune = cents;
        for (Voice v : voices) if (!v.isFree()) v.setDetune(cents);
    }

    /** ADSR: stores globals and updates all currently active voices. */
    public synchronized void setEnvelopeParams(float a, float d, float s, float r) {
        gAttack = a; gDecay = d; gSustain = s; gRelease = r;
        for (Voice v : voices) if (!v.isFree()) v.setEnvelopeParams(a, d, s, r);
    }

    public void setMasterVolume(float v) { masterVolume = Math.max(0f, Math.min(1f, v)); }

    public void setBaseCutoff(float hz)  { baseCutoff = hz; filter.setCutoff(hz); }

    // ── Accessors ────────────────────────────────────────────────
    public Filter  getFilter()      { return filter; }
    public LFO     getLFO()         { return lfo; }
    public float   getSampleRate()  { return SAMPLE_RATE; }
    public int     getVoiceCount()  { return VOICE_COUNT; }

    /** Returns a snapshot of active voice count (for UI display). */
    public int getActiveVoiceCount() {
        int n = 0;
        for (Voice v : voices) if (!v.isFree()) n++;
        return n;
    }
}
