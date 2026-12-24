package com.panoplia.core.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Íconos de trazo de las siete piezas de la armadura (Efesios 6:14-18), dibujados a mano en la
 * misma rejilla de 24 que los íconos de Material para que convivan con ellos. Las features los
 * eligen por pieza; :core:ui no conoce el modelo (D-066).
 */
object ArmorPieceIcons {
    val Belt: ImageVector = strokeIcon("PieceBelt") {
        line { moveTo(9f, 10f); horizontalLineTo(3f); verticalLineTo(14f); horizontalLineTo(9f) }
        line { moveTo(15f, 10f); horizontalLineTo(21f); verticalLineTo(14f); horizontalLineTo(15f) }
        line { moveTo(9f, 8f); horizontalLineTo(15f); verticalLineTo(16f); horizontalLineTo(9f); close() }
        line { moveTo(12f, 8f); verticalLineTo(13f) }
    }

    val Breastplate: ImageVector = strokeIcon("PieceBreastplate") {
        line {
            moveTo(7f, 3.5f); lineTo(9.5f, 4.5f)
            quadTo(12f, 6f, 14.5f, 4.5f); lineTo(17f, 3.5f)
            lineTo(19f, 6f); lineTo(18f, 13f)
            quadTo(16f, 19f, 12f, 21f)
            quadTo(8f, 19f, 6f, 13f)
            lineTo(5f, 6f); close()
        }
        line { moveTo(12f, 7.5f); verticalLineTo(18f) }
        line { moveTo(8f, 10f); quadTo(12f, 12.5f, 16f, 10f) }
    }

    val Shoes: ImageVector = strokeIcon("PieceShoes") {
        line {
            moveTo(8f, 3f); horizontalLineTo(13f); verticalLineTo(12.5f)
            lineTo(18.5f, 14.5f); quadTo(21f, 15.5f, 21f, 18f)
            verticalLineTo(20f); horizontalLineTo(8f); close()
        }
        line { moveTo(8f, 17.5f); horizontalLineTo(21f) }
        line { moveTo(8f, 6f); horizontalLineTo(13f) }
    }

    val Shield: ImageVector = strokeIcon("PieceShield") {
        line {
            moveTo(12f, 3f); lineTo(19f, 5.5f); verticalLineTo(11f)
            quadTo(19f, 17.5f, 12f, 21f)
            quadTo(5f, 17.5f, 5f, 11f)
            verticalLineTo(5.5f); close()
        }
        line { moveTo(12f, 7.5f); verticalLineTo(16.5f) }
        line { moveTo(8.5f, 11f); horizontalLineTo(15.5f) }
    }

    val Helmet: ImageVector = strokeIcon("PieceHelmet") {
        line {
            moveTo(5f, 20f); verticalLineTo(10.5f)
            arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 19f, y1 = 10.5f)
            verticalLineTo(20f); close()
        }
        line { moveTo(7.5f, 12.5f); horizontalLineTo(10.5f) }
        line { moveTo(13.5f, 12.5f); horizontalLineTo(16.5f) }
        line { moveTo(12f, 3.5f); verticalLineTo(20f) }
    }

    val Sword: ImageVector = strokeIcon("PieceSword") {
        line { moveTo(12f, 2.5f); lineTo(13.75f, 5f); verticalLineTo(15f); horizontalLineTo(10.25f); verticalLineTo(5f); close() }
        line { moveTo(12f, 6.5f); verticalLineTo(13f) }
        line { moveTo(7f, 15f); horizontalLineTo(17f) }
        line { moveTo(12f, 15f); verticalLineTo(19f) }
        line {
            moveTo(12f, 19f)
            arcTo(1.25f, 1.25f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 12f, y1 = 21.5f)
            arcTo(1.25f, 1.25f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 12f, y1 = 19f)
        }
    }

    /** Oración: una vela encendida («orando en todo tiempo… velando», v. 18). */
    val Prayer: ImageVector = strokeIcon("PiecePrayer") {
        line {
            moveTo(12f, 3f); quadTo(15f, 6.5f, 15f, 8.5f)
            arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 9f, y1 = 8.5f)
            quadTo(9f, 6.5f, 12f, 3f); close()
        }
        line { moveTo(9.5f, 13.5f); horizontalLineTo(14.5f); verticalLineTo(21f); horizontalLineTo(9.5f); close() }
    }
}

private class StrokeIconScope(val builder: ImageVector.Builder) {
    fun line(block: PathBuilder.() -> Unit) {
        builder.path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }
}

private fun strokeIcon(name: String, block: StrokeIconScope.() -> Unit): ImageVector {
    val builder = ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
    StrokeIconScope(builder).block()
    return builder.build()
}
