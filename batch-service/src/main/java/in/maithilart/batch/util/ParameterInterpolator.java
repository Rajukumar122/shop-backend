package in.maithilart.batch.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Replaces dynamic placeholders like {{today}}, {{yesterday}}, {{now}}, and user-defined parameters in SQL queries or HTTP payloads.
 */
public final class ParameterInterpolator {

    private static final Logger log = LoggerFactory.getLogger(ParameterInterpolator.class);

    private ParameterInterpolator() {}

    public static String interpolate(String text, Map<String, Object> parameters) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        String result = text;

        // Built-in date/time placeholders
        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        LocalDateTime now = LocalDateTime.now();

        result = result.replace("{{today}}", today.format(DateTimeFormatter.ISO_DATE));
        result = result.replace("{{yesterday}}", yesterday.format(DateTimeFormatter.ISO_DATE));
        result = result.replace("{{now}}", now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        result = result.replace("{{timestamp}}", String.valueOf(System.currentTimeMillis()));

        // User-defined parameters interpolation
        if (parameters != null && !parameters.isEmpty()) {
            for (Map.Entry<String, Object> entry : parameters.entrySet()) {
                String placeholder = "{{" + entry.getKey() + "}}";
                if (result.contains(placeholder)) {
                    String val = entry.getValue() != null ? String.valueOf(entry.getValue()) : "";
                    result = result.replace(placeholder, val);
                }
            }
        }

        log.debug("Interpolated text from [{}] to [{}]", text, result);
        return result;
    }
}
