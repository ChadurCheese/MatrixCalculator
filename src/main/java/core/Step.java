package core;

/**
 * One step of a step-by-step calculation.
 * dividerColumn: column index before which an augmented divider is drawn; -1 = none.
 */
public record Step(String description, Matrix snapshot, int dividerColumn) {}
