package in.rbihub.lending.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class EmiCalculatorTest {

    private final EmiCalculator calculator = new EmiCalculator();

    @Test
    void computesKnownEmiForFiveLakhAtTwelvePercentForThirtySixMonths() {
        BigDecimal emi = calculator.compute(new BigDecimal("500000"), new BigDecimal("12"), 36);
        assertThat(emi).isEqualByComparingTo("16607.15");
    }

    @Test
    void computesKnownEmiForOneLakhAtTwelvePercentForTwelveMonths() {
        BigDecimal emi = calculator.compute(new BigDecimal("100000"), new BigDecimal("12"), 12);
        assertThat(emi).isEqualByComparingTo("8884.88");
    }

    @Test
    void handlesZeroRateAsSimpleDivision() {
        BigDecimal emi = calculator.compute(new BigDecimal("120000"), BigDecimal.ZERO, 12);
        assertThat(emi).isEqualByComparingTo("10000.00");
    }

    @Test
    void roundsResultToScaleTwoHalfUp() {
        BigDecimal emi = calculator.compute(new BigDecimal("500000"), new BigDecimal("12"), 36);
        assertThat(emi.scale()).isEqualTo(2);
    }
}
