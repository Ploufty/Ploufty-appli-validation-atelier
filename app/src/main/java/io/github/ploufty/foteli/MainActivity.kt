package io.github.ploufty.foteli

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import io.github.ploufty.foteli.ui.AppViewModel
import io.github.ploufty.foteli.ui.FoteliApp
import io.github.ploufty.foteli.ui.FoteliTheme
import io.github.ploufty.foteli.ui.Navy

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Android 15 dessine sous les barres système : même comportement partout, icônes claires sur fond encre.
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)

        // Écran protégé (décision T3) : pas de captures, aperçu masqué dans les applis récentes.
        // Les versions de test l'autorisent pour produire les aperçus automatiques.
        if (!BuildConfig.DEBUG) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }

        // Versions de test uniquement : classe de démonstration pour les captures automatiques.
        if (BuildConfig.DEBUG && savedInstanceState == null && intent.getBooleanExtra("demo", false)) {
            vm.seedDemo(intent.getStringExtra("screen"))
        }

        setContent {
            FoteliTheme {
                // Rien sous les barres système ni sous le clavier (bouton « Enregistrer » coupé en bas).
                Box(Modifier.fillMaxSize().background(Navy).safeDrawingPadding()) { FoteliApp(vm) }
            }
        }
    }
}
