package in.rbihub.lending.service;

import in.rbihub.lending.domain.Decision;
import in.rbihub.lending.domain.Offer;
import in.rbihub.lending.domain.RejectionReason;
import in.rbihub.lending.domain.RiskBand;
import in.rbihub.lending.dto.ApplicantDto;
import in.rbihub.lending.dto.LoanApplicationRequest;
import in.rbihub.lending.dto.LoanDto;
import in.rbihub.lending.repository.LoanApplicationRecord;
import in.rbihub.lending.repository.LoanApplicationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class LoanApplicationService {

    private static final Logger log = LoggerFactory.getLogger(LoanApplicationService.class);

    private final RiskBandClassifier riskBandClassifier;
    private final InterestRateCalculator interestRateCalculator;
    private final EmiCalculator emiCalculator;
    private final EligibilityRuleEngine eligibilityRuleEngine;
    private final OfferGenerator offerGenerator;
    private final LoanApplicationRepository repository;

    public LoanApplicationService(
            RiskBandClassifier riskBandClassifier,
            InterestRateCalculator interestRateCalculator,
            EmiCalculator emiCalculator,
            EligibilityRuleEngine eligibilityRuleEngine,
            OfferGenerator offerGenerator,
            LoanApplicationRepository repository
    ) {
        this.riskBandClassifier = riskBandClassifier;
        this.interestRateCalculator = interestRateCalculator;
        this.emiCalculator = emiCalculator;
        this.eligibilityRuleEngine = eligibilityRuleEngine;
        this.offerGenerator = offerGenerator;
        this.repository = repository;
    }

    @Transactional
    public Decision evaluate(LoanApplicationRequest request) {
        Decision decision = decide(request);
        repository.save(LoanApplicationRecord.from(request, decision, Instant.now()));
        log.info("Application {} -> {}{}",
                decision.applicationId(),
                decision.status(),
                decision.rejectionReasons().isEmpty() ? "" : " " + decision.rejectionReasons());
        return decision;
    }

    private Decision decide(LoanApplicationRequest request) {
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
