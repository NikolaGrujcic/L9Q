import java.util.ArrayList;

public class Interpreter implements Expr.Visitor<Object>{

    void interpret(Expr expression){
        try{
            Object value=evaluate(expression);
            System.out.println(stringify(value));
        }catch (RuntimeError error){
            L9Q.runtimeError(error);
        }
    }

    private String stringify(Object object){
        if(object==null)return "NULL";
        return object.toString();
    }

    @Override
    public Object visitLiteralExpr(Expr.Literal expr){
        return expr.value;
    }

    @Override
    public Object visitUnaryExpr(Expr.Unary expr) {
        Object right = evaluate(expr.expr);
        switch (expr.operator.type) {
            case MINUS:

                if(right instanceof Integer)return -(int) right;
                else return -(double) right;
            case BANG:
                return !isTruthy(right);
        }
        return null;
    }

    private void checkNumberOperand(Token operator, Object operand){
        if(operand instanceof Double || operand instanceof Integer)
            return;
        throw new RuntimeError(operator,"Operand must be a number");
    }

    private Boolean isTruthy(Object object){
        if(object==null)
            return false;
        if(object instanceof Boolean && !(Boolean)object)
            return false;
        return true;
    }

    @Override
    public Object visitGroupingExpr(Expr.Grouping expr){
        return evaluate(expr.expr);
    }

    private Object evaluate(Expr expr){
        return expr.accept(this);
    }

    @Override
    public Object visitBinaryExpr(Expr.Binary expr){
        Object left=evaluate(expr.left);
        Object right=evaluate(expr.right);
        switch(expr.operator.type){
            case PLUS:
                if(bothInt(left,right))
                    return (int)left+(int)right;
                if(left instanceof String && right instanceof String)
                    return (String)left +(String)right;
                else if(bothNumber(left,right))
                    return ((Number)left).doubleValue()+((Number)right).doubleValue();
                throw new RuntimeError(expr.operator,"Operands must be two numbers, or two strings");

            case MINUS:
                checkNumberOperands(expr.operator,left,right);
                if(bothInt(left,right))
                    return (int)left-(int)right;
                return ((Number)left).doubleValue()-((Number)right).doubleValue();
            case STAR:
                checkNumberOperands(expr.operator,left,right);
                if(bothInt(left,right))
                    return (int)left*(int)right;
                return ((Number)left).doubleValue()*((Number)right).doubleValue();
            case SLASH:
                checkNumberOperands(expr.operator,left,right);
                if(bothInt(left,right))
                    return (int)left/(int)right;
                return ((Number)left).doubleValue()/((Number)right).doubleValue();
            case GREATER:
                checkNumberOperands(expr.operator,left,right);
                if(bothInt(left,right))
                    return (int)left>(int)right;
                return ((Number)left).doubleValue()>((Number)right).doubleValue();
            case LESS:
                checkNumberOperands(expr.operator,left,right);
                if(bothInt(left,right))
                    return (int)left<(int)right;
                return ((Number)left).doubleValue()<((Number)right).doubleValue();
            case GREATER_EQUAL:
                checkNumberOperands(expr.operator,left,right);
                if(bothInt(left,right))
                    return (int)left>=(int)right;
                return ((Number)left).doubleValue()>=((Number)right).doubleValue();
            case LESS_EQUAL:
                checkNumberOperands(expr.operator,left,right);
                if(bothInt(left,right))
                    return (int)left<=(int)right;
                return ((Number)left).doubleValue()<=((Number)right).doubleValue();

            case EQUAL_EQUAL:
                return isEqual(left,right);
            case BANG_EQUAL:
                return !isEqual(left,right);

        }
        return null;
    }

    private void checkNumberOperands(Token operator, Object left, Object right){
        if((left instanceof Double || left instanceof Integer) && (right instanceof Double || right instanceof Integer))
            return;
        throw new RuntimeError(operator, "Operands must be numbers.");
    }

    private Boolean isEqual(Object left, Object right){
        if(left==null && right==null){
            return true;
        }
        if(left==null)
            return false;
        return left.equals(right);
    }


    @Override
    public Object visitArrayExpr(Expr.Array expr){
        ArrayList<Object> array=new ArrayList<>(expr.array.size());
        for(int i=0;i<expr.array.size();i++){
            array.add(evaluate(expr.array.get(i)));
        }
        return array;
    }

    @Override
    public Object visitIdentifierExpr(Expr.Identifier expr){
        return null;
    }

    private Boolean bothInt(Object left, Object right){
        return left instanceof Integer && right instanceof Integer;
    }
    private Boolean bothNumber(Object left, Object right){
        return left instanceof Number && right instanceof Number;
    }

}
