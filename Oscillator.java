/**
 * Oscillator  —  phase-accumulator waveform generator.
 * All public setters are safe to call from any thread (volatile fields).
 * nextSample() is called exclusively from the AudioEngine render thread.
 */
public class Oscillator {

    private static final double TWO_PI = 2.0 * Math.PI;

    private volatile WaveformType waveform  = WaveformType.SINE;
    private volatile double       frequency = 440.0;   // Hz
    private volatile double       detune    = 0.0;     // cents

    private double phase = 0.0;   // render-thread only

    // ── Setters ──────────────────────────────────────────────────
    public void setWaveform(WaveformType w) { waveform   = w; }
    public void setFrequency(double hz)     { frequency  = hz; }
    public void setDetune(double cents)     { detune     = cents; }

    // ── Sample generation (render thread) ───────────────────────
    public float nextSample(float sampleRate) {
        double freq = frequency * Math.pow(2.0, detune / 1200.0);
        double phaseInc = TWO_PI * freq / sampleRate;

        float sample;
        switch (waveform) {
            case SINE:
                sample = (float) Math.sin(phase);
                break;
            case SQUARE:
                sample = (phase < Math.PI) ? 1.0f : -1.0f;
                break;
            case SAWTOOTH:
                // ramp from +1 down to -1 over one period
                sample = (float) (1.0 - phase / Math.PI);
                break;
            case TRIANGLE:
                // fold sawtooth into triangle
                double norm = phase / TWO_PI;          // 0..1
                sample = (float) (norm < 0.5
                    ? 4.0 * norm - 1.0
                    : 3.0 - 4.0 * norm);
                break;
            default:
                sample = 0f;
        }

        phase += phaseInc;
        if (phase >= TWO_PI) phase -= TWO_PI;
        return sample;
    }

    public void resetPhase() { phase = 0.0; }
}
