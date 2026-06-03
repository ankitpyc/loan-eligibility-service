package in.rbihub.lending.service;

import in.rbihub.lending.domain.Decision;
import in.rbihub.lending.domain.Offer;
import in.rbihub.lending.domain.RejectionReason;
import in.rbihub.lending.domain.RiskBand;
import in.rbihub.lending.dto.ApplicantDto;
import in.rbihub.lending.dto.LoanApplicationRequest;
import in.rbihub.lending.dto.LoanDto;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class LoanApplicationService {

    private final RiskBandClassifier riskBandClassifier;
    private final InterestRateCalculator interestRateCalculator;
    private final EmiCalculator emiCalculator;
    private final EligibilityRuleEngine eligibilityRuleEngine;
    private final OfferGenerator offerGenerator;

    public LoanApplicationService(
            RiskBandClassifier riskBandClassifier,
            InterestRateCalculator interestRateCalculator,
            EmiCalculator emiCalculator,
            EligibilityRuleEngine eligibilityRuleEngine,
            OfferGenerator offerGenerator
    ) {
        this.riskBandClassifier = riskBandClassifier;
        this.interestRateCalculator = interestRateCalculator;
        this.emiCalculator = emiCalculator;
        this.eligibilityRuleEngine = eligibilityRuleEngine;
        this.offerGenerator = offerGenerator;
    }

    public Decision evaluate(LoanApplicationRequest request) {
        ApplicantDto applicant = request.applicant();
        LoanDto loan = request.loan();
        UUID applicationId = UUID.randomUUID();

        RiskBand riskBand = riskBandClassifier.classify(applicant.creditScore());
        BigDecimal annualRate = interestRateCalculator.compute(
                riskBand, applicant.employmentType(), loan.amount());
        BigDecimal emi = emiCalculator.compute(
                loan.amount(), annualRate, loan.tenureMonths());

        List<RejectionReason> reasons = eligibilityRuleEngine.evaluate(
                applicant.creditScore(),
                applicant.age(),
                loan.tenureMonths(),
                applicant.monthlyIncome(),
                emi);

        if (!reasons.isEmpty()) {
            return Decision.rejected(applicationId, reasons);
        }

        Optional<Offer> offer = offerGenerator.generateIfAffordable(
                annualRate, loan.tenureMonths(), emi, applicant.monthlyIncome());

        if (offer.isEmpty()) {
            return Decision.rejected(applicationId, List.of(RejectionReason.EMI_EXCEEDS_50_PERCENT_OF_INCOME));
        }

        return Decision.approved(applicationId, riskBand, offer.get());
    }
}
