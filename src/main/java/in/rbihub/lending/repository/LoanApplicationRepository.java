package in.rbihub.lending.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface LoanApplicationRepository extends JpaRepository<LoanApplicationRecord, UUID> {
}
