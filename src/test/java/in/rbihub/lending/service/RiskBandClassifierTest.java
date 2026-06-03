package in.rbihub.lending.service;

import in.rbihub.lending.domain.RiskBand;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class RiskBandClassifierTest {

    private final RiskBandClassifier classifier = new RiskBandClassifier();

    @ParameterizedTest(name = "credit score {0} → {1}")
    @CsvSource({
            "900, LOW",
            "750, LOW",
            "749, MEDIUM",
            "700, MEDIUM",
            "650, MEDIUM",
            "649, HIGH",
            "600, HIGH"
    })
    void classifiesAtBoundaries(int score, RiskBand expected) {
        assertThat(classifier.classify(score)).isEqualTo(expected);
    }
}
