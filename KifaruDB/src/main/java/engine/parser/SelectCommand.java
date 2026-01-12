package engine.parser;

public class SelectCommand implements SqlCommand {
    public String tableName;
    public String whereColumn;
    public String whereValue;
}