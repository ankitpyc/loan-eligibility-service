package in.rbihub.lending.service;

import in.rbihub.lending.domain.RejectionReason;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EligibilityRuleEngineTest {

    private final EligibilityRuleEngine engine = new EligibilityRuleEngine();

    @Test
    void passesWhenAllRulesSatisfied() {
        List<RejectionReason> reasons = engine.evaluate(
                720, 30, 36, new BigDecimal("100000"), new BigDecimal("16000"));
        assertThat(reasons).isEmpty();
    }

    @Test
    void rejectsBelowMinimumCreditScore() {
        List<RejectionReason> reasons = engine.evaluate(
                599, 30, 36, new BigDecimal("100000"), new BigDecimal("16000"));
        assertThat(reasons).containsExactly(RejectionReason.CREDIT_SCORE_TOO_LOW);
    }

    @Test
    void acceptsCreditScoreAtBoundary() {
        List<RejectionReason> reasons = engine.evaluate(
                600, 30, 36, new BigDecimal("100000"), new BigDecimal("16000"));
        assertThat(reasons).isEmpty();
    }

    @Test
    void rejectsWhenAgePlusTenureExceedsSixtyFive() {
        List<RejectionReason> reasons = engine.evaluate(
                720, 60, 72, new BigDecimal("100000"), new BigDecimal("16000"));
        assertThat(reasons).containsExactly(RejectionReason.AGE_TENURE_LIMIT_EXCEEDED);
    }

    @Test
    void acceptsAgePlusTenureAtBoundary() {
        List<RejectionReason> reasons = engine.evaluate(
                720, 60, 60, new BigDecimal("100000"), new BigDecimal("16000"));
        assertThat(reasons).isEmpty();
    }

    @Test
    void rejectsWhenEmiExceedsSixtyPercent() {
        List<RejectionReason> reasons = engine.evaluate(
                720, 30, 36, new BigDecimal("100000"), new BigDecimal("60001"));
        assertThat(reasons).containsExactly(RejectionReason.EMI_EXCEEDS_60_PERCENT);
    }

    @Test
    void acceptsEmiAtSixtyPercentBoundary() {
        List<RejectionReason> reasons = engine.evaluate(
                720, 30, 36, new BigDecimal("100000"), new BigDecimal("60000"));
        assertThat(reasons).isEmpty();
    }

    @Test
    void reportsAllFailingReasons() {
        List<RejectionReason> reasons = engine.evaluate(
                550, 62, 72, new BigDecimal("50000"), new BigDecimal("40000"));
        assertThat(reasons).containsExactlyInAnyOrder(
                RejectionReason.CREDIT_SCORE_TOO_LOW,
                RejectionReason.AGE_TENURE_LIMIT_EXCEEDED,
                RejectionReason.EMI_EXCEEDS_60_PERCENT
        );
    }
}
