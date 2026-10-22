import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public abstract class Expr {
    interface Visitor <R>{
        R visitLiteralExpr(Literal expr);
        R visitBinaryExpr(Binary binary);
        R visitUnaryExpr(Unary unary);
        R visitGroupingExpr(Grouping grouping);
        R visitArrayExpr(Array array);
        R visitVariableExpr(Variable var);
        R visitAssignExpr(Assign assign);
        R visitCallExpr(Call call);
        R visitMethodCallExpr(MethodCall call);
        R visitIdentifierExpr(Identifier expr);
    }
    static class Literal extends Expr{
        Literal(Object value){
            this.value=value;
        }

        @Override
        <R> R accept(Visitor<R> visitor){
            return visitor.visitLiteralExpr(this);
        }

        final Object value;
    }
    static class Binary extends Expr{
        Binary(Expr left, Token operator, Expr right){
            this.left=left;
            this.operator=operator;
            this.right=right;
        }

        @Override
        <R> R accept(Visitor<R> visitor){
            return visitor.visitBinaryExpr(this);
        }

        final Expr left;
        final Token operator;
        final Expr right;
    }
    static class Unary extends Expr{
        Unary(Token operator, Expr expr){
            this.operator=operator;
            this.expr=expr;
        }

        @Override
        <R> R accept(Visitor<R> visitor){
            return visitor.visitUnaryExpr(this);
        }

        final Token operator;
        final Expr expr;
    }
    static class Grouping extends Expr{
        Grouping(Expr expr){
            this.expr=expr;
        }

        @Override
        <R> R accept(Visitor<R> visitor){
            return visitor.visitGroupingExpr(this);
        }

        final Expr expr;
    }

    static class Array extends Expr{
        Array(ArrayList<Expr> array){
            this.array=array;
        }

        @Override
        <R> R accept(Visitor<R> visitor){
            return visitor.visitArrayExpr(this);
        }

        final ArrayList<Expr> array;
    }

    static class Variable extends Expr{
        Variable(Token name){
            this.name=name;
        }

        @Override
        <R> R accept(Visitor<R> visitor){return visitor.visitVariableExpr(this);}

        final Token name;
    }

    static class Assign extends Expr{
        Assign(Token name, Expr value){
            this.name=name;
            this.value=value;
        }

        @Override
        <R> R accept(Visitor<R> visitor){return visitor.visitAssignExpr(this);}
        final Token name;
        final Expr value;
    }

    static class Call extends Expr{
        Call(Token name, Token paren, List<Expr> arguments){
            this.name=name;
            this.paren=paren;
            this.arguments=arguments;
        }
        @Override
        <R> R accept(Visitor<R> visitor){return visitor.visitCallExpr(this);}
        final Token name;
        final Token paren;
        final List<Expr> arguments;
    }

    static class MethodCall extends Expr{
        MethodCall(Expr receiver, Token name, Token paren, List<Expr> arguments){
            this.receiver=receiver;
            this.name=name;
            this.paren=paren;
            this.arguments=arguments;
        }
        @Override
        <R> R accept(Visitor<R> visitor){return visitor.visitMethodCallExpr(this);}
        final Expr receiver;
        final Token name;
        final Token paren;//mozda mi ovo nije potrebno
        final List<Expr> arguments;
    }

    static class Identifier extends Expr{
        Identifier(Token name){
            this.name=name;
        }

        @Override
        <R> R  accept(Visitor<R> visitor){return visitor.visitIdentifierExpr(this);}

        final Token name;
    }
    abstract <R> R accept(Visitor<R> visitor);

}
