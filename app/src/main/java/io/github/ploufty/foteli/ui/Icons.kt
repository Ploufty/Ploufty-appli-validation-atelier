package io.github.ploufty.foteli.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Icônes au trait de l'appli, dessinées sur une grille de 24 (couleur donnée par `Icon(tint = …)`). */
object FoteliIcons {
    val Students = icon("eleves", circle(9f, 8f, 3.5f), "M2.5 20c0-3.6 2.9-6 6.5-6s6.5 2.4 6.5 6", "M16 4.8a3.5 3.5 0 0 1 0 6.4M18 14.6c2.2 0.8 3.5 2.8 3.5 5.4")
    val Workshops = icon("ateliers", square(3f, 3f), square(13f, 3f), square(3f, 13f), square(13f, 13f))
    val Camera = icon("photos", "M4 7h3.5L9 4.5h6L16.5 7H20a1.5 1.5 0 0 1 1.5 1.5v10A1.5 1.5 0 0 1 20 20H4a1.5 1.5 0 0 1-1.5-1.5v-10A1.5 1.5 0 0 1 4 7z", circle(12f, 13f, 4f))
    val Settings = icon("reglages", "M4 7h9M19 7h1M4 17h1M11 17h9", circle(16f, 7f, 2.6f), circle(8f, 17f, 2.6f))
    val Help = icon("aide", circle(12f, 12f, 9f), "M9.5 9.5a2.5 2.5 0 1 1 3.6 2.2c-0.8 0.4-1.1 0.9-1.1 1.8M12 16.8v0.1")
    val Lock = icon("verrou", "M7 11h10a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2z", "M8 11V8a4 4 0 0 1 8 0v3")
    val Unlock = icon("ouvert", "M7 11h10a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2z", "M8 11V7a4 4 0 0 1 7.6-1.7")
    val Next = icon("suite", "M9 5l7 7-7 7")
    val Down = icon("derouler", "M5 9l7 7 7-7")
    val Back = icon("retour", "M15 4l-8 8 8 8")
    val Check = icon("fait", "M4.5 12.5l5 5 10-11")
    val More = icon("plus", circle(5f, 12f, 0.8f), circle(12f, 12f, 0.8f), circle(19f, 12f, 0.8f))

    val Save = icon("sauvegarde", "M12 3v11M7.5 10l4.5 4.5L16.5 10M4 20h16")
    val Robot = icon("avatar", "M8 7h8a4 4 0 0 1 4 4v5a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4v-5a4 4 0 0 1 4-4zM12 7V3.5M9 12.5v0.1M15 12.5v0.1M9.5 16h5")
    val Shield = icon("confidentialite", "M12 3l7 3v5c0 4.5-3 8-7 10-4-2-7-5.5-7-10V6z")
    val Trash = icon("effacer", "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13")
    val Search = icon("chercher", circle(11f, 11f, 6.5f), "M16 16l4.5 4.5")

    private fun circle(x: Float, y: Float, r: Float) = "M${x - r} ${y}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

    private fun square(x: Float, y: Float) = "M${x + 2} ${y}h4a2 2 0 0 1 2 2v4a2 2 0 0 1-2 2h-4a2 2 0 0 1-2-2v-4a2 2 0 0 1 2-2z"

    private fun icon(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach {
                addPath(
                    pathData = addPathNodes(it),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
