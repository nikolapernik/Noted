/**
 * ADSR Envelope  —  linear amplitude shaper.
 *
 * triggerAttack() / triggerRelease() are called from the GUI/EDT thread.
 * nextSample() is called exclusively from the AudioEngine render thread.
 * The stage field is shared; we synchronize the trigger methods to ensure
 * the render thread sees the updated stage atomically.
 */
public class Envelope {

    public enum Stage { IDLE, ATTACK, DECAY, SUSTAIN, RELEASE }

    // Parameters — written by GUI thread, read by render thread
    private volatile float attack  = 0.05f;
    private volatile float decay   = 0.20f;
    private volatile float sustain = 0.70f;
    private volatile float release = 0.40f;

    // State — written and read by render thread; trigger methods synchronize on stage
    private volatile Stage stage = Stage.IDLE;
    private float  currentLevel   = 0.0f;
    private final float sampleRate;

    public Envelope(float sampleRate) { this.sampleRate = sampleRate; }

    // ── Parameter setters (GUI thread) ──────────────────────────
    public void setAttack(float s)  { attack  = Math.max(0.001f, s); }
    public void setDecay(float s)   { decay   = Math.max(0.001f, s); }
    public void setSustain(float v) { sustain = Math.max(0f, Math.min(1f, v)); }
    public void setRelease(float s) { release = Math.max(0.001f, s); }

    // ── Trigger methods (GUI thread) ────────────────────────────
    public synchronized void triggerAttack()   { stage = Stage.ATTACK; }
    public synchronized void triggerRelease()  {
        if (stage != Stage.IDLE) stage = Stage.RELEASE;
    }

    // ── Sample generation (render thread) ───────────────────────
    public float nextSample() {
        Stage s = stage;   // one volatile read per call
        switch (s) {
            case ATTACK:
                currentLevel += 1.0f / (attack * sampleRate);
                if (currentLevel >= 1.0f) {
                    currentLevel = 1.0f;
                    stage = Stage.DECAY;
                }
                break;
            case DECAY:
                currentLevel -= (1.0f - sustain) / (decay * sampleRate);
                if (currentLevel <= sustain) {
                    currentLevel = sustain;
                    stage = Stage.SUSTAIN;
                }
                break;
            case SUSTAIN:
                currentLevel = sustain;
                break;
            case RELEASE:
                currentLevel -= currentLevel / (release * sampleRate);
                if (currentLevel < 0.0002f) {
                    currentLevel = 0.0f;
                    stage = Stage.IDLE;
                }
                break;
            default:
                currentLevel = 0.0f;
        }
        return currentLevel;
    }

    public boolean isIdle()   { return stage == Stage.IDLE; }
    public Stage   getStage() { return stage; }
    public float   getLevel() { return currentLevel; }
}
