public class Interpreter implements Expr.Visitor<Object>{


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

    private Boolean isTruthy(Object object){
        if(object==null)return false;
        if(object instanceof Boolean && !(Boolean)object)return false;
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
            case MINUS:
                if(bothInt(left,right))
                    return (int)left-(int)right;
                return ((Number)left).doubleValue()-((Number)right).doubleValue();
            case STAR:
                if(bothInt(left,right))
                    return (int)left*(int)right;
                return ((Number)left).doubleValue()*((Number)right).doubleValue();
            case SLASH:
                if(bothInt(left,right))
                    return (int)left/(int)right;
                return ((Number)left).doubleValue()/((Number)right).doubleValue();
            case PLUS:
                if(bothInt(left,right))
                    return (int)left+(int)right;
                if(left instanceof String && right instanceof String)
                    return String.join((String)left,(String)right);
                return ((Number)left).doubleValue()+((Number)right).doubleValue();
            case GREATER:
                if(bothInt(left,right))
                    return (int)left>(int)right;
                return ((Number)left).doubleValue()>((Number)right).doubleValue();
            case LESS:
                if(bothInt(left,right))
                    return (int)left<(int)right;
                return ((Number)left).doubleValue()<((Number)right).doubleValue();
            case GREATER_EQUAL:
                if(bothInt(left,right))
                    return (int)left>=(int)right;
                return ((Number)left).doubleValue()>=((Number)right).doubleValue();
            case LESS_EQUAL:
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
        return null;
    }

    @Override
    public Object visitIdentifierExpr(Expr.Identifier expr){
        return null;
    }

    private Boolean bothInt(Object left, Object right){
        if(left instanceof Integer && right instanceof Integer)return true;
        return false;
    }

}
