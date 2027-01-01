package io.github.basmulder03.villagesim.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class LoanTest {
    @Test
    void interestStopsAtDoubleAndRepaymentEndsTheLoan() {
        Loan loan = new Loan(100, 100, 0);
        assertEquals(102, loan.dayLater().owed());
        for (int day = 0; day < 100; day++) {
            loan = loan.dayLater();
        }
        assertEquals(200, loan.owed());
        assertEquals(true, loan.overdue());
        assertEquals(new Loan(40, 40, loan.days()), loan.repaid(160));
        assertNull(loan.repaid(500));
    }

    @Test
    void theLimitFollowsNameAndTreasury() {
        assertEquals(0, Loan.limit(Reputation.Rank.OUTLAW, 1000));
        assertEquals(50, Loan.limit(Reputation.Rank.STRANGER, 1000));
        assertEquals(100, Loan.limit(Reputation.Rank.HERO, 200));
    }
}
