package engine.model;

public class Column {
    public String name;
    public ColumnType type;
    public boolean primary;
    public boolean unique;

    public Column(String name, ColumnType type, boolean primary, boolean unique) {
        this.name = name;
        this.type = type;
        this.primary = primary;
        this.unique = unique;
    }
}