public enum WaveformType {
    SINE("Sine"), SQUARE("Square"), SAWTOOTH("Sawtooth"), TRIANGLE("Triangle");
    private final String label;
    WaveformType(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
