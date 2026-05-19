/**
 * Biquad IIR Filter  —  low-pass, high-pass, and band-pass modes.
 *
 * Coefficients are derived from the Audio EQ Cookbook (R.A. Bristow-Johnson).
 * All setters write volatile fields and set dirty=true.
 * process() runs on the render thread: it checks dirty and recomputes
 * coefficients only when needed. Because both dirty and the parameter
 * fields are volatile, the render thread always sees the latest values.
 */
public class Filter {

    private volatile FilterType filterType = FilterType.LOW_PASS;
    private volatile float      cutoff     = 8000f;   // Hz
    private volatile float      resonance  = 1.0f;    // Q
    private volatile boolean    dirty      = true;
    private final float sampleRate;

    // Biquad coefficients  (render-thread only after initial setup)
    private double b0 = 1, b1, b2, a1, a2;

    // Filter state  (render-thread only)
    private double x1, x2, y1, y2;

    public Filter(float sampleRate) {
        this.sampleRate = sampleRate;
        computeCoefficients();
    }

    // ── Setters (GUI thread) ─────────────────────────────────────
    public void setType(FilterType t)    { filterType = t;  dirty = true; }
    public void setCutoff(float hz)      { cutoff    = hz;  dirty = true; }
    public void setResonance(float q)    { resonance = q;   dirty = true; }

    // ── Coefficient computation (render thread) ──────────────────
    private void computeCoefficients() {
        double f     = Math.max(20, Math.min(cutoff, sampleRate * 0.499));
        double omega = 2.0 * Math.PI * f / sampleRate;
        double sinO  = Math.sin(omega);
        double cosO  = Math.cos(omega);
        double q     = Math.max(0.1, resonance);
        double alpha = sinO / (2.0 * q);
        double a0;

        switch (filterType) {
            case HIGH_PASS:
                b0 =  (1 + cosO) / 2;
                b1 = -(1 + cosO);
                b2 =  (1 + cosO) / 2;
                a0 =  1 + alpha;
                a1 = -2 * cosO;
                a2 =  1 - alpha;
                break;
            case BAND_PASS:
                b0 =  sinO / 2;
                b1 =  0;
                b2 = -sinO / 2;
                a0 =  1 + alpha;
                a1 = -2 * cosO;
                a2 =  1 - alpha;
                break;
            default: // LOW_PASS
                b0 = (1 - cosO) / 2;
                b1 =  1 - cosO;
                b2 = (1 - cosO) / 2;
                a0 =  1 + alpha;
                a1 = -2 * cosO;
                a2 =  1 - alpha;
        }

        b0 /= a0;  b1 /= a0;  b2 /= a0;
        a1 /= a0;  a2 /= a0;
        dirty = false;
    }

    // ── Sample processing (render thread) ───────────────────────
    public float process(float in) {
        if (dirty) computeCoefficients();

        double out = b0 * in + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;

        // Guard against instability (e.g. extreme resonance near Nyquist)
        if (Double.isNaN(out) || Double.isInfinite(out)) {
            x1 = x2 = y1 = y2 = 0;
            return 0f;
        }

        x2 = x1;  x1 = in;
        y2 = y1;  y1 = out;
        return (float) out;
    }

    public void reset() { x1 = x2 = y1 = y2 = 0; }
}
