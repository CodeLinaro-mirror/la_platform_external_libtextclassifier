/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.textclassifier.otpconfig

import android.icu.util.ULocale
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.collect.HashMultiset
import com.google.common.collect.Multiset
import com.google.common.truth.Expect
import java.util.regex.Matcher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OtpMatcherLanguageConfigTest {

    @get:Rule
    val expect = Expect.create()

    @Test
    fun fromLanguageTag_english_returnEnglishConfig() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.ENGLISH.toLanguageTag())!!
        expect.that(config.languageTag).isEqualTo(ULocale.ENGLISH.toLanguageTag())
    }

    @Test
    fun fromLanguageTag_english_matchesOtpPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.ENGLISH.toLanguageTag())!!
        val matcher = config.otpMatcher.get()!!

        expect.that(getAllMatches("123-456", matcher)).containsExactly("123-456")
        expect.that(getAllMatches("Your OTP is 1234567", matcher)).containsExactly("1234567")
        expect.that(getAllMatches("Your OTP is:12-34-56", matcher)).containsExactly("12-34-56")
        expect.that(getAllMatches("Your OTP is [123 456]", matcher)).containsExactly("123 456")
        expect.that(getAllMatches("<#>123456 is your code", matcher)).containsExactly("123456")
        expect.that(getAllMatches("1234 is your one-time password", matcher))
            .containsExactly("1234")

        // Too short (at least 4 digits for english)
        expect.that(matcher.reset("123").find()).isFalse()
    }

    @Test
    fun fromLanguageTag_english_matchesFalsePositivePatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.ENGLISH.toLanguageTag())!!
        val matcher = config.falsePositiveMatcher.get()!!

        // Credit card ending
        expect.that(getAllMatches("ending with 4412", matcher)).containsExactly("ending with 4412")

        // Phone number
        expect.that(getAllMatches("Call (650) 253-0000 for help", matcher))
            .containsExactly("(650) 253-0000")
        expect.that(getAllMatches("Reach us at 650 253-0000", matcher))
            .containsExactly("650 253-0000")
        expect.that(getAllMatches("Please contact 650-253-0000", matcher))
            .containsExactly("650-253-0000")

        // Date
        expect.that(getAllMatches("Expiry: 05-02-2026", matcher)).containsExactly("05-02-2026")
        expect.that(getAllMatches("5-2-2026 or until further notice", matcher))
            .containsExactly("5-2-2026")

        expect.that(matcher.reset("ending with").find()).isFalse()
    }

    @Test
    fun fromLanguageTag_english_matchesContextWordsPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.ENGLISH.toLanguageTag())!!
        val matcher = config.strongContextWordsMatcher.get()!!

        expect.that(matcher.reset("otp").find()).isTrue()
        expect.that(matcher.reset("OTP").find()).isTrue() // Case-insensitive
        expect.that(matcher.reset("TAN").find()).isTrue() // Transaction Authentication Number
        expect.that(matcher.reset("one-time passcode").find()).isTrue()
        expect.that(matcher.reset("two factor authentication").find()).isTrue()
        expect.that(matcher.reset("identification code").find()).isTrue()
        expect.that(matcher.reset("verification pin").find()).isTrue()
        expect.that(matcher.reset("Here is your Google code").find()).isTrue()
        expect.that(matcher.reset("Your Google PIN is 1234").find()).isTrue()

        expect.that(matcher.reset("hello").find()).isFalse()
        // Potentially voucher codes
        expect.that(matcher.reset("code 743a").find()).isFalse()
        expect.that(matcher.reset("code:bzy6").find()).isFalse()
    }

    @Test
    fun fromLanguageTag_korean_matchesOtpPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.KOREAN.toLanguageTag())!!
        val matcher = config.otpMatcher.get()!!

        // Valid OTP
        expect.that(getAllMatches("[인증번호: 7890]", matcher)).containsExactly("7890")

        // Too short. Need at least 4 digits for Korean.
        expect.that(matcher.reset("456").find()).isFalse()

        // Don't detect OTP with dashes for Korean.
        expect.that(matcher.reset("123-456").find()).isFalse()
    }

    @Test
    fun fromLanguageTag_korean_matchesFalsePositivePatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.KOREAN.toLanguageTag())!!
        val matcher = config.falsePositiveMatcher.get()!!

        // Date-like patterns
        expect.that(getAllMatches("- 기간 : 2026.01.01", matcher)).containsExactly("2026.01.01")
        expect.that(getAllMatches("- 기간 : 2026.1.1", matcher)).containsExactly("2026.1.1")
        expect.that(getAllMatches("- 기간 : 2026.1.10", matcher)).containsExactly("2026.1.10")
        expect.that(getAllMatches("- 기간 : 2026. 01. 01", matcher)).containsExactly("2026. 01. 01")
        expect.that(getAllMatches("- 기간 : 2026. 1. 1", matcher)).containsExactly("2026. 1. 1")
        expect.that(getAllMatches("- 기간 : 2026. 1. 10", matcher)).containsExactly("2026. 1. 10")
        expect.that(getAllMatches("- 기간 : 2026. 01.", matcher)).containsExactly("2026. 01")
        expect.that(getAllMatches("- 기간 : 2026. 1.", matcher)).containsExactly("2026. 1")
        expect.that(getAllMatches("- 기간 : 2026-01-01", matcher)).containsExactly("2026-01-01")
        expect.that(getAllMatches("- 기간 : 2026-1-1", matcher)).containsExactly("2026-1-1")
        expect.that(getAllMatches("- 기간 : 2026-1-10", matcher)).containsExactly("2026-1-10")
        expect.that(getAllMatches("- 기간 : 2026/01/01", matcher)).containsExactly("2026/01/01")
        expect.that(getAllMatches("- 기간 : 2026/1/1", matcher)).containsExactly("2026/1/1")
        expect.that(getAllMatches("- 기간 : 2026/1/10", matcher)).containsExactly("2026/1/10")
        expect.that(getAllMatches("- 기간 : 2026년 1월 10일", matcher)).containsExactly("2026년 1월 10")

        // Phone number-like patterns
        expect.that(getAllMatches("고객센터 문의 : 1234-5678", matcher)).containsExactly("1234-5678")
        expect.that(getAllMatches("무료수신거부 080.123.4567", matcher)).containsExactly("080.123.4567")
        expect.that(getAllMatches("☎ 02-1234-5678", matcher)).containsExactly("02-1234-5678")
        expect.that(getAllMatches("(800) 826-9983", matcher)).containsExactly("826-9983")

        // Time-like patterns
        expect.that(matcher.reset("12:15").find()).isFalse()
    }

    @Test
    fun fromLanguageTag_korean_matchesContextWordsPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.KOREAN.toLanguageTag())!!
        val matcher = config.strongContextWordsMatcher.get()!!

        // Password authentication
        matcher.reset("비밀번호 인증")
        expect.that(matcher.find()).isTrue()

        // Hello
        matcher.reset("안녕하세요")
        expect.that(matcher.find()).isFalse()

        // Pickup number
        matcher.reset("▶️픽업번호 : 112")
        expect.that(matcher.find()).isFalse()

        // Order id
        matcher.reset("주문번호: ORD-K112981")
        expect.that(matcher.find()).isFalse()

        // Coupon code
        matcher.reset("당신만을 위한 코드: STY2025OFF")
        expect.that(matcher.find()).isFalse()

        // Mixed languages
        matcher.reset("[국제발신]649640는귀하의 Shopping OTP입니다.")
        expect.that(matcher.find()).isTrue()
    }

    @Test
    fun fromLanguageTag_spanish_matchesOtpPatterns() {
        val config =
            OtpMatcherLanguageConfig.fromLanguageTag(OtpMatcherLanguageConfig.SPANISH_LANGUAGE_TAG)
        val matcher = config!!.otpMatcher.get()!!

        expect.that(getAllMatches("1234-Código de verificación", matcher)).containsExactly("1234")
        expect.that(getAllMatches("G-12345678", matcher)).containsExactly("12345678")
        expect.that(getAllMatches("Código de verificación: 123-456", matcher))
            .containsExactly("123-456")
        expect.that(getAllMatches("123 456 es tu contraseña temporal", matcher))
            .containsExactly("123 456")

        // Too short (at least 4 digits for Spanish)
        expect.that(matcher.reset("123").find()).isFalse()
    }

    @Test
    fun fromLanguageTag_spanish_matchesFalsePositivePatterns() {
        val config =
            OtpMatcherLanguageConfig.fromLanguageTag(OtpMatcherLanguageConfig.SPANISH_LANGUAGE_TAG)
        val matcher = config!!.falsePositiveMatcher.get()!!

        // Date-like patterns
        expect.that(getAllMatches("está entregado el 2022-05-16 en 11:42.", matcher))
            .containsExactly("2022-05-16")
        expect.that(getAllMatches("la Atencion Telefonica del 26/05/2025", matcher))
            .containsExactly("26/05/2025")
        expect.that(getAllMatches("31-03-2025 de 11:00 a 12:00", matcher))
            .containsExactly("31-03-2025")

        // Phone-like patterns
        expect.that(
            getAllMatches("O comunícate a nuestro CAT 📞 *55 5447 8000* | *800 90 90000*", matcher)
        ).containsExactly("55 5447 8000", "800 90 90000")

        // Currency-like patterns
        expect.that(getAllMatches("Invita a amigos y gana \$7100 m.n.", matcher))
            .containsExactly("$7100")
    }

    @Test
    fun fromLanguageTag_spanish_matchesContextWordsPatterns() {
        val config =
            OtpMatcherLanguageConfig.fromLanguageTag(OtpMatcherLanguageConfig.SPANISH_LANGUAGE_TAG)
        val matcher = config!!.strongContextWordsMatcher.get()!!

        // Your verification code is
        matcher.reset("Su codigo de verificacion es")
        expect.that(matcher.find()).isTrue()

        // Your security code
        matcher.reset("Tu código de seguridad")
        expect.that(matcher.find()).isTrue()

        // For your new access code
        matcher.reset("para tu nueva clave de acceso")
        expect.that(matcher.find()).isTrue()

        // Access your digital banking from the app or website using your one-time password
        matcher.reset(
            "Accede a tu banca digital desde la app o la web con la contraseña de 1 solo uso"
        )
        expect.that(matcher.find()).isTrue()

        // Here's a special code just for you
        matcher.reset("Aquí hay un código especial solo para ti")
        expect.that(matcher.find()).isFalse()

        // Your K-Parcel order with code
        matcher.reset("Tu pedido de K-Parcel con código")
        expect.that(matcher.find()).isFalse()
    }

    @Test
    fun fromLanguageTag_bahasa_matchesOtpPatterns() {
        val config =
            OtpMatcherLanguageConfig.fromLanguageTag(OtpMatcherLanguageConfig.BAHASA_LANGUAGE_TAG)!!
        val matcher = config.otpMatcher.get()!!

        expect.that(getAllMatches("Kode OTP kamu adalah [1234].", matcher)).containsExactly("1234")
        expect.that(getAllMatches("G-566677 adalah kode verifikasi Google Anda.", matcher))
            .containsExactly("566677")
        expect.that(getAllMatches("Kode WhatsApp Anda 123-456", matcher)).containsExactly("123-456")

        // Too short (at least 4 digits for Bahasa)
        expect.that(matcher.reset("123").find()).isFalse()

        // Too long
        expect.that(matcher.reset("Merchant PAN        9360001430024541374").find()).isFalse()
    }

    @Test
    fun fromLanguageTag_bahasa_matchesFalsePositivePatterns() {
        val config =
            OtpMatcherLanguageConfig.fromLanguageTag(OtpMatcherLanguageConfig.BAHASA_LANGUAGE_TAG)!!
        val matcher = config.falsePositiveMatcher.get()!!

        // Date-like patterns
        expect.that(getAllMatches("berlaku 5 menit hingga 06-06-2025 15:42:00", matcher))
            .containsExactly("06-06-2025")
        expect.that(getAllMatches("Berlaku Sampai 2025-05-28 08:32", matcher))
            .containsExactly("2025-05-28")
        expect.that(getAllMatches("dan berlaku hingga 08/05/2025 08:51.", matcher))
            .containsExactly("08/05/2025")

        // Phone-like patterns
        expect.that(getAllMatches("Kami akan menghubungi kamu di nomor 021 5086 0698", matcher))
            .containsExactly("021 5086 0698")
    }

    @Test
    fun fromLanguageTag_bahasa_matchesContextWordsPatterns() {
        val config =
            OtpMatcherLanguageConfig.fromLanguageTag(OtpMatcherLanguageConfig.BAHASA_LANGUAGE_TAG)!!
        val matcher = config.strongContextWordsMatcher.get()!!

        // Your transaction authentication code is ####
        matcher.reset("Kode Otentikasi transaksi Anda 607500")
        expect.that(matcher.find()).isTrue()

        // #### is your one-time password
        matcher.reset("037920 adalah One Time Password")
        expect.that(matcher.find()).isTrue()

        // Do not give out the secret code
        matcher.reset("JANGAN BERIKAN KODE RAHASIA")
        expect.that(matcher.find()).isTrue()

        // Use this PIN to reset your password: ####.
        matcher.reset("Gunakan PIN ini untuk mengatur ulang sandi Anda: 8852.")
        expect.that(matcher.find()).isTrue()

        // Transaction code ###-#####.
        matcher.reset("Kode transaksi 5555-0014216094.")
        expect.that(matcher.find()).isFalse()

        // Was this offer/information helpful? If not, text STOP 360Kredi to 8000.
        matcher.reset("Penawaran/info ini bermanfaat? Jika tidak, Kirim STOP 360Kredi ke 8000")
        expect.that(matcher.find()).isFalse()

        // Order ### has arrived at your address on DD/MM/YYYY.
        matcher.reset("Pesanan #250625F3M5CKYP telah tiba di alamatmu pada 30/06/2025.")
        expect.that(matcher.find()).isFalse()
    }

    @Test
    fun fromLanguageTag_japanese_matchesOtpPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.JAPANESE.toLanguageTag())!!
        val matcher = config.otpMatcher.get()!!

        expect.that(getAllMatches("認証コード：JK-5023", matcher)).containsExactly("5023")
        expect.that(getAllMatches("<#> 認証番号「915210」", matcher)).containsExactly("915210")
        expect.that(getAllMatches("認証コードは444-777です。", matcher)).containsExactly("444-777")
        expect.that(getAllMatches("<#> 522 987があなた", matcher)).containsExactly("522 987")

        // Too short (at least 4 digits for Japanese)
        matcher.reset("認証コード：YONY656")
        expect.that(matcher.find()).isFalse()

        // Too long
        matcher.reset("■ログインID：08075363215/パスワード：ご指定のパスワード")
        expect.that(matcher.find()).isFalse()
    }

    @Test
    fun fromLanguageTag_japanese_matchesFalsePositivePatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.JAPANESE.toLanguageTag())!!
        val matcher = config.falsePositiveMatcher.get()!!

        // Date-like patterns
        expect.that(getAllMatches("プリフラ予約確定\nうえだ様\n2024/06/06(木) 18:00", matcher))
            .containsExactly("2024/06/06")
        expect.that(getAllMatches("- 変更日時: 2025-01-30 17:45", matcher))
            .containsExactly("2025-01-30")
        expect.that(getAllMatches("受取期限2022.09.27", matcher)).containsExactly("2022.09.27")
        expect.that(getAllMatches("ご請求年月：2025年06月", matcher)).containsExactly("2025年")

        // Phone-like patterns
        expect.that(getAllMatches("電話番号：0120-123-411", matcher)).containsExactly("0120-123-411")

        // Currency-like patterns
        expect.that(getAllMatches("本日開始！最大6000円分ギフト券を条件達成で全員に進呈！", matcher))
            .containsExactly("6000円")

        // Query string-like patterns
        expect.that(getAllMatches("utm_source=qlv&aam_medium=sms& utm campaign=20220128", matcher))
            .containsExactly("=20220128")
    }

    @Test
    fun fromLanguageTag_japanese_matchesContextWordsPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.JAPANESE.toLanguageTag())!!
        val matcher = config.strongContextWordsMatcher.get()!!

        // One-time password
        matcher.reset("ワンタイムパスワード：7714")
        expect.that(matcher.find()).isTrue()

        // Verification code
        matcher.reset("確認コード: 941749")
        expect.that(matcher.find()).isTrue()

        // Verification number
        matcher.reset("ドットマネーの認証番号は 546577 です。30分間有効です。")
        expect.that(matcher.find()).isTrue()

        // Coupon code
        matcher.reset("クーポンコード: AB5")
        expect.that(matcher.find()).isFalse()

        // Amount to send
        matcher.reset("送金額2650円")
        expect.that(matcher.find()).isFalse()

        // Confirmation number
        matcher.reset("確認番号：1610")
        expect.that(matcher.find()).isFalse()
    }

    @Test
    fun fromLanguageTag_german_matchesOtpPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.GERMAN.toLanguageTag())!!
        val matcher = config.otpMatcher.get()!!

        expect.that(
            getAllMatches(
                "Die einmalige PIN ist 723413 für die Transaktion über 109.20 CHF bei SBB CFF FFS",
                matcher
            )
        ).containsExactly("723413")
        expect.that(getAllMatches("Dein FREENOW Verifizierungscode lautet 3161.", matcher))
            .containsExactly("3161")
        expect.that(getAllMatches("<#> Dein WhatsApp Business Code: 831-995", matcher))
            .containsExactly("831-995")
        expect.that(getAllMatches("116 389 ist dein Instagram-Code.", matcher))
            .containsExactly("116 389")

        // Too short (at least 4 digits for German)
        matcher.reset("175 ist Ihr Verifizierungscode für Doctolib.")
        expect.that(matcher.find()).isFalse()

        // Too long
        matcher.reset("Abmelden: Sende OUT an 015735999356")
        expect.that(matcher.find()).isFalse()
    }

    @Test
    fun fromLanguageTag_german_matchesFalsePositivePatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.GERMAN.toLanguageTag())!!
        val matcher = config.falsePositiveMatcher.get()!!

        // Date-like patterns
        expect.that(
            getAllMatches("Flughafen Frankfurt P2/P3 Terminal 1 Parking, 11/11/2024.", matcher)
        ).containsExactly("11/11/2024")
        expect.that(getAllMatches("Vergleich aktualisiert (10.1.2025)", matcher))
            .containsExactly("10.1.2025")

        // Phone-like patterns
        expect.that(getAllMatches("Hier informieren oder 0800 330 1341. Ihre Telekom", matcher))
            .containsExactly("0800 330 1341")
        expect.that(getAllMatches("Bei Fragen:\n069 5 8000 8000 (24h Beratung)", matcher))
            .containsExactly("069 5 8000 8000")

        // Query string-like patterns
        expect.that(getAllMatches("online.de/verify-paymorrow?code=837163&token=Nh", matcher))
            .containsExactly("=837163")

        // Currency-like patterns
        expect.that(getAllMatches("Wir haben Ihrem Konto 2500 EUR", matcher))
            .containsExactly("2500 EUR")
        expect.that(
            getAllMatches("Willkommenspaket ist HIER und wartet noch. Bis zu 1000€ Bonus", matcher)
        ).containsExactly("1000€")
    }

    @Test
    fun fromLanguageTag_german_matchesContextWordsPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.GERMAN.toLanguageTag())!!
        val matcher = config.strongContextWordsMatcher.get()!!

        // Your phone verification code
        matcher.reset("Dein Telefonverifizierungscode")
        expect.that(matcher.find()).isTrue()

        // Your SMS password: ######
        matcher.reset("Ihr SMS-Kennwort:\n74476")
        expect.that(matcher.find()).isTrue()

        // #### is your confirmation code. The confirmation code expires in ## minutes.
        matcher.reset("8111 ist Ihr Bestätigungscode. Der Bestätigungscode läuft in 10 Minuten ab.")
        expect.that(matcher.find()).isTrue()

        // Your discount code
        matcher.reset("Ihr Rabattcode lautet: 48ZD53")
        expect.that(matcher.find()).isFalse()

        // Parking expired
        matcher.reset("Der Parkvorgang für NMSRJ3 ist abgelaufen")
        expect.that(matcher.find()).isFalse()

        // Your promo code for your next order is
        matcher.reset("Ihr Promo-Code für Ihre nächste Bestellung lautet: SOL20DE.")
        expect.that(matcher.find()).isFalse()
    }

    @Test
    fun fromLanguageTag_french_matchesOtpPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.FRENCH.toLanguageTag())!!
        val matcher = config.otpMatcher.get()!!

        expect.that(getAllMatches("428950 est votre code de sécurité.", matcher))
            .containsExactly("428950")
        expect.that(getAllMatches("Voici votre numéro de validation : 1734", matcher))
            .containsExactly("1734")
        expect.that(getAllMatches("123-456 est votre code d'authentification", matcher))
            .containsExactly("123-456")
        expect.that(getAllMatches("849 126 est votre code Instagram.", matcher))
            .containsExactly("849 126")

        // Too short (at least 4 digits for French)
        matcher.reset("Pour les 200 premiers clients")
        expect.that(matcher.find()).isFalse()

        // Too long
        matcher.reset("En cas d'indisponibilité, merci de nous appeler au 0352100810")
        expect.that(matcher.find()).isFalse()
    }

    @Test
    fun fromLanguageTag_french_matchesFalsePositivePatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.FRENCH.toLanguageTag())!!
        val matcher = config.falsePositiveMatcher.get()!!

        // Date-like patterns
        expect.that(
            getAllMatches("RDV au Medipole est confirmé le 28/03/2023 à 13h30", matcher)
        ).containsExactly("28/03/2023")
        expect.that(getAllMatches("vous sera distribué à partir du 24-04-2025", matcher))
            .containsExactly("24-04-2025")
        expect.that(getAllMatches("du 27 décembre 2024 au 7 janvier 2025.", matcher))
            .containsExactly("décembre 2024", "janvier 2025")

        // Currency-like patterns
        expect.that(
            getAllMatches("vous propose une nouvelle étude de 15 jours indemnisée 3000€.", matcher)
        )
            .containsExactly("3000€")

        // Query string-like patterns
        expect.that(getAllMatches("www.mondialrelay.fr/s/?m=F3&e=92505864", matcher))
            .containsExactly("=92505864")

        // SMS unsubscribe number
        expect.that(getAllMatches("STOP au 36200", matcher)).containsExactly("STOP au 36200")
    }

    @Test
    fun fromLanguageTag_french_matchesContextWordsPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.FRENCH.toLanguageTag())!!
        val matcher = config.strongContextWordsMatcher.get()!!

        // is your verification code
        matcher.reset("est votre code de verification")
        expect.that(matcher.find()).isTrue()

        // is your security code
        matcher.reset("est votre code de sécurité")
        expect.that(matcher.find()).isTrue()

        // is your authentication code
        matcher.reset("est votre code d'authentification")
        expect.that(matcher.find()).isTrue()

        // Get an extra 20% off our SALE selection with the code
        matcher.reset("-20% supplémentaires sur notre sélection SOLDES avec le code")
        expect.that(matcher.find()).isFalse()

        // offers you a new 15-day study with compensation of €3000.
        matcher.reset("vous propose une nouvelle étude de 15 jours indemnisée 3000€.")
        expect.that(matcher.find()).isFalse()

        // Here is your referral code
        matcher.reset("Voici votre code parrain 2079465-X")
        expect.that(matcher.find()).isFalse()
    }

    @Test
    fun fromLanguageTag_italian_matchesOtpPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.ITALIAN.toLanguageTag())!!
        val matcher = config.otpMatcher.get()!!

        expect.that(
            getAllMatches(
                "Utilizza il codice 58132521 per associare il numero di telefono",
                matcher
            )
        ).containsExactly("58132521")
        expect.that(
            getAllMatches(
                "Per sottoscrizione del documento comunichi al suo Agente il codice: 5155", matcher
            )
        )
            .containsExactly("5155")
        expect.that(
            getAllMatches(
                "Autorizza una connessione open banking. Usa il codice: 514-314.", matcher
            )
        )
            .containsExactly("514-314")
        expect.that(getAllMatches("<#> 958 471 - codice di Instagram. Non condividere.", matcher))
            .containsExactly("958 471")

        // Too short (at least 4 digits for Italian)
        matcher.reset("chiama o invia un SMS con \"Credito\" al 400.")
        expect.that(matcher.find()).isFalse()

        // Too long
        matcher.reset("Il tuo numero membership è 93010105818729258.")
        expect.that(matcher.find()).isFalse()
    }

    @Test
    fun fromLanguageTag_italian_matchesFalsePositivePatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.ITALIAN.toLanguageTag())!!
        val matcher = config.falsePositiveMatcher.get()!!

        // Date-like patterns
        expect.that(
            getAllMatches("Benvenuto! La tua utenza luce è attiva dal 01/09/2023", matcher)
        ).containsExactly("01/09/2023")
        expect.that(
            getAllMatches(
                "la spedizione F241D83225270 e' stata consegnata il giorno 31.12.2024 alle 14:35",
                matcher
            )
        )
            .containsExactly("31.12.2024")
        expect.that(
            getAllMatches("Conferma prenotazione TA0745-1 il 13-01-2022 ore 07:45-", matcher)
        ).containsExactly("13-01-2022")
        expect.that(
            getAllMatches(
                "Il tuo soggiorno dal giorno 18 feb 2022 al giorno 22 feb 2022 è confermato",
                matcher
            )
        ).containsExactly("feb 2022", "feb 2022")

        // Phone-like patterns
        expect.that(
            getAllMatches(
                "è lieta di accoglierti il 02.08. alle 10:30, Bologna. Domande? 800 034 650",
                matcher
            )
        )
            .containsExactly("800 034 650")
        expect.that(getAllMatches("Chiama il numero +1 (888) 908-7930", matcher))
            .containsExactly("(888) 908-7930")
        expect.that(getAllMatches("Per supporto puoi contattare l'800.300.701", matcher))
            .containsExactly("800.300.701")

        // Query string-like patterns
        expect.that(
            getAllMatches("http://segnalazioni.vodafone.it/l.php?u=12345678&p=0987543", matcher)
        )
            .containsExactly("=12345678", "=0987543")

        // Currency-like patterns
        expect.that(
            getAllMatches(
                "Sai che puoi risparmiare fino a €1550 sulla Vacanza Studio MLA?", matcher
            )
        ).containsExactly("€1550")
    }

    @Test
    fun fromLanguageTag_italian_matchesContextWordsPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(ULocale.ITALIAN.toLanguageTag())!!
        val matcher = config.strongContextWordsMatcher.get()!!

        // is your verification code
        matcher.reset("Klarna: 103123 è il tuo codice di verifica.")
        expect.that(matcher.find()).isTrue()

        // recovery credential
        matcher.reset("Recupero Credenziali: OTP=173030")
        expect.that(matcher.find()).isTrue()

        // is your one-time password. do not share it with anyone
        matcher.reset("756786 è la tua password monouso di Amazon. Non condividerla con nessuno.")
        expect.that(matcher.find()).isTrue()

        // We have received your request for the gas service
        matcher.reset(
            "abbiamo ricevuto la sua richiesta per il servizio Gas CODICE PRATICA 000032065516"
        )
        expect.that(matcher.find()).isFalse()

        // bring with you and share our tax code
        matcher.reset("porta con te e diffondi il nostro codice fiscale 970 961 20 585.")
        expect.that(matcher.find()).isFalse()

        // You will be contacted by our reservations department
        matcher.reset("Verrai contattato dal nostro servizio prenotazioni. Genertellife 800202090")
        expect.that(matcher.find()).isFalse()
    }

    @Test
    fun fromLanguageTag_portuguese_matchesOtpPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(
            OtpMatcherLanguageConfig.PORTUGUESE_LANGUAGE_TAG
        )!!
        val matcher = config.otpMatcher.get()!!

        expect.that(getAllMatches("G-870400 é seu código de verificação do Google.", matcher))
            .containsExactly("870400")
        expect.that(
            getAllMatches("Porto: Para validar o seu acesso, informe o código '934475'", matcher)
        )
            .containsExactly("934475")
        expect.that(getAllMatches("Codigo do WhatsApp:\n849-790", matcher))
            .containsExactly("849-790")
        expect.that(getAllMatches("O codigo para recuperar seu acesso e 565 757.", matcher))
            .containsExactly("565 757")

        // Too short (at least 4 digits for Portuguese)
        matcher.reset("Use o codigo L536 para continuar a abertura da sua conta no App BB")
        expect.that(matcher.find()).isFalse()

        // Too long
        matcher.reset("use o codigo 4420999980274373 e ganhe R\$20 em compras acima de R\$159")
        expect.that(matcher.find()).isFalse()
    }

    @Test
    fun fromLanguageTag_portuguese_matchesFalsePositivePatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(
            OtpMatcherLanguageConfig.PORTUGUESE_LANGUAGE_TAG
        )!!
        val matcher = config.falsePositiveMatcher.get()!!

        // Date-like patterns
        expect.that(
            getAllMatches("Maria, seu boleto com o(a) Claro vence em 14/07/2025.", matcher)
        ).containsExactly("14/07/2025")
        expect.that(getAllMatches("INFO Ligação Nova em 06.06.2025 é 1993287611.", matcher))
            .containsExactly("06.06.2025")
        expect.that(getAllMatches("JANE, seu exame esta agendado 07-07-2025", matcher))
            .containsExactly("07-07-2025")

        // Phone-like patterns
        expect.that(getAllMatches("Duvidas? Ligue 0800 7070 398", matcher))
            .containsExactly("0800 7070 398")
        expect.that(
            getAllMatches("Informacao 16-5962-8201, trazer o encaminhamento medico e CPF.", matcher)
        )
            .containsExactly("16-5962-8201")

        // Tracking code
        expect.that(getAllMatches("código de rastreio: 197-4570 9442", matcher))
            .containsExactly("197-4570 9442")

        // Currency-like patterns
        expect.that(
            getAllMatches(
                "o seu emprestimo esta PRE-APROVADO! Nos temos uma oferta de R\$1836 para voce!",
                matcher
            )
        ).containsExactly("\$1836")

        // Query string-like patterns
        expect.that(
            getAllMatches(
                "https://www.example.com.br/auth/redefinir-senha?user_id=1251684&token=ctafqt",
                matcher
            )
        )
            .containsExactly("=1251684")
    }

    @Test
    fun fromLanguageTag_portuguese_matchesContextWordsPatterns() {
        val config = OtpMatcherLanguageConfig.fromLanguageTag(
            OtpMatcherLanguageConfig.PORTUGUESE_LANGUAGE_TAG
        )!!
        val matcher = config.strongContextWordsMatcher.get()!!

        // Your confirmation PIN for your request is
        matcher.reset("Seu PIN de confirmacao para sua solicitacao e EB - 211900")
        expect.that(matcher.find()).isTrue()

        matcher.reset(
            "Here is your Uber verification code: 672123. Este código irá expirar em 5 minutos."
        )
        expect.that(matcher.find()).isTrue()

        // Authentication code
        matcher.reset("Codigo de autenticacao: 7653")
        expect.that(matcher.find()).isTrue()

        // Your tracking code. Check the status in the app.
        matcher.reset("Seu código de rastreio: RB329174653CN. Veja no app o status.")
        expect.that(matcher.find()).isFalse()

        // Special offer for you! Use discount code when booking.
        matcher.reset("Oferta especial para você! Use o código DESCONTO92 ao reservar ")
        expect.that(matcher.find()).isFalse()

        // Please confirm your subscription to the messaging service by
        matcher.reset("Confirme a adesao ao servico de mensagens ate 20/07/2025.")
        expect.that(matcher.find()).isFalse()
    }

    @Test
    fun fromLanguageTag_unknown_returnNull() {
        val otpMatcherConfig = OtpMatcherLanguageConfig.fromLanguageTag("unknown")
        expect.that(otpMatcherConfig).isNull()
    }

    private fun getAllMatches(text: String, regex: Matcher): Multiset<String> {
        val matches = HashMultiset.create<String>()
        regex.reset(text)
        while (regex.find()) {
            matches.add(regex.group())
        }
        return matches
    }
}
