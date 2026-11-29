/** Describes one input on a record form. */
public class Field {
    public enum Type { TEXT, INT, LONGTEXT, ENUM, LOOKUP, USER_ID }

    public final String column;
    public final Type type;
    public final String[] options;
    public String label;

    // only used by LOOKUP fields (a drop-down filled from another table)
    public String refTable, refValueCol, refLabelCol;
    public boolean numeric;

    private Field(String column, Type type, String[] options) {
        this.column = column;
        this.type = type;
        this.options = options;
        this.label = Theme.pretty(column);
    }

    public static Field text(String c)      { return new Field(c, Type.TEXT, null); }
    public static Field num(String c)       { return new Field(c, Type.INT, null); }
    public static Field longText(String c)  { return new Field(c, Type.LONGTEXT, null); }
    /** Hidden field: filled in automatically with the default Dungeon Master. */
    public static Field userId(String c)    { return new Field(c, Type.USER_ID, null); }
    public static Field choice(String c, String... opts) { return new Field(c, Type.ENUM, opts); }

    /** Drop-down that lists rows of another table (a foreign key). */
    public static Field lookup(String c, String refTable, String refValueCol, String refLabelCol, boolean numeric) {
        Field f = new Field(c, Type.LOOKUP, null);
        f.refTable = refTable;
        f.refValueCol = refValueCol;
        f.refLabelCol = refLabelCol;
        f.numeric = numeric;
        return f;
    }

    /** Friendly caption shown above the input. */
    public Field label(String l) { this.label = l; return this; }
}
