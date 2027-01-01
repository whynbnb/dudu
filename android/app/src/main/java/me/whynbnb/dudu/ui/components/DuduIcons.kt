package me.whynbnb.dudu.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.ui.theme.DuduColors

/** Small custom Material-style line icons so the app chrome does not depend on a font glyph set. */
enum class DuduIcon {
    Back,
    Close,
    Search,
    Tune,
    Add,
    More,
    Edit,
    Delete,
    Copy,
    ChevronRight,
    ChevronDown,
    Check,
    Home,
    Settings,
    Help,
    Terminal,
    Key,
    Refresh,
    Device,
    Play,
    Upload,
    Star,
    StarFilled,
    Pin,
    Tabs,
    TabBar,
    Folder,
    Clipboard,
    Snippet,
    Image,
    Link,
    Git,
    Broadcast,
    Bell,
    Record,
    Keyboard,
    Floating,
}

@Composable
fun DuduIcon(
    icon: DuduIcon,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    strokeWidth: Dp = 1.9.dp,
) {
    val strokePx = with(LocalDensity.current) { strokeWidth.toPx() }
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension / 24f
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float = strokePx) {
            drawLine(color, p(x1, y1), p(x2, y2), strokeWidth = width, cap = StrokeCap.Round)
        }
        fun path(block: Path.() -> Unit) {
            val path = Path().apply(block)
            drawPath(path, color, style = stroke)
        }
        when (icon) {
            DuduIcon.Back -> {
                line(19f, 12f, 5f, 12f)
                line(11f, 6f, 5f, 12f)
                line(5f, 12f, 11f, 18f)
            }
            DuduIcon.Close -> {
                line(6f, 6f, 18f, 18f)
                line(18f, 6f, 6f, 18f)
            }
            DuduIcon.Search -> {
                drawCircle(color, radius = 6f * s, center = p(10.5f, 10.5f), style = stroke)
                line(15.2f, 15.2f, 20f, 20f)
            }
            DuduIcon.Tune -> {
                line(4f, 6f, 20f, 6f)
                line(4f, 12f, 20f, 12f)
                line(4f, 18f, 20f, 18f)
                drawCircle(color, radius = 2.2f * s, center = p(9f, 6f))
                drawCircle(color, radius = 2.2f * s, center = p(15f, 12f))
                drawCircle(color, radius = 2.2f * s, center = p(8f, 18f))
            }
            DuduIcon.Add -> {
                line(12f, 5f, 12f, 19f)
                line(5f, 12f, 19f, 12f)
            }
            DuduIcon.More -> {
                drawCircle(color, radius = 1.5f * s, center = p(12f, 5.5f))
                drawCircle(color, radius = 1.5f * s, center = p(12f, 12f))
                drawCircle(color, radius = 1.5f * s, center = p(12f, 18.5f))
            }
            DuduIcon.Edit -> {
                path {
                    moveTo(4f * s, 20f * s)
                    lineTo(8.6f * s, 18.8f * s)
                    lineTo(19f * s, 8.4f * s)
                    lineTo(15.6f * s, 5f * s)
                    lineTo(5.2f * s, 15.4f * s)
                    close()
                }
                line(14f, 6.6f, 17.4f, 10f)
            }
            DuduIcon.Delete -> {
                line(4.5f, 7f, 19.5f, 7f)
                path {
                    moveTo(9f * s, 7f * s)
                    lineTo(9f * s, 4.5f * s)
                    lineTo(15f * s, 4.5f * s)
                    lineTo(15f * s, 7f * s)
                }
                path {
                    moveTo(6.5f * s, 7f * s)
                    lineTo(7.5f * s, 20f * s)
                    lineTo(16.5f * s, 20f * s)
                    lineTo(17.5f * s, 7f * s)
                }
                line(10f, 10.5f, 10.4f, 16.5f)
                line(14f, 10.5f, 13.6f, 16.5f)
            }
            DuduIcon.Copy -> {
                drawRoundRect(
                    color = color,
                    topLeft = p(8f, 8f),
                    size = Size(12f * s, 12f * s),
                    cornerRadius = CornerRadius(1.8f * s),
                    style = stroke,
                )
                path {
                    moveTo(16f * s, 8f * s)
                    lineTo(16f * s, 5f * s)
                    lineTo(5f * s, 5f * s)
                    lineTo(5f * s, 16f * s)
                    lineTo(8f * s, 16f * s)
                }
            }
            DuduIcon.ChevronRight -> path {
                moveTo(9f * s, 6f * s)
                lineTo(15f * s, 12f * s)
                lineTo(9f * s, 18f * s)
            }
            DuduIcon.ChevronDown -> path {
                moveTo(6f * s, 9f * s)
                lineTo(12f * s, 15f * s)
                lineTo(18f * s, 9f * s)
            }
            DuduIcon.Check -> path {
                moveTo(5f * s, 12.5f * s)
                lineTo(10f * s, 17.5f * s)
                lineTo(19f * s, 7f * s)
            }
            DuduIcon.Home -> {
                path {
                    moveTo(4f * s, 11f * s)
                    lineTo(12f * s, 4f * s)
                    lineTo(20f * s, 11f * s)
                }
                path {
                    moveTo(6f * s, 10f * s)
                    lineTo(6f * s, 20f * s)
                    lineTo(18f * s, 20f * s)
                    lineTo(18f * s, 10f * s)
                }
            }
            DuduIcon.Settings -> {
                // Material-style solid gear with a center cutout.
                val gear = Path().apply {
                    fillType = PathFillType.EvenOdd
                    val teeth = 8
                    val outerRadius = 8.6f
                    val rootRadius = 6.9f
                    val steps = teeth * 8
                    for (i in 0 until steps) {
                        val angle = (i.toDouble() / steps) * Math.PI * 2.0 - Math.PI / 2.0
                        val inTooth = (i % 8) in 1..3
                        val r = if (inTooth) outerRadius else rootRadius
                        val x = 12f + (r * kotlin.math.cos(angle)).toFloat()
                        val y = 12f + (r * kotlin.math.sin(angle)).toFloat()
                        if (i == 0) moveTo(x * s, y * s) else lineTo(x * s, y * s)
                    }
                    close()
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            center = p(12f, 12f),
                            radius = 3.1f * s,
                        ),
                    )
                }
                drawPath(gear, color)
            }
            DuduIcon.Help -> {
                drawCircle(
                    color = color,
                    radius = 8.6f * s,
                    center = p(12f, 12f),
                    style = stroke,
                )
                path {
                    moveTo(9.3f * s, 9.6f * s)
                    cubicTo(9.5f * s, 7.2f * s, 14.8f * s, 6.8f * s, 14.8f * s, 10f * s)
                    cubicTo(14.8f * s, 12.2f * s, 12f * s, 12.2f * s, 12f * s, 14.4f * s)
                }
                drawCircle(
                    color = color,
                    radius = 1.15f * s,
                    center = p(12f, 17.6f),
                )
            }
            DuduIcon.Terminal -> {
                drawRoundRect(
                    color = color,
                    topLeft = p(3f, 4f),
                    size = Size(18f * s, 16f * s),
                    cornerRadius = CornerRadius(2.4f * s),
                    style = stroke,
                )
                path {
                    moveTo(7f * s, 9f * s)
                    lineTo(10f * s, 12f * s)
                    lineTo(7f * s, 15f * s)
                }
                line(12.5f, 15f, 17f, 15f)
            }
            DuduIcon.Key -> {
                drawCircle(color, radius = 4f * s, center = p(8f, 12f), style = stroke)
                line(12f, 12f, 21f, 12f)
                line(17f, 12f, 17f, 16f)
                line(20f, 12f, 20f, 15f)
            }
            DuduIcon.Refresh -> {
                path {
                    moveTo(19f * s, 8f * s)
                    lineTo(19f * s, 4f * s)
                    lineTo(15.5f * s, 4f * s)
                }
                path {
                    moveTo(19f * s, 4.5f * s)
                    cubicTo(17.4f * s, 3.4f * s, 15.5f * s, 2.8f * s, 13.5f * s, 2.8f * s)
                    cubicTo(8.4f * s, 2.8f * s, 4.3f * s, 6.5f * s, 4f * s, 11.4f * s)
                }
                path {
                    moveTo(5f * s, 16f * s)
                    lineTo(5f * s, 20f * s)
                    lineTo(8.5f * s, 20f * s)
                }
                path {
                    moveTo(5f * s, 19.5f * s)
                    cubicTo(6.6f * s, 20.6f * s, 8.5f * s, 21.2f * s, 10.5f * s, 21.2f * s)
                    cubicTo(15.6f * s, 21.2f * s, 19.7f * s, 17.5f * s, 20f * s, 12.6f * s)
                }
            }
            DuduIcon.Device -> {
                drawRoundRect(
                    color = color,
                    topLeft = p(7f, 2.5f),
                    size = Size(10f * s, 19f * s),
                    cornerRadius = CornerRadius(2f * s),
                    style = stroke,
                )
                line(10.5f, 18.5f, 13.5f, 18.5f)
            }
            DuduIcon.Play -> path {
                moveTo(8f * s, 5f * s)
                lineTo(19f * s, 12f * s)
                lineTo(8f * s, 19f * s)
                close()
            }
            DuduIcon.Upload -> {
                line(12f, 16f, 12f, 5f)
                line(8f, 9f, 12f, 5f)
                line(16f, 9f, 12f, 5f)
                path {
                    moveTo(5f * s, 14f * s)
                    lineTo(5f * s, 20f * s)
                    lineTo(19f * s, 20f * s)
                    lineTo(19f * s, 14f * s)
                }
            }
            DuduIcon.Star,
            DuduIcon.StarFilled -> {
                val star = Path().apply {
                    moveTo(12f * s, 3.5f * s)
                    lineTo(14.6f * s, 8.9f * s)
                    lineTo(20.5f * s, 9.75f * s)
                    lineTo(16.25f * s, 13.9f * s)
                    lineTo(17.25f * s, 19.8f * s)
                    lineTo(12f * s, 16.95f * s)
                    lineTo(6.75f * s, 19.8f * s)
                    lineTo(7.75f * s, 13.9f * s)
                    lineTo(3.5f * s, 9.75f * s)
                    lineTo(9.4f * s, 8.9f * s)
                    close()
                }
                if (icon == DuduIcon.StarFilled) {
                    drawPath(star, color)
                } else {
                    drawPath(star, color, style = stroke)
                }
            }
            DuduIcon.Pin -> {
                drawCircle(color, radius = 4.2f * s, center = p(12f, 8f), style = stroke)
                line(12f, 12.2f, 12f, 20.5f)
                line(8.5f, 15.2f, 15.5f, 15.2f)
            }
            DuduIcon.Tabs -> {
                drawRoundRect(
                    color = color,
                    topLeft = p(8f, 4f),
                    size = Size(13f * s, 14f * s),
                    cornerRadius = CornerRadius(2f * s),
                    style = stroke,
                )
                path {
                    moveTo(8f * s, 7f * s)
                    lineTo(5f * s, 7f * s)
                    lineTo(5f * s, 18f * s)
                    lineTo(16f * s, 18f * s)
                    lineTo(16f * s, 16f * s)
                }
            }
            DuduIcon.TabBar -> {
                drawRoundRect(
                    color = color,
                    topLeft = p(3f, 5f),
                    size = Size(18f * s, 14f * s),
                    cornerRadius = CornerRadius(2.2f * s),
                    style = stroke,
                )
                line(3.5f, 9.5f, 20.5f, 9.5f)
                line(6.5f, 7.2f, 10.5f, 7.2f)
            }
            DuduIcon.Folder -> path {
                moveTo(3f * s, 7f * s)
                lineTo(9f * s, 7f * s)
                lineTo(11f * s, 9f * s)
                lineTo(21f * s, 9f * s)
                lineTo(21f * s, 19f * s)
                lineTo(3f * s, 19f * s)
                close()
            }
            DuduIcon.Clipboard -> {
                drawRoundRect(
                    color = color,
                    topLeft = p(5f, 4.5f),
                    size = Size(14f * s, 16.5f * s),
                    cornerRadius = CornerRadius(2f * s),
                    style = stroke,
                )
                drawRoundRect(
                    color = color,
                    topLeft = p(9f, 3f),
                    size = Size(6f * s, 3f * s),
                    cornerRadius = CornerRadius(1f * s),
                    style = stroke,
                )
                line(8f, 10f, 16f, 10f)
                line(8f, 13.5f, 16f, 13.5f)
                line(8f, 17f, 13f, 17f)
            }
            DuduIcon.Snippet -> path {
                moveTo(8f * s, 8f * s)
                lineTo(5f * s, 12f * s)
                lineTo(8f * s, 16f * s)
                moveTo(16f * s, 8f * s)
                lineTo(19f * s, 12f * s)
                lineTo(16f * s, 16f * s)
                moveTo(13.5f * s, 6f * s)
                lineTo(10.5f * s, 18f * s)
            }
            DuduIcon.Image -> {
                drawRoundRect(
                    color = color,
                    topLeft = p(3f, 4f),
                    size = Size(18f * s, 16f * s),
                    cornerRadius = CornerRadius(2.2f * s),
                    style = stroke,
                )
                drawCircle(color, radius = 1.8f * s, center = p(8f, 9f), style = stroke)
                path {
                    moveTo(4f * s, 18f * s)
                    lineTo(9f * s, 13f * s)
                    lineTo(13f * s, 16f * s)
                    lineTo(16f * s, 13f * s)
                    lineTo(20f * s, 17f * s)
                }
            }
            DuduIcon.Link -> {
                path {
                    moveTo(10f * s, 14f * s)
                    lineTo(8f * s, 16f * s)
                    cubicTo(6.4f * s, 17.6f * s, 4f * s, 15.2f * s, 5.6f * s, 13.6f * s)
                    lineTo(9f * s, 10.2f * s)
                }
                path {
                    moveTo(14f * s, 10f * s)
                    lineTo(16f * s, 8f * s)
                    cubicTo(17.6f * s, 6.4f * s, 20f * s, 8.8f * s, 18.4f * s, 10.4f * s)
                    lineTo(15f * s, 13.8f * s)
                }
                line(10f, 14f, 14f, 10f)
            }
            DuduIcon.Git -> {
                drawCircle(color, radius = 2.2f * s, center = p(7f, 5f), style = stroke)
                drawCircle(color, radius = 2.2f * s, center = p(7f, 19f), style = stroke)
                drawCircle(color, radius = 2.2f * s, center = p(17f, 9f), style = stroke)
                line(7f, 7.4f, 7f, 16.6f)
                path {
                    moveTo(17f * s, 11.4f * s)
                    cubicTo(17f * s, 14f * s, 14.5f * s, 15f * s, 7.5f * s, 15f * s)
                }
            }
            DuduIcon.Broadcast -> {
                drawCircle(color, radius = 2.2f * s, center = p(12f, 12f))
                drawArc(
                    color = color,
                    startAngle = 120f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = p(4f, 6f),
                    size = Size(16f * s, 12f * s),
                    style = stroke,
                )
                drawArc(
                    color = color,
                    startAngle = 300f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = p(4f, 6f),
                    size = Size(16f * s, 12f * s),
                    style = stroke,
                )
            }
            DuduIcon.Bell -> {
                path {
                    moveTo(6f * s, 17f * s)
                    lineTo(6f * s, 11f * s)
                    cubicTo(6f * s, 7f * s, 8.5f * s, 4.5f * s, 12f * s, 4.5f * s)
                    cubicTo(15.5f * s, 4.5f * s, 18f * s, 7f * s, 18f * s, 11f * s)
                    lineTo(18f * s, 17f * s)
                    lineTo(6f * s, 17f * s)
                }
                line(4.5f, 17f, 19.5f, 17f)
                line(10f, 20f, 14f, 20f)
                line(12f, 4.5f, 12f, 3f)
            }
            DuduIcon.Record -> {
                drawCircle(color, radius = 6.5f * s, center = p(12f, 12f), style = stroke)
                drawCircle(color, radius = 3f * s, center = p(12f, 12f))
            }
            DuduIcon.Keyboard -> {
                drawRoundRect(
                    color = color,
                    topLeft = p(3f, 6f),
                    size = Size(18f * s, 12f * s),
                    cornerRadius = CornerRadius(2f * s),
                    style = stroke,
                )
                line(6f, 10f, 6.1f, 10f)
                line(9f, 10f, 9.1f, 10f)
                line(12f, 10f, 12.1f, 10f)
                line(15f, 10f, 15.1f, 10f)
                line(18f, 10f, 18.1f, 10f)
                line(8f, 14f, 16f, 14f)
            }
            DuduIcon.Floating -> {
                drawRoundRect(
                    color = color,
                    topLeft = p(3f, 4f),
                    size = Size(18f * s, 14f * s),
                    cornerRadius = CornerRadius(2f * s),
                    style = stroke,
                )
                drawRoundRect(
                    color = color,
                    topLeft = p(13f, 12f),
                    size = Size(8f * s, 8f * s),
                    cornerRadius = CornerRadius(2f * s),
                    style = stroke,
                )
            }
        }
    }
}

@Composable
fun DuduIconButton(
    icon: DuduIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = DuduColors.current.textSecondary,
    enabled: Boolean = true,
    buttonSize: Dp = 44.dp,
    iconSize: Dp = 22.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(buttonSize)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        DuduIcon(
            icon = icon,
            color = if (enabled) tint else DuduColors.current.disabledText,
            size = iconSize,
        )
    }
}
