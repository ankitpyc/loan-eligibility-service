package in.rbihub.lending.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoanApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void approvesEligibleApplication() throws Exception {
        String body = """
                {
                  "applicant": {"name":"Asha","age":30,"monthlyIncome":150000,"employmentType":"SALARIED","creditScore":780},
                  "loan": {"amount":500000,"tenureMonths":36,"purpose":"PERSONAL"}
                }
                """;

        mockMvc.perform(post("/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationId").isNotEmpty())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.riskBand").value("LOW"))
                .andExpect(jsonPath("$.offer.tenureMonths").value(36))
                .andExpect(jsonPath("$.offer.emi").value(16607.15))
                .andExpect(jsonPath("$.offer.totalPayable").value(597857.40))
                .andExpect(jsonPath("$.rejectionReasons").doesNotExist());
    }

    @Test
    void rejectsWhenEmiExceedsSixtyPercentOfIncome() throws Exception {
        String body = """
                {
                  "applicant": {"name":"Dev","age":35,"monthlyIncome":30000,"employmentType":"SELF_EMPLOYED","creditScore":700},
                  "loan": {"amount":2000000,"tenureMonths":12,"purpose":"PERSONAL"}
                }
                """;

        mockMvc.perform(post("/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReasons[0]").value("EMI_EXCEEDS_60_PERCENT"))
                .andExpect(jsonPath("$.offer").doesNotExist());
    }

    @Test
    void returnsFieldLevelErrorsForInvalidInput() throws Exception {
        String body = """
                {
                  "applicant": {"name":"X","age":15,"monthlyIncome":50000,"employmentType":"SALARIED","creditScore":700},
                  "loan": {"amount":1000,"tenureMonths":24,"purpose":"AUTO"}
                }
                """;

        mockMvc.perform(post("/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors['applicant.age']").value("age must be at least 21"))
                .andExpect(jsonPath("$.fieldErrors['loan.amount']").value("amount must be at least 10,000"));
    }

    @Test
    void returnsParseErrorForUnknownEnumValue() throws Exception {
        String body = """
                {
                  "applicant": {"name":"X","age":30,"monthlyIncome":50000,"employmentType":"FREELANCE","creditScore":700},
                  "loan": {"amount":200000,"tenureMonths":24,"purpose":"AUTO"}
                }
                """;

        mockMvc.perform(post("/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body could not be parsed"))
                .andExpect(jsonPath("$.fieldErrors['applicant.employmentType']").value("invalid value"));
    }
}
