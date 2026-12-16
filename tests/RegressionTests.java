import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

public class RegressionTests {
    private record Result(String output, String errors, boolean syntaxError, boolean runtimeError) {}
    private static int checks;

    public static void main(String[] args) throws Exception {
        scannerAndParser();
        expressionsAndVariables();
        runtimeErrors();
        tableOperations();
        queryIntegration();
        runnerState();
        System.out.println("Passed " + checks + " checks.");
    }

    private static Result run(String source) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        PrintStream originalErr = System.err;
        try {
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            System.setErr(new PrintStream(errors, true, StandardCharsets.UTF_8));
            L9Q.hadError = false;
            L9Q.hadRuntimeError = false;
            List<Token> tokens = new Scanner(source).scanTokens();
            if (!L9Q.hadError) {
                List<Stmt> statements = new Parser(tokens).parse();
                if (!L9Q.hadError) new Interpreter().interpret(statements);
            }
            return new Result(output.toString(StandardCharsets.UTF_8),
                    errors.toString(StandardCharsets.UTF_8), L9Q.hadError, L9Q.hadRuntimeError);
        } finally {
            System.setOut(originalOut);
            System.setErr(originalErr);
        }
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static void output(String source, String expected) {
        Result result = run(source);
        check(!result.syntaxError && !result.runtimeError, "Unexpected error: " + result.errors);
        check(result.output.replace("\r\n", "\n").equals(expected),
                "Output mismatch. Expected: " + expected + " Actual: " + result.output);
    }

    private static void syntaxError(String source, String expected) {
        Result result = run(source);
        check(result.syntaxError && !result.runtimeError, "Expected syntax error: " + source);
        check(result.errors.contains(expected), "Missing syntax error: " + result.errors);
    }

    private static void runtimeError(String source, String expected) {
        Result result = run(source);
        check(!result.syntaxError && result.runtimeError, "Expected runtime error: " + source);
        check(result.errors.contains(expected), "Missing runtime error: " + result.errors);
    }

    private static void scannerAndParser() {
        List<Token> tokens = new Scanner("var x = 1;\nprint 1.0;").scanTokens();
        check(tokens.get(0).type == TokenType.VAR, "var token");
        check(tokens.get(3).type == TokenType.INT, "integer token");
        check(tokens.get(6).type == TokenType.DOUBLE, "decimal token");
        check(tokens.get(6).line == 2, "line numbers start at one");
        syntaxError("print \"unfinished;", "Unterminated string.");
        syntaxError("/* unfinished", "Comment not closed!");
        syntaxError("print @;", "Unexpected character!");
        syntaxError("print 2147483648;", "Number out of range");
        syntaxError("table t();", "Expect at least one column name.");
        syntaxError("print (1 + 2;", "Expected ')'");
        syntaxError("print col;", "Expect '(' after col.");
        output("/* outer /* inner */ done */ print 7;", "7\n");
    }

    private static void expressionsAndVariables() {
        output("print 1 + 2 * 3; print 7 / 2; print 1.0 + 2; print 1 == 1.0;",
                "7\n3\n3.0\ntrue\n");
        output("var value = 1; value = \"text\"; print value; int x = 2; x = 3; print x;",
                "text\n3\n");
        output("double d = 1.0; string s = \"ok\"; bool b = true;"
                + "print d; print s; print b;", "1.0\nok\ntrue\n");
        output("print true or missing; print false and missing; print null == null;",
                "true\nfalse\ntrue\n");
        runtimeError("int x = \"text\";", "Cannot initialize variable");
        runtimeError("int x = 1; x = \"text\";", "Cannot assign value of a different type");
    }

    private static void runtimeErrors() {
        runtimeError("print -\"bad\";", "Operand must be a number");
        runtimeError("print 1 / 0;", "Division by zero.");
        runtimeError("print 1.0 / 0.0;", "Division by zero.");
        runtimeError("print 2147483647 + 1;", "Integer overflow.");
        runtimeError("print 100000 * 100000;", "Integer overflow.");
        runtimeError("print -(-2147483647 - 1);", "Integer overflow.");
        runtimeError("print (-2147483647 - 1) / -1;", "Integer overflow.");
        runtimeError("print unknown;", "Undefined variable");
        runtimeError("print clock(1);", "Expected 0 arguments");
    }

    private static void tableOperations() {
        Token at = new Token(TokenType.JOIN, "join", 1, null);
        Table left = new Table(at, "left",  List.of("id", "name"));
        left.addRow(at, List.of(1, "Ada"));
        left.addRow(at, List.of(2, "Bob"));
        left.addRow(at, Arrays.asList(null, "No key"));
        Table right = new Table(at, "right",  List.of("id", "tag"));
        right.addRow(at, List.of(1.0, "red"));
        right.addRow(at, List.of(1.0, "green"));
        Table cross = left.join(at, right);
        check(cross.rowCount() == 6, "cross join row count");
        check(cross.columns().equals(List.of("id", "name", "right.id", "tag")), "cross join columns");
        check(cross.columnIndex(at, "id") == 0 && cross.columnIndex(at, "right.id") == 2, "qualified columns");
        check(cross.select(at, List.of("right.id", "tag")).columnCount() == 2, "select qualified column");
        check(cross.orderBy(at, "id").rowCount() == 6, "order by qualified column");
        check(left.join(at, left).columns().equals(List.of("id", "name", "left.id", "left.name")), "self join");
        check(cross.name().equals("left_right"), "join result name");
        Table aliased = right.as(at, "p");
        check(aliased.name().equals("p") && aliased.rowCount() == 2 && right.name().equals("right"), "alias copies");
        check(left.join(at, aliased).columns().equals(List.of("id", "name", "p.id", "tag")), "join with alias");
        check(left.join(at, left.as(at, "l2")).columns().equals(List.of("id", "name", "l2.id", "l2.name")), "self join alias");
        expectTableError(() -> right.as(at, ""), "Table name cannot be empty.");
        expectTableError(() -> new Table(at, null, List.of("id")), "Table name cannot be empty.");
        expectTableError(() -> new Table(at, " ", List.of("id")), "Table name cannot be empty.");
        check(cross.join(at, new Table(at, "third", List.of("id", "x"))).columns()
                .equals(List.of("id", "name", "right.id", "tag", "third.id", "x")), "chained join");
        check(cross.orderBy(at, "name").rowCount() == 6, "sort joined table");
        Table inner = left.join(at, right, "id", "id");
        check(inner.rowCount() == 2 && inner.columnCount() == 3, "keyed join matches numbers");
        Table outer = left.leftJoin(at, right, "id", "id");
        check(outer.rowCount() == 4, "left join row count");
        check(outer.row(at, 2).equals(Arrays.asList(2, "Bob", null)), "unmatched right values");
        check(outer.row(at, 3).equals(Arrays.asList(null, "No key", null)), "null key is unmatched");
        check(left.select(at, List.of("name")).columnCount() == 1, "select column");
        check(left.rowCount() == 3, "queries do not mutate source");
        Table empty = new Table(at, "empty", List.of("id", "tag"));
        check(left.leftJoin(at, empty, "id", "id").rowCount() == 3, "empty right table");
        expectTableError(() -> left.insert(at, List.of(List.of(3, "Cal"), List.of(4))),
                "Expected 2 values for a row.");
        check(left.rowCount() == 3, "failed insert is atomic");
        expectTableError(() -> new Table(at, "t", List.of("id", "id")), "Duplicate column name: id");
    }

    private static void queryIntegration() {
        Result filtered = run("table people(\"name\", \"age\");"
                + "people.insert([[\"Ada\", 20], [\"Bob\", 17], [\"Cal\", 20]]);"
                + "print people.where(col(\"age\") >= 18 and col(\"name\") != \"Cal\");"
                + "print people;");
        check(!filtered.syntaxError && !filtered.runtimeError, "filter failed: " + filtered.errors);
        String[] tables = filtered.output.replace("\r\n", "\n").split("\n\n");
        check(tables.length == 2, "expected filtered and original tables");
        check(tables[0].contains("Ada") && !tables[0].contains("Bob")
                && !tables[0].contains("Cal"), "filtered rows");
        check(tables[1].contains("Ada") && tables[1].contains("Bob")
                && tables[1].contains("Cal"), "original rows remain");
        Result qualified = run("table a(\"id\"); table b(\"id\");"
                + "a.insert([[1]]); b.insert([[1], [2]]);"
                + "print a.join(b).where(col(\"b.id\") == 2);");
        check(!qualified.syntaxError && !qualified.runtimeError
                && qualified.output.contains("b.id") && qualified.output.contains("| 2"),
                "filter qualified name: " + qualified.errors);
        Result uniqueColumn = run("table a(\"id\", \"name\"); table b(\"id\");"
                + "a.insert([[1, \"Ada\"]]); b.insert([[2]]);"
                + "print a.join(b).where(col(\"name\") == \"Ada\");");
        check(!uniqueColumn.syntaxError && !uniqueColumn.runtimeError
                && uniqueColumn.output.contains("Ada"), "filter unique name on duplicate schema");
        runtimeError("table a(\"id\"); print a.where(col(\"missing\") == 1);",
                "Unknown column: missing");
        runtimeError("table a(\"id\"); a.insert([[1]]); print a.where(col(\"id\"));",
                "where condition must be a boolean.");
        Result alias = run("table a(\"id\"); a.insert([[1], [2]]);"
                + "print a.join(a.as(\"b\"), \"id\", \"id\").where(col(\"id\") == 2);"
                + "print a.join(a.as(\"b\")).where(col(\"b.id\") == 2);");
        check(!alias.syntaxError && !alias.runtimeError, "alias in program: " + alias.errors);
        Result declared = run("table a(\"id\"); a.insert([[1], [2]]);"
                + "table b = a.where(col(\"id\") == 2); print b;");
        check(!declared.syntaxError && !declared.runtimeError && declared.output.contains("| 2  |")
                && !declared.output.contains("| 1  |"), "table from expression: " + declared.errors);
        runtimeError("table t = 5;", "Cannot initialize variable");
        syntaxError("table t;", "Expect '(' or '=' after table name.");
        runtimeError("table a(\"id\"); print a.as(1);", "as expects a string table name.");
        runtimeError("table a(\"id\"); table b(\"id\"); print a.leftjoin(b);",
                "leftjoin expects a table and two column names.");
        Result nested = run("table a(\"id\"); table b(\"other\");"
                + "a.insert([[1]]); b.insert([[1]]);"
                + "print a.where(b.where(col(\"other\") == 1) != null);");
        check(!nested.syntaxError && !nested.runtimeError && nested.output.contains("| 1  |"),
                "nested where uses its own table: " + nested.errors);
    }

    private static void runnerState() throws Exception {
        PrintStream originalOut = System.out;
        PrintStream originalErr = System.err;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            System.setErr(new PrintStream(new ByteArrayOutputStream()));
            L9Q.run("print -\"bad\";");
            check(L9Q.hadRuntimeError, "runner records runtime error");
            L9Q.run("print 1;");
            check(!L9Q.hadRuntimeError && !L9Q.hadError, "runner resets errors between runs");
            check(output.toString(StandardCharsets.UTF_8).equals("1" + System.lineSeparator()),
                    "runner continues after runtime error");
        } finally {
            System.setOut(originalOut);
            System.setErr(originalErr);
        }
    }

    private static void expectTableError(Runnable operation, String expected) {
        try {
            operation.run();
            throw new AssertionError("Expected table error: " + expected);
        } catch (RuntimeError error) {
            check(error.getMessage().contains(expected), "Wrong table error: " + error.getMessage());
        }
    }
}
