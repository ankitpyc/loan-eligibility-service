package in.rbihub.lending.dto;

import in.rbihub.lending.domain.Offer;

import java.math.BigDecimal;

public record OfferDto(
        BigDecimal interestRate,
        Integer tenureMonths,
        BigDecimal emi,
        BigDecimal totalPayable
) {

    public static OfferDto from(Offer offer) {
        return new OfferDto(
                offer.interestRate(),
                offer.tenureMonths(),
                offer.emi(),
                offer.totalPayable()
        );
    }
}
