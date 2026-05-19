public enum FilterType {
    LOW_PASS("Low Pass"), HIGH_PASS("High Pass"), BAND_PASS("Band Pass");
    private final String label;
    FilterType(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
