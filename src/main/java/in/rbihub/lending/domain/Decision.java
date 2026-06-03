package in.rbihub.lending.domain;

import java.util.List;
import java.util.UUID;

public record Decision(
        UUID applicationId,
        ApplicationStatus status,
        RiskBand riskBand,
        Offer offer,
        List<RejectionReason> rejectionReasons
) {

    public static Decision approved(UUID applicationId, RiskBand riskBand, Offer offer) {
        return new Decision(applicationId, ApplicationStatus.APPROVED, riskBand, offer, List.of());
    }

    public static Decision rejected(UUID applicationId, List<RejectionReason> reasons) {
        return new Decision(applicationId, ApplicationStatus.REJECTED, null, null, List.copyOf(reasons));
    }
}
