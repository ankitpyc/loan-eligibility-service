package in.rbihub.lending.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import in.rbihub.lending.domain.ApplicationStatus;
import in.rbihub.lending.domain.Decision;
import in.rbihub.lending.domain.RejectionReason;
import in.rbihub.lending.domain.RiskBand;

import java.util.List;
import java.util.UUID;

public record LoanDecisionResponse(
        UUID applicationId,
        ApplicationStatus status,
        RiskBand riskBand,
        @JsonInclude(JsonInclude.Include.NON_NULL) OfferDto offer,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<RejectionReason> rejectionReasons
) {

    public static LoanDecisionResponse from(Decision decision) {
        return new LoanDecisionResponse(
                decision.applicationId(),
                decision.status(),
                decision.riskBand(),
                decision.offer() == null ? null : OfferDto.from(decision.offer()),
                decision.rejectionReasons().isEmpty() ? null : decision.rejectionReasons()
        );
    }
}
