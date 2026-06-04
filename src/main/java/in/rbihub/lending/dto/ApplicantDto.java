package in.rbihub.lending.dto;

import in.rbihub.lending.domain.EmploymentType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ApplicantDto(

        @NotBlank(message = "name must not be blank")
        @Size(max = 100, message = "name must be at most 100 characters")
        String name,

        @NotNull(message = "age is required")
        @Min(value = 21, message = "age must be at least 21")
        @Max(value = 60, message = "age must be at most 60")
        Integer age,

        @NotNull(message = "monthlyIncome is required")
        @DecimalMin(value = "0", inclusive = false, message = "monthlyIncome must be greater than 0")
        BigDecimal monthlyIncome,

        @NotNull(message = "employmentType is required")
        EmploymentType employmentType,

        @NotNull(message = "creditScore is required")
        @Min(value = 300, message = "creditScore must be at least 300")
        @Max(value = 900, message = "creditScore must be at most 900")
        Integer creditScore
) {
}
