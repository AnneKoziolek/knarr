package edu.gmu.swe.knarr.runtime;

import static edu.neu.ccs.prl.galette.internal.runtime.symbolic.SymbolicOpcodes.*;

/**
 * Cheap runtime overflow check for symbolic arithmetic (CoCoPath/UncertainTree).
 *
 * <p>Java int/long arithmetic wraps silently; a solver encoding with mathematical integers
 * (planned for variables bounded by an uncertainty annotation) does not. The two agree as
 * long as no operation on a tagged value overflows. The listener calls this with the
 * concrete operands it sees anyway; an overflow is counted, and the first one described,
 * so that a client can mark the explored region as approximate.
 *
 * <p>Checked on the concrete operand:
 * <ul>
 *   <li>IADD, ISUB, IMUL, IDIV, INEG and LADD, LSUB, LMUL, LDIV, LNEG (Java wraps);</li>
 *   <li>D2I and D2L out of the target range or NaN (Java saturates, NaN gives 0);</li>
 *   <li>Math.round(float) and Math.round(double) out of the int or long range or NaN (Java
 *       saturates, NaN gives 0);</li>
 *   <li>L2I of a long outside the int range (Java keeps the low 32 bits).</li>
 * </ul>
 * Green's bounded-integer translation keeps the results of these conversions as mathematical
 * integers, so the checks above are the condition under which it agrees with Java.
 *
 * <p>Not checked: F2I and F2L (the listener interface passes no concrete value for the
 * one-slot conversion F2I, and F2L arrives as a widening without a check), IINC, shifts, and
 * the narrowing conversions I2B, I2C, I2S.
 * BigDecimal.intValue of a tagged rounded value is reported to the listener with the result,
 * so a value outside the int range is not seen there either.
 */
public final class OverflowMonitor {
    private static int count;
    private static String first;
    /** Set by record, read and cleared by takeLast: did the last check record an overflow? */
    private static boolean last;
    /**
     * The expressions that the listener built for the results of overflowed operations, by
     * identity. A client can test whether one of them reaches a path condition or another
     * expression it reports (UncertainTree todo C6). Reset with the count.
     */
    private static final java.util.Set<Object> marked =
            java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    private OverflowMonitor() {}

    public static int count() {
        return count;
    }

    /** Description of the first overflow since the last reset, or null. */
    public static String first() {
        return first;
    }

    public static void reset() {
        count = 0;
        first = null;
        last = false;
        marked.clear();
    }

    private static void record(String what) {
        last = true;
        if (count++ == 0) {
            first = what;
        }
    }

    /** Whether the last check recorded an overflow; clears the flag. */
    static boolean takeLast() {
        boolean l = last;
        last = false;
        return l;
    }

    /** Marks the expression built for the result of an overflowed operation. */
    static void mark(Object expression) {
        if (expression != null) {
            marked.add(expression);
        }
    }

    /** The expressions of overflowed results since the last reset (identity set, read-only view). */
    public static java.util.Set<Object> marked() {
        return java.util.Collections.unmodifiableSet(marked);
    }

    static void checkInt(int opcode, int v1, int v2) {
        long exact;
        switch (opcode) {
            case IADD:
                exact = (long) v1 + v2;
                break;
            case ISUB:
                exact = (long) v1 - v2;
                break;
            case IMUL:
                exact = (long) v1 * v2;
                break;
            case IDIV:
                if (v1 == Integer.MIN_VALUE && v2 == -1) {
                    record("IDIV " + v1 + " / -1");
                }
                return;
            default:
                return;
        }
        if (exact != (int) exact) {
            record(name(opcode) + " " + v1 + ", " + v2 + " (exact " + exact + ")");
        }
    }

    static void checkIntUnary(int opcode, int v) {
        if (opcode == INEG && v == Integer.MIN_VALUE) {
            record("INEG " + v);
        }
    }

    static void checkLong(int opcode, long v1, long v2) {
        try {
            switch (opcode) {
                case LADD:
                    Math.addExact(v1, v2);
                    break;
                case LSUB:
                    Math.subtractExact(v1, v2);
                    break;
                case LMUL:
                    Math.multiplyExact(v1, v2);
                    break;
                case LDIV:
                    if (v1 == Long.MIN_VALUE && v2 == -1) {
                        record("LDIV " + v1 + " / -1");
                    }
                    break;
                default:
                    break;
            }
        } catch (ArithmeticException e) {
            record(name(opcode) + " " + v1 + ", " + v2);
        }
    }

    static void checkLongUnary(int opcode, long v) {
        if (opcode == LNEG && v == Long.MIN_VALUE) {
            record("LNEG " + v);
        }
    }

    static void checkDoubleConvert(int opcode, double v) {
        // negated comparisons, so that NaN (Java: 0) is recorded as well
        if (opcode == D2I && !(v < 2147483648.0 && v >= -2147483648.0)) {
            record("D2I " + v + " out of int range");
        } else if (opcode == D2L && !(v < 9.223372036854775807E18 && v >= -9.223372036854775808E18)) {
            record("D2L " + v + " out of long range");
        }
    }

    /**
     * Math.round(float) (toInt) or Math.round(double) on the concrete argument: the exact
     * result floor(v + 1/2) must fit the int or long range; Java saturates otherwise, NaN gives 0.
     */
    static void checkRound(boolean toInt, double v) {
        double exact = Math.floor(v + 0.5);
        if (toInt) {
            if (!(exact <= 2147483647.0 && exact >= -2147483648.0)) {
                record("Math.round(float) " + v + " out of int range");
            }
        } else if (!(exact < 9.223372036854775807E18 && exact >= -9.223372036854775808E18)) {
            record("Math.round(double) " + v + " out of long range");
        }
    }

    /** L2I keeps the low 32 bits; the mathematical integer keeps the value. */
    static void checkLongConvert(int opcode, long v) {
        if (opcode == L2I && v != (int) v) {
            record("L2I " + v + " out of int range");
        }
    }

    private static String name(int opcode) {
        switch (opcode) {
            case IADD: return "IADD";
            case ISUB: return "ISUB";
            case IMUL: return "IMUL";
            case LADD: return "LADD";
            case LSUB: return "LSUB";
            case LMUL: return "LMUL";
            default: return "op" + opcode;
        }
    }
}
