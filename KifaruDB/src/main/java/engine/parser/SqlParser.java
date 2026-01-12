package engine.parser;

import engine.model.*;

public class SqlParser {

    public static SqlCommand parse(String sql) {
        sql = sql.trim();

        if (sql.endsWith(";")) {
            sql = sql.substring(0, sql.length() - 1).trim();
        }

        if (sql.startsWith("CREATE TABLE")) {
            CreateTableCommand cmd = new CreateTableCommand();
            cmd.tableName = sql.split(" ")[2];

            String cols = sql.substring(sql.indexOf("(") + 1, sql.lastIndexOf(")"));
            for (String part : cols.split(",")) {
                String[] c = part.trim().split(" ");
                Column col = new Column(
                        c[0],
                        ColumnType.valueOf(c[1]),
                        part.contains("PRIMARY"),
                        part.contains("UNIQUE")
                );
                cmd.columns.add(col);
            }
            return cmd;
        }

   if (sql.startsWith("SELECT") && sql.contains("JOIN")) {
    JoinCommand cmd = new JoinCommand();
    // Extract FROM ... JOIN ... ON ...
    String fromPart = sql.split("FROM")[1].trim();

    // left table is before JOIN
    String leftPart = fromPart.split("JOIN")[0].trim();
    cmd.leftTable = leftPart.split(" ")[0];

    // extract right table and ON condition
    if (fromPart.contains("ON")) {
        String joinPart = fromPart.split("JOIN")[1].trim();
        String rightTable = joinPart.split("ON")[0].trim().split(" ")[0];
        cmd.rightTable = rightTable;

        String joinCondition = joinPart.split("ON")[1].trim();
        cmd.joinCondition = joinCondition;

        // parse condition like "a.id = b.user_id" or "left.id = right.id"
        String[] sides = joinCondition.split("=");
        if (sides.length == 2) {
            String leftSide = sides[0].trim();
            String rightSide = sides[1].trim();
            // column names may be prefixed with table alias/name
            cmd.leftColumn = leftSide.contains(".") ? leftSide.split("\\.")[1] : leftSide;
            cmd.rightColumn = rightSide.contains(".") ? rightSide.split("\\.")[1] : rightSide;
        }
    }
    return cmd;
}


        if (sql.startsWith("SELECT")) {
            SelectCommand cmd = new SelectCommand();
            cmd.tableName = sql.split("FROM")[1].trim().split(" ")[0];

            if (sql.contains("WHERE")) {
                String[] w = sql.split("WHERE")[1].split("=");
                cmd.whereColumn = w[0].trim();
                cmd.whereValue = w[1].replace("'", "").trim();
            }
            return cmd;
        }

        if (sql.startsWith("INSERT INTO")) {
            InsertCommand cmd = new InsertCommand();
            // INSERT INTO table VALUES (v1, 'v2', 'v3')
            String[] parts = sql.split("VALUES");
            cmd.tableName = sql.split(" ")[2];
            String vals = parts[1].trim();
            vals = vals.substring(vals.indexOf("(") + 1, vals.lastIndexOf(")"));
            String[] raw = vals.split(",");
            for (int i = 0; i < raw.length; i++) raw[i] = raw[i].trim().replace("'", "").replace("\"", "");
            cmd.values = raw;
            return cmd;
        }
        if (sql.startsWith("UPDATE")) {
            UpdateCommand cmd = new UpdateCommand();
            String[] parts = sql.split("SET|WHERE");
            cmd.tableName = parts[0].split(" ")[1];

            String setPart = parts[1].trim();
            String[] setParts = setPart.split("=");
            cmd.setColumn = setParts[0].trim();
            cmd.setValue = setParts[1].replace("'", "").trim();

            if (parts.length > 2) {
                String wherePart = parts[2].trim();
                String[] whereParts = wherePart.split("=");
                cmd.whereColumn = whereParts[0].trim();
                cmd.whereValue = whereParts[1].replace("'", "").trim();
            }
            return cmd;
        }

        if (sql.startsWith("DELETE")) {
            DeleteCommand cmd = new DeleteCommand();
            String[] parts = sql.split("FROM|WHERE");
            cmd.tableName = parts[1].trim().split(" ")[0];

            String wherePart = parts[2].trim();
            String[] whereParts = wherePart.split("=");
            cmd.whereColumn = whereParts[0].trim();
            cmd.whereValue = whereParts[1].replace("'", "").trim();
            return cmd;
        }


        throw new RuntimeException("Invalid SQL");
    }
}