import java.io.IOException;
import java.lang.reflect.Array;
import java.util.Arrays;

public class generateAst {
    static void main() throws IOException {
        defineAst("Expr", Arrays.asList(
                "Binary     : Expr left, Token operator, Expr right",
                "Unary      : Token operator, Expr right",
                "Grouping   : Expr expression",
                "Literal    : Object literal",
                "Array      : List<Expr> values"
        ));
    }
    public static void defineAst(String baseName, List<String> types){

    }
}
