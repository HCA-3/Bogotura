package com.example.bogoruta.presentation.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Iconografía vectorial multiplataforma liviana para BogoRuta (sin dependencias externas).
 */
object BogoIcons {

    val Route: ImageVector by lazy {
        icon("Route") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 19f)
                curveTo(4.3f, 19f, 3f, 17.7f, 3f, 16f)
                curveTo(3f, 14.3f, 4.3f, 13f, 6f, 13f)
                horizontalLineTo(14f)
                curveTo(15.7f, 13f, 17f, 11.7f, 17f, 10f)
                curveTo(17f, 8.3f, 15.7f, 7f, 14f, 7f)
                horizontalLineTo(9f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 17f)
                arcTo(2.5f, 2.5f, 0f, true, true, 6f, 22f)
                arcTo(2.5f, 2.5f, 0f, true, true, 6f, 17f)
                close()
                moveTo(18f, 3f)
                arcTo(2.5f, 2.5f, 0f, true, true, 18f, 8f)
                arcTo(2.5f, 2.5f, 0f, true, true, 18f, 3f)
                close()
            }
        }
    }

    val Database: ImageVector by lazy {
        icon("Database") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6f)
                curveTo(4f, 4.3f, 7.6f, 3f, 12f, 3f)
                curveTo(16.4f, 3f, 20f, 4.3f, 20f, 6f)
                curveTo(20f, 7.7f, 16.4f, 9f, 12f, 9f)
                curveTo(7.6f, 9f, 4f, 7.7f, 4f, 6f)
                close()
                moveTo(4f, 6f)
                verticalLineTo(18f)
                curveTo(4f, 19.7f, 7.6f, 21f, 12f, 21f)
                curveTo(16.4f, 21f, 20f, 19.7f, 20f, 18f)
                verticalLineTo(6f)
                moveTo(4f, 12f)
                curveTo(4f, 13.7f, 7.6f, 15f, 12f, 15f)
                curveTo(16.4f, 15f, 20f, 13.7f, 20f, 12f)
            }
        }
    }

    val Car: ImageVector by lazy {
        icon("Car") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 11f)
                lineTo(7f, 6f)
                horizontalLineTo(17f)
                lineTo(19f, 11f)
                moveTo(3f, 11f)
                horizontalLineTo(21f)
                verticalLineTo(17f)
                horizontalLineTo(3f)
                close()
                moveTo(6f, 17f)
                verticalLineTo(19.5f)
                moveTo(18f, 17f)
                verticalLineTo(19.5f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(7f, 13.5f)
                arcTo(1.1f, 1.1f, 0f, true, true, 7f, 15.7f)
                arcTo(1.1f, 1.1f, 0f, true, true, 7f, 13.5f)
                close()
                moveTo(17f, 13.5f)
                arcTo(1.1f, 1.1f, 0f, true, true, 17f, 15.7f)
                arcTo(1.1f, 1.1f, 0f, true, true, 17f, 13.5f)
                close()
            }
        }
    }

    val Engine: ImageVector by lazy {
        icon("Engine") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f)
                horizontalLineTo(20f)
                moveTo(4f, 12f)
                horizontalLineTo(20f)
                moveTo(4f, 17f)
                horizontalLineTo(20f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(9f, 5f)
                arcTo(2f, 2f, 0f, true, true, 9f, 9f)
                arcTo(2f, 2f, 0f, true, true, 9f, 5f)
                close()
                moveTo(15f, 10f)
                arcTo(2f, 2f, 0f, true, true, 15f, 14f)
                arcTo(2f, 2f, 0f, true, true, 15f, 10f)
                close()
                moveTo(10f, 15f)
                arcTo(2f, 2f, 0f, true, true, 10f, 19f)
                arcTo(2f, 2f, 0f, true, true, 10f, 15f)
                close()
            }
        }
    }

    val Shield: ImageVector by lazy {
        icon("Shield") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(11.5f)
                curveTo(19f, 16.2f, 16f, 19.6f, 12f, 21f)
                curveTo(8f, 19.6f, 5f, 16.2f, 5f, 11.5f)
                verticalLineTo(6f)
                close()
                moveTo(9.2f, 12f)
                lineTo(11.2f, 14f)
                lineTo(15f, 9.8f)
            }
        }
    }

    val Swap: ImageVector by lazy {
        icon("Swap") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 8f)
                lineTo(8f, 5f)
                lineTo(11f, 8f)
                moveTo(16f, 19f)
                verticalLineTo(5f)
                moveTo(13f, 16f)
                lineTo(16f, 19f)
                lineTo(19f, 16f)
            }
        }
    }

    val Camera: ImageVector by lazy {
        icon("Camera") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 8f)
                horizontalLineTo(7f)
                lineTo(8.5f, 5.5f)
                horizontalLineTo(15.5f)
                lineTo(17f, 8f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                horizontalLineTo(4f)
                close()
                moveTo(12f, 10.5f)
                arcTo(3f, 3f, 0f, true, true, 12f, 16.5f)
                arcTo(3f, 3f, 0f, true, true, 12f, 10.5f)
            }
        }
    }

    val Alert: ImageVector by lazy {
        icon("Alert") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f)
                lineTo(21f, 19.5f)
                horizontalLineTo(3f)
                close()
                moveTo(12f, 9.5f)
                verticalLineTo(14f)
                moveTo(12f, 17f)
                verticalLineTo(17.2f)
            }
        }
    }

    val Bus: ImageVector by lazy {
        icon("Bus") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 4f)
                horizontalLineTo(19f)
                verticalLineTo(17f)
                horizontalLineTo(5f)
                close()
                moveTo(5f, 11f)
                horizontalLineTo(19f)
                moveTo(7f, 17f)
                verticalLineTo(20f)
                moveTo(17f, 17f)
                verticalLineTo(20f)
            }
        }
    }

    val Layers: ImageVector by lazy {
        icon("Layers") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f)
                lineTo(21f, 8f)
                lineTo(12f, 13f)
                lineTo(3f, 8f)
                close()
                moveTo(3f, 12.5f)
                lineTo(12f, 17.5f)
                lineTo(21f, 12.5f)
                moveTo(3f, 16.5f)
                lineTo(12f, 21.5f)
                lineTo(21f, 16.5f)
            }
        }
    }

    val Fleet: ImageVector by lazy {
        icon("Fleet") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2f, 6f)
                horizontalLineTo(14f)
                verticalLineTo(16f)
                horizontalLineTo(2f)
                close()
                moveTo(14f, 10f)
                horizontalLineTo(19f)
                lineTo(22f, 13f)
                verticalLineTo(16f)
                horizontalLineTo(14f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.5f, 16.5f)
                arcTo(2f, 2f, 0f, true, true, 6.5f, 20.5f)
                arcTo(2f, 2f, 0f, true, true, 6.5f, 16.5f)
                close()
                moveTo(18f, 16.5f)
                arcTo(2f, 2f, 0f, true, true, 18f, 20.5f)
                arcTo(2f, 2f, 0f, true, true, 18f, 16.5f)
                close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 8.5f)
                arcTo(3.5f, 3.5f, 0f, true, true, 12f, 15.5f)
                arcTo(3.5f, 3.5f, 0f, true, true, 12f, 8.5f)
                close()
                moveTo(12f, 2.5f)
                verticalLineTo(5f)
                moveTo(12f, 19f)
                verticalLineTo(21.5f)
                moveTo(2.5f, 12f)
                horizontalLineTo(5f)
                moveTo(19f, 12f)
                horizontalLineTo(21.5f)
                moveTo(5.3f, 5.3f)
                lineTo(7.1f, 7.1f)
                moveTo(16.9f, 16.9f)
                lineTo(18.7f, 18.7f)
                moveTo(18.7f, 5.3f)
                lineTo(16.9f, 7.1f)
                moveTo(7.1f, 16.9f)
                lineTo(5.3f, 18.7f)
            }
        }
    }

    private inline fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()
    }
}
