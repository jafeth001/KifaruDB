package engine.web;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import engine.core.Database;
import engine.parser.SqlParser;
import engine.parser.InsertCommand;
import engine.parser.SelectCommand;
import engine.parser.UpdateCommand;
import engine.parser.DeleteCommand;
import engine.core.TableEngine;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class WebApp {
    public static void main(String[] args) throws Exception {
        Database db = new Database();
        // create a users table
        var create = SqlParser.parse("CREATE TABLE users (id INT PRIMARY, name TEXT, email TEXT UNIQUE);");
        db.executeCreateTable((engine.parser.CreateTableCommand) create);

        // insert a sample user
        var ins = new InsertCommand();
        ins.tableName = "users";
        ins.values = new String[]{"1","Alice","alice@example.com"};
        db.executeInsert(ins);

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", (exchange) -> serveUI(exchange));
        server.createContext("/users", (exchange) -> handleUsers(exchange, db));
        server.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        System.out.println("WebApp running at http://localhost:8080/ (UI at /)");
        server.start();
    }

    private static void handleUsers(HttpExchange exchange, Database db) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            if (method.equalsIgnoreCase("GET")) {
                // list users or get by id
                URI uri = exchange.getRequestURI();
                Map<String,String> q = queryToMap(uri.getQuery());
                if (q.containsKey("id")) {
                    SelectCommand s = new SelectCommand();
                    s.tableName = "users";
                    s.whereColumn = "id";
                    s.whereValue = q.get("id");
                    var engine = db.executeSelect(s);
                    var page = engine.select(s);
                    String json = toJson(page, engine);
                    send(exchange, 200, json);
                } else {
                    SelectCommand s = new SelectCommand();
                    s.tableName = "users";
                    var engine = db.executeSelect(s);
                    var page = engine.getPage();
                    String json = toJson(page, engine);
                    send(exchange, 200, json);
                }
            } else if (method.equalsIgnoreCase("POST")) {
                // create user via form query params
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                var params = queryToMap(body);
                TableEngine engine = db.executeSelect(new SelectCommand(){ { tableName = "users"; } });
                var cols = engine.getSchemaColumns();
                String[] vals = new String[cols.size()];
                for (int i = 0; i < cols.size(); i++) {
                    vals[i] = params.getOrDefault(cols.get(i).name, "");
                }
                InsertCommand ic = new InsertCommand();
                ic.tableName = "users";
                ic.values = vals;
                db.executeInsert(ic);
                send(exchange,201,"{\"status\":\"created\"}");
            } else if (method.equalsIgnoreCase("PUT")) {
                // update user by id (id provided as query param)
                URI uri = exchange.getRequestURI();
                Map<String,String> q = queryToMap(uri.getQuery());
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                var params = queryToMap(body);
                if (!q.containsKey("id")) {
                    send(exchange,400,"{\"error\":\"id required\"}");
                    return;
                }
                String id = q.get("id");
                // support updating name or email
                for (var entry : params.entrySet()) {
                    UpdateCommand uc = new UpdateCommand();
                    uc.tableName = "users";
                    uc.setColumn = entry.getKey();
                    uc.setValue = entry.getValue();
                    uc.whereColumn = "id";
                    uc.whereValue = id;
                    db.executeUpdate(uc);
                }
                send(exchange,200,"{\"status\":\"updated\"}");
            } else if (method.equalsIgnoreCase("DELETE")) {
                URI uri = exchange.getRequestURI();
                Map<String,String> q = queryToMap(uri.getQuery());
                if (!q.containsKey("id")) {
                    send(exchange,400,"{\"error\":\"id required\"}");
                    return;
                }
                DeleteCommand dc = new DeleteCommand();
                dc.tableName = "users";
                dc.whereColumn = "id";
                dc.whereValue = q.get("id");
                db.executeDelete(dc);
                send(exchange,200,"{\"status\":\"deleted\"}");
            } else {
                send(exchange,405,"{\"error\":\"method not allowed\"}");
            }
        } catch (Exception ex) {
            send(exchange,500,"{\"error\":\"" + ex.getMessage().replace("\"","\\\"") + "\"}");
        }
    }

    private static void send(HttpExchange exchange, int status, String body) throws IOException {
        exchange.getResponseHeaders().add("Content-Type","application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, body.getBytes(StandardCharsets.UTF_8).length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static Map<String,String> queryToMap(String query){
        var map = new HashMap<String,String>();
        if (query == null || query.isEmpty()) return map;
        for (String part : query.split("&")) {
            String[] kv = part.split("=",2);
            if (kv.length == 2) map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8), URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return map;
    }

    private static String toJson(engine.model.Page page, TableEngine engine) {
        var cols = engine.getSchemaColumns();
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        boolean firstRow = true;
        for (var r : page.rows) {
            if (!firstRow) sb.append(",");
            firstRow = false;
            sb.append("{");
            for (int i = 0; i < cols.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append('\"').append(cols.get(i).name).append('\"').append(":\"").append(r.get(i)).append('\"');
            }
            sb.append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    private static void serveUI(HttpExchange exchange) throws java.io.IOException {
        var is = WebApp.class.getResourceAsStream("/static/index.html");
        if (is == null) {
            String msg = "UI resource not found";
            exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(500, msg.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
            try (var os = exchange.getResponseBody()) { os.write(msg.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
            return;
        }
        byte[] body = is.readAllBytes();
        exchange.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(200, body.length);
        try (var os = exchange.getResponseBody()) { os.write(body); }
    }
}
