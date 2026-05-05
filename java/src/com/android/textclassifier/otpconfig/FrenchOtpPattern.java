package com.android.textclassifier.otpconfig;

import static java.lang.String.format;

final class FrenchOtpPattern {
    /**
     * Matches and captures 4-8 digits, not followed or preceded by alphanumeric characters,
     * allowing dashes or spaces in the middle of 6-digit OTPs.
     * Examples: "1234", "12345678", "123-456", and "123 456"
     */
    static final String OTP_PATTERN = "\\b(\\d{4,8}|\\d{3}[-\\s]\\d{3})\\b";

    /*
     * Regular expression for month names in French.
     */
    static final String MONTH_PATTERN =
            "(?:janvier|f[eé]vrier|mars|avril|mai|juin|juillet|ao[uû]t|septembre|octobre|novembre"
                    + "|d[eé]cembre)";

    /**
     * Matches and captures the following common non-OTP patterns:
     * 1. Date/Phone-like: 123 123 123, 12-12-1234, 12/12/1234, 12. 12. 1234, 12 Janvier 2012
     * 2. Currency-like: 3000€
     * 3. URL query string-like: "https://abc.com/q?x=123456"
     * 4. SMS unsubscribe number: "STOP 36184"
     */
    static final String FALSE_POSITIVE_PATTERN =
            format(
                    "(\\d{2,4}(?:(?:-|\\.\\s?|\\s|/)\\d{2,4}){2,5}|%s\\s\\d{4}"
                            + "|\\d{4,8}\\s?€|=\\d{1,10}|STOP\\s(?:au\\s)?\\d{4,8})",
                    MONTH_PATTERN);

    /**
     * A list of regular expressions representing words found in an OTP context.
     */
    static final String[] STRONG_CONTEXT_WORDS_PATTERNS =
            new String[] {
                "code\\sde\\s(?:confirmation|connexion|r[eé]initiation\\sde\\smot\\sde\\spasse)"
                        + "|s[eé]curit[eé]|signature|votre\\scompte",
                "code\\sd'(?:acc[eè]s\\s[aà]\\susage|activation|authentification|identification)",
                "code\\s(?:secret|s[eé]curit[eé]|unique|v[eé]rif)",
                "otp",
                "(pin|code|num[eé]ro)\\sde\\svalidation",
                "(pin|code|num[eé]ro)(?:\\ssms)?\\sde\\sv[eé]rification",
                "validez\\savec\\sle\\scode",
                "votre\\scode\\s(?:confidentiel|d'inscription|perso|pour\\sl'inscription|tan)",
                "votre\\smot\\sde\\spasse",
            };

    /**
     * A list of potential keywords in an OTP message.
     * This alone is not a strong indicator. It is paired with a list of supporting context words.
     * A message should match at least one of the keywords from each list to be considered an OTP.
     */
    static final String[] DEPENDENT_TARGET_WORDS_PATTERNS =
            new String[] {
                "code\\s(?:unique|pour)",
                "code\\s[aà]\\s(?:saisir|utiliser)",
                "entrer\\sle\\scode",
                "est\\sle\\scode\\sde\\svotre",
                "le\\scode\\s(?:est|que)",
                "recopiez\\sle\\scode",
                "renseigner\\sle\\scode",
                "saisi(?:r|ssez)\\sle\\scode",
                "utilisant\\sle\\scode",
                "utilise[rz]\\s[cl]e\\scode",
                "voici\\sle\\scode\\svous",
                "(?:votre|ton)\\scode",
            };

    /**
     * A list of supporting context words that are usually present in an OTP message.
     * This list is paired with a list of target words. The co-occurrence of both target and context
     * words yield a strong signal when determining an OTP.
     */
    static final String[] DEPENDENT_CONTEXT_WORDS_PATTERNS =
            new String[] {
                "accès\\sà\\svotre\\scompte",
                "authentifier",
                "autorisez\\sa\\slogin",
                "(?:confirmez|vérifiez)\\svotre",
                "expire [aà]",
                "expirera\\sdans\\s\\d{1,2}",
                "ne(?:\\sle)?\\s(?:communique|partagez)",
                "ne\\sjamais\\spartager",
                "pour\\saccéder",
                "pour\\s(?:authentifier|confirmer|valider|v[eé]rifier)\\svotre",
                "signature\\s[eé]lectronique",
                "signer\\s[eé]lectroniquement",
                "valable(?:\\spendant)?\\s\\d{1,2}(?:min|h)?",
                "(?:votre|ton)\\sinscription",
            };

    private FrenchOtpPattern() {}
}
