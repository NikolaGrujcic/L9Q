import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

public class Table {
    private final List<String> columns;
    private final Map<String, Integer> columnIndices = new HashMap<>();
    private final List<List<Object>> rows = new ArrayList<>();
    private final String name;

    public Table(Token location, String name, List<String> columns) {
        if (columns == null) {
            throw new RuntimeError(location, "Columns cannot be null.");
        }
        if (name == null || name.isBlank()) {
            throw new RuntimeError(location, "Table name cannot be empty.");
        }
        this.name = name;
        List<String> names = new ArrayList<>(columns.size());
        for (String column : columns) {
            if (column == null || column.isBlank()) {
                throw new RuntimeError(location, "Column names cannot be empty.");
            }
            if (columnIndices.putIfAbsent(column, names.size()) != null) {
                throw new RuntimeError(location, "Duplicate column name: " + column);
            }
            names.add(column);
        }
        this.columns = Collections.unmodifiableList(names);
    }

    public String name() {
        return name;
    }

    // A copy of this table under another name; the data is copied, so the source is untouched.
    public Table as(Token location, String newName) {
        Table renamed = new Table(location, newName, columns);
        for (List<Object> row : rows) {
            renamed.addRow(location, row);
        }
        return renamed;
    }

    public List<String> columns() {
        return columns;
    }

    public int rowCount() {
        return rows.size();
    }

    public int columnCount() {
        return columns.size();
    }

    public int columnIndex(Token location, String name) {
        Integer index = columnIndices.get(name);
        if (index == null) {
            throw new RuntimeError(location, "Unknown column: " + name);
        }
        return index;
    }

    public void addRow(Token location, List<?> values) {
        if (values == null || values.size() != columns.size()) {
            throw new RuntimeError(location, "Expected " + columns.size() + " values for a row.");
        }
        rows.add(Collections.unmodifiableList(new ArrayList<>(values)));
    }

    public Table insert(Token location, List<?> newRows) {
        if (newRows == null) {
            throw new RuntimeError(location, "insert expects a list of rows.");
        }

        List<List<Object>> validatedRows = new ArrayList<>(newRows.size());
        for (Object value : newRows) {
            if (!(value instanceof List<?>)) {
                throw new RuntimeError(location, "Each row must be a list of values.");
            }
            List<?> row = (List<?>) value;
            if (row.size() != columns.size()) {
                throw new RuntimeError(location, "Expected " + columns.size() + " values for a row.");
            }
            validatedRows.add(new ArrayList<>(row));
        }

        for (List<Object> row : validatedRows) {
            addRow(location, row);
        }
        return this;
    }

    public List<Object> row(Token location, int index) {
        if (index < 0 || index >= rows.size()) {
            throw new RuntimeError(location, "Row index out of bounds: " + index);
        }
        return rows.get(index);
    }

    public List<List<Object>> rows() {
        return Collections.unmodifiableList(new ArrayList<>(rows));
    }

    public Object get(Token location, int rowIndex, String columnName) {
        return row(location, rowIndex).get(columnIndex(location, columnName));
    }

    public Table select(Token location, List<?> selectedColumns) {
        if (selectedColumns == null || selectedColumns.isEmpty()) {
            throw new RuntimeError(location, "select expects at least one column name.");
        }

        List<String> names = new ArrayList<>(selectedColumns.size());
        for (Object column : selectedColumns) {
            if (!(column instanceof String)) {
                throw new RuntimeError(location, "Column names must be strings.");
            }
            String name = (String) column;
            columnIndex(location, name);
            names.add(name);
        }

        Table selected = new Table(location, this.name, names);
        for (List<Object> row : rows) {
            List<Object> selectedValues = new ArrayList<>(names.size());
            for (String name : names) {
                selectedValues.add(row.get(columnIndex(location, name)));
            }
            selected.addRow(location, selectedValues);
        }
        return selected;
    }

    public Table where(Token location, Predicate<List<Object>> condition) {
        Table result = new Table(location, name, columns);
        for (List<Object> row : rows) {
            if (condition.test(row)) {
                result.addRow(location, row);
            }
        }
        return result;
    }

    public Table join(Token location, Table other) {
        Table result = new Table(location, name + "_" + other.name, joinedColumns(location, other, -1));

        for (List<Object> leftRow : rows) {
            for (List<Object> rightRow : other.rows) {
                List<Object> joinedRow = new ArrayList<>(leftRow);
                joinedRow.addAll(rightRow);
                result.addRow(location, joinedRow);
            }
        }
        return result;
    }

    public Table join(Token location, Table other, String leftColumn, String rightColumn) {
        return joinOn(location, other, leftColumn, rightColumn, false);
    }

    public Table leftJoin(Token location, Table other, String leftColumn, String rightColumn) {
        return joinOn(location, other, leftColumn, rightColumn, true);
    }

    private Table joinOn(Token location, Table other, String leftColumn, String rightColumn,
                         boolean retainUnmatchedLeft) {
        int leftIndex = columnIndex(location, leftColumn);
        int rightIndex = other.columnIndex(location, rightColumn);
        boolean sharedKeyName = leftColumn.equals(rightColumn);

        Table result = new Table(location, name + "_" + other.name, joinedColumns(location, other, sharedKeyName ? rightIndex : -1));

        for (List<Object> leftRow : rows) {
            Object leftKey = leftRow.get(leftIndex);
            boolean matched = false;
            if (leftKey != null) {
                for (List<Object> rightRow : other.rows) {
                    Object rightKey = rightRow.get(rightIndex);
                    if (rightKey == null || !equalKeys(leftKey, rightKey)) continue;

                    List<Object> joinedRow = new ArrayList<>(leftRow);
                    for (int i = 0; i < rightRow.size(); i++) {
                        if (!sharedKeyName || i != rightIndex) {
                            joinedRow.add(rightRow.get(i));
                        }
                    }
                    result.addRow(location, joinedRow);
                    matched = true;
                }
            }
            if (retainUnmatchedLeft && !matched) {
                List<Object> joinedRow = new ArrayList<>(leftRow);
                for (int i = 0; i < other.columns.size(); i++) {
                    if (!sharedKeyName || i != rightIndex) joinedRow.add(null);
                }
                result.addRow(location, joinedRow);
            }
        }
        return result;
    }

    // Column names of a join result (the result itself is named "left_right"). The left columns keep their names; a right column whose name is
    // already taken becomes "Table.column". The right column at skipRightIndex (a merged key) is left out.
    private List<String> joinedColumns(Token location, Table other, int skipRightIndex) {
        List<String> result = new ArrayList<>(columns);
        for (int i = 0; i < other.columns.size(); i++) {
            if (i == skipRightIndex) continue;
            String column = other.columns.get(i);
            if (columnIndices.containsKey(column)) {
                column = other.name + "." + column;
            }
            result.add(column);
        }
        return result;
    }

    private static boolean equalKeys(Object left, Object right) {
        if (left instanceof Number && right instanceof Number) {
            return ((Number) left).doubleValue() == ((Number) right).doubleValue();
        }
        return Objects.equals(left, right);
    }

    public Table orderBy(Token location, String columnName) {
        int index = columnIndex(location, columnName);
        Object firstValue = null;
        for (List<Object> row : rows) {
            Object value = row.get(index);
            if (value == null) {
                continue;
            }
            if (!(value instanceof Number || value instanceof String || value instanceof Boolean)) {
                throw new RuntimeError(location, "Column '" + columnName + "' contains a value that cannot be ordered.");
            }
            if (firstValue != null && !sameOrderType(firstValue, value)) {
                throw new RuntimeError(location, "Column '" + columnName + "' contains incompatible value types.");
            }
            firstValue = value;
        }

        List<List<Object>> sortedRows = new ArrayList<>(rows);
        sortedRows.sort((left, right) -> compareValues(left.get(index), right.get(index)));
        Table result = new Table(location, name, columns);
        for (List<Object> row : sortedRows) {
            result.addRow(location, row);
        }
        return result;
    }

    private static boolean sameOrderType(Object left, Object right) {
        return left instanceof Number && right instanceof Number
                || left instanceof String && right instanceof String
                || left instanceof Boolean && right instanceof Boolean;
    }

    private static int compareValues(Object left, Object right) {
        if (left == right) return 0;
        if (left == null) return 1;
        if (right == null) return -1;
        if (left instanceof Number) {
            return Double.compare(((Number) left).doubleValue(), ((Number) right).doubleValue());
        }
        if (left instanceof String) {
            return ((String) left).compareTo((String) right);
        }
        return Boolean.compare((Boolean) left, (Boolean) right);
    }



    @Override
    public String toString() {
        if (columns.isEmpty()) {
            return "(table with no columns)";
        }

        List<Integer> widths = new ArrayList<>(columns.size());
        for (String column : columns){
            widths.add(column.length());
        }
        List<List<String>> displayRows = new ArrayList<>(rows.size());
        for (List<Object> row : rows) {
            List<String> displayRow = new ArrayList<>(columns.size());
            for (int i = 0; i < columns.size(); i++) {
                String value = formatValue(row.get(i));
                displayRow.add(value);
                widths.set(i, Math.max(widths.get(i), value.length()));
            }
            displayRows.add(displayRow);
        }

        StringBuilder result = new StringBuilder();
        appendSeparator(result, widths);
        appendRow(result, columns, widths);
        appendSeparator(result, widths);
        for (List<String> row : displayRows) {
            appendRow(result, row, widths);
        }
        appendSeparator(result, widths);
        return result.toString();
    }

    private static String formatValue(Object value) {
        if (value == null) {
            return "NULL";
        }
        return value.toString()
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }

    private static void appendSeparator(StringBuilder result, List<Integer> widths) {
        result.append('+');
        for (int width : widths) {
            result.append("-".repeat(width + 2)).append('+');
        }
        result.append('\n');
    }

    private static void appendRow(StringBuilder result, List<String> values, List<Integer> widths) {
        result.append('|');
        for (int i = 0; i < values.size(); i++) {
            String value = values.get(i);
            result.append(' ').append(value).append(" ".repeat(widths.get(i) - value.length() + 1)).append('|');
        }
        result.append('\n');
    }
}
