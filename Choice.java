/** One entry of a drop-down list: a stored value plus the text the user sees. */
public final class Choice {
    public final String value;
    public final String label;

    public Choice(String value, String label) {
        this.value = value;
        this.label = label;
    }

    @Override public String toString() { return label; }
}
