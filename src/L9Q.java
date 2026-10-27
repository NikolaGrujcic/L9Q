import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public class L9Q {
    private static final Interpreter interpreter=new Interpreter();
    static boolean hadError=false, hadRuntimeError=false;
    public static void main(String[] args) throws IOException {
        if(args.length>1){
            System.out.println("Usage: L9Q [script]");
            System.exit(11);
        }
        else if(args.length==1){
            runFile(args[0]);
        }
        else {
            runPrompt();
        }
    }

    public static void runPrompt() throws IOException {
        InputStreamReader input=new InputStreamReader(System.in, StandardCharsets.UTF_8);
        BufferedReader reader=new BufferedReader(input);
        while(true){
            System.out.print("> ");
            String line = reader.readLine();
            if(line==null)break;
            run(line);
        }
    }

    public static void runFile(String path) throws IOException{
        byte[] bytes=Files.readAllBytes(Paths.get(path));
        run(new String(bytes, StandardCharsets.UTF_8));
        if(hadError)System.exit(12);
        if(hadRuntimeError)System.exit(13);
    }
    public static void run(String source) throws IOException{
        hadError=false;
        hadRuntimeError=false;
        Scanner sc=new Scanner(source);
        List<Token> tokeni=sc.scanTokens();
        if(hadError)return;
        Parser parser = new Parser(tokeni);
        List<Stmt> statements=parser.parse();
        if(hadError)return;
        interpreter.interpret(statements);
    }
    static void error(int line, String message){
        report(line,"",message);
    }
    private static void report(int line, String where, String message){
        System.err.println("Error on line " + line + (where.isEmpty() ? "" : " " + where) + ": " + message);
        hadError=true;
    }
    static void error(Token token, String message){
        if(token.type==TokenType.EOF){
            report(token.line,"at the end", message);
        }else {
            report(token.line, "at '" + token.lexeme + "'",message);
        }
    }
    static void runtimeError(RuntimeError error){
        System.err.println(error.getMessage() + "\n[line " + error.token.line + "]");
        hadRuntimeError=true;
    }
}
