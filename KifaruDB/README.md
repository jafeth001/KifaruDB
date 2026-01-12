# KifaruDB — Simple RDBMS demo

This project is a minimal, RDBMS written in Java. Features:

- CREATE TABLE with simple column types (INT, TEXT)
- INSERT, SELECT, UPDATE, DELETE
- PRIMARY and UNIQUE constraints
- Basic in-memory indexing for fast lookups on unique/primary columns
- Simple INNER JOIN support (single condition: `a.col = b.col`)
- Interactive REPL (`engine.repl.Main`) and a tiny `HttpServer` demo (`engine.web.WebApp`) with CRUD endpoints

## Build

Run:

```
mvn -q -f ./pom.xml test-compile
```

## REPL

Start the REPL:

```
mvn -q -f ./pom.xml exec:java -Dexec.mainClass="engine.repl.Main"
```

Sample commands:

```
CREATE TABLE users (id INT PRIMARY, name TEXT, email TEXT UNIQUE);
INSERT INTO users VALUES (1, 'Alice', 'alice@example.com');
INSERT INTO users VALUES (2, 'Bob', 'bob@example.com');
SELECT * FROM users;
UPDATE users SET name = 'Bobby' WHERE id = 2;
DELETE FROM users WHERE id = 1;
```

Join example (assumes `orders` table exists with `user_id`):

```
SELECT * FROM users JOIN orders ON users.id = orders.user_id;
```

## Web demo

Start the web demo (runs HTTP server on port 8080):

```
Open the demo UI at http://localhost:8080/ to interact with the `users` API.

Endpoints (JSON/form-encoded):

- GET /users — list users
- GET /users?id=2 — get user by id
- POST /users — create user (body: `id=3&name=Carol&email=carol@example.com`)
- PUT /users?id=3 — update user (body: `name=Caroline`)
- DELETE /users?id=3 — delete user


