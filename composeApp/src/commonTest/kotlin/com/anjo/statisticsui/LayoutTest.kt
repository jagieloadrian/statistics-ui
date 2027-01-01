package com.anjo.statisticsui

import com.anjo.statisticsui.model.Query
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.ui.dashboard.WidgetSize
import com.anjo.statisticsui.ui.dashboard.draggedBy
import com.anjo.statisticsui.ui.dashboard.layoutRows
import com.anjo.statisticsui.ui.dashboard.movedTo
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class LayoutTest :
    FunSpec({
        fun widget(
            id: String,
            w: Int,
        ) = Widget(id = id, type = "line", w = w, query = Query(dataset = "d"))

        test("widgetsFillTwelveColumnRowsLeftToRight") {
            // when
            val rows = layoutRows(listOf(widget("a", 8), widget("b", 4), widget("c", 6), widget("d", 7), widget("e", 5), widget("f", 12)))

            // then
            rows.map { row -> row.map { it.id } } shouldBe listOf(listOf("a", "b"), listOf("c"), listOf("d", "e"), listOf("f"))
        }

        test("draggedSizeSnapsToTheGridAndStaysInside") {
            // given
            val size = WidgetSize(columns = 6, rows = 4)

            // when and then
            size.draggedBy(1.6f, -0.4f) shouldBe WidgetSize(8, 4)
            size.draggedBy(50f, 50f) shouldBe WidgetSize(12, 12)
            size.draggedBy(-50f, -50f) shouldBe WidgetSize(2, 1)
        }

        test("movedWidgetTakesThePlaceOfTheTarget") {
            // given
            val widgets = listOf(widget("a", 4), widget("b", 4), widget("c", 4))

            // when and then
            widgets.movedTo("a", "c").map { it.id } shouldBe listOf("b", "c", "a")
            widgets.movedTo("c", "a").map { it.id } shouldBe listOf("c", "a", "b")
            widgets.movedTo("a", "gone") shouldBe widgets
        }

        test("widthIsClampedToOneToTwelve") {
            // when
            val rows = layoutRows(listOf(widget("a", 20), widget("b", 0), widget("c", 11)))

            // then
            rows.map { row -> row.map { it.id } } shouldBe listOf(listOf("a"), listOf("b", "c"))
        }
    })
