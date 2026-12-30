package com.anjo.statisticsui.i18n

import com.anjo.statisticsui.model.CHANNEL_TYPES
import com.anjo.statisticsui.ui.dashboard.formatNumber
import com.anjo.statisticsui.ui.dashboard.shortTime
import com.anjo.statisticsui.ui.theme.ACCENTS
import com.anjo.statisticsui.validation.idError
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

class StringsTest :
    FunSpec({
        afterTest { strings = English }

        test("languageFollowsTheChoiceAndThenTheDevice") {
            stringsFor("pl", "en") shouldBe Polish
            stringsFor("en", "pl") shouldBe English
            stringsFor("system", "pl") shouldBe Polish
            stringsFor("system", "de") shouldBe English
        }

        test("everyOptionHasAPolishName") {
            val options = CHANNEL_TYPES + ACCENTS.keys + English.optionNames.keys

            (options - Polish.optionNames.keys).shouldBeEmpty()
        }

        test("polishFormatsNumbersDatesAndErrors") {
            // given
            strings = Polish

            // then
            formatNumber(21.5) shouldBe "21,5"
            formatNumber(21.456, 1) shouldBe "21,5"
            "2026-12-30T08:05:00Z".shortTime() shouldBe "30.12 08:05"
            idError("") shouldBe "Wymagane"
        }
    })
