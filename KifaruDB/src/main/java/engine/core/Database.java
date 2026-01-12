package engine.core;

import engine.model.*;
import engine.parser.*;

import java.util.HashMap;
import java.util.Map;

public class Database {
    private final Map<String, TableEngine> tables = new HashMap<>();

    public void executeCreateTable(CreateTableCommand cmd) {
        TableSchema schema = new TableSchema(cmd.tableName);
        cmd.columns.forEach(schema::addColumn);
        TableEngine engine = new TableEngine(schema);
        tables.put(cmd.tableName.toLowerCase(), engine);
    }

    public void executeInsert(InsertCommand cmd) throws Exception {
        TableEngine engine = tables.get(cmd.tableName.toLowerCase());
        if (engine == null) {
            throw new Exception("Table '" + cmd.tableName + "' does not exist");
        }
        engine.insert(cmd.values);
    }

    public TableEngine executeSelect(SelectCommand cmd) throws Exception {
        TableEngine engine = tables.get(cmd.tableName.toLowerCase());
        if (engine == null) {
            throw new Exception("Table '" + cmd.tableName + "' does not exist");
        }
        return engine;
    }

    public void executeUpdate(UpdateCommand cmd) throws Exception {
        TableEngine engine = tables.get(cmd.tableName.toLowerCase());
        if (engine == null) {
            throw new Exception("Table '" + cmd.tableName + "' does not exist");
        }
        engine.update(cmd);
    }

    public void executeDelete(DeleteCommand cmd) throws Exception {
        TableEngine engine = tables.get(cmd.tableName.toLowerCase());
        if (engine == null) {
            throw new Exception("Table '" + cmd.tableName + "' does not exist");
        }
        engine.delete(cmd);
    }

    public Page executeJoin(JoinCommand cmd) throws Exception {
        TableEngine left = tables.get(cmd.leftTable.toLowerCase());
        TableEngine right = tables.get(cmd.rightTable.toLowerCase());
        if (left == null || right == null) throw new Exception("Table does not exist");

        Integer leftIdx = left.getColumnIndex(cmd.leftColumn);
        Integer rightIdx = right.getColumnIndex(cmd.rightColumn);
        if (leftIdx == null || rightIdx == null) throw new Exception("Join column does not exist");

        Page result = new Page();
        for (var lr : left.getPage().rows) {
            for (var rr : right.getPage().rows) {
                if (lr.get(leftIdx).equals(rr.get(rightIdx))) {
                    // concatenate rows
                    var combined = new java.util.ArrayList<String>();
                    combined.addAll(lr);
                    combined.addAll(rr);
                    result.rows.add(combined);
                }
            }
        }
        return result;
    }
    public boolean tableExists(String tableName) {
        return tables.containsKey(tableName.toLowerCase());
    }
}
