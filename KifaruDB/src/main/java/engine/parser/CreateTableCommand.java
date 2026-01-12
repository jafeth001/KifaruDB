package engine.parser;

import engine.model.*;
import java.util.*;

public class CreateTableCommand implements SqlCommand {
    public String tableName;
    public List<Column> columns = new ArrayList<>();
}