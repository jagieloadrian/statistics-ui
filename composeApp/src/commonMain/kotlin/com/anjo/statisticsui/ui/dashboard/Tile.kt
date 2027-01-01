package com.anjo.statisticsui.ui.dashboard

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.ui.theme.SPACE_12
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Drag_indicator
import com.composables.icons.materialsymbols.rounded.Resize

private val HANDLE_SIZE = 40.dp
private val OUTLINE_WIDTH = 2.dp
private const val MOVING_ALPHA = 0.7f

internal class TileDrag {
    private val bounds = mutableMapOf<String, Rect>()
    private var grip = Offset.Zero
    var active by mutableStateOf<String?>(null)
    var target by mutableStateOf<String?>(null)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    fun place(
        id: String,
        area: Rect,
    ) {
        bounds[id] = area
    }

    fun start(
        id: String,
        fromTopRight: Offset,
    ) {
        active = id
        grip = fromTopRight
        offset = Offset.Zero
        target = null
    }

    fun move(
        id: String,
        amount: Offset,
    ) {
        offset += amount
        val pointer = bounds[id]?.topRight?.plus(grip + offset) ?: return
        target = bounds.entries.firstOrNull { (other, area) -> other != id && area.contains(pointer) }?.key
    }

    fun finish(): String? {
        val dropped = target
        active = null
        target = null
        offset = Offset.Zero
        return dropped
    }
}

@Composable
internal fun Tile(
    id: String,
    size: WidgetSize,
    drag: TileDrag,
    columnsResizable: Boolean,
    rowHeight: Dp,
    onResize: (WidgetSize) -> Unit,
    onMove: (String) -> Unit,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    var pixels by remember { mutableStateOf(IntSize.Zero) }
    var target by remember { mutableStateOf<WidgetSize?>(null) }
    val resize by rememberUpdatedState(onResize)
    val move by rememberUpdatedState(onMove)
    val moving = drag.active == id && target == null
    val outline = MaterialTheme.colorScheme.primary
    Box(
        modifier
            .height(rowHeight * size.rows)
            .zIndex(if (drag.active == id) 1f else 0f)
            .onGloballyPositioned { if (drag.active == null) drag.place(id, it.boundsInRoot()) }
            .graphicsLayer {
                translationX = if (moving) drag.offset.x else 0f
                translationY = if (moving) drag.offset.y else 0f
                alpha = if (moving) MOVING_ALPHA else 1f
            }.onSizeChanged { pixels = it }
            .drawWithContent {
                drawContent()
                val shown = target ?: size.takeIf { drag.target == id }
                shown?.let {
                    val gap = SPACE_16.toPx()
                    drawRoundRect(
                        outline,
                        size = Size((pixels.width + gap) / size.columns * it.columns - gap, rowHeight.toPx() * it.rows),
                        cornerRadius = CornerRadius(SPACE_16.toPx()),
                        style = Stroke(OUTLINE_WIDTH.toPx()),
                    )
                }
            },
    ) {
        content()
        Icon(
            MaterialSymbols.Rounded.Drag_indicator,
            contentDescription = strings.move,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .size(HANDLE_SIZE)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .pointerInput(id) {
                        detectDragGestures(
                            onDragStart = { drag.start(id, it - Offset(this.size.width.toFloat(), 0f)) },
                            onDragEnd = { drag.finish()?.let { move(it) } },
                            onDragCancel = { drag.finish() },
                        ) { change, amount ->
                            change.consume()
                            drag.move(id, amount)
                        }
                    }.padding(SPACE_12),
        )
        Icon(
            MaterialSymbols.Rounded.Resize,
            contentDescription = strings.resize,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(HANDLE_SIZE)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .pointerInput(size, columnsResizable, rowHeight) {
                        var dragged = Offset.Zero

                        fun finish() {
                            target = null
                            drag.active = null
                        }
                        detectDragGestures(
                            onDragStart = {
                                dragged = Offset.Zero
                                target = size
                                drag.active = id
                            },
                            onDragEnd = {
                                val chosen = target
                                finish()
                                if (chosen != null && chosen != size) resize(chosen)
                            },
                            onDragCancel = ::finish,
                        ) { change, amount ->
                            change.consume()
                            dragged += amount
                            val column = (pixels.width + SPACE_16.toPx()) / size.columns
                            target = size.draggedBy(if (columnsResizable) dragged.x / column else 0f, dragged.y / rowHeight.toPx())
                        }
                    }.padding(SPACE_12),
        )
    }
}
