import java.util.List;

abstract class Stmt {
    interface Visitor<R> {
        R visitExpressionStmt(Expression stmt);
        R visitPrintStmt(Print stmt);
        R visitVarStmt(Var stmt);
        R visitTableDeclStmt(TableDecl stmt);
    }

    static class Expression extends Stmt {
        Expression(Expr expression){
            this.expression = expression;
        }

        @Override
        <R> R accept(Visitor<R> visitor) {
            return visitor.visitExpressionStmt(this);
        }

        final Expr expression;
    }
    static class Print extends Stmt {
        Print(Expr expression){
            this.expression = expression;
        }

        @Override
        <R> R accept(Visitor<R> visitor) {
            return visitor.visitPrintStmt(this);
        }

        final Expr expression;
    }
    static class Var extends Stmt{
        Var(Token name, Token type, Expr initializer){
            this.name=name;
            this.type=type;
            this.initializer=initializer;
        }
        <R> R accept(Visitor<R> visitor){return visitor.visitVarStmt(this);}

        final Token name;
        final Token type;
        final Expr initializer;
    }

    static class TableDecl extends Stmt {
        TableDecl(Token name, Token type, List<String> columns) {
            this.name = name;
            this.type = type;
            this.columns = columns;
        }

        @Override
        <R> R accept(Visitor<R> visitor) {
            return visitor.visitTableDeclStmt(this);
        }

        final Token name;
        final Token type;
        final List<String> columns;
    }

    abstract <R> R accept(Visitor<R> visitor);
}
