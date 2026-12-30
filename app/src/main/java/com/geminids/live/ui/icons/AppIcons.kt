package com.geminids.live.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Single outline icon family on a strict 24x24 grid:
 * 1.5 px stroke, rounded caps & joins, inherits text color via tint.
 */
object AppIcons {

    private fun outlineIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    private fun ImageVector.Builder.strokePath(pathData: String) {
        val stroke = SolidColor(Color.White)
        path(
            fill = null,
            stroke = stroke,
            strokeLineWidth = 1.5f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            parsePathString(pathData)
        }
    }

    private fun androidx.compose.ui.graphics.vector.PathBuilder.parsePathString(d: String) {
        // Not used; each icon uses explicit PathBuilder calls for clarity and safety.
    }

    val Compass: ImageVector by lazy {
        outlineIcon("Compass") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcToRelative(9f, 9f, 0f, true, true, -0.01f, 0f)
                close()
                moveTo(15.5f, 8.5f)
                lineTo(13.5f, 13.5f)
                lineTo(8.5f, 15.5f)
                lineTo(10.5f, 10.5f)
                close()
            }
        }
    }

    val Radar: ImageVector by lazy {
        outlineIcon("Radar") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcToRelative(9f, 9f, 0f, true, true, -0.01f, 0f)
                close()
                moveTo(12f, 7f)
                arcToRelative(5f, 5f, 0f, true, true, -0.01f, 0f)
                close()
                moveTo(12f, 12f)
                lineTo(18f, 6f)
            }
        }
    }

    val Target: ImageVector by lazy {
        outlineIcon("Target") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f)
                arcToRelative(7f, 7f, 0f, true, true, -0.01f, 0f)
                close()
                moveTo(12f, 2f)
                lineTo(12f, 6f)
                moveTo(12f, 18f)
                lineTo(12f, 22f)
                moveTo(2f, 12f)
                lineTo(6f, 12f)
                moveTo(18f, 12f)
                lineTo(22f, 12f)
                moveTo(12f, 10.5f)
                arcToRelative(1.5f, 1.5f, 0f, true, true, -0.01f, 0f)
                close()
            }
        }
    }

    val Location: ImageVector by lazy {
        outlineIcon("Location") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 21f)
                curveTo(12f, 21f, 18.5f, 14.9f, 18.5f, 10f)
                arcToRelative(6.5f, 6.5f, 0f, true, false, -13f, 0f)
                curveTo(5.5f, 14.9f, 12f, 21f, 12f, 21f)
                close()
                moveTo(12f, 7.5f)
                arcToRelative(2.5f, 2.5f, 0f, true, true, -0.01f, 0f)
                close()
            }
        }
    }

    val Eye: ImageVector by lazy {
        outlineIcon("Eye") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2.5f, 12f)
                curveTo(4.8f, 7.5f, 8.2f, 5.5f, 12f, 5.5f)
                curveTo(15.8f, 5.5f, 19.2f, 7.5f, 21.5f, 12f)
                curveTo(19.2f, 16.5f, 15.8f, 18.5f, 12f, 18.5f)
                curveTo(8.2f, 18.5f, 4.8f, 16.5f, 2.5f, 12f)
                close()
                moveTo(12f, 9f)
                arcToRelative(3f, 3f, 0f, true, true, -0.01f, 0f)
                close()
            }
        }
    }

    val Clock: ImageVector by lazy {
        outlineIcon("Clock") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcToRelative(9f, 9f, 0f, true, true, -0.01f, 0f)
                close()
                moveTo(12f, 7f)
                lineTo(12f, 12f)
                lineTo(15.5f, 14f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        outlineIcon("Plus") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        outlineIcon("ChevronUp") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 15f)
                lineTo(12f, 9f)
                lineTo(18f, 15f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        outlineIcon("ChevronDown") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    val Meteor: ImageVector by lazy {
        outlineIcon("Meteor") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 19f)
                lineTo(15.5f, 8.5f)
                moveTo(4f, 13f)
                lineTo(9f, 8f)
                moveTo(11f, 20f)
                lineTo(16f, 15f)
                moveTo(17.5f, 4.5f)
                arcToRelative(2.2f, 2.2f, 0f, true, true, -0.01f, 0f)
                close()
            }
        }
    }

    val Trash: ImageVector by lazy {
        outlineIcon("Trash") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(9f, 7f)
                lineTo(9f, 4f)
                lineTo(15f, 4f)
                lineTo(15f, 7f)
                moveTo(6f, 7f)
                lineTo(7f, 20f)
                lineTo(17f, 20f)
                lineTo(18f, 7f)
            }
        }
    }

    val Check: ImageVector by lazy {
        outlineIcon("Check") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12.5f)
                lineTo(10f, 17.5f)
                lineTo(19f, 7.5f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        outlineIcon("Refresh") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 12f)
                arcToRelative(7f, 7f, 0f, true, true, -2.1f, -5f)
                moveTo(19f, 4f)
                lineTo(19f, 8f)
                lineTo(15f, 8f)
            }
        }
    }
}
