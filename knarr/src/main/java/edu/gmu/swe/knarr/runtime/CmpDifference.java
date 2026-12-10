package edu.gmu.swe.knarr.runtime;

import za.ac.sun.cs.green.expr.BinaryOperation;
import za.ac.sun.cs.green.expr.Expression;

/**
 * Result tag of an {@code LCMP}/{@code FCMPx}/{@code DCMPx}: the difference {@code l - r}
 * of the two compared operands, kept as a marker so that the {@code IF<cond>} that
 * consumes the comparison result can record the exact relational predicate
 * ({@code IFGE} on it means {@code l >= r}, etc.) instead of the three-way outcome.
 *
 * <p>javac always emits the compare instruction directly before the branch and never
 * stores the -1/0/1 result, so this is exact for javac-generated code. If the marker
 * is consumed by anything other than a branch, it still denotes {@code l - r}, whose
 * sign matches the compare result.
 */
public final class CmpDifference extends BinaryOperation {
    /*
     * Explicit, because path conditions are serialized in the instrumented JVM (where the
     * Galette agent adds members, so the implicit UID differs) and read in a plain JVM.
     * The value is the implicit UID of this class on a plain JVM, so solvers built from
     * the earlier source still read it.
     */
    private static final long serialVersionUID = 8336277772487734593L;

    /**
     * For deserialization only: Green's {@link Expression} is {@link java.io.Externalizable},
     * which needs a public no-argument constructor. {@link BinaryOperation#readExternal}
     * restores the operator and both operands.
     */
    public CmpDifference() {
        super();
    }

    public CmpDifference(Expression left, Expression right) {
        super(Operator.SUB, left, right);
    }

    public Expression left() {
        return left;
    }

    public Expression right() {
        return right;
    }
}
