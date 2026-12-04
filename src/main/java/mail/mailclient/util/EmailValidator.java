package mail.mailclient.util;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Syntactic email address validator using a compiled regular expression.
 */
public final class EmailValidator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public record ParseResult(List<String> valid, List<String> invalid) {
        public ParseResult {
            valid = valid == null ? List.of() : List.copyOf(valid);
            invalid = invalid == null ? List.of() : List.copyOf(invalid);
        }

        public boolean hasInvalid() {
            return !invalid.isEmpty();
        }
    }

    private EmailValidator() {
    }

    public static boolean isValid(String email) {
        if (email == null) {
            return false;
        }
        String trimmed = email.trim();
        return !trimmed.isEmpty() && EMAIL_PATTERN.matcher(trimmed).matches();
    }

    public static ParseResult parseRecipients(String rawInput) {
        if (rawInput == null || rawInput.isBlank()) {
            return new ParseResult(List.of(), List.of());
        }

        Set<String> valid = new LinkedHashSet<>();
        Set<String> invalid = new LinkedHashSet<>();

        String[] tokens = rawInput.split("[,;]");
        for (String token : tokens) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (isValid(trimmed)) {
                valid.add(trimmed);
            } else {
                invalid.add(trimmed);
            }
        }

        return new ParseResult(new ArrayList<>(valid), new ArrayList<>(invalid));
    }
}
