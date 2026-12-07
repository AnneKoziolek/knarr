package edu.gmu.swe.knarr.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import za.ac.sun.cs.green.expr.Expression;
import za.ac.sun.cs.green.expr.IntVariable;

/** TABLESWITCH constraints (GAPS.md D1, 2026-12-07): one exact predicate per executed arm. */
class SwitchConstraintTest {
    private static final IntVariable X = new IntVariable("x", -100, 100);

    /** The predicates that one call adds to the current path condition, printed without spaces. */
    private static List<String> recordedBy(Runnable call) {
        List<Expression> all = PathUtils.getCurPC().branchConstraints;
        int before = all.size();
        call.run();
        return all.subList(before, all.size()).stream().map(e -> e.toString().replace(" ", "")).toList();
    }

    @Test
    void caseArmRecordsEquality() {
        assertEquals(List.of("x==3"), recordedBy(() -> PathUtils.addTableSwitchConstraint(X, 3, 1, 3)));
    }

    @Test
    void defaultArmRecordsOutsideRange() {
        assertEquals(List.of("(x<1)||(x>3)"), recordedBy(() -> PathUtils.addTableSwitchConstraint(X, 7, 1, 3)));
    }

    @Test
    void singleKeySwitchIsRecorded() {
        assertEquals(List.of("x==5"), recordedBy(() -> PathUtils.addTableSwitchConstraint(X, 5, 5, 5)));
        assertEquals(List.of("(x<5)||(x>5)"), recordedBy(() -> PathUtils.addTableSwitchConstraint(X, 4, 5, 5)));
    }
}
