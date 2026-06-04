package in.rbihub.lending.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.MathContext;

@Component
public class EmiCalculator {

    private static final MathContext INTERNAL = MathContext.DECIMAL64;
    private static final BigDecimal MONTHS_PER_YEAR = BigDecimal.valueOf(12);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public BigDecimal compute(BigDecimal principal, BigDecimal annualRatePercent, int tenureMonths) {
        if (annualRatePercent.signum() == 0) {
            return principal.divide(BigDecimal.valueOf(tenureMonths), Money.SCALE, Money.ROUNDING);
        }

        BigDecimal monthlyRate = annualRatePercent
                .divide(HUNDRED, INTERNAL)
                .divide(MONTHS_PER_YEAR, INTERNAL);

        BigDecimal onePlusR = BigDecimal.ONE.add(monthlyRate);
        BigDecimal compounded = onePlusR.pow(tenureMonths, INTERNAL);

        BigDecimal numerator = principal.multiply(monthlyRate, INTERNAL).multiply(compounded, INTERNAL);
        BigDecimal denominator = compounded.subtract(BigDecimal.ONE);

        return numerator
                .divide(denominator, INTERNAL)
                .setScale(Money.SCALE, Money.ROUNDING);
    }
}
