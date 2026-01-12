package engine.parser;

public class InsertCommand implements SqlCommand {
    public String tableName;
    public String[] values;
}