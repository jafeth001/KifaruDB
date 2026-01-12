package engine.parser;

public class UpdateCommand implements SqlCommand {
    public String tableName;
    public String setColumn;
    public String setValue;
    public String whereColumn;
    public String whereValue;
}