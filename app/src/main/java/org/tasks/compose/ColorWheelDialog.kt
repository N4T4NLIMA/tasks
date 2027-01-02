package org.tasks.compose

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.tasks.R
import org.tasks.dialogs.DialogAction
import org.tasks.dialogs.DialogCard
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun ColorWheelDialog(
    initialColor: Int,
    onColorSelected: (Int) -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancel = {
        onCancel()
        onDismiss()
    }
    Dialog(onDismissRequest = cancel) {
        ColorWheelCard(
            initialColor = initialColor,
            onConfirm = {
                onColorSelected(it)
                onDismiss()
            },
            onCancel = cancel,
        )
    }
}

/** Hue and saturation are picked on the disk, brightness on the slider below it */
@Composable
fun ColorWheelCard(
    initialColor: Int,
    onConfirm: (Int) -> Unit,
    onCancel: () -> Unit,
    onColorChanged: (Int) -> Unit = {},
) {
    val initial = FloatArray(3).also {
        AndroidColor.colorToHSV(if (initialColor == 0) AndroidColor.WHITE else initialColor, it)
    }
    var hue by rememberSaveable { mutableFloatStateOf(initial[0]) }
    var saturation by rememberSaveable { mutableFloatStateOf(initial[1]) }
    var brightness by rememberSaveable { mutableFloatStateOf(initial[2]) }
    fun current() = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness))
    val title = stringResource(R.string.color_wheel)

    DialogCard(
        title = title,
        confirm = DialogAction(stringResource(R.string.ok)) { onConfirm(current()) },
        dismiss = DialogAction(stringResource(R.string.cancel), onCancel),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(
                modifier = Modifier
                    .size(220.dp)
                    .semantics { contentDescription = title }
                    .pointerInput(Unit) {
                        fun pick(position: Offset) {
                            val radius = size.width / 2f
                            val x = position.x - radius
                            val y = position.y - radius
                            hue = (Math.toDegrees(atan2(y, x).toDouble()).toFloat() + 360f) % 360f
                            saturation = (hypot(x, y) / radius).coerceAtMost(1f)
                            onColorChanged(current())
                        }
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            pick(down.position)
                            drag(down.id) {
                                if (it.positionChange() != Offset.Zero) {
                                    it.consume()
                                    pick(it.position)
                                }
                            }
                        }
                    }
            ) {
                drawCircle(Brush.sweepGradient(hues))
                drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent)))
                drawCircle(Color.Black.copy(alpha = 1f - brightness))
                val angle = Math.toRadians(hue.toDouble())
                val distance = saturation * size.minDimension / 2f
                val selected = center + Offset(
                    (cos(angle) * distance).toFloat(),
                    (sin(angle) * distance).toFloat(),
                )
                drawCircle(Color(current()), radius = 12.dp.toPx(), center = selected)
                drawCircle(
                    color = if (brightness > .5f && saturation < .5f) Color.Black else Color.White,
                    radius = 12.dp.toPx(),
                    center = selected,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            Slider(
                value = brightness,
                onValueChange = {
                    brightness = it
                    onColorChanged(current())
                },
                modifier = Modifier.padding(top = 16.dp),
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(current()), CircleShape)
            )
        }
    }
}

private val hues = listOf(
    Color.Red,
    Color.Yellow,
    Color.Green,
    Color.Cyan,
    Color.Blue,
    Color.Magenta,
    Color.Red,
)
