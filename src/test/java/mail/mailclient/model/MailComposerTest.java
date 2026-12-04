package mail.mailclient.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MailComposerTest {

    private final Email sample = new Email(
            5L,
            "bob@mia.mail.com",
            List.of("alice@mia.mail.com", "charlie@mia.mail.com", "bob@mia.mail.com"),
            "Riunione",
            "Ci vediamo alle 15.",
            "2026-12-01T10:00:00Z"
    );

    @Test
    void replyTargetsOnlySenderWithoutDoublePrefix() {
        MailComposer.Draft draft = MailComposer.replyDraft(sample);
        assertEquals(List.of("bob@mia.mail.com"), draft.recipients());
        assertEquals("Re: Riunione", draft.topic());
        assertTrue(draft.body().contains("Ci vediamo alle 15."));

        Email alreadyPrefixed = new Email(6L, "bob@mia.mail.com", List.of("alice@mia.mail.com"), "Re: Riunione", "Ok", "2026-12-01T10:05:00Z");
        assertEquals("Re: Riunione", MailComposer.replyDraft(alreadyPrefixed).topic());
    }

    @Test
    void replyAllIncludesSenderAndAllRecipientsDeduplicatedWithoutExcludingUser() {
        MailComposer.Draft draft = MailComposer.replyAllDraft(sample);
        assertEquals(
                List.of("bob@mia.mail.com", "alice@mia.mail.com", "charlie@mia.mail.com"),
                draft.recipients()
        );
        assertEquals("Re: Riunione", draft.topic());
    }

    @Test
    void forwardHasEmptyRecipientsAndFwdPrefix() {
        MailComposer.Draft draft = MailComposer.forwardDraft(sample);
        assertTrue(draft.recipients().isEmpty());
        assertEquals("Fwd: Riunione", draft.topic());
        assertTrue(draft.body().contains("bob@mia.mail.com"));
        assertTrue(draft.body().contains("Ci vediamo alle 15."));
    }
}
