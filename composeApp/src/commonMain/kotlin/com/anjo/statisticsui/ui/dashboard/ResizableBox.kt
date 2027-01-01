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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.ui.theme.SPACE_12
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Resize

private val HANDLE_SIZE = 40.dp
private val OUTLINE_WIDTH = 2.dp

@Composable
internal fun ResizableBox(
    size: WidgetSize,
    columnsResizable: Boolean,
    rowHeight: Dp,
    onDragging: (Boolean) -> Unit,
    onResize: (WidgetSize) -> Unit,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    var pixels by remember { mutableStateOf(IntSize.Zero) }
    var target by remember { mutableStateOf<WidgetSize?>(null) }
    val resize by rememberUpdatedState(onResize)
    val dragging by rememberUpdatedState(onDragging)
    val outline = MaterialTheme.colorScheme.primary
    Box(
        modifier
            .height(rowHeight * size.rows)
            .zIndex(if (target == null) 0f else 1f)
            .onSizeChanged { pixels = it }
            .drawWithContent {
                drawContent()
                target?.let {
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
                            dragging(false)
                        }
                        detectDragGestures(
                            onDragStart = {
                                dragged = Offset.Zero
                                target = size
                                dragging(true)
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
