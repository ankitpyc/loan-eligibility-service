package in.rbihub.lending.service;

import in.rbihub.lending.domain.RejectionReason;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
public class EligibilityRuleEngine {

    private static final int MIN_CREDIT_SCORE = 600;
    private static final int MAX_AGE_MONTHS_AT_MATURITY = 65 * 12;
    private static final BigDecimal MAX_EMI_FRACTION = new BigDecimal("0.60");

    public List<RejectionReason> evaluate(
            int creditScore,
            int age,
            int tenureMonths,
            BigDecimal monthlyIncome,
            BigDecimal emi
    ) {
        List<RejectionReason> reasons = new ArrayList<>();

        if (creditScore < MIN_CREDIT_SCORE) {
            reasons.add(RejectionReason.CREDIT_SCORE_TOO_LOW);
        }

        if (age * 12 + tenureMonths > MAX_AGE_MONTHS_AT_MATURITY) {
            reasons.add(RejectionReason.AGE_TENURE_LIMIT_EXCEEDED);
        }

        BigDecimal emiCap = monthlyIncome.multiply(MAX_EMI_FRACTION);
        if (emi.compareTo(emiCap) > 0) {
            reasons.add(RejectionReason.EMI_EXCEEDS_60_PERCENT);
        }

        return reasons;
    }
}
