package io.github.ploufty.foteli.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ploufty.foteli.data.Trace
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** Au-delà, une photo est proposée à l'effacement (limitation de la conservation, docs/rgpd/analyse-conformite.md). */
private val KEEP_MS = TimeUnit.DAYS.toMillis(365)

/** Juin, juillet, août : fin d'année scolaire. */
private fun endOfSchoolYear() = Calendar.getInstance().get(Calendar.MONTH) in Calendar.JUNE..Calendar.AUGUST

/** Photos à proposer à l'effacement. */
internal fun oldPhotos(traces: List<Trace>) = traces.count { it.takenAt < System.currentTimeMillis() - KEEP_MS }

/** Rappel de conservation dans l'espace enseignant : photos de plus d'un an, ou fin d'année scolaire. */
@Composable
fun RetentionReminder(vm: AppViewModel) {
    val traces by vm.traces.collectAsStateWithLifecycle()
    var dismissed by rememberSaveable { mutableStateOf(false) }
    val old = oldPhotos(traces)
    if (dismissed || traces.isEmpty() || (old == 0 && !endOfSchoolYear())) return
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Note)
            .border(1.dp, NoteLine, RoundedCornerShape(12.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (old > 0) "${photos(old)} de plus d’un an. Les données des élèves ne se gardent pas indéfiniment : pensez à les effacer."
            else "Fin d’année scolaire : sauvegardez la classe si besoin, puis effacez-la (Réglages › Tout effacer).",
            color = NoteInk,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
        )
        SecondaryButton("Voir", { vm.openSettings(if (old > 0) SettingsSection.PRIVACY else SettingsSection.ERASE) })
        SecondaryButton("Plus tard", { dismissed = true })
    }
}

/** Réglages › Confidentialité : ce qui est stocké, où, combien de temps, et l'effacement des anciennes photos. */
@Composable
internal fun PrivacySettings(vm: AppViewModel) {
    val traces by vm.traces.collectAsStateWithLifecycle()
    val cutoff = System.currentTimeMillis() - KEEP_MS
    val old = traces.count { it.takenAt < cutoff }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Hint("• Enregistré : prénom, avatar ou photo de l’élève (facultative), photos des réalisations, date, compétences.")
        Hint("• Où : sur cette tablette, et dans les sauvegardes que vous créez. Foteli n’a pas accès à Internet ; rien n’est envoyé ni publié.")
        Hint("• Combien de temps : l’année scolaire. Effacez la classe en fin d’année (« Tout effacer », en bas du sommaire).")
        Hint("• Familles : elles peuvent demander à voir ou à faire effacer les photos de leur enfant (onglet Photos › Par élève).")
        Hint("• Responsable : l’IA-DASEN ; contact : le délégué à la protection des données de l’académie.")
    }
    if (old > 0) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${photos(old)} de plus d’un an.", color = Navy, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            DangerButton("Effacer ces photos", { vm.deleteTracesBefore(cutoff) }, enabled = true)
        }
    } else {
        Hint("Aucune photo de plus d’un an.")
    }
    LegalNotice()
}

/** Mentions légales (docs/mentions-legales.md, embarqué à la compilation), dépliées sur place. « ## » = rubrique, « - » = point. */
@Composable
private fun LegalNotice() {
    var open by rememberSaveable { mutableStateOf(false) }
    SecondaryButton(if (open) "Masquer les mentions légales" else "Mentions légales et droits des familles", { open = !open })
    if (!open) return
    val context = LocalContext.current
    val sections = remember {
        val text = runCatching { context.assets.open("mentions-legales.md").bufferedReader().readText() }.getOrDefault("")
        text.split("\n## ").drop(1).map { it.lines().filter(String::isNotBlank) }
    }
    sections.forEach { lines ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(lines.first(), color = Navy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            lines.drop(1).forEach { Hint("• " + it.removePrefix("- ")) }
        }
    }
}
