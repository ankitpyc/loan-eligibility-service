package in.rbihub.lending.service;

import in.rbihub.lending.domain.EmploymentType;
import in.rbihub.lending.domain.RiskBand;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class InterestRateCalculator {

    private static final BigDecimal BASE_RATE = new BigDecimal("12");
    private static final BigDecimal MEDIUM_RISK_PREMIUM = new BigDecimal("1.5");
    private static final BigDecimal HIGH_RISK_PREMIUM = new BigDecimal("3");
    private static final BigDecimal SELF_EMPLOYED_PREMIUM = new BigDecimal("1");
    private static final BigDecimal LARGE_LOAN_THRESHOLD = new BigDecimal("1000000");
    private static final BigDecimal LARGE_LOAN_PREMIUM = new BigDecimal("0.5");

    public BigDecimal compute(RiskBand riskBand, EmploymentType employmentType, BigDecimal loanAmount) {
        return BASE_RATE
                .add(riskPremium(riskBand))
                .add(employmentPremium(employmentType))
                .add(loanSizePremium(loanAmount));
    }

    private BigDecimal riskPremium(RiskBand riskBand) {
        return switch (riskBand) {
            case LOW -> BigDecimal.ZERO;
            case MEDIUM -> MEDIUM_RISK_PREMIUM;
            case HIGH -> HIGH_RISK_PREMIUM;
        };
    }

    private BigDecimal employmentPremium(EmploymentType employmentType) {
        return employmentType == EmploymentType.SELF_EMPLOYED ? SELF_EMPLOYED_PREMIUM : BigDecimal.ZERO;
    }

    private BigDecimal loanSizePremium(BigDecimal loanAmount) {
        return loanAmount.compareTo(LARGE_LOAN_THRESHOLD) > 0 ? LARGE_LOAN_PREMIUM : BigDecimal.ZERO;
    }
}
