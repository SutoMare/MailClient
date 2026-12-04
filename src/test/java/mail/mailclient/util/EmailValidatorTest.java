package mail.mailclient.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmailValidatorTest {

    @Test
    void validSingleAddressesPass() {
        assertTrue(EmailValidator.isValid("alice@mia.mail.com"));
        assertTrue(EmailValidator.isValid("  bob.rossi+1@mail.it  "));
        assertTrue(EmailValidator.isValid("charlie_99@sub.domain.org"));
    }

    @Test
    void invalidSingleAddressesFail() {
        assertFalse(EmailValidator.isValid(null));
        assertFalse(EmailValidator.isValid(""));
        assertFalse(EmailValidator.isValid("   "));
        assertFalse(EmailValidator.isValid("alice"));
        assertFalse(EmailValidator.isValid("alice@"));
        assertFalse(EmailValidator.isValid("@mia.mail.com"));
        assertFalse(EmailValidator.isValid("alice@localhost"));
        assertFalse(EmailValidator.isValid("alice@mia.c"));
        assertFalse(EmailValidator.isValid("alice ross@mia.mail.com"));
    }

    @Test
    void parseRecipientsSplitsTrimsAndDeduplicates() {
        EmailValidator.ParseResult res = EmailValidator.parseRecipients(
                " alice@mia.mail.com ; bob@mia.mail.com, , alice@mia.mail.com; "
        );

        assertFalse(res.hasInvalid());
        assertEquals(List.of("alice@mia.mail.com", "bob@mia.mail.com"), res.valid());
        assertTrue(res.invalid().isEmpty());
    }

    @Test
    void parseRecipientsSeparatesInvalidAddresses() {
        EmailValidator.ParseResult res = EmailValidator.parseRecipients(
                "alice@mia.mail.com, bad-email, charlie@mia.mail.com; nope@"
        );

        assertTrue(res.hasInvalid());
        assertEquals(List.of("alice@mia.mail.com", "charlie@mia.mail.com"), res.valid());
        assertEquals(List.of("bad-email", "nope@"), res.invalid());
    }

    @Test
    void parseRecipientsHandlesEmptyOrNullInput() {
        EmailValidator.ParseResult empty = EmailValidator.parseRecipients("  , ; ");
        assertTrue(empty.valid().isEmpty());
        assertTrue(empty.invalid().isEmpty());

        EmailValidator.ParseResult nullInput = EmailValidator.parseRecipients(null);
        assertTrue(nullInput.valid().isEmpty());
        assertTrue(nullInput.invalid().isEmpty());
    }
}
