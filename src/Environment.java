import java.util.HashMap;
import java.util.Map;

public class Environment {
    record Data(Object value,TokenType type){};
    private final Map<String,Data> values=new HashMap<>();

    Object get(Token name){
        if(values.containsKey(name.lexeme)){
            return values.get(name.lexeme).value;
        }

        throw new RuntimeError(name, "Undefined variable '" + name.lexeme + "'.");
    }

    void assign(Token name, Object value){
        if(values.containsKey(name.lexeme)){
            if(value==null){
                values.put(name.lexeme,new Data(null,values.get(name.lexeme).type));
                return;
            }
            boolean valid = switch (values.get(name.lexeme).type) {
                case INT_KEYWORD -> value instanceof Integer;
                case DOUBLE_KEYWORD -> value instanceof Double;
                case STRING_KEYWORD -> value instanceof String;
                case BOOL_KEYWORD -> value instanceof Boolean;
                case TABLE_KEYWORD -> value instanceof Table;
                case VAR -> true;
                default -> false;
            };
            if(valid){
                values.put(name.lexeme,new Data(value,values.get(name.lexeme).type));
                return;
            }
            else
                throw new RuntimeError(name, "Cannot assign value of a different type to '" +  name.lexeme + "'.");

        }
        throw new RuntimeError(name,"Undefined variable '" + name.lexeme + "'.");
    }

    void define(Token name, Token type, Object value){
        if(values.containsKey(name.lexeme)){
            throw new RuntimeError(name,"Variable '" + name.lexeme + "' already defined");
        }
        if(value==null){
            values.put(name.lexeme,new Data(null,type.type));
            return;
        }
        boolean valid=switch (type.type){
            case INT_KEYWORD -> value instanceof Integer;
            case DOUBLE_KEYWORD -> value instanceof Double;
            case STRING_KEYWORD -> value instanceof String;
            case BOOL_KEYWORD -> value instanceof Boolean;
            case TABLE_KEYWORD -> value instanceof Table;
            case VAR -> true;
            default -> false;
        };
        if(valid)
            values.put(name.lexeme,new Data(value,type.type));
        else {
            throw new RuntimeError(name, "Cannot initialize variable '" + name.lexeme + "' with a different type value.");
        }
    }

}
