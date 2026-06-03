package in.rbihub.lending.exception;

import java.util.Map;

public record ValidationErrorResponse(
        String message,
        Map<String, String> fieldErrors
) {
}
