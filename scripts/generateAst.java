import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class generateAst {
    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: generateAst <output directory>");
        }
        Path output = Path.of(args[0]);
        Files.createDirectories(output);
        defineAst(output, "Expr", List.of(
                "Literal: Object value",
                "Binary: Expr left, Token operator, Expr right",
                "Unary: Token operator, Expr expr",
                "Grouping: Expr expr",
                "Array: ArrayList<Expr> array",
                "Variable: Token name",
                "Assign: Token name, Expr value",
                "Call: Token name, Token paren, List<Expr> arguments",
                "MethodCall: Expr receiver, Token name, Token paren, List<Expr> arguments",
                "Identifier: Token name"
        ));
        defineAst(output, "Stmt", List.of(
                "Expression: Expr expression",
                "Print: Expr expression",
                "Var: Token name, Token type, Expr initializer",
                "TableDecl: Token name, Token type, List<String> columns"
        ));
    }

    public static void defineAst(Path output, String baseName, List<String> types) throws IOException {
        StringBuilder code = new StringBuilder("import java.util.ArrayList;\nimport java.util.List;\n\n");
        if (baseName.equals("Expr")) code.append("public ");
        code.append("abstract class ").append(baseName).append(" {\n");
        code.append("    interface Visitor<R> {\n");
        for (String type : types) {
            String name = type.split(":", 2)[0].trim();
            code.append("        R visit").append(name).append(baseName)
                    .append('(').append(name).append(" value);\n");
        }
        code.append("    }\n\n");

        for (String type : types) {
            String[] parts = type.split(":", 2);
            if (parts.length != 2) throw new IllegalArgumentException("Invalid AST type: " + type);
            String name = parts[0].trim();
            String[] fields = parts[1].trim().split(", ");
            List<String> fieldNames = new ArrayList<>();
            code.append("    static class ").append(name).append(" extends ")
                    .append(baseName).append(" {\n");
            for (String field : fields) {
                int space = field.lastIndexOf(' ');
                if (space < 0) throw new IllegalArgumentException("Invalid AST field: " + field);
                String fieldName = field.substring(space + 1);
                fieldNames.add(fieldName);
                code.append("        final ").append(field).append(";\n");
            }
            code.append("\n        ").append(name).append('(').append(parts[1].trim()).append(") {\n");
            for (String fieldName : fieldNames) {
                code.append("            this.").append(fieldName).append(" = ")
                        .append(fieldName).append(";\n");
            }
            code.append("        }\n\n")
                    .append("        @Override\n        <R> R accept(Visitor<R> visitor) {\n")
                    .append("            return visitor.visit").append(name).append(baseName)
                    .append("(this);\n        }\n    }\n\n");
        }
        code.append("    abstract <R> R accept(Visitor<R> visitor);\n}\n");
        Files.writeString(output.resolve(baseName + ".java"), code.toString());
    }
}
