package in.rbihub.lending.service;

import in.rbihub.lending.domain.Offer;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class OfferGeneratorTest {

    private final OfferGenerator generator = new OfferGenerator();

    @Test
    void generatesOfferWhenEmiWithinFiftyPercentOfIncome() {
        Optional<Offer> result = generator.generateIfAffordable(
                new BigDecimal("12"), 36, new BigDecimal("16607.15"), new BigDecimal("150000"));

        assertThat(result).isPresent();
        Offer offer = result.get();
        assertThat(offer.interestRate()).isEqualByComparingTo("12");
        assertThat(offer.tenureMonths()).isEqualTo(36);
        assertThat(offer.emi()).isEqualByComparingTo("16607.15");
        assertThat(offer.totalPayable()).isEqualByComparingTo("597857.40");
    }

    @Test
    void returnsEmptyWhenEmiExceedsFiftyPercent() {
        Optional<Offer> result = generator.generateIfAffordable(
                new BigDecimal("13.5"), 24, new BigDecimal("30000"), new BigDecimal("50000"));

        assertThat(result).isEmpty();
    }

    @Test
    void allowsEmiAtExactlyFiftyPercent() {
        Optional<Offer> result = generator.generateIfAffordable(
                new BigDecimal("12"), 24, new BigDecimal("25000"), new BigDecimal("50000"));

        assertThat(result).isPresent();
    }
}
