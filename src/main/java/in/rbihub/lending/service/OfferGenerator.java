package in.rbihub.lending.service;

import in.rbihub.lending.domain.Offer;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

@Component
public class OfferGenerator {

    private static final BigDecimal MAX_OFFER_EMI_FRACTION = new BigDecimal("0.50");
    private static final int MONEY_SCALE = 2;

    public Optional<Offer> generateIfAffordable(
            BigDecimal interestRate,
            int tenureMonths,
            BigDecimal emi,
            BigDecimal monthlyIncome
    ) {
        if (emi.compareTo(monthlyIncome.multiply(MAX_OFFER_EMI_FRACTION)) > 0) {
            return Optional.empty();
        }
        BigDecimal totalPayable = emi.multiply(BigDecimal.valueOf(tenureMonths))
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        return Optional.of(new Offer(interestRate, tenureMonths, emi, totalPayable));
    }
}
