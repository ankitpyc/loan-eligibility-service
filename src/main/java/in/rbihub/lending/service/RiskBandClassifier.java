package in.rbihub.lending.service;

import in.rbihub.lending.domain.RiskBand;
import org.springframework.stereotype.Component;

@Component
public class RiskBandClassifier {

    public RiskBand classify(int creditScore) {
        if (creditScore >= 750) {
            return RiskBand.LOW;
        }
        if (creditScore >= 650) {
            return RiskBand.MEDIUM;
        }
        return RiskBand.HIGH;
    }
}
