package engine.parser;

public class JoinCommand implements SqlCommand {
    public String leftTable;
    public String rightTable;
    public String joinCondition; // raw condition like "a.id = b.user_id"
    public String leftColumn;
    public String rightColumn;
}
