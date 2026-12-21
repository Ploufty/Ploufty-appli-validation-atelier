package io.github.ploufty.foteli.data

/**
 * Contrôle d'une photo d'élève sur la tablette, sans connexion : trop sombre ou floue.
 * Simple mesure de pixels (luminosité moyenne, netteté par variance du laplacien) : aucune reconnaissance d'image.
 * L'enfant garde le choix : la photo n'est jamais refusée, ↻ est seulement mis en avant.
 */
object PhotoQuality {
    enum class Issue { DARK, BLURRY }

    /**
     * Côté du carré central analysé, en pleine résolution (px). Pas de réduction :
     * elle effacerait le flou d'une photo bougée.
     */
    const val ANALYSIS_SIZE = 512

    // Réglages à ajuster sur la tablette de la classe (valeurs 0-255).
    /** Luminosité moyenne en dessous de laquelle la photo est jugée sombre. */
    const val DARK_MEAN = 45.0

    /** Variance du laplacien en dessous de laquelle la photo est jugée floue. */
    const val BLUR_VARIANCE = 40.0

    /**
     * Écart-type de luminosité en dessous duquel le sujet est trop uni (feuille blanche, modèle d'une couleur)
     * pour juger la netteté : pas d'alerte plutôt qu'une fausse alerte.
     */
    const val MIN_CONTRAST = 12.0

    /** [luma] : luminosité 0-255 de chaque pixel, ligne par ligne, image de [width] × [height]. */
    fun check(luma: IntArray, width: Int, height: Int): Issue? {
        require(luma.size == width * height)
        if (width < 3 || height < 3) return null
        val average = luma.average()
        if (average < DARK_MEAN) return Issue.DARK
        val spread = Math.sqrt(luma.sumOf { (it - average) * (it - average) } / luma.size)
        if (spread < MIN_CONTRAST) return null
        var sum = 0.0
        var sumSq = 0.0
        var n = 0
        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val i = y * width + x
                val lap = 4 * luma[i] - luma[i - 1] - luma[i + 1] - luma[i - width] - luma[i + width]
                sum += lap
                sumSq += lap.toDouble() * lap
                n++
            }
        }
        val mean = sum / n
        return if (sumSq / n - mean * mean < BLUR_VARIANCE) Issue.BLURRY else null
    }

    /** Luminosité d'un pixel ARGB (Rec. 601). */
    fun luma(argb: Int): Int = ((argb shr 16 and 0xFF) * 299 + (argb shr 8 and 0xFF) * 587 + (argb and 0xFF) * 114) / 1000
}
