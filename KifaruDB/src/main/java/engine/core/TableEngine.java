package engine.core;

import engine.model.*;
import engine.parser.*;

import java.util.ArrayList;
import java.util.List;

public class TableEngine {

    private TableSchema schema;
    private Page page = new Page();

    // indexes: columnIndex -> (value -> list of row references)
    private java.util.Map<Integer, java.util.Map<String, java.util.List<java.util.List<String>>>> indexes = new java.util.HashMap<>();

    public TableEngine(TableSchema schema) {
        this.schema = schema;
        // create indexes for UNIQUE or PRIMARY columns
        for (int i = 0; i < schema.columns.size(); i++) {
            Column c = schema.columns.get(i);
            if (c.unique || c.primary) createIndex(i);
        }
    }

    private void createIndex(int colIdx) {
        var map = new java.util.HashMap<String, java.util.List<java.util.List<String>>>();
        for (var row : page.rows) {
            String val = row.get(colIdx);
            map.computeIfAbsent(val, k -> new java.util.ArrayList<>()).add(row);
        }
        indexes.put(colIdx, map);
    }

    public void insert(String[] values) throws Exception {
        if (values.length != schema.columns.size())
            throw new Exception("Column count mismatch");

        java.util.List<String> row = new java.util.ArrayList<>();
        for (String v : values) row.add(v);

        // enforce primary/unique using indexes
        for (int i = 0; i < schema.columns.size(); i++) {
            Column col = schema.columns.get(i);
            if (col.primary && (row.get(i) == null || row.get(i).isEmpty())) {
                throw new Exception("PRIMARY key cannot be null or empty: " + col.name);
            }
            if (col.unique || col.primary) {
                var idx = indexes.get(i);
                if (idx != null && idx.containsKey(row.get(i)))
                    throw new Exception("UNIQUE constraint violation: " + col.name);
            }
        }

        page.rows.add(row);
        // update indexes
        for (var e : indexes.entrySet()) {
            int col = e.getKey();
            String val = row.get(col);
            e.getValue().computeIfAbsent(val, k -> new java.util.ArrayList<>()).add(row);
        }
    }

    public Page select(SelectCommand cmd) throws Exception {
        if (cmd.whereColumn == null) return page;

        Integer colIndex = schema.columnIndex.get(cmd.whereColumn);
        if (colIndex == null) {
            throw new Exception("Column '" + cmd.whereColumn + "' does not exist");
        }

        // use index if present
        var idx = indexes.get(colIndex);
        Page filtered = new Page();
        if (idx != null) {
            var list = idx.get(cmd.whereValue);
            if (list != null) filtered.rows.addAll(list);
            return filtered;
        }

        for (var row : page.rows) {
            if (row.get(colIndex).equals(cmd.whereValue))
                filtered.rows.add(row);
        }
        return filtered;
    }

    public void update(UpdateCommand cmd) throws Exception {
        Integer whereColIndex = schema.columnIndex.get(cmd.whereColumn);
        Integer setColIndex = schema.columnIndex.get(cmd.setColumn);

        if (whereColIndex == null || setColIndex == null) {
            throw new Exception("Column does not exist");
        }

        for (var row : new java.util.ArrayList<>(page.rows)) {
            if (row.get(whereColIndex).equals(cmd.whereValue)) {
                String oldVal = row.get(setColIndex);
                // check unique constraint on new value
                Column setCol = schema.columns.get(setColIndex);
                if (setCol.unique || setCol.primary) {
                    var idx = indexes.get(setColIndex);
                    if (idx != null && idx.containsKey(cmd.setValue) && !idx.get(cmd.setValue).contains(row))
                        throw new Exception("UNIQUE constraint violation: " + setCol.name);
                }
                // update indexes
                var idx = indexes.get(setColIndex);
                if (idx != null) {
                    var list = idx.get(oldVal);
                    if (list != null) list.remove(row);
                    idx.computeIfAbsent(cmd.setValue, k -> new java.util.ArrayList<>()).add(row);
                }
                row.set(setColIndex, cmd.setValue);
            }
        }
    }

    public void delete(DeleteCommand cmd) throws Exception {
        Integer colIndex = schema.columnIndex.get(cmd.whereColumn);
        if (colIndex == null) {
            throw new Exception("Column does not exist");
        }

        java.util.Iterator<java.util.List<String>> it = page.rows.iterator();
        while (it.hasNext()) {
            var row = it.next();
            if (row.get(colIndex).equals(cmd.whereValue)) {
                // remove from indexes
                for (var e : indexes.entrySet()) {
                    int c = e.getKey();
                    var map = e.getValue();
                    var list = map.get(row.get(c));
                    if (list != null) list.remove(row);
                }
                it.remove();
            }
        }
    }


    public Page getPage() { return page; }

    public Integer getColumnIndex(String name) { return schema.columnIndex.get(name); }

    public java.util.List<Column> getSchemaColumns() { return java.util.Collections.unmodifiableList(schema.columns); }
}