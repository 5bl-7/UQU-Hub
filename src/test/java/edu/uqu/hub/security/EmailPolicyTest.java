package edu.uqu.hub.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EmailPolicyTest {
    private final EmailPolicy policy = new EmailPolicy("uqu.edu.sa, st.uqu.edu.sa");

    @Test
    void acceptsConfiguredDomainsCaseInsensitively() {
        assertTrue(policy.isAllowed("Ali@UQU.edu.sa"));
        assertTrue(policy.isAllowed("s44123456@st.uqu.edu.sa"));
    }

    @Test
    void rejectsOtherDomainsAndLookAlikes() {
        assertFalse(policy.isAllowed("ali@gmail.com"));
        assertFalse(policy.isAllowed("ali@uqu.edu.sa.evil.com"));
        assertFalse(policy.isAllowed("ali@notuqu.edu.sa"));
        assertFalse(policy.isAllowed("ali@evil.com@uqu.edu.sa"));
    }

    @Test
    void rejectsMalformedAddresses() {
        assertFalse(policy.isAllowed(null));
        assertFalse(policy.isAllowed(""));
        assertFalse(policy.isAllowed("@uqu.edu.sa"));
        assertFalse(policy.isAllowed("no-at-sign"));
    }

    @Test
    void normalizeTrimsAndLowercases() {
        assertEquals("ali@uqu.edu.sa", policy.normalize("  Ali@UQU.edu.sa "));
        assertEquals("", policy.normalize(null));
    }
}
