package edu.uqu.hub.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Decides which e-mail addresses may register. The allowed domains are configurable (uquhub.allowed-email-domains). */
@Component
public class EmailPolicy {
    private final Set<String> allowedDomains;

    public EmailPolicy(@Value("${uquhub.allowed-email-domains:uqu.edu.sa}") String domains) {
        this.allowedDomains = Arrays.stream(domains.split(","))
                .map(d -> d.trim().toLowerCase(Locale.ROOT))
                .filter(d -> !d.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    public String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    /** True only when the address has exactly one '@' and its domain is in the allowed list. */
    public boolean isAllowed(String email) {
        String e = normalize(email);
        int at = e.indexOf('@');
        if (at <= 0 || at != e.lastIndexOf('@')) {
            return false;
        }
        return allowedDomains.contains(e.substring(at + 1));
    }
}
