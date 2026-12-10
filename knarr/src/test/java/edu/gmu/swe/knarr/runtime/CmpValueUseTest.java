package edu.gmu.swe.knarr.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.neu.ccs.prl.galette.internal.runtime.Tag;
import edu.neu.ccs.prl.galette.internal.runtime.symbolic.SymbolicOpcodes;
import org.junit.jupiter.api.Test;
import za.ac.sun.cs.green.expr.Expression;
import za.ac.sun.cs.green.expr.RealVariable;

/**
 * A three-way compare result used as an int value (GAPS.md D4): every int consumer must see
 * {@code ITE(l < r, -1, ITE(l == r, 0, 1))}, never the real difference {@code l - r} of the
 * {@link CmpDifference} marker. Before 2026-12-10 I2D/I2L and IINC passed the marker on, so
 * {@code (double) Double.compare(a, b)} became {@code BV2R(a - b)} with a real operand, which the
 * Z3 translation rejected (ClassCastException RealExpr to BitVecExpr).
 */
class CmpValueUseTest {
    private static final RealVariable A = new RealVariable("a", -10.0, 10.0);
    private static final RealVariable B = new RealVariable("b", -10.0, 10.0);

    private static Tag cmp() {
        return Tag.of(new CmpDifference(A, B));
    }

    private static String label(Tag t) {
        return ((Expression) Tag.getLabels(t)[0]).toString().replace(" ", "");
    }

    private static final String ITE = ExpressionBuilder.cmpValue(new CmpDifference(A, B)).toString().replace(" ", "");

    @Test
    void intToDoubleOfCompareIsThreeWayValue() {
        Tag t = new PathConstraintListener().onIntWiden(SymbolicOpcodes.I2D, 0, cmp());
        String s = label(t);
        assertEquals(true, s.contains(ITE), s);
        assertEquals(false, s.contains("a-b"), s);
    }

    @Test
    void intToLongOfCompareIsThreeWayValue() {
        Tag t = new PathConstraintListener().onIntWiden(SymbolicOpcodes.I2L, 0, cmp());
        assertEquals(false, label(t).contains("a-b"), label(t));
    }

    @Test
    void iincOfCompareIsThreeWayValue() {
        Tag t = new PathConstraintListener().onIinc(1, 1, cmp());
        assertEquals(true, label(t).contains(ITE), label(t));
    }
}
