package in.rbihub.lending.domain;

import java.math.BigDecimal;

public record Offer(
        BigDecimal interestRate,
        int tenureMonths,
        BigDecimal emi,
        BigDecimal totalPayable
) {
}
