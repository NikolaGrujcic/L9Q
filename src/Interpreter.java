import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Interpreter implements Expr.Visitor<Object>,Stmt.Visitor<Void>{
    private Environment environment=new Environment();
    private final Map<String, L9QCallable> functions=new HashMap<>();
    private Table whereTable;
    private List<Object> whereRow;

    Interpreter(){
        functions.put("clock", new L9QCallable(){
            @Override
            public int arity(){return 0;}

            @Override
            public Object call(List<Object> arguments){
                return (double)System.currentTimeMillis()/1000.0;
            }
        });
    }

    void interpret(List<Stmt> statements){
        try{
            for(Stmt statement:statements){
                execute(statement);
            }
        }catch (RuntimeError error){
            L9Q.runtimeError(error);
        }
    }
    private void execute(Stmt stmt){
        stmt.accept(this);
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
                checkNumberOperand(expr.operator,right);
                if(right instanceof Integer){
                    try{return Math.negateExact((int)right);}
                    catch(ArithmeticException error){throw new RuntimeError(expr.operator,"Integer overflow.");}
                }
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
        if(expr.operator.type==TokenType.OR){
            if(isTruthy(left))return true;
            return isTruthy(evaluate(expr.right));
        }
        if(expr.operator.type==TokenType.AND){
            if(!isTruthy(left))return false;
            return isTruthy(evaluate(expr.right));
        }
        Object right=evaluate(expr.right);
        switch(expr.operator.type){
            case PLUS:
                if(sameClass(left,right,Boolean.class))
                    return (boolean)left || (boolean) right;
                if(sameClass(left,right,Integer.class))
                    return checkedInteger(expr.operator, (int)left, (int)right);
                if(sameClass(left,right,String.class))
                    return (String)left +(String)right;
                else if(sameClass(left,right,Number.class))
                    return ((Number)left).doubleValue()+((Number)right).doubleValue();
                throw new RuntimeError(expr.operator,"Operands must be two numbers, two booleans, or two strings.");
            case STAR:
                if(sameClass(left,right,Boolean.class))
                    return (boolean)left && (boolean) right;
                if(sameClass(left,right,Integer.class))
                    return checkedInteger(expr.operator, (int)left, (int)right);
                else if(sameClass(left,right,Number.class))
                    return ((Number)left).doubleValue()*((Number)right).doubleValue();
                throw new RuntimeError(expr.operator,"Operands must be two numbers or two booleans.");
            case MINUS:
                checkNumberOperands(expr.operator,left,right);
                if(sameClass(left,right,Integer.class))
                    return checkedInteger(expr.operator, (int)left, (int)right);
                return ((Number)left).doubleValue()-((Number)right).doubleValue();
            case SLASH:
                checkNumberOperands(expr.operator,left,right);
                if(((Number)right).doubleValue()==0.0){
                    throw new RuntimeError(expr.operator,"Division by zero.");
                }
                if(sameClass(left,right,Integer.class)){
                    if((int)left==Integer.MIN_VALUE && (int)right==-1){
                        throw new RuntimeError(expr.operator,"Integer overflow.");
                    }
                    return (int)left/(int)right;
                }
                return ((Number)left).doubleValue()/((Number)right).doubleValue();
            case GREATER:
                checkNumberOperands(expr.operator,left,right);
                if(sameClass(left,right,Integer.class))
                    return (int)left>(int)right;
                return ((Number)left).doubleValue()>((Number)right).doubleValue();
            case LESS:
                checkNumberOperands(expr.operator,left,right);
                if(sameClass(left,right,Integer.class))
                    return (int)left<(int)right;
                return ((Number)left).doubleValue()<((Number)right).doubleValue();
            case GREATER_EQUAL:
                checkNumberOperands(expr.operator,left,right);
                if(sameClass(left,right,Integer.class))
                    return (int)left>=(int)right;
                return ((Number)left).doubleValue()>=((Number)right).doubleValue();
            case LESS_EQUAL:
                checkNumberOperands(expr.operator,left,right);
                if(sameClass(left,right,Integer.class))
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

    private int checkedInteger(Token operator, int left, int right){
        try{
            return switch(operator.type){
                case PLUS -> Math.addExact(left,right);
                case MINUS -> Math.subtractExact(left,right);
                case STAR -> Math.multiplyExact(left,right);
                default -> throw new IllegalStateException("Unexpected integer operator: " + operator.type);
            };
        }catch(ArithmeticException error){
            throw new RuntimeError(operator,"Integer overflow.");
        }
    }

    private Boolean isEqual(Object left, Object right){
        if(left==null && right==null){
            return true;
        }
        if(left==null)
            return false;
        if(left instanceof Number && right instanceof Number){
            return ((Number)left).doubleValue()==((Number)right).doubleValue();
        }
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
    public Object visitVariableExpr(Expr.Variable expr){
        return environment.get(expr.name);
    }

    @Override
    public Object visitIdentifierExpr(Expr.Identifier expr){
        return null;
    }

    private Boolean sameClass(Object left, Object right, Class<?> type){return type.isInstance(left) && type.isInstance(right); }

    @Override
    public Void visitExpressionStmt(Stmt.Expression stmt){
        evaluate(stmt.expression);
        return null;
    }
    @Override
    public Void visitPrintStmt(Stmt.Print stmt){
        Object value=evaluate(stmt.expression);
        System.out.println(stringify(value));
        return null;
    }
    @Override
    public Void visitVarStmt(Stmt.Var stmt){
        Object value=null;
        if(stmt.initializer!=null){
            value=evaluate(stmt.initializer);
        }
        environment.define(stmt.name,stmt.type,value);
        return null;
    }
    @Override
    public Void visitTableDeclStmt(Stmt.TableDecl stmt){
        Table table=new Table(stmt.name,stmt.name.lexeme,stmt.columns);
        environment.define(stmt.name,stmt.type,table);
        return null;
    }
    @Override
    public Object visitAssignExpr(Expr.Assign expr){
        Object value = evaluate(expr.value);
        environment.assign(expr.name,value);
        return value;
    }
    @Override
    public Object visitCallExpr(Expr.Call expr){
        if(expr.name.type==TokenType.COL){
            if(whereTable==null){
                throw new RuntimeError(expr.name,"col can only be used inside where.");
            }
            String name=whereColumnName(expr);
            return whereRow.get(whereTable.columnIndex(expr.name,name));
        }
        L9QCallable function=functions.get(expr.name.lexeme);
        if(function==null){
            throw new RuntimeError(expr.name,"Undefined function '" + expr.name.lexeme + "'.");
        }
        if(expr.arguments.size()!=function.arity()){
            throw new RuntimeError(expr.paren, "Expected " + function.arity() +
                    " arguments but got " + expr.arguments.size() + ".");
        }
        List<Object> arguments=new ArrayList<>();
        for(Expr argument:expr.arguments){
            arguments.add(evaluate(argument));
        }
        return function.call(arguments);
    }

    private String whereColumnName(Expr.Call expr){
        if(expr.arguments.size()!=1 || !(expr.arguments.get(0) instanceof Expr.Literal)
                || !(((Expr.Literal)expr.arguments.get(0)).value instanceof String)){
            throw new RuntimeError(expr.name,"col expects one string literal column name.");
        }
        return (String)((Expr.Literal)expr.arguments.get(0)).value;
    }

    private void validateWhereColumns(Expr condition, Table table){
        if(condition instanceof Expr.Call){
            Expr.Call call=(Expr.Call)condition;
            if(call.name.type==TokenType.COL){
                table.columnIndex(call.name,whereColumnName(call));
            }else{
                for(Expr argument:call.arguments) validateWhereColumns(argument,table);
            }
        }else if(condition instanceof Expr.Binary){
            Expr.Binary binary=(Expr.Binary)condition;
            validateWhereColumns(binary.left,table);
            validateWhereColumns(binary.right,table);
        }else if(condition instanceof Expr.Unary){
            validateWhereColumns(((Expr.Unary)condition).expr,table);
        }else if(condition instanceof Expr.Grouping){
            validateWhereColumns(((Expr.Grouping)condition).expr,table);
        }else if(condition instanceof Expr.Array){
            for(Expr item:((Expr.Array)condition).array) validateWhereColumns(item,table);
        }else if(condition instanceof Expr.Assign){
            validateWhereColumns(((Expr.Assign)condition).value,table);
        }else if(condition instanceof Expr.MethodCall){
            Expr.MethodCall method=(Expr.MethodCall)condition;
            validateWhereColumns(method.receiver,table);
            if(method.name.type!=TokenType.WHERE){
                for(Expr argument:method.arguments) validateWhereColumns(argument,table);
            }
        }
    }

    @Override
    public Object visitMethodCallExpr(Expr.MethodCall expr){
        Object receiver=evaluate(expr.receiver);
        if(!(receiver instanceof Table)){
            throw new RuntimeError(expr.name,"Method '" + expr.name.lexeme + "' can only be called on a table.");
        }

        if(expr.name.type==TokenType.SELECT){
            List<Object> columns=new ArrayList<>();
            for(Expr argument:expr.arguments){
                columns.add(evaluate(argument));
            }
            if(columns.size()==1 && columns.get(0) instanceof List<?>){
                return ((Table)receiver).select(expr.name,(List<?>)columns.get(0));
            }
            return ((Table)receiver).select(expr.name,columns);
        }

        if(expr.name.type==TokenType.WHERE){
            if(expr.arguments.size()!=1){
                throw new RuntimeError(expr.paren,"where expects one condition.");
            }
            Table table=(Table)receiver;
            validateWhereColumns(expr.arguments.get(0),table);
            return table.where(expr.name,row -> {
                Table previousTable=whereTable;
                List<Object> previousRow=whereRow;
                whereTable=table;
                whereRow=row;
                try{
                    Object result=evaluate(expr.arguments.get(0));
                    if(!(result instanceof Boolean)){
                        throw new RuntimeError(expr.name,"where condition must be a boolean.");
                    }
                    return (Boolean)result;
                }finally{
                    whereTable=previousTable;
                    whereRow=previousRow;
                }
            });
        }

        if(expr.name.type==TokenType.INSERT){
            if(expr.arguments.size()!=1){
                throw new RuntimeError(expr.paren,"insert expects one list of rows.");
            }
            Object rows=evaluate(expr.arguments.get(0));
            if(!(rows instanceof List<?>)){
                throw new RuntimeError(expr.name,"insert expects a list of rows.");
            }
            return ((Table)receiver).insert(expr.name,(List<?>)rows);
        }

        if(expr.name.type==TokenType.JOIN || expr.name.type==TokenType.LEFTJOIN){
            boolean leftJoin=expr.name.type==TokenType.LEFTJOIN;
            String methodName=leftJoin ? "leftjoin" : "join";
            if(expr.arguments.size()!=3 && (leftJoin || expr.arguments.size()!=1)){
                throw new RuntimeError(expr.paren,methodName + " expects a table and two column names"
                        + (leftJoin ? "." : ", or just a table for a cross join."));
            }
            Object other=evaluate(expr.arguments.get(0));
            if(!(other instanceof Table)){
                throw new RuntimeError(expr.name,methodName + " expects a table.");
            }
            if(expr.arguments.size()==1){
                return ((Table)receiver).join(expr.name,(Table)other);
            }
            Object leftColumn=evaluate(expr.arguments.get(1));
            Object rightColumn=evaluate(expr.arguments.get(2));
            if(!(leftColumn instanceof String) || !(rightColumn instanceof String)){
                throw new RuntimeError(expr.name,methodName + " column names must be strings.");
            }
            if(leftJoin){
                return ((Table)receiver).leftJoin(expr.name,(Table)other,(String)leftColumn,(String)rightColumn);
            }
            return ((Table)receiver).join(expr.name,(Table)other,(String)leftColumn,(String)rightColumn);
        }

        if(expr.name.type==TokenType.AS){
            if(expr.arguments.size()!=1){
                throw new RuntimeError(expr.paren,"as expects one table name.");
            }
            Object newName=evaluate(expr.arguments.get(0));
            if(!(newName instanceof String)){
                throw new RuntimeError(expr.name,"as expects a string table name.");
            }
            return ((Table)receiver).as(expr.name,(String)newName);
        }

        if(expr.name.type==TokenType.ORDERBY){
            if(expr.arguments.size()!=1){
                throw new RuntimeError(expr.paren,"orderby expects one column name.");
            }
            Object column=evaluate(expr.arguments.get(0));
            if(!(column instanceof String)){
                throw new RuntimeError(expr.name,"orderby expects a string column name.");
            }
            return ((Table)receiver).orderBy(expr.name,(String)column);
        }

        throw new RuntimeError(expr.name,"Method '" + expr.name.lexeme + "' is not implemented yet.");
    }


}
