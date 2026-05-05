package com.android.textclassifier.otpconfig;

final class PortugueseOtpPattern {
    /**
     * Matches and captures 4-8 digits, not followed or preceded by alphanumeric characters,
     * allowing dashes or spaces in the middle of 6-digit OTPs.
     * Examples: "1234", "12345678", "123-456", and "123 456"
     */
    static final String OTP_PATTERN = "\\b(\\d{4,8}|\\d{3}[-\\s]\\d{3})\\b";

    /**
     * Matches and captures the following common non-OTP patterns:
     * 1. Date/Phone-like: "123 123 123", "12-12-1234", "12/12/1234", "123.1234.1234"
     * 2. Currency-like: "R$1000" (Brazil), "€1234" (Portugal)
     * 3. URL query string-like: "https://abc.com/q?x=123456"
     */
    static final String FALSE_POSITIVE_PATTERN =
            "(\\d{2,4}(?:(?:-|\\.\\s?|\\s|/)\\d{2,4}){2,5}|[\\$€]\\s?\\d{4}|=\\d{1,10})";

    /**
     * A list of regular expressions representing words found in an OTP context.
     */
    static final String[] STRONG_CONTEXT_WORDS_PATTERNS =
            new String[] {
                "c[oó]digo\\sde\\s(?:acesso|ativa[cç][aã]o|autentica[cç][aã]o|autoriza[cç][aã]o"
                    + "|confirma[cç][aã]o|identifica[cç][aã]o|inscri[cç][aã]o|login"
                    + "|recupera[cç][aã]o|redefini[cç][aã]o|registro|seguran[cç]a|valida[cç][aã]o"
                    + "|verifica[cç][aã]o|verificador)",
                "c[oó]digo\\s(?:de\\slibera[cç][aã]o\\sde\\sacesso|para\\sacesso|privado|secreto"
                        + "|tan|tempor[aá]rio|[uú]nico)",
                "chave\\stempor[aá]ria",
                "otp",
                "pin\\sde\\sconfirma[cç][aã]o",
                "senha\\s(?:de\\sacesso|de\\sverifica[cç][aã]o|para\\s(?:o\\s)?desbloqueio"
                        + "|tempor[aá]ria)",
                "token\\sde\\s(?:acesso|valida[cç][aã]o)",
                "token\\spara\\svalida[cç][aã]o",
                "verification\\scode",
            };

    /**
     * A list of potential keywords in an OTP message.
     * This alone is not a strong indicator. It is paired with a list of supporting context words.
     * A message should match at least one of the keywords from each list to be considered an OTP.
     */
    static final String[] DEPENDENT_TARGET_WORDS_PATTERNS =
            new String[] {
                "(?:sua|tua|esta|essa)\\ssenha",
                "c[oó]digo",
                // action + code/password
                "(?:copie|digite|envie|informe|insira|use|utilize)\\s"
                        + "(?:a\\ssenha|o\\sc[oó]digo|seu\\sc[oó]digo)",
                "seu\\stoken",
            };

    /**
     * A list of supporting context words that are usually present in an OTP message.
     * This list is paired with a list of target words. The co-occurrence of both target and context
     * words yield a strong signal when determining an OTP.
     */
    static final String[] DEPENDENT_CONTEXT_WORDS_PATTERNS =
            new String[] {
                "autentique\\ssua\\sopera[cç][aã]o",
                "autenticidade", // authenticity
                "expira", // expires
                "identidade", // identity
                "n[aã]o\\s(?:(?:o\\s)?compartilhe|divulgue|informe|repasse)", // do not share
                "nunca\\scompartilhe", // never share
                "para\\s(?:o\\s)?(?:acessar|ativa[cç][aã]o|ativar|autentica[cç][aã]o|autenticar"
                        + "|autorizar|concluir|confirma[cç][aã]o|confirmar|continuar|desbloqueio"
                        + "|recuperar|redefini[cç][aã]o)|redefinir|valida[cç][aã]o|validar"
                        + "|verifica[cç][aã]o|verificar", // to authenticate/confirm/validate/...
                "seguran[cç]a\\sda\\sentrega", // delivery security
                "(?:seu|teu)\\scadastro", // your registration
                "sua\\s(?:conta|seguran[cç]a|valida[cç][aã]o)", // your account/your security
                "validade", // validity
                "v[aá]lido\\s(?:nos\\spr[oó]ximos|por)", // valid for
            };

    private PortugueseOtpPattern() {}
}
