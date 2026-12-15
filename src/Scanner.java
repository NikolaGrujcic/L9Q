import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Scanner {
    private final String source;
    private final List<Token> tokens=new ArrayList<>();
    private int start = 0;
    private int current = 0;
    private int line = 1;
    private static final Map<String, TokenType> keywords;

    static{
        keywords=new HashMap<>();
        keywords.put("and", TokenType.AND);
        keywords.put("or", TokenType.OR);

        keywords.put("string", TokenType.STRING_KEYWORD);
        keywords.put("int",TokenType.INT_KEYWORD);
        keywords.put("double",TokenType.DOUBLE_KEYWORD);
        keywords.put("bool",TokenType.BOOL_KEYWORD);
        keywords.put("var",TokenType.VAR);
        keywords.put("table",TokenType.TABLE_KEYWORD);

        keywords.put("select", TokenType.SELECT);
        keywords.put("from", TokenType.FROM);
        keywords.put("where", TokenType.WHERE);
        keywords.put("col", TokenType.COL);
        keywords.put("join", TokenType.JOIN);
        keywords.put("leftjoin",TokenType.LEFTJOIN);
        keywords.put("orderby", TokenType.ORDERBY);
        keywords.put("as", TokenType.AS);

        keywords.put("true", TokenType.TRUE);
        keywords.put("false", TokenType.FALSE);

        keywords.put("create",TokenType.CREATE);
        keywords.put("insert",TokenType.INSERT);
        keywords.put("into",TokenType.INTO);

        keywords.put("null", TokenType.NULL);

        keywords.put("print",TokenType.PRINT);


    }
    Scanner(String source){
        this.source=source;
    }

    List<Token> scanTokens(){
        while(!isAtEnd()){
            start=current;
            scanToken();
        }
        tokens.add(new Token(TokenType.EOF, "", line, null));
        return tokens;
    }
    private void scanToken(){//dot
        char current=advance();
        switch (current){
            case '(':
                addToken(TokenType.LEFT_PAREN);
                break;
            case ')':
                addToken(TokenType.RIGHT_PAREN);
                break;
            case '[':
                addToken(TokenType.LEFT_BRACKET);
                break;
            case ']':
                addToken(TokenType.RIGHT_BRACKET);
                break;
            case ',':
                addToken(TokenType.COMMA);
                break;
            case '+':
                addToken(TokenType.PLUS);
                break;
            case '-':
                addToken(TokenType.MINUS);
                break;
            case ';':
                addToken(TokenType.SEMICOLON);
                break;
            case '.':
                addToken(TokenType.DOT);
                break;
            case '/':
                if(match('/')){
                    while(!isAtEnd()){
                        if(peek()=='\n')break;
                        advance();
                    }
                    break;
                }
                else if(match('*')){
                    comment();
                    break;
                }
                addToken(TokenType.SLASH);
                break;
            case '*':
                addToken(TokenType.STAR);
                break;
            case '!':
                addToken(match('=')?TokenType.BANG_EQUAL:TokenType.BANG);
                break;
            case '=':
                addToken(match('=')?TokenType.EQUAL_EQUAL:TokenType.EQUAL);
                break;
            case '>':
                addToken(match('=')?TokenType.GREATER_EQUAL:TokenType.GREATER);
                break;
            case '<':
                addToken(match('=')?TokenType.LESS_EQUAL:TokenType.LESS);
                break;
            case ' ':
            case '\r':
            case '\t':
                break;
            case '\n':
                line++;
                break;
            case '"':
                string();
                break;
            default:
                if(isNumber(current)){
                    number();
                }
                else if(isAlpha(current))
                    identifier();
                else {
                    L9Q.error(line, "Unexpected character!");
                }

            break;
        }
    }
    private void string(){
        while(!isAtEnd()){
            char c=advance();
            if(c=='"'){
                String val=source.substring(start+1,current-1);
                addToken(TokenType.STRING,val);
                return;
            }
            if(c=='\n')line++;
        }
        L9Q.error(line, "Unterminated string.");
    }
    private void number(){
        while(isNumber(peek())) advance();
        boolean decimal = peek()=='.' && isNumber(peekNext());
        if(decimal){
            advance();
            while(isNumber(peek())) advance();
        }
        String text=source.substring(start,current);
        try{
            if(decimal){
                double value=Double.parseDouble(text);
                if(!Double.isFinite(value)) throw new NumberFormatException();
                addToken(TokenType.DOUBLE,value);
            }else{
                addToken(TokenType.INT,Integer.parseInt(text));
            }
        }catch (NumberFormatException e){
            L9Q.error(line, "Number out of range: " + text);
        }
    }

    private char advance(){
        return source.charAt(current++);
    }
    private char peek(){
        if(isAtEnd())return '\0';
        else return source.charAt(current);
    }
    private char peekNext(){
        if(current+1>=source.length()) return '\0';
        return source.charAt(current+1);
    }
    private boolean match(char c){
        if(!isAtEnd() && source.charAt(current)==c){
            current++;
            return true;
        }
        return false;
    }
    private boolean isAtEnd(){
        if(current>=source.length())return true;
        return false;
    }
    private void addToken(TokenType type){
        addToken(type,null);
    }
    private void addToken(TokenType type, Object literal){
        String txt=source.substring(start,current);
        tokens.add(new Token(type,txt,line,literal));
    }
    private boolean isNumber(char c){
        return c >= '0' && c <= '9';
    }

    private boolean isAlpha(char c){
        return c>='a' && c<='z' || c>='A' && c<='Z' || c=='_';
    }

    private boolean isAlphaNum(char c){
        return isNumber(c) || isAlpha(c);
    }

    private void comment(){
        int level=1;
        while(!isAtEnd() && level>=1){
            char c=advance();
            if(c=='\n')line++;
            if(c=='/' && match('*'))
                level++;
            if(c=='*' && match('/'))
                level--;
        }
        if(level!=0){
            L9Q.error(line, "Comment not closed!");
        }
    }


    private void identifier(){
        while(isAlphaNum(peek()))advance();
        String res=source.substring(start,current);
        addToken(keywords.getOrDefault(res.toLowerCase(Locale.ROOT), TokenType.IDENTIFIER), res);
    }

}
