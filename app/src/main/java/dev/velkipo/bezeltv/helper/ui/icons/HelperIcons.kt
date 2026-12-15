package dev.velkipo.bezeltv.helper.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Clean-room Material-style vector icons for BezelTV Helper (zero external icon pack bloat).
 */
object HelperIcons {

    val ShieldCheck: ImageVector by lazy {
        simpleIcon("ShieldCheck") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(11.5f)
                curveTo(19f, 16.2f, 16f, 19.7f, 12f, 21f)
                curveTo(8f, 19.7f, 5f, 16.2f, 5f, 11.5f)
                verticalLineTo(6f)
                close()
                moveTo(9.5f, 12.2f)
                lineTo(11.2f, 14f)
                lineTo(15f, 10f)
            }
        }
    }

    val Sliders: ImageVector by lazy {
        simpleIcon("Sliders") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4f, 7f)
                horizontalLineTo(14f)
                moveTo(18f, 7f)
                horizontalLineTo(20f)
                moveTo(16f, 5f)
                verticalLineTo(9f)
                moveTo(4f, 12f)
                horizontalLineTo(8f)
                moveTo(12f, 12f)
                horizontalLineTo(20f)
                moveTo(10f, 10f)
                verticalLineTo(14f)
                moveTo(4f, 17f)
                horizontalLineTo(13f)
                moveTo(17f, 17f)
                horizontalLineTo(20f)
                moveTo(15f, 15f)
                verticalLineTo(19f)
            }
        }
    }

    val Remote: ImageVector by lazy {
        simpleIcon("Remote") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 3f)
                horizontalLineTo(16f)
                arcTo(2f, 2f, 0f, false, true, 18f, 5f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 16f, 21f)
                horizontalLineTo(8f)
                arcTo(2f, 2f, 0f, false, true, 6f, 19f)
                verticalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 8f, 3f)
                close()
                moveTo(12f, 7.5f)
                verticalLineTo(11.5f)
                moveTo(10f, 9.5f)
                horizontalLineTo(14f)
                moveTo(9.5f, 15.5f)
                horizontalLineTo(14.5f)
            }
        }
    }

    val Terminal: ImageVector by lazy {
        simpleIcon("Terminal") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                horizontalLineTo(4f)
                close()
                moveTo(8f, 10f)
                lineTo(11f, 12.5f)
                lineTo(8f, 15f)
                moveTo(12.5f, 15f)
                horizontalLineTo(16.5f)
            }
        }
    }

    val Flame: ImageVector by lazy {
        simpleIcon("Flame") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                curveTo(14f, 6f, 17f, 8.5f, 17f, 13f)
                arcTo(5f, 5f, 0f, true, true, 7f, 13f)
                curveTo(7f, 10f, 9f, 8f, 10f, 6.5f)
                curveTo(10.5f, 8f, 11.5f, 8.5f, 12f, 3f)
                close()
            }
        }
    }

    val Power: ImageVector by lazy {
        simpleIcon("Power") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 3f)
                verticalLineTo(10f)
                moveTo(7.2f, 6.5f)
                arcTo(7f, 7f, 0f, true, false, 16.8f, 6.5f)
            }
        }
    }

    val Volume: ImageVector by lazy {
        simpleIcon("Volume") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 9.5f)
                horizontalLineTo(8f)
                lineTo(13f, 5.5f)
                verticalLineTo(18.5f)
                lineTo(8f, 14.5f)
                horizontalLineTo(4f)
                close()
                moveTo(16.5f, 9f)
                curveTo(18f, 10.5f, 18f, 13.5f, 16.5f, 15f)
            }
        }
    }

    val Gamepad: ImageVector by lazy {
        simpleIcon("Gamepad") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 8f)
                horizontalLineTo(18f)
                lineTo(20f, 16f)
                arcTo(2f, 2f, 0f, false, true, 16.5f, 17f)
                lineTo(14.5f, 14.5f)
                horizontalLineTo(9.5f)
                lineTo(7.5f, 17f)
                arcTo(2f, 2f, 0f, false, true, 4f, 16f)
                close()
                moveTo(8f, 11.5f)
                horizontalLineTo(11f)
                moveTo(9.5f, 10f)
                verticalLineTo(13f)
            }
        }
    }

    val Warning: ImageVector by lazy {
        simpleIcon("Warning") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f)
                lineTo(21f, 19.5f)
                horizontalLineTo(3f)
                close()
                moveTo(12f, 10f)
                verticalLineTo(14f)
                moveTo(12f, 17f)
                verticalLineTo(17.5f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        simpleIcon("Globe") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, false, 12f, 21f)
                arcTo(9f, 9f, 0f, true, false, 12f, 3f)
                moveTo(3.5f, 12f)
                horizontalLineTo(20.5f)
                moveTo(12f, 3f)
                curveTo(14.8f, 6.2f, 14.8f, 17.8f, 12f, 21f)
                moveTo(12f, 3f)
                curveTo(9.2f, 6.2f, 9.2f, 17.8f, 12f, 21f)
            }
        }
    }

    val ResetIcon: ImageVector by lazy {
        simpleIcon("ResetIcon") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 12f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 6.3f, 17.6f)
                moveTo(4f, 7f)
                lineTo(4f, 12f)
                lineTo(9f, 12f)
            }
        }
    }

    private fun simpleIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }
}
