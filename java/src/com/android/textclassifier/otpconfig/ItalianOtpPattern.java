package com.android.textclassifier.otpconfig;

import static java.lang.String.format;

final class ItalianOtpPattern {
    /**
     * Matches and captures 4-14 digits, not followed or preceded by alphanumeric characters,
     * allowing dashes or spaces in the middle of 6-digit OTPs.
     * Examples: "1234", "12345678", "123-456", and "123 456"
     */
    static final String OTP_PATTERN = "\\b(\\d{4,14}|\\d{3}[-\\s]\\d{3})\\b";

    /**
     * Regular expression for month names in Italian.
     */
    static final String MONTH_PATTERN =
            "(?:gen(?:naio)?|feb(?:braio)?|mar(?:zo)?|apr(?:ile)?|mag(?:gio)?|giu(?:gno)?"
                    + "|lug(?:lio)?|ago(?:sto)?|set(?:tembre)?|ott(?:obre)?|nov(?:embre)?"
                    + "|dic(?:embre)?)";

    /**
     * Matches and captures the following common non-OTP patterns:
     * 1. Date/Phone-like: 123 123 123, 12-12-1234, 123.123.123, 12/12/1234, (800) 123-4567
     * 2. Currency-like: 3000€, 3000 €, €3000
     * 3. URL query string-like: https://abc.com/q?x=123456
     */
    static final String FALSE_POSITIVE_PATTERN =
            format(
                    "(\\(?\\d{2,4}\\)?(?:(?:-|\\.\\s?|\\s|/)\\d{2,4}){2,5}|%s\\s\\d{4}|"
                            + "\\d{4,8}\\s?€|€\\s?\\d{4,8}|=\\d{1,10})",
                    MONTH_PATTERN);

    /**
     * A list of regular expressions representing words found in an OTP context.
     */
    static final String[] STRONG_CONTEXT_WORDS_PATTERNS =
            new String[] {
                "authcode",
                "codice\\sdi\\s(?:accesso|attivazione|autenticazione|autorizzazione|reimpostazione"
                        + "|conferma|sblocco|sicurezza|validazione|verifica)",
                "codice\\s(?:attivazione|conferma|monouso|segreto|tan|unico|verifica)",
                "one\\stime\\spassword",
                "otp",
                "password\\s(?:monouso|provvisoria)",
                "pin\\s(?:sms|temporaneo)",
            };

    /**
     * A list of potential keywords in an OTP message.
     * This alone is not a strong indicator. It is paired with a list of supporting context words.
     * A message should match at least one of the keywords from each list to be considered an OTP.
     */
    static final String[] DEPENDENT_TARGET_WORDS_PATTERNS =
            new String[] {
                "cod(?:ic)?e", "password", "pin",
            };

    /**
     * A list of supporting context words that are usually present in an OTP message.
     * This list is paired with a list of target words. The co-occurrence of both target and context
     * words yield a strong signal when determining an OTP.
     */
    static final String[] DEPENDENT_CONTEXT_WORDS_PATTERNS =
            new String[] {
                "firma\\selettronica",
                "non\\scomunicare",
                "non\\scondivider(?:lo|e)?",
                "per\\s(?:accedere|attivare|autenticare|l'autenticazione|autorizzare|la"
                        + " certificazione|completa(?:mento|re)|confermare|recuperare|il"
                        + " recupero|rimuovere|sottoscrizione\\sdel\\sdocumento|validare|la"
                        + " verifica|verificare)",
                "registrazione",
                "richiesta\\sdi\\saccesso",
                "scad(?:e|rà)\\stra",
                "se\\snon\\ssei\\stu",
                "sicurezza",
                "valido\\s(?:per|fino\\sal|entro)",
                "verifica\\sdel\\sdispositivo",
            };

    private ItalianOtpPattern() {}
}
