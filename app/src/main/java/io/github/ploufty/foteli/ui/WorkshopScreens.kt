package io.github.ploufty.foteli.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ploufty.foteli.data.Student
import io.github.ploufty.foteli.data.Trace
import io.github.ploufty.foteli.data.Workshop

private fun domainsOf(w: Workshop): List<String> = w.competencies.map { it.substringBefore('-') }.distinct()

// ---------- Liste des ateliers ----------

@Composable
fun WorkshopsTab(all: List<Workshop>, templates: List<Workshop>, students: List<Student>, traces: List<Trace>, freeMode: Boolean, vm: AppViewModel) {
    val (shown, hidden) = all.filter { !it.archived }.partition { it.active }
    val archived = all.filter { it.archived }
    val cards = shown.size + if (freeMode) 1 else 0
    val kept = { w: Workshop -> templates.any { it.title == w.title && it.competencies == w.competencies } }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading("Mes ateliers")
        Box(Modifier.weight(1f)) {
            if (shown.isNotEmpty() || hidden.isNotEmpty()) Hint("Touchez un atelier pour le modifier")
        }
        PrimaryButton("+ Nouvel atelier", { vm.go(Screen.EditWorkshop(null)) })
    }
    if (cards > MAX_COMFORTABLE_CARDS) {
        NoteBanner {
            Text(
                "Plus de $MAX_COMFORTABLE_CARDS cartes côté enfants${if (freeMode) " (Photo libre comprise)" else ""} : elles deviennent petites. Pensez à cacher les ateliers terminés.",
                color = NoteInk,
                fontSize = 15.sp,
            )
        }
    }
    if (shown.isEmpty() && hidden.isEmpty()) {
        Hint("Aucun atelier. Touchez « + Nouvel atelier » : titre, image, compétences, et c’est prêt.")
    } else {
        SectionTitle("Montrés aux enfants", plural(shown.size, "atelier") + if (freeMode) " et la photo libre" else "") {
            if (shown.isNotEmpty()) SecondaryButton("Tout cacher", { vm.deactivateAllWorkshops() })
        }
        if (shown.isEmpty()) Hint("Aucun pour l’instant. Touchez l’interrupteur d’un atelier caché pour le montrer.")
        CardGrid(shown, 3, gap = 14.dp) { w, m ->
            val done = traces.filter { it.workshopId == w.id }.distinctBy { it.studentId }.size
            ShownWorkshopCard(w, done, students.size, kept(w), vm, m)
        }
    }
    if (hidden.isNotEmpty()) {
        SectionTitle("Cachés pour l’instant", plural(hidden.size, "atelier"))
        CardGrid(hidden, 3, gap = 14.dp) { w, m -> HiddenWorkshopCard(w, kept(w), vm, m) }
    }
    TemplatesPanel(templates, vm)
    ArchivedPanel(archived, traces, vm)
}

@Composable
private fun SectionTitle(title: String, detail: String, trailing: @Composable () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = Navy, fontFamily = TitleFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
        Box(Modifier.weight(1f)) { Hint(detail) }
        trailing()
    }
}

/** Modèles d'ateliers : à garder d'une année sur l'autre, pour recréer un atelier en un toucher. */
@Composable
private fun TemplatesPanel(templates: List<Workshop>, vm: AppViewModel) {
    var confirm by remember { mutableStateOf<Long?>(null) }
    WhitePanel {
        PanelTitle("Mes modèles d’ateliers (${templates.size})")
        if (templates.isEmpty()) Hint("« Garder comme modèle » sur un atelier en garde une copie ici, pour le recréer plus tard (l’an prochain, une autre classe).")
        templates.forEach { t ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WorkshopArt(t.image, Modifier.size(width = 72.dp, height = 54.dp).clip(RoundedCornerShape(8.dp)))
                Column(Modifier.weight(1f)) {
                    Text(t.title, color = Navy, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                    Hint(plural(t.competencies.size, "compétence"))
                }
                if (confirm == t.id) {
                    DangerButton("Supprimer le modèle", {
                        vm.deleteTemplate(t.id)
                        confirm = null
                    })
                    SecondaryButton("Annuler", { confirm = null })
                } else {
                    PrimaryButton("Créer l’atelier", { vm.createFromTemplate(t.id) })
                    SecondaryButton("Supprimer", { confirm = t.id })
                }
            }
        }
    }
}

/** Ateliers terminés : cachés aux enfants et de la liste, leurs photos restent dans le suivi. */
@Composable
private fun ArchivedPanel(archived: List<Workshop>, traces: List<Trace>, vm: AppViewModel) {
    if (archived.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    WhitePanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PanelTitle("Ateliers archivés (${archived.size})", Modifier.weight(1f))
            SecondaryButton(if (open) "Masquer" else "Afficher", { open = !open })
        }
        if (open) {
            archived.forEach { w ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WorkshopArt(w.image, Modifier.size(width = 72.dp, height = 54.dp).clip(RoundedCornerShape(8.dp)).alpha(0.6f))
                    Column(Modifier.weight(1f)) {
                        Text(w.title, color = Navy, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                        Hint(photos(traces.count { it.workshopId == w.id }))
                    }
                    SecondaryButton("Désarchiver", { vm.setWorkshopArchived(w.id, false) })
                    SecondaryButton("Modifier", { vm.go(Screen.EditWorkshop(w.id)) })
                }
            }
        }
    }
}

/** Atelier montré aux enfants : toucher la carte le modifie, le reste est dans « ••• ». */
@Composable
private fun ShownWorkshopCard(w: Workshop, done: Int, total: Int, kept: Boolean, vm: AppViewModel, modifier: Modifier) {
    Column(
        modifier
            .card()
            .clickable(onClickLabel = "Modifier") { vm.go(Screen.EditWorkshop(w.id)) },
    ) {
        WorkshopArt(w.image, Modifier.fillMaxWidth().aspectRatio(2.6f))
        Column(Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WorkshopName(w, Modifier.weight(1f))
                WorkshopMenu(w, kept, vm)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { domainsOf(w).forEach { DomainTag(it) } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Hint("${plural(done, "élève")} sur $total ${if (done > 1) "l’ont fait" else "l’a fait"}") }
                ShownSwitch(w, vm)
            }
        }
    }
}

@Composable
private fun HiddenWorkshopCard(w: Workshop, kept: Boolean, vm: AppViewModel, modifier: Modifier) {
    Row(
        modifier
            .card()
            .clickable(onClickLabel = "Modifier") { vm.go(Screen.EditWorkshop(w.id)) }
            .padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        WorkshopArt(w.image, Modifier.size(width = 88.dp, height = 66.dp).clip(RoundedCornerShape(10.dp)))
        WorkshopName(w, Modifier.weight(1f))
        ShownSwitch(w, vm)
        WorkshopMenu(w, kept, vm)
    }
}

@Composable
private fun WorkshopName(w: Workshop, modifier: Modifier) =
    Text(w.title, color = Navy, fontFamily = TitleFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = modifier)

@Composable
private fun ShownSwitch(w: Workshop, vm: AppViewModel) = Switch(
    checked = w.active,
    onCheckedChange = { vm.setWorkshopActive(w.id, it) },
    modifier = Modifier.padding(end = 8.dp).semantics { contentDescription = "Montrer ${w.title} aux enfants" },
)

/** Actions plus rares d'un atelier. [kept] : il a déjà son modèle, inutile d'en garder un deuxième. */
@Composable
private fun WorkshopMenu(w: Workshop, kept: Boolean, vm: AppViewModel) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(FoteliIcons.More, contentDescription = "Autres actions pour ${w.title}", tint = Navy)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            @Composable
            fun item(text: String, enabled: Boolean = true, action: () -> Unit) = DropdownMenuItem(
                text = { Text(text, fontSize = 17.sp) },
                enabled = enabled,
                onClick = {
                    expanded = false
                    action()
                },
            )
            item("Modifier") { vm.go(Screen.EditWorkshop(w.id)) }
            item("Dupliquer") { vm.duplicateWorkshop(w.id) }
            item(if (kept) "Modèle déjà gardé" else "Garder comme modèle", enabled = !kept) { vm.saveAsTemplate(w.id) }
            item("Archiver") { vm.setWorkshopArchived(w.id, true) }
        }
    }
}
