package in.rbihub.lending.repository;

import in.rbihub.lending.domain.ApplicationStatus;
import in.rbihub.lending.domain.Decision;
import in.rbihub.lending.domain.EmploymentType;
import in.rbihub.lending.domain.Offer;
import in.rbihub.lending.domain.Purpose;
import in.rbihub.lending.domain.RejectionReason;
import in.rbihub.lending.domain.RiskBand;
import in.rbihub.lending.dto.ApplicantDto;
import in.rbihub.lending.dto.LoanApplicationRequest;
import in.rbihub.lending.dto.LoanDto;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "loan_application_record")
public class LoanApplicationRecord {

    @Id
    private UUID applicationId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int age;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal monthlyIncome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmploymentType employmentType;

    @Column(nullable = false)
    private int creditScore;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal loanAmount;

    @Column(nullable = false)
    private int tenureMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Purpose purpose;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationStatus status;

    @Enumerated(EnumType.STRING)
    private RiskBand riskBand;

    @Column(precision = 5, scale = 2)
    private BigDecimal interestRate;

    @Column(precision = 19, scale = 2)
    private BigDecimal emi;

    @Column(precision = 19, scale = 2)
    private BigDecimal totalPayable;

    @Convert(converter = RejectionReasonListConverter.class)
    @Column(length = 200)
    private List<RejectionReason> rejectionReasons;

    @Column(nullable = false)
    private Instant createdAt;

    protected LoanApplicationRecord() {
    }

    public static LoanApplicationRecord from(LoanApplicationRequest request, Decision decision, Instant createdAt) {
        LoanApplicationRecord entity = new LoanApplicationRecord();
        ApplicantDto applicant = request.applicant();
        LoanDto loan = request.loan();

        entity.applicationId = decision.applicationId();
        entity.name = applicant.name();
        entity.age = applicant.age();
        entity.monthlyIncome = applicant.monthlyIncome();
        entity.employmentType = applicant.employmentType();
        entity.creditScore = applicant.creditScore();
        entity.loanAmount = loan.amount();
        entity.tenureMonths = loan.tenureMonths();
        entity.purpose = loan.purpose();
        entity.status = decision.status();
        entity.riskBand = decision.riskBand();
        entity.rejectionReasons = decision.rejectionReasons();
        entity.createdAt = createdAt;

        Offer offer = decision.offer();
        if (offer != null) {
            entity.interestRate = offer.interestRate();
            entity.emi = offer.emi();
            entity.totalPayable = offer.totalPayable();
        }

        return entity;
    }
}
