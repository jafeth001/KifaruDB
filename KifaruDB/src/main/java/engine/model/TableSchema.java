package engine.model;

import java.util.*;

public class TableSchema {
    public String tableName;
    public List<Column> columns = new ArrayList<>();
    public Map<String, Integer> columnIndex = new HashMap<>();

    public TableSchema(String tableName) {
        this.tableName = tableName;
    }

    public void addColumn(Column col) {
        columnIndex.put(col.name, columns.size());
        columns.add(col);
    }
}