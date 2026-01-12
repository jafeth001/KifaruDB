package engine.repl;

import engine.core.*;
import engine.model.*;
import engine.parser.*;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        Database db = new Database();

        System.out.println("=== KifaruDB REPL ===");

        while (true) {
            System.out.print("kifaru> ");
            String input = sc.nextLine();
            if (input.equalsIgnoreCase("exit")) break;

            try {
                SqlCommand cmd = SqlParser.parse(input);

                if (cmd instanceof CreateTableCommand c) {
                    db.executeCreateTable(c);
                    System.out.println("Table created: " + c.tableName);
                }

                if (cmd instanceof InsertCommand i) {
                    db.executeInsert(i);
                    System.out.println("Row inserted: " + String.join(",", i.values));
                }

                if (cmd instanceof SelectCommand s) {
                    TableEngine engine = db.executeSelect(s);
                    var res = engine.select(s);
                    System.out.println("RESULT:");
                    // print header
                    var cols = engine.getSchemaColumns();
                    System.out.println(cols.stream().map(c->c.name).toList());
                    for (var r : res.rows) System.out.println(r);
                }

                if (cmd instanceof JoinCommand j) {
                    var leftEngine = db.executeSelect(new SelectCommand(){ { tableName = j.leftTable; } });
                    var rightEngine = db.executeSelect(new SelectCommand(){ { tableName = j.rightTable; } });
                    var res = db.executeJoin(j);
                    System.out.println("JOIN RESULT:");
                    // print combined header
                    var leftCols = leftEngine.getSchemaColumns();
                    var rightCols = rightEngine.getSchemaColumns();
                    var header = new java.util.ArrayList<String>();
                    for (var c : leftCols) header.add(j.leftTable + "." + c.name);
                    for (var c : rightCols) header.add(j.rightTable + "." + c.name);
                    System.out.println(header);
                    for (var r : res.rows) System.out.println(r);
                }

                if (cmd instanceof UpdateCommand u) {
                    db.executeUpdate(u);
                    System.out.println("Rows updated in " + u.tableName);
                }

                if (cmd instanceof DeleteCommand d) {
                    db.executeDelete(d);
                    System.out.println("Rows deleted from " + d.tableName);
                }

            } catch (Exception ex) {
                System.out.println("ERROR: " + ex.getMessage());
            }
        }
    }
}
