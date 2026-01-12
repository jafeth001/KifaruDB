package engine.parser;

public class DeleteCommand implements SqlCommand {
    public String tableName;
    public String whereColumn;
    public String whereValue;
}