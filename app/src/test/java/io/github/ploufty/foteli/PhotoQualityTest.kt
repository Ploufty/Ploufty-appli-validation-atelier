package io.github.ploufty.foteli

import io.github.ploufty.foteli.data.PhotoQuality
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoQualityTest {
    private val w = 64
    private val h = 48

    /** Damier contrasté : net. */
    private fun sharp(base: Int) = IntArray(w * h) { i -> if ((i % w / 4 + i / w / 4) % 2 == 0) base else base + 120 }

    @Test fun sharpBrightPhotoIsFine() = assertEquals(null, PhotoQuality.check(sharp(60), w, h))

    @Test fun darkPhoto() = assertEquals(PhotoQuality.Issue.DARK, PhotoQuality.check(IntArray(w * h) { 15 + it % 3 }, w, h))

    @Test fun blurryPhoto() {
        // Dégradé doux : pas de bord net.
        val smooth = IntArray(w * h) { i -> 80 + (i % w) + (i / w) }
        assertEquals(PhotoQuality.Issue.BLURRY, PhotoQuality.check(smooth, w, h))
    }

    @Test fun plainSheetIsNotBlurry() {
        // Feuille blanche presque unie : on ne peut pas juger, pas de fausse alerte.
        assertEquals(null, PhotoQuality.check(IntArray(w * h) { 220 + it % 3 }, w, h))
    }

    @Test fun lumaOfWhiteAndBlack() {
        assertEquals(255, PhotoQuality.luma(0xFFFFFFFF.toInt()))
        assertEquals(0, PhotoQuality.luma(0xFF000000.toInt()))
    }
}
