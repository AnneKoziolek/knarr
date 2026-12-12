package edu.gmu.swe.knarr.runtime;

import static edu.neu.ccs.prl.galette.internal.runtime.symbolic.SymbolicOpcodes.D2I;
import static edu.neu.ccs.prl.galette.internal.runtime.symbolic.SymbolicOpcodes.I2L;
import static edu.neu.ccs.prl.galette.internal.runtime.symbolic.SymbolicOpcodes.L2I;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The conversions whose results Green keeps as mathematical integers are recorded exactly when
 * the Java result differs from the mathematical one (saturation, NaN, truncation to 32 bits).
 */
class OverflowMonitorTest {

    @BeforeEach
    void reset() {
        OverflowMonitor.reset();
    }

    @Test
    void roundWithinRangeIsNotRecorded() {
        OverflowMonitor.checkRound(true, 0.13f * 2000.0f); // the disc diameter in millimetres
        OverflowMonitor.checkRound(true, 500.0);
        OverflowMonitor.checkRound(true, 2147483647.0);
        OverflowMonitor.checkRound(true, -2147483648.4);
        OverflowMonitor.checkRound(false, 9.0E18);
        OverflowMonitor.checkRound(false, -9.223372036854775808E18);
        assertEquals(0, OverflowMonitor.count());
        assertNull(OverflowMonitor.first());
    }

    @Test
    void roundOutOfRangeSaturatesAndIsRecorded() {
        assertEquals(Integer.MAX_VALUE, Math.round(3.0e9f));
        OverflowMonitor.checkRound(true, 3.0e9f);
        OverflowMonitor.checkRound(true, 2147483647.5);
        OverflowMonitor.checkRound(true, -2147483649.0);
        OverflowMonitor.checkRound(true, Double.NaN);
        OverflowMonitor.checkRound(false, 9.3E18);
        OverflowMonitor.checkRound(false, Double.NEGATIVE_INFINITY);
        assertEquals(6, OverflowMonitor.count());
        assertTrue(OverflowMonitor.first().startsWith("Math.round(float) 3.0E9"), OverflowMonitor.first());
    }

    @Test
    void longToIntOutsideTheIntRangeIsRecorded() {
        OverflowMonitor.checkLongConvert(L2I, 300L);
        OverflowMonitor.checkLongConvert(L2I, Integer.MIN_VALUE);
        OverflowMonitor.checkLongConvert(I2L, 1L << 40); // other opcodes are not checked here
        assertEquals(0, OverflowMonitor.count());
        OverflowMonitor.checkLongConvert(L2I, 1L << 32);
        OverflowMonitor.checkLongConvert(L2I, Integer.MAX_VALUE + 1L);
        assertEquals(2, OverflowMonitor.count());
        assertEquals("L2I 4294967296 out of int range", OverflowMonitor.first());
    }

    @Test
    void doubleToIntNaNIsRecorded() {
        OverflowMonitor.checkDoubleConvert(D2I, 2147483647.9); // truncates to MAX_VALUE: fits
        assertEquals(0, OverflowMonitor.count());
        OverflowMonitor.checkDoubleConvert(D2I, Double.NaN);
        OverflowMonitor.checkDoubleConvert(D2I, 2147483648.0);
        assertEquals(2, OverflowMonitor.count());
    }

    @Test
    void lastCheckAndMarksAreReported() {
        OverflowMonitor.checkInt(edu.neu.ccs.prl.galette.internal.runtime.symbolic.SymbolicOpcodes.IMUL, 31, 3);
        assertTrue(!OverflowMonitor.takeLast());
        OverflowMonitor.checkInt(edu.neu.ccs.prl.galette.internal.runtime.symbolic.SymbolicOpcodes.IMUL, 31, -1615233870);
        assertTrue(OverflowMonitor.takeLast());
        assertTrue(!OverflowMonitor.takeLast());
        Object e = new Object();
        OverflowMonitor.mark(e);
        assertTrue(OverflowMonitor.marked().contains(e));
        OverflowMonitor.reset();
        assertTrue(OverflowMonitor.marked().isEmpty());
    }
}
