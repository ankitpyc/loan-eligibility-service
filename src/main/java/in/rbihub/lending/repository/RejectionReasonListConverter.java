package in.rbihub.lending.repository;

import in.rbihub.lending.domain.RejectionReason;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Converter
public class RejectionReasonListConverter implements AttributeConverter<List<RejectionReason>, String> {

    private static final String DELIMITER = ",";

    @Override
    public String convertToDatabaseColumn(List<RejectionReason> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return null;
        }
        return attribute.stream()
                .map(RejectionReason::name)
                .collect(Collectors.joining(DELIMITER));
    }

    @Override
    public List<RejectionReason> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return List.of();
        }
        return Arrays.stream(dbData.split(DELIMITER))
                .map(RejectionReason::valueOf)
                .toList();
    }
}
