package core;

import java.util.List;

public record OperationResult(Operation operation, Matrix matrix, Double scalar,
                              List<Step> steps, List<String> notes) {
    public OperationResult {
        if ((matrix == null) == (scalar == null)) {
            throw new IllegalArgumentException("Exactly one of matrix or scalar must be set");
        }
        steps = steps == null ? List.of() : List.copyOf(steps);
        notes = notes == null ? List.of() : List.copyOf(notes);
    }

    public boolean isScalar() {
        return scalar != null;
    }
}
