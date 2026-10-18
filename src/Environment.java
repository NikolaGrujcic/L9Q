import java.util.HashMap;
import java.util.Map;

public class Environment {//Potrebna implementacija static stvari i to
    private final Map<String,Object> values=new HashMap<>();

    Object get(Token name){
        if(values.containsKey(name.lexeme)){
            return values.get(name.lexeme);
        }

        throw new RuntimeError(name, "Undefined variable '" + name.lexeme + "'.");
    }

    void assign(Token name, Object value){
        if(values.containsKey(name.lexeme)){
            values.put(name.lexeme,value);
            return;
        }
        throw new RuntimeError(name,"Undefined variable '" + name.lexeme + "'.");
    }

    void define(Token name, Object value){
        if(values.containsKey(name.lexeme)){
            throw new RuntimeError(name,"Variable '" + name.lexeme + "' already defined");
        }
        values.put(name.lexeme,value);
    }

}
