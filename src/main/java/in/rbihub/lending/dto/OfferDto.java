package in.rbihub.lending.dto;

import java.math.BigDecimal;

public record OfferDto(
        BigDecimal interestRate,
        Integer tenureMonths,
        BigDecimal emi,
        BigDecimal totalPayable
) {
}
