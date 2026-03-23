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
package com.android.textclassifier

import android.content.Context
import android.icu.util.ULocale
import android.view.textclassifier.TextClassifier
import android.view.textclassifier.TextLanguage
import androidx.collection.LruCache
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.textclassifier.common.ModelFile
import com.android.textclassifier.common.TextClassifierSettings
import com.android.textclassifier.testing.FakeContextBuilder
import com.android.textclassifier.testing.TestingDeviceConfig
import com.android.textclassifier.utils.TextClassifierUtils
import com.google.android.textclassifier.AnnotatorModel
import com.google.common.truth.Expect
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.any
import org.mockito.Mock
import org.mockito.Mockito.doReturn
import org.mockito.junit.MockitoJUnit

@RunWith(AndroidJUnit4::class)
class OtpDetectorTest {
    @get:Rule
    val mockitoRule = MockitoJUnit.rule()

    @get:Rule
    val expect = Expect.create()

    private val englishLanguageTag = ULocale.ENGLISH.toLanguageTag()
    private val englishLanguageTagList = listOf(englishLanguageTag)

    private val koreanLanguageTag = ULocale.KOREAN.toLanguageTag()
    private val koreanLanguageTagList = listOf(koreanLanguageTag)

    private val spanishLanguageTag = "es"
    private val spanishLanguageTagList = listOf(spanishLanguageTag)

    private val bahasaLanguageTag = "id"
    private val bahasaLanguageTagList = listOf(bahasaLanguageTag)

    private val japaneseLanguageTag = ULocale.JAPANESE.toLanguageTag()
    private val japaneseLanguageTagList = listOf(japaneseLanguageTag)

    private val germanLanguageTag = ULocale.GERMAN.toLanguageTag()
    private val germanLanguageTagList = listOf(germanLanguageTag)

    private lateinit var context: Context
    private lateinit var deviceConfig: TestingDeviceConfig
    private lateinit var settings: TextClassifierSettings
    private lateinit var annotatorModelCache: LruCache<ModelFile, AnnotatorModel>

    @Mock
    private lateinit var tc: TextClassifier

    @Before
    fun setup() {
        Assume.assumeTrue(TextClassifierUtils.isOtpClassificationEnabled())

        this.context =
            FakeContextBuilder()
                .setAllIntentComponent(FakeContextBuilder.DEFAULT_COMPONENT)
                .setAppLabel(FakeContextBuilder.DEFAULT_COMPONENT.packageName, "Test app")
                .build()
        this.deviceConfig = TestingDeviceConfig()
        this.settings = TextClassifierSettings(deviceConfig, /* isWear= */ false)
        this.annotatorModelCache = LruCache(2)
    }

    @Test
    fun containsOtp_providedTextClassifier_correctResult() {
        doReturn(TextLanguage.Builder().putLocale(ULocale.ENGLISH, 0.9f).build())
            .`when`(tc)
            .detectLanguage(any())
        expect.that(OtpDetector.containsOtp("hello", this.tc)).isFalse()
        expect.that(OtpDetector.containsOtp("Your OTP code is 123456", this.tc)).isTrue()
    }

    @Test
    fun containsOtp_providedTextClassifier_correctResultForLanguageAgnosticOtpSignature() {
        // Intentionally returning a language tag with low confidence.
        doReturn(TextLanguage.Builder().putLocale(ULocale.ENGLISH, 0.3f).build())
            .`when`(tc)
            .detectLanguage(any())
        expect.that(OtpDetector.containsOtp("Your OTP code is 123456", this.tc)).isFalse()
        expect.that(OtpDetector.containsOtp("<#> Your OTP code is 123456", this.tc)).isTrue()
    }

    @Test
    fun containsOtp_english_validPinPatterns() {
        val acceptedPinPatterns = listOf(
            // 4 to 8-digit numeric pin.
            "Your OTP is 1234",
            "Your OTP is 12345",
            "Your OTP is 123456",
            "Your OTP is 1234567",
            "Your OTP is 12345678",

            // Numeric pin preceded by a letter tag.
            "Your OTP is G-1234",
            "Your OTP is G-123456",

            // Numeric pin preceded by 3 to 5-letter tag.
            "Your OTP is ABC-1234",
            "Your OTP is ABC-123456",
            "Your OTP is abcde-123456",

            // 6-digit numeric pin with space in the middle.
            "Your OTP is 123 456",

            // 6 digits with dash in between.
            "Your OTP is 1-2-3-4-5-6",
            "Your OTP is 123-456",
            "Your OTP is 12-3456",
            "Your OTP is 12345-6",
        )

        for (otpMessage in acceptedPinPatterns) {
            expect.that(OtpDetector.containsOtp(otpMessage, englishLanguageTagList)).isTrue()
        }
    }

    @Test
    fun containsOtpLikePattern_english_length() {
        val tooShortNumOnly = "123"
        val minLenNumOnly = "1234"
        val twoTriplets = "123 456"
        val tooShortTriplets = "12 345"
        val maxLen = "12345678"
        val tooLong = "123456789"

        expect.that(OtpDetector.containsOtpLikePattern(minLenNumOnly, englishLanguageTag)).isTrue()
        expect.that(OtpDetector.containsOtpLikePattern(maxLen, englishLanguageTag)).isTrue()
        expect.withMessage("$tooShortNumOnly is too short")
            .that(OtpDetector.containsOtpLikePattern(tooShortNumOnly, englishLanguageTag))
            .isFalse()
        expect.withMessage("$tooLong is too long")
            .that(OtpDetector.containsOtpLikePattern(tooLong, englishLanguageTag))
            .isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(twoTriplets, englishLanguageTag)).isTrue()
        expect.withMessage("$tooShortTriplets is too short")
            .that(OtpDetector.containsOtpLikePattern(tooShortTriplets, englishLanguageTag))
            .isFalse()
    }

    @Test
    fun containsOtpLikePattern_english_rejectsNonRomanAlphabeticalChars() {
        val lowercase = "1234ķ5"
        val uppercase = "1234Ŀ5"
        val ideographicInMiddle = "123码456"

        expect.that(OtpDetector.containsOtpLikePattern(lowercase, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(uppercase, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(ideographicInMiddle, englishLanguageTag))
            .isFalse()
    }

    @Test
    fun containsOtpLikePattern_english_dashes() {
        val oneDash = "1-23456"
        val manyDashes = "1-23-456"
        val consecutiveDashes = "1--2345"
        val oopsAllDashes = "------"

        expect.that(OtpDetector.containsOtpLikePattern(oneDash, englishLanguageTag)).isTrue()
        expect.that(OtpDetector.containsOtpLikePattern(manyDashes, englishLanguageTag)).isTrue()
        expect.that(OtpDetector.containsOtpLikePattern(consecutiveDashes, englishLanguageTag))
            .isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(oopsAllDashes, englishLanguageTag)).isFalse()
    }

    @Test
    fun containsOtpLikePattern_english_dateExclusion() {
        val date = "01-01-2001"
        val singleDigitDate = "1-1-2001"
        val twoDigitYear = "1-1-01"
        val dateWithSlashes = "01/01/2001"
        val singleDigitDateWithSlashes = "1/1/2001"
        val dateWithDots = "2001.01.01"
        val singleDigitDateWithDots = "2001.1.1"
        val dateWithShortEnglishMonth = "1 Jan 2001"
        val dateWithLongEnglishMonth = "1 January 2001"
        val dateWithShortEnglishMonthComma = "Jan 1, 2001"
        val dateWithLongEnglishMonthComma = "January 1, 2001"
        val dateWithOtpAfter = "1-1-01 is the date of your code 3425"
        val dateWithOtpBefore = "your code 54-234-3 was sent on 1-1-01"
        val otpWithDashesButInvalidDate = "34-58-30"
        val otpWithDashesButInvalidYear = "12-1-3089"

        expect.that(OtpDetector.containsOtpLikePattern(date, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(singleDigitDate, englishLanguageTag))
            .isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(twoDigitYear, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(dateWithSlashes, englishLanguageTag))
            .isFalse()
        expect.that(
            OtpDetector.containsOtpLikePattern(singleDigitDateWithSlashes, englishLanguageTag)
        ).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(dateWithDots, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(singleDigitDateWithDots, englishLanguageTag))
            .isFalse()
        expect.that(
            OtpDetector.containsOtpLikePattern(dateWithShortEnglishMonth, englishLanguageTag)
        ).isFalse()
        expect.that(
            OtpDetector.containsOtpLikePattern(dateWithLongEnglishMonth, englishLanguageTag)
        ).isFalse()
        expect.that(
            OtpDetector.containsOtpLikePattern(dateWithShortEnglishMonthComma, englishLanguageTag)
        ).isFalse()
        expect.that(
            OtpDetector.containsOtpLikePattern(dateWithLongEnglishMonthComma, englishLanguageTag)
        ).isFalse()

        expect.that(OtpDetector.containsOtpLikePattern(dateWithOtpAfter, englishLanguageTag))
            .isTrue()
        expect.that(OtpDetector.containsOtpLikePattern(dateWithOtpBefore, englishLanguageTag))
            .isTrue()
        expect.that(
            OtpDetector.containsOtpLikePattern(otpWithDashesButInvalidDate, englishLanguageTag)
        ).isTrue()
        expect.that(
            OtpDetector.containsOtpLikePattern(otpWithDashesButInvalidYear, englishLanguageTag)
        ).isTrue()
    }

    @Test
    fun containsOtpLikePattern_english_phoneExclusion() {
        val parens = "(888) 8888888"
        val allSpaces = "888 888 8888"
        val withDash = "(888) 888-8888"
        val allDashes = "888-888-8888"
        val allDashesWithParen = "(888)-888-8888"
        val shortFormDash = "8888-8888"
        val shortFormSpace = "8888 8888"
        val callNumber = "call 8888888"
        val callNumberWithDash = "dial 88-88-88"

        expect.that(OtpDetector.containsOtpLikePattern(parens, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(allSpaces, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(withDash, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(allDashes, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(allDashesWithParen, englishLanguageTag))
            .isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(shortFormDash, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(shortFormSpace, englishLanguageTag))
            .isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(callNumber, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(callNumberWithDash, englishLanguageTag))
            .isFalse()
    }

    @Test
    fun containsOtpLikePattern_english_currencyExclusion() {
        val dollarSign = "$1000"
        val dollarSignWithSpace = "$ 1000"
        val euroSign = "€1000"
        val euroSignWithSpace = "€ 1000"
        val poundSign = "£1000"
        val poundSignWithSpace = "£ 1000"

        expect.that(OtpDetector.containsOtpLikePattern(dollarSign, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(dollarSignWithSpace, englishLanguageTag))
            .isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(euroSign, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(euroSignWithSpace, englishLanguageTag))
            .isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(poundSign, englishLanguageTag)).isFalse()
        expect.that(OtpDetector.containsOtpLikePattern(poundSignWithSpace, englishLanguageTag))
            .isFalse()
    }

    @Test
    fun containsOtpLikePattern_english_falsePositiveExclusion() {
        // OTP: [888-8888] falsePositives=[] finalOtpCandidate=[1234]
        expect.that(OtpDetector.containsOtp("Your OTP is 888-8888", englishLanguageTagList))
            .isTrue()

        // OTP: [1234, 888-8888] falsePositives=[(888) 888-8888] finalOtpCandidate=[1234]
        expect.that(
            OtpDetector.containsOtp(
                "1234 is your OTP, call (888) 888-8888 for more info", englishLanguageTagList
            )
        ).isTrue()

        // OTP: [888-8888] falsePositives=[(888) 888-8888] finalOtpCandidate=[]
        expect.that(
            OtpDetector.containsOtp(
                "Your OTP can't be shared at this point, please call (888) 888-8888",
                englishLanguageTagList
            )
        ).isFalse()

        // OTP: [1234, 01-01-2001] falsePositives=[01-01-2001] finalOtpCandidate=[1234]
        expect.that(
            OtpDetector.containsOtp(
                "Your OTP code is 1234 and this is sent on 01-01-2001", englishLanguageTagList
            )
        ).isTrue()

        // OTP: [01-01-2001] falsePositives=[01-01-2001] finalOtpCandidate=[]
        expect.that(
            OtpDetector.containsOtp(
                "Your OTP code is null and this is sent on 01-01-2001", englishLanguageTagList
            )
        ).isFalse()

        // OTP: ["ending with 1234"] falsePositives=["ending with 1234"] finalOtpCandidate=[]
        expect.that(
            OtpDetector.containsOtp(
                "Your transaction with credit card ending with 1234 is rejected.",
                englishLanguageTagList
            )
        ).isFalse()
    }

    @Test
    fun containsOtp_english_mustHaveNumber() {
        val noNums = "TEFHXES"
        expect.that(OtpDetector.containsOtp(noNums, englishLanguageTagList)).isFalse()
    }

    @Test
    fun containsOtp_english_invalidStart() {
        val invalidStarts = listOf(
            // No space at the start.
            "Your OTP is123456",
            "Your OTP ABC123456",

            // Starting with a space that is preceded by a number.
            "Your OTP is 4 123456",
            "Your OTP is 123 123456",

            // Starting with a colon that is preceded by a number.
            "Your OTP is 4:123456",
            "Your OTP is 123:123456",

            // Starting with a dash that is preceded by a number.
            "Your OTP is 4-12345678",
            "Your OTP is 123-12345678",

            // Starting with an unsupported symbol.
            "Your OTP is $123456",
            "Your OTP is %123456",
            "Your OTP is ^123456",
        )
        for (invalidOtp in invalidStarts) {
            expect.that(OtpDetector.containsOtp(invalidOtp, englishLanguageTagList)).isFalse()
        }
    }

    @Test
    fun containsOtp_english_invalidEnds() {
        val invalidEnds = listOf(
            // No space at the end.
            "Your OTP is 123456for real",
            "Your OTP is 123456ABC",

            // Ending with a space that is followed by a number.
            "Your OTP is 123456 4",
            "Your OTP is 123456 123456",

            // Ending with a dash.
            "Your OTP is 123456-",

            // Ending with an underscore.
            "Your OTP is 123456_",

            // Ending with an unsupported symbol.
            "Your OTP is 123456$",
            "Your OTP is 123456%",
            "Your OTP is 123456^",
        )
        for (invalidOtp in invalidEnds) {
            expect.that(OtpDetector.containsOtp(invalidOtp, englishLanguageTagList)).isFalse()
        }
    }

    @Test
    fun containsOtp_english_validStartAndEnd() {
        val validStartAndEnds = listOf(
            // Starting with colon preceded by a letter.
            "Your OTP is:123456",

            // Starting with a newline character.
            "Your OTP is \n123456",
            "Your OTP is\n123456",
            "Your OTP is\n\n123456",

            // Starting/ending with quote.
            "Your OTP is '123456'",
            "Your OTP is '123456",
            "Your OTP is 123456'",

            // Starting/ending with double quote.
            "Your OTP is \"123456\"",
            "Your OTP is \"123456",
            "Your OTP is 123456\"",

            // Starting/ending with square bracket.
            "Your OTP is [123456]",
            "Your OTP is [123456",
            "Your OTP is 123456]",

            // Starting/ending with ideographic character.
            "Your OTP is码123456",
            "Your OTP is 码123456",
            "Your OTP is码345821码",
            "Your OTP is 码345821码",
            "Your OTP is 码 345821",
            "Your OTP is 345821码",

            // Ending with period.
            "Your OTP is 123456.",

            // Starting/ending with parens.
            "Your OTP is (123456)",
            "Your OTP is (123456",
            "Your OTP is 123456)",

            // Starting with a dash preceded by a letter.
            "Your OTP is XYZ-123456",
            "Your OTP is G-123456",

            // Starting with a closed square bracket.
            "[Company]123456 is your OTP",
        )
        for (validOtp in validStartAndEnds) {
            expect.that(OtpDetector.containsOtp(validOtp, englishLanguageTagList)).isTrue()
        }
    }

    @Test
    fun containsOtp_english_multipleFalsePositives() {
        val otp = "code 1543 code"
        val longFp = "888-777-6666"
        val shortFp = "34ess"
        val multipleLongFp = "$longFp something something $longFp"
        val multipleLongFpWithOtpBefore = "$otp $multipleLongFp"
        val multipleLongFpWithOtpAfter = "$multipleLongFp $otp"
        val multipleLongFpWithOtpBetween = "$longFp $otp $longFp"
        val multipleShortFp = "$shortFp something something $shortFp"
        val multipleShortFpWithOtpBefore = "$otp $multipleShortFp"
        val multipleShortFpWithOtpAfter = "$otp $multipleShortFp"
        val multipleShortFpWithOtpBetween = "$shortFp $otp $shortFp"

        expect.that(OtpDetector.containsOtp(multipleLongFp, englishLanguageTagList)).isFalse()
        expect.that(OtpDetector.containsOtp(multipleShortFp, englishLanguageTagList)).isFalse()
        expect.that(OtpDetector.containsOtp(multipleLongFpWithOtpBefore, englishLanguageTagList))
            .isTrue()
        expect.that(OtpDetector.containsOtp(multipleLongFpWithOtpAfter, englishLanguageTagList))
            .isTrue()
        expect.that(OtpDetector.containsOtp(multipleLongFpWithOtpBetween, englishLanguageTagList))
            .isTrue()
        expect.that(OtpDetector.containsOtp(multipleShortFpWithOtpBefore, englishLanguageTagList))
            .isTrue()
        expect.that(OtpDetector.containsOtp(multipleShortFpWithOtpAfter, englishLanguageTagList))
            .isTrue()
        expect.that(OtpDetector.containsOtp(multipleShortFpWithOtpBetween, englishLanguageTagList))
            .isTrue()
    }

    @Test
    fun containsOtp_english_withCodeKeyword_invalidContext() {
        val invalidCodeKeywordContexts = listOf(
            // Code is followed by an alphanumeric token, e.g. voucher/promo code.
            "Use code XMAS25 for a 15% off! Ref: 123456",
            "Use code:XMAS25 for a 15% off! Ref: 123456",
            "Use code: XMAS25 for a 15% off! Ref: 123456",
            "Use code 50OFF for a 50% off! Ref: 123456",
            "Use code: 50OFF for a 50% off! Ref: 123456",
        )
        for (invalidOtp in invalidCodeKeywordContexts) {
            expect.that(OtpDetector.containsOtp(invalidOtp, englishLanguageTagList)).isFalse()
        }
    }

    @Test
    fun containsOtp_english_withCodeKeyword_validContext() {
        val validCodeKeywordContexts = listOf(
            // Code that is not followed by an alphanumeric token.
            "Use code 123456",
            "Use code: 123456",
            "Use code:123456",
            "123456 is your code for the app",
            "123456 is your code ABCDEF",
            "123456 is your code:ABCDEF",
            "123456 is your code: ABCDEF",
            "123456 is your code",
            "123456 is your code:",
        )
        for (validOtp in validCodeKeywordContexts) {
            expect.that(OtpDetector.containsOtp(validOtp, englishLanguageTagList)).isTrue()
        }
    }

    @Test
    fun containsOtp_english_englishSpecificRegex() {
        val englishFalsePositive = "This is a false positive 4543"
        val englishContextWords = listOf(
            "login",
            "log in",
            "2fa",
            "authenticate",
            "auth",
            "authentication",
            "tan",
            "password",
            "passcode",
            "two factor",
            "two-factor",
            "2factor",
            "2 factor",
            "pin",
            "one time",
        )
        val englishContextWordsCase = listOf("LOGIN", "logIn", "LoGiN")
        // Strings with a context word somewhere in the substring
        val englishContextSubstrings = listOf("pins", "gaping", "backspin")
        val codeInNextSentence = "context word: code. This sentence has the actual value of 434343"
        val codeInSentenceAfterNewline = "your code is \n 34343"

        expect.that(OtpDetector.containsOtp(englishFalsePositive, englishLanguageTagList)).isFalse()
        for (context in englishContextWords) {
            val englishTruePositive = "$context $englishFalsePositive"
            expect.that(OtpDetector.containsOtp(englishTruePositive, englishLanguageTagList))
                .isTrue()
        }
        for (context in englishContextWordsCase) {
            val englishTruePositive = "$context $englishFalsePositive"
            expect.that(OtpDetector.containsOtp(englishTruePositive, englishLanguageTagList))
                .isTrue()
        }
        for (falseContext in englishContextSubstrings) {
            val anotherFalsePositive = "$falseContext $englishFalsePositive"
            expect.that(OtpDetector.containsOtp(anotherFalsePositive, englishLanguageTagList))
                .isFalse()
        }
        expect.that(OtpDetector.containsOtp(codeInNextSentence, englishLanguageTagList)).isTrue()
        expect.that(OtpDetector.containsOtp(codeInSentenceAfterNewline, englishLanguageTagList))
            .isTrue()
    }

    @Test
    fun containsOtp_english_nonEnglishFalse() {
        val textWithOtp = "1234 是您的一次性代碼" // 1234 is your one time code
        expect.that(OtpDetector.containsOtp(textWithOtp, englishLanguageTagList)).isFalse()
    }

    @Test
    fun containsOtp_korean_detectsOtpWithValidContextWord() {
        val messagesWithOtp = listOf(
            "[Web발신] [원스토어] 인증번호는 [411090]입니다.",
            "본인확인 인증번호는 [171611]입니다",
            "[국외발신]\nNetflix 인증 코드: 321654",
            "[국외발신]\n111444은(는) 확인 코드이며 보내온 곳은 Payoneer",
            "[SCI평가정보] 본인인증번호는 664067입니다. 정확히 입력해주세요.",
            "[국제발신]649640는귀하의 Shopping OTP입니다.",
        )
        for (message in messagesWithOtp) {
            expect.that(OtpDetector.containsOtp(message, koreanLanguageTagList)).isTrue()
        }
    }

    @Test
    fun containsOtp_korean_doesNotDetectNonOtp() {
        val messagesWithoutOtp = listOf(
            "고객센터 1899-0522", // Phone number
            "유효기간 : 2025-06-10 ~ 2025-08-09", // Date
            "완료일자 : 2022년 12월 30일", // Date
            "- 결제일시 : 2024. 12. 18. 16:26", // Date
        )
        for (message in messagesWithoutOtp) {
            expect.that(OtpDetector.containsOtp(message, koreanLanguageTagList)).isFalse()
        }

        // Avoid common false positives
        val validContextWord = "승인 번호"
        for (message in messagesWithoutOtp) {
            expect.that(
                OtpDetector.containsOtp("$validContextWord $message", koreanLanguageTagList)
            ).isFalse()
            expect.that(
                OtpDetector.containsOtp("$message $validContextWord", koreanLanguageTagList)
            ).isFalse()
        }
    }

    @Test
    fun containsOtp_spanish_detectsOtpWithValidContextWord() {
        val messagesWithOtp = listOf(
            "Su codigo de verificacion para Rappi es: 1836.", // minimum 4 digits
            "El código de verificación es [8495]", // with accented characters
            "FB-58675 es tu código de confirmación de Facebook", // prefixed OTP
            "No compartas el codigo con nadie\nTu codigo de WhatsApp es: 203-502", // with dash
        )
        for (message in messagesWithOtp) {
            expect.that(OtpDetector.containsOtp(message, spanishLanguageTagList)).isTrue()
        }
    }

    @Test
    fun containsOtp_spanish_doesNotDetectNonOtp() {
        val messagesWithoutOtp = listOf(
            // Date
            "Ey! Tu paquete Mini va a valer el 17/04/2021!",
            "Hola Estimado Cliente! Este beneficio es valido solo hoy, 30-06-2025.",
            "Tu envío 8759898457 está entregado el\n2022-05-16 en 11:42.",
            // Phone
            "Para mas detalles, ingresa a tu app o consulta al 800 953 0334.",
            "O comunícate a nuestro CAT 📞 *55 5447 8000* | *800 90 90000*",
            "bien en Supernet o en Banca Telefonica (915 123 123).",
            // Currency
            "Su solicitud ha sido preaprobada con un limite disponible hasta \$26800.",
        )
        for (message in messagesWithoutOtp) {
            expect.that(OtpDetector.containsOtp(message, spanishLanguageTagList)).isFalse()
        }

        // containsOtp should return false, even when strong context word is present
        // because it matches the false positive patterns.
        val validContextWord = "otp"
        for (message in messagesWithoutOtp) {
            expect.that(
                OtpDetector.containsOtp("$validContextWord $message", spanishLanguageTagList)
            ).isFalse()
            expect.that(
                OtpDetector.containsOtp("$message $validContextWord", spanishLanguageTagList)
            ).isFalse()
        }
    }

    @Test
    fun containsOtp_spanish_detectsCooccurrenceContextWords() {
        val otp = "123456"
        val targetWords = listOf(
            "Usa clave",
            "Use el código",
        )
        val contextWords = listOf(
            "Válido por 5 minutos.", // Valid for 5 minutes
            "para autenticar", // to authenticate
        )
        for (targetWord in targetWords) {
            expect.withMessage("should not match target words when context words are not present")
                .that(OtpDetector.containsOtp("$targetWord $otp", spanishLanguageTagList))
                .isFalse()
        }
        for (contextWord in contextWords) {
            expect.withMessage("should not match context words when target words are not present")
                .that(OtpDetector.containsOtp("$otp $contextWord", spanishLanguageTagList))
                .isFalse()
        }
        for (targetWord in targetWords) {
            for (contextWord in contextWords) {
                expect.withMessage(
                    "should match when both the target word and the context word are present"
                )
                    .that(
                        OtpDetector.containsOtp(
                            "$targetWord $otp $contextWord",
                            spanishLanguageTagList
                        )
                    ).isTrue()
            }
        }
    }

    @Test
    fun containsOtp_bahasa_detectsOtpWithValidContextWord() {
        val messagesWithOtp = listOf(
            "Kode konfirmasi Anda adalah 324126.",
            "Gunakan OTP:1022 untuk login aplikasi", // minimum 4 digits
            "Kode OTP kamu adalah [1234]. Berlaku 5 mnt.", // surrounded by brackets
            "AdaKami-18236 adalah kode rahasia.", // prefixed OTP
            "314-617 adalah kode verifikasi anda." // with dash
        )
        for (message in messagesWithOtp) {
            expect.that(OtpDetector.containsOtp(message, bahasaLanguageTagList)).isTrue()
        }
    }

    @Test
    fun containsOtp_bahasa_doesNotDetectNonOtp() {
        val messagesWithoutOtp = listOf(
            // Phone number
            "Call 0804 122 1000",
            "No Telepon : 021-5020 8787",
            // Currency
            "Isi ulang Rp10000.0 berhasil.",
            // Date
            "Waktu: 02-08-2024 15:04:01",
            "Masa aktif Anda akan berakhir pada 31/03/2025.",
        )
        for (message in messagesWithoutOtp) {
            expect.that(OtpDetector.containsOtp(message, bahasaLanguageTagList)).isFalse()
        }

        // containsOtp should return false, even when strong context word is present
        // because it matches the false positive patterns.
        val validContextWord = "otp"
        for (message in messagesWithoutOtp) {
            expect.that(
                OtpDetector.containsOtp("$validContextWord $message", bahasaLanguageTagList)
            ).isFalse()
            expect.that(
                OtpDetector.containsOtp("$message $validContextWord", bahasaLanguageTagList)
            ).isFalse()
        }
    }

    @Test
    fun containsOtp_japanese_detectsOtpWithValidContextWord() {
        val messagesWithOtp = listOf(
            "認証コード：912728　をご入力ください", // Please enter the verification code
            "2516 はアラクレ認証番号です。", // minimum 4 digits
            "Google Pay 認証コードは<952687>です。", // surrounded by brackets
            "G-177222 があなたの Google 確認コードです。誰とも共有しないでください。", // prefixed OTP
            "お客様の6桁のコードは123456です" // no space between numbers and characters
        )
        for (message in messagesWithOtp) {
            expect.that(OtpDetector.containsOtp(message, japaneseLanguageTagList)).isTrue()
        }
    }

    @Test
    fun containsOtp_japanese_doesNotDetectNonOtp() {
        val messagesWithoutOtp = listOf(
            // Phone number
            "ネクステージコールセンター\nTEL:0120-526-888",
            "050－1234－5678\nこちら迄ご連絡下さい。",
            // Currency
            "現在の未払い金額は1292円です。お早めにお支払いください。",
            // Date
            "2024年7月28日日本 -> フィリピンマクタン・セブ国際空港 (CEB) - 5P9063",
            "A187229777の商品が発送されました｡ お届け予定日2021/10/24｡ 詳細は配送状況をご確認ください。",
            // Invoice number
            "請求書番号【1555-4001-29】",
        )
        for (message in messagesWithoutOtp) {
            expect.that(OtpDetector.containsOtp(message, japaneseLanguageTagList)).isFalse()
        }

        // containsOtp should return false, even when strong context word is present
        // because it matches the false positive patterns.
        val validContextWord = "otp"
        for (message in messagesWithoutOtp) {
            expect.that(
                OtpDetector.containsOtp("$validContextWord $message", japaneseLanguageTagList)
            ).isFalse()
            expect.that(
                OtpDetector.containsOtp("$message $validContextWord", japaneseLanguageTagList)
            ).isFalse()
        }
    }

    @Test
    fun containsOtp_japanese_detectsCooccurrenceContextWords() {
        val otp = "123456"
        val targetWords = listOf(
            "コード", // code
            "ワンタイム", // one-time
        )
        val contextWords = listOf(
            "共有しないでください", // Please do not share
            "有効期限", // expiration date
        )
        for (targetWord in targetWords) {
            expect.withMessage("should not match target words when context words are not present")
                .that(OtpDetector.containsOtp("$targetWord $otp", japaneseLanguageTagList))
                .isFalse()
        }
        for (contextWord in contextWords) {
            expect.withMessage("should not match context words when target words are not present")
                .that(OtpDetector.containsOtp("$otp $contextWord", japaneseLanguageTagList))
                .isFalse()
        }
        for (targetWord in targetWords) {
            for (contextWord in contextWords) {
                expect.withMessage(
                    "should match when both the target word and the context word are present"
                )
                    .that(
                        OtpDetector.containsOtp(
                            "$targetWord $otp $contextWord",
                            japaneseLanguageTagList
                        )
                    )
                    .isTrue()
            }
        }
    }

    @Test
    fun containsOtp_german_detectsOtpWithValidContextWord() {
        val messagesWithOtp = listOf(
            "Deine Authentifzierungscode:\n78932626", // Typo of authentifizierungscode in real data
            "Ihr Kurzcode 3435 zur Kontobestätigung.", // minimum 4 digits
            "G-623456 ist Ihr Google-Bestätigungscode.", // prefixed OTP
            "Verifizierungscode: 126-544. Nie weitergeben", // with dash
        )
        for (message in messagesWithOtp) {
            expect.that(OtpDetector.containsOtp(message, germanLanguageTagList)).isTrue()
        }
    }

    @Test
    fun containsOtp_german_doesNotDetectNonOtp() {
        val messagesWithoutOtp = listOf(
            // Date
            "Der Abholtermin ist am 30.06.2025.",
            // Phone number
            "Mobilbox, neu: 1 Nachricht\n18/07/2025 10:36 von \"+4940741053211\".",
            "Bei Fragen bitte Anruf unter   +495233383311",
            // Currency
            "Gehalt: 40-1000 Euro (Gehalt kann noch am selben Tag abgehoben werden)",
            // Booking numbers
            "Ihre Flugnummer lautet TK1511.",
            "Ihre Buchungsnummer lautet: XZ392B\nAbflug: 14:25 Uhr von Berlin nach Antalya.",
            "Ihr Profil-ID lautet: 028476128.",
            "DHL Express 1232033773 wird HEUTE bis Tagesende zugestellt.",
        )
        for (message in messagesWithoutOtp) {
            expect.that(OtpDetector.containsOtp(message, germanLanguageTagList)).isFalse()
        }

        // containsOtp should return false, even when strong context word is present
        // because it matches the false positive patterns.
        val validContextWord = "otp"
        for (message in messagesWithoutOtp) {
            expect.that(
                OtpDetector.containsOtp("$validContextWord $message", germanLanguageTagList)
            ).isFalse()
            expect.that(
                OtpDetector.containsOtp("$message $validContextWord", germanLanguageTagList)
            ).isFalse()
        }
    }

    @Test
    fun containsOtp_german_detectsCooccurrenceContextWords() {
        val otp = "123456"
        val targetWords = listOf(
            "code",
            "derCode",
        )
        val contextWords = listOf(
            "Teile diesen mit niemandem;", // Don't share this with anyone.
            "Er Ist 5 Minuten gültig.", // It's valid for 5 minutes.
        )
        for (targetWord in targetWords) {
            expect.withMessage("should not match target words when context words are not present")
                .that(OtpDetector.containsOtp("$targetWord $otp", germanLanguageTagList))
                .isFalse()
        }
        for (contextWord in contextWords) {
            expect.withMessage("should not match context words when target words are not present")
                .that(OtpDetector.containsOtp("$otp $contextWord", germanLanguageTagList))
                .isFalse()
        }
        for (targetWord in targetWords) {
            for (contextWord in contextWords) {
                expect.withMessage(
                    "should match when both the target word and the context word are present"
                )
                    .that(
                        OtpDetector.containsOtp(
                            "$targetWord $otp $contextWord",
                            germanLanguageTagList
                        )
                    ).isTrue()
            }
        }
    }

    @Test
    fun containsOtp_detectsLanguageAgnosticOtpSignature() {
        val validLanguageAgnosticOtp = listOf(
            "<#> Your MyApp code is 123456",
            "[#] รหัสผ่านของคุณคือ 888555", // Your password is 888555
        )
        for (validOtp in validLanguageAgnosticOtp) {
            // When an unsupported language tag is provided.
            expect.that(OtpDetector.containsOtp(validOtp, listOf("some-unsupported-lang"))).isTrue()
            // When no language tag is provided.
            expect.that(OtpDetector.containsOtp(validOtp, listOf())).isTrue()
        }

        val invalidLanguageAgnosticOtp = listOf(
            // When <#> is not at the very beginning of the text message.
            // Translation: [Web transmission] Please enter KR Securities authentication number [789012].
            "[Web발신] <#>KR증권 인증번호 [789012]을 입력해주세요.",
            "[Web발신]\n<#>KR증권 인증번호 [789012]을 입력해주세요.",
        )
        for (invalidOtp in invalidLanguageAgnosticOtp) {
            expect.that(OtpDetector.containsOtp(invalidOtp, listOf("some-unsupported-lang")))
                .isFalse()
            expect.that(OtpDetector.containsOtp(invalidOtp, listOf())).isFalse()
        }
    }
}
