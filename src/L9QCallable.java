import java.util.List;

interface L9QCallable {
    int arity();
    Object call(List<Object> arguments);
}
