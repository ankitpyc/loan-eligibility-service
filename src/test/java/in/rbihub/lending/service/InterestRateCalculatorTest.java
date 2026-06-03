package in.rbihub.lending.service;

import in.rbihub.lending.domain.EmploymentType;
import in.rbihub.lending.domain.RiskBand;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class InterestRateCalculatorTest {

    private final InterestRateCalculator calculator = new InterestRateCalculator();

    @Test
    void baseRateForLowRiskSalariedSmallLoan() {
        BigDecimal rate = calculator.compute(RiskBand.LOW, EmploymentType.SALARIED, new BigDecimal("500000"));
        assertThat(rate).isEqualByComparingTo("12");
    }

    @Test
    void mediumRiskAddsOnePointFive() {
        BigDecimal rate = calculator.compute(RiskBand.MEDIUM, EmploymentType.SALARIED, new BigDecimal("500000"));
        assertThat(rate).isEqualByComparingTo("13.5");
    }

    @Test
    void highRiskAddsThree() {
        BigDecimal rate = calculator.compute(RiskBand.HIGH, EmploymentType.SALARIED, new BigDecimal("500000"));
        assertThat(rate).isEqualByComparingTo("15");
    }

    @Test
    void selfEmployedAddsOne() {
        BigDecimal rate = calculator.compute(RiskBand.LOW, EmploymentType.SELF_EMPLOYED, new BigDecimal("500000"));
        assertThat(rate).isEqualByComparingTo("13");
    }

    @Test
    void loanAboveTenLakhAddsZeroPointFive() {
        BigDecimal rate = calculator.compute(RiskBand.LOW, EmploymentType.SALARIED, new BigDecimal("1000001"));
        assertThat(rate).isEqualByComparingTo("12.5");
    }

    @Test
    void loanAtExactlyTenLakhHasNoSizePremium() {
        BigDecimal rate = calculator.compute(RiskBand.LOW, EmploymentType.SALARIED, new BigDecimal("1000000"));
        assertThat(rate).isEqualByComparingTo("12");
    }

    @Test
    void stacksAllPremiumsForHighRiskSelfEmployedLargeLoan() {
        BigDecimal rate = calculator.compute(RiskBand.HIGH, EmploymentType.SELF_EMPLOYED, new BigDecimal("2000000"));
        assertThat(rate).isEqualByComparingTo("16.5");
    }
}
