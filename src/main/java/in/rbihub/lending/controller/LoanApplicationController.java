package in.rbihub.lending.controller;

import in.rbihub.lending.domain.Decision;
import in.rbihub.lending.dto.LoanApplicationRequest;
import in.rbihub.lending.dto.LoanDecisionResponse;
import in.rbihub.lending.service.LoanApplicationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/applications")
public class LoanApplicationController {

    private final LoanApplicationService loanApplicationService;

    public LoanApplicationController(LoanApplicationService loanApplicationService) {
        this.loanApplicationService = loanApplicationService;
    }

    @PostMapping
    public LoanDecisionResponse create(@Valid @RequestBody LoanApplicationRequest request) {
        Decision decision = loanApplicationService.evaluate(request);
        return LoanDecisionResponse.from(decision);
    }
}
