import java.io.Serializable;

public class SynthPreset implements Serializable {
    private static final long serialVersionUID = 1L;

    private String       name        = "Untitled";
    private WaveformType waveform    = WaveformType.SINE;
    private float        frequency   = 440f;
    private float        detune      = 0f;
    private float        volume      = 0.8f;
    private float        attack      = 0.05f;
    private float        decay       = 0.20f;
    private float        sustain     = 0.70f;
    private float        release     = 0.40f;
    private float        cutoff      = 8000f;
    private float        resonance   = 1.0f;
    private FilterType   filterType  = FilterType.LOW_PASS;
    private float        lfoRate     = 0f;
    private float        lfoDepth    = 0f;

    // ── Getters ──────────────────────────────────────────────────
    public String       getName()       { return name; }
    public WaveformType getWaveform()   { return waveform; }
    public float        getFrequency()  { return frequency; }
    public float        getDetune()     { return detune; }
    public float        getVolume()     { return volume; }
    public float        getAttack()     { return attack; }
    public float        getDecay()      { return decay; }
    public float        getSustain()    { return sustain; }
    public float        getRelease()    { return release; }
    public float        getCutoff()     { return cutoff; }
    public float        getResonance()  { return resonance; }
    public FilterType   getFilterType() { return filterType; }
    public float        getLfoRate()    { return lfoRate; }
    public float        getLfoDepth()   { return lfoDepth; }

    // ── Setters ──────────────────────────────────────────────────
    public void setName(String v)           { name       = v; }
    public void setWaveform(WaveformType v) { waveform   = v; }
    public void setFrequency(float v)       { frequency  = v; }
    public void setDetune(float v)          { detune     = v; }
    public void setVolume(float v)          { volume     = v; }
    public void setAttack(float v)          { attack     = v; }
    public void setDecay(float v)           { decay      = v; }
    public void setSustain(float v)         { sustain    = v; }
    public void setRelease(float v)         { release    = v; }
    public void setCutoff(float v)          { cutoff     = v; }
    public void setResonance(float v)       { resonance  = v; }
    public void setFilterType(FilterType v) { filterType = v; }
    public void setLfoRate(float v)         { lfoRate    = v; }
    public void setLfoDepth(float v)        { lfoDepth   = v; }

    @Override
    public String toString() { return name; }
}
