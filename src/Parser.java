import java.util.ArrayList;
import java.util.List;

public class Parser {

    private static class ParseError extends RuntimeException{}

    List<Token> tokens;
    int current;
    public Parser(List<Token> tokens){
        this.tokens=tokens;
        current=0;
    }

    List<Stmt> parse(){
        List<Stmt> statements=new ArrayList<>();
        while(!isAtEnd()){
            statements.add(declaration());
        }
        return statements;
    }

    private Stmt declaration(){
        try{
            if(match(TokenType.VAR,TokenType.STRING_KEYWORD,TokenType.INT_KEYWORD,TokenType.DOUBLE_KEYWORD,TokenType.BOOL_KEYWORD))
                return varDeclaration(previous());
            return statement();
        }catch (ParseError error){
            synchronize();
            return null;
        }
    }

    private Stmt varDeclaration(Token varType){
        Token name=consume(TokenType.IDENTIFIER,"Expect variable name.");

        Expr initializer=null;
        if(match(TokenType.EQUAL)){
            initializer=expression();
        }
        consume(TokenType.SEMICOLON,"Expect ';' after variable declaration.");
        return new Stmt.Var(name,varType,initializer);
    }


    private Expr expression(){
        return assignment();
    }

    private Expr assignment(){
        Expr expr=equality();
        if(match(TokenType.EQUAL)){
            Token equals=previous();
            Expr value=assignment();

            if(expr instanceof Expr.Variable){
                Token name=((Expr.Variable)expr).name;
                return new Expr.Assign(name,value);
            }
            error(equals,"Invalid assignment target.");
        }
        return expr;
    }

    private Stmt statement(){
        if(match(TokenType.PRINT))return printStatement();
        return expressionStatement();
    }
    private Stmt printStatement(){
        Expr value=expression();
        consume(TokenType.SEMICOLON,"Expect ';' after value.");
        return new Stmt.Print(value);
    }
    private Stmt expressionStatement(){
        Expr expr=expression();
        consume(TokenType.SEMICOLON, "Expect ';' after expression.");
        return new Stmt.Expression(expr);
    }
    private Expr equality(){
        Expr left=comparison();
        while(match(TokenType.EQUAL_EQUAL,TokenType.BANG_EQUAL)){
            left = new Expr.Binary(left,previous(),comparison());
        }
        return left;
    }

    private Expr comparison(){
        Expr left=term();
        while(match(TokenType.GREATER,TokenType.GREATER_EQUAL,TokenType.LESS,TokenType.LESS_EQUAL)){
            left=new Expr.Binary(left,previous(),term());
        }

        return left;
    }

    private Token consume(TokenType type, String message){
        if(match(type)){
            return previous();
        }
        throw error(current(),message);
    }

    private Expr term(){
        Expr left=factor();
        while(match(TokenType.PLUS,TokenType.MINUS)){
            left=new Expr.Binary(left,previous(),factor());
        }
        return left;
    }

    private Expr factor(){
        Expr left=unary();
        while(match(TokenType.STAR,TokenType.SLASH)){
            left=new Expr.Binary(left,previous(),unary());
        }
        return left;
    }

    private Expr unary(){
        if(match(TokenType.BANG,TokenType.MINUS)){
            return new Expr.Unary(previous(),unary());
        }
        return primary();
    }

    private Expr primary(){
        if(match(TokenType.TRUE))return new Expr.Literal(true);
        if(match(TokenType.FALSE))return new Expr.Literal(false);
        if(match(TokenType.NULL))return new Expr.Literal(null);

        if(match(TokenType.STRING,TokenType.INT,TokenType.DOUBLE))return new Expr.Literal(previous().literal);
        if(match(TokenType.IDENTIFIER))return new Expr.Variable(previous());

        if(match(TokenType.LEFT_PAREN)){
            Expr expr=expression();
            consume(TokenType.RIGHT_PAREN,"Expected ')'");
            return new Expr.Grouping(expr);
        }
        if(match(TokenType.LEFT_BRACKET)){
            Expr expr=array();
            consume(TokenType.RIGHT_BRACKET,"Expected ']'");
            return expr;
        }

        throw error(current(),"Expect expression.");
    }

    private Expr array(){
        ArrayList<Expr> exprs=new ArrayList<>();
        if(current().type==TokenType.RIGHT_BRACKET){
            return new Expr.Array(exprs);
        }
        exprs.add(expression());
        while(match(TokenType.COMMA)){
            exprs.add(expression());
        }
        return new Expr.Array(exprs);
    }

    private void synchronize() {
        advance();

        while (!isAtEnd()) {
            if (previous().type == TokenType.SEMICOLON) return;

            switch (current().type) {
                case TokenType.VAR:
                case TokenType.PRINT:
                /*case TokenType.SELECT:
                case TokenType.FROM:
                case TokenType.WHERE:
                case TokenType.JOIN:
                case TokenType.LEFTJOIN:
                case TokenType.ORDERBY:
                case TokenType.ASC:*/
                    return;
            }

            advance();
        }
    }

    private Token current(){
        return tokens.get(current);
    }

    private Token previous(){
        return tokens.get(current-1);
    }

    private boolean isAtEnd(){
        if(tokens.get(current).type==TokenType.EOF)return true;
        return false;
    }

    private void advance(){
        if(!isAtEnd())current++;
    }

    private boolean match(TokenType... types){
        for(TokenType type:types){
            if(type==current().type){
                advance();
                return true;
            }
        }
        return false;
    }

    private ParseError error(Token token, String message){
        L9Q.error(token,message);
        return new ParseError();
    }

}
