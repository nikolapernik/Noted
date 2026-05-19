/**
 * LFO (Low-Frequency Oscillator)  —  sine-wave modulation source.
 *
 * tick() is called from the AudioEngine render thread at a reduced rate
 * (LFO_RATE Hz = every SAMPLE_RATE/LFO_RATE render samples).
 * It returns the current modulation value in Hz to be added to filter cutoff.
 */
public class LFO {

    private static final double TWO_PI   = 2.0 * Math.PI;
    private static final float  LFO_RATE = 100f;   // internal update rate in Hz

    private volatile float rate  = 0f;    // LFO frequency  (0–20 Hz)
    private volatile float depth = 0f;    // modulation depth in Hz

    private double phase        = 0.0;
    private float  currentValue = 0.0f;

    public void setRate(float hz)      { rate  = Math.max(0, hz); }
    public void setDepth(float depthHz){ depth = Math.max(0, depthHz); }

    /**
     * Advance the LFO by one step and return the modulation delta (Hz).
     * Call this once every (SAMPLE_RATE / LFO_RATE) render-thread samples.
     */
    public float tick() {
        if (rate == 0f) { currentValue = 0f; return 0f; }
        double phaseInc = TWO_PI * rate / LFO_RATE;
        currentValue    = (float)(Math.sin(phase) * depth);
        phase += phaseInc;
        if (phase >= TWO_PI) phase -= TWO_PI;
        return currentValue;
    }

    public float getCurrentValue() { return currentValue; }
    public static float getLfoRate() { return LFO_RATE; }
}
