package io.github.ploufty.foteli.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ploufty.foteli.data.Periods
import io.github.ploufty.foteli.data.Student
import io.github.ploufty.foteli.data.Trace
import io.github.ploufty.foteli.data.Workshop
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dayFormat = SimpleDateFormat("d MMM", Locale.FRENCH)
private val fullFormat = SimpleDateFormat("EEEE d MMMM yyyy 'à' HH'h'mm", Locale.FRENCH)

private const val SOUVENIRS = "Souvenirs"

@Composable
private fun Thumb(trace: Trace, size: Dp, vm: AppViewModel, onClick: () -> Unit) {
    PhotoImage(
        vm.photos.photo(trace.file),
        Modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Photo du ${dayFormat.format(Date(trace.takenAt))}, l’ouvrir en grand" },
        maxSide = 400,
    )
}

/** Carte d'une ligne, même hauteur avec ou sans vignette. */
@Composable
private fun RowCard(modifier: Modifier, onClick: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .card()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(12.dp)
            .heightIn(min = 72.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

// ---------- Onglet Photos ----------

@Composable
fun PhotosTab(students: List<Student>, workshops: List<Workshop>, allTraces: List<Trace>, vm: AppViewModel) {
    val traces = allTraces.filter(vm::inPhotosPeriod)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading("Qui a fait quoi ?")
        Box(Modifier.weight(1f)) { Hint(photos(traces.size)) }
        PeriodMenu(vm)
        ViewSwitch(vm)
    }
    if (traces.isEmpty()) {
        Hint(
            if (allTraces.isEmpty()) "Aucune photo pour l’instant. Les photos validées par les enfants apparaîtront ici."
            else "Aucune photo en P${vm.photosPeriod}. Touchez « Toute l’année » pour revoir les autres.",
        )
    }

    if (vm.photosView == PhotosView.BOARD) {
        Board(students, workshops.filter { it.active }, traces, vm)
    } else if (vm.photosView == PhotosView.WORKSHOP) {
        // Ateliers actifs d'abord, puis les autres, les archivés, puis Souvenirs.
        val rows: List<Workshop?> = workshops.sortedWith(compareBy<Workshop>({ !it.active }, { it.archived })) + listOf(null)
        CardGrid(rows, 3) { w, m ->
            val own = traces.filter { it.workshopId == w?.id }
            val kids = own.map { it.studentId }.distinct().size
            RowCard(m, onClick = { vm.go(Screen.WorkshopPhotos(w?.id)) }) {
                Box(
                    Modifier
                        .size(width = 96.dp, height = 72.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Free),
                    contentAlignment = Alignment.Center,
                ) {
                    if (w != null) WorkshopArt(w.image, Modifier.fillMaxSize()) else FreePhotoIcon(Modifier.fillMaxSize(0.7f))
                }
                Column(Modifier.weight(1f)) {
                    Text(w?.title ?: SOUVENIRS, color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 2)
                    Text(
                        "$kids/${plural(students.size, "élève")} · ${photos(own.size)}",
                        color = if (w != null && kids < students.size) Navy else Green,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    if (w != null && !w.active) Hint(if (w.archived) "archivé" else "caché")
                }
            }
        }
    } else {
        CardGrid(students, 3) { s, m ->
            val own = traces.filter { it.studentId == s.id }
            RowCard(m, onClick = { vm.go(Screen.StudentPhotos(s.id)) }) {
                StudentFace(s, 56.dp)
                Column(Modifier.weight(1f)) {
                    Text(s.firstName, color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Hint(photos(own.size))
                }
                own.firstOrNull()?.let { Thumb(it, 64.dp, vm) { vm.go(Screen.StudentPhotos(s.id)) } }
            }
        }
    }
}

/** Période affichée : toute l'année, ou P1 à P5. */
@Composable
private fun PeriodMenu(vm: AppViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val label = { p: Int -> if (p == 0) "Toute l’année" else "Période $p" }
    Box {
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White)
                .border(1.dp, Edge, RoundedCornerShape(50))
                .clickable(onClickLabel = "Changer de période") { expanded = true }
                .heightIn(min = 50.dp)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(label(vm.photosPeriod), color = Navy, fontSize = 16.sp)
            Icon(FoteliIcons.Down, contentDescription = null, tint = Navy, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (listOf(0) + Periods.ALL).forEach { p ->
                val weight = if (p == vm.photosPeriod) FontWeight.Bold else FontWeight.Normal
                DropdownMenuItem(
                    text = { Text(label(p), fontSize = 17.sp, fontWeight = weight) },
                    onClick = {
                        expanded = false
                        vm.photosPeriod = p
                    },
                )
            }
        }
    }
}

/** Tableau, par atelier ou par élève : un seul choix, donc un seul bloc. */
@Composable
private fun ViewSwitch(vm: AppViewModel) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .border(1.dp, Edge, RoundedCornerShape(50)),
    ) {
        PhotosView.entries.forEach { v ->
            val on = vm.photosView == v
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (on) Navy else Color.White)
                    .selectable(on, role = Role.Tab) { vm.photosView = v }
                    .heightIn(min = 50.dp)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) { Text(v.label, color = if (on) Color.White else Navy, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        }
    }
}

private enum class PassFilter(val label: String) { ALL("Tous"), NOT_YET("Pas encore passés"), DONE("Déjà passés") }

// ---------- Tableau de suivi des ateliers en cours ----------

/** Élèves en lignes, ateliers montrés aux enfants en colonnes. Toucher « ✓ » ouvre la photo. */
@Composable
private fun Board(students: List<Student>, active: List<Workshop>, traces: List<Trace>, vm: AppViewModel) {
    if (active.isEmpty()) {
        Hint("Aucun atelier montré aux enfants. Le tableau ne suit que ceux-là : montrez-en un dans l’onglet Ateliers.")
        return
    }
    var onlyTodo by remember { mutableStateOf(false) }
    val done = traces.groupBy { it.workshopId to it.studentId }
    val shown = if (onlyTodo) students.filter { s -> active.any { done[it.id to s.id] == null } } else students
    // Place par colonne : au-delà de quelques ateliers, titres sous l'image et libellés courts.
    val column = (LocalConfiguration.current.screenWidthDp - 290) / active.size
    val roomy = column >= 220
    WhitePanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .width(BOARD_NAMES)
                    .toggleable(onlyTodo, role = Role.Checkbox) { onlyTodo = it }
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Checkbox(checked = onlyTodo, onCheckedChange = null, modifier = Modifier.padding(8.dp))
                Text("Reste à faire", color = Navy, fontSize = 16.sp)
            }
            active.forEach { w ->
                val art = @Composable { WorkshopArt(w.image, Modifier.size(width = 72.dp, height = 54.dp).clip(RoundedCornerShape(8.dp))) }
                val count = "${students.count { done[w.id to it.id] != null }} sur ${students.size}"
                val cell = Modifier
                    .weight(1f)
                    .clickable(onClickLabel = "Voir l’atelier") { vm.go(Screen.WorkshopPhotos(w.id)) }
                    .padding(4.dp)
                if (roomy) {
                    Row(cell, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        art()
                        Column {
                            Text(w.title, color = Navy, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 2)
                            Hint(count)
                        }
                    }
                } else {
                    Column(cell, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        art()
                        Text(w.title, color = Navy, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2)
                        Hint(count)
                    }
                }
            }
        }
        if (shown.isEmpty()) Hint("Tous les élèves ont fait tous les ateliers montrés.")
        Column {
            shown.forEach { s ->
                HorizontalDivider(color = Line)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier
                            .width(BOARD_NAMES)
                            .clickable { vm.go(Screen.StudentPhotos(s.id)) }
                            .heightIn(min = 56.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StudentFace(s, 44.dp)
                        Text(s.firstName, color = Navy, fontFamily = TitleFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    active.forEach { w ->
                        Box(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                            val own = done[w.id to s.id]
                            if (own == null) {
                                Text(if (column >= 90) "à faire" else "—", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp))
                            } else {
                                DoneButton(own.size, column) {
                                    vm.go(if (own.size == 1) Screen.PhotoView(own.first().id, Screen.Teacher(TeacherTab.PHOTOS)) else Screen.StudentPhotos(s.id))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val BOARD_NAMES = 200.dp

/** « ✓ Voir la photo », raccourci quand la colonne est étroite ([column] en dp). */
@Composable
private fun DoneButton(count: Int, column: Int, onClick: () -> Unit) {
    val full = if (count > 1) "Voir les $count photos" else "Voir la photo"
    val label = when {
        column >= 220 -> full
        column >= 110 -> if (count > 1) "$count photos" else "Voir"
        else -> ""
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(DoneSoft)
            .clickable(onClick = onClick)
            .semantics { contentDescription = full }
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(FoteliIcons.Check, contentDescription = null, tint = Green, modifier = Modifier.size(20.dp))
        if (label.isNotEmpty()) Text(label, color = Green, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
    }
}

// ---------- Qui est passé à un atelier (B5) ----------

@Composable
fun WorkshopPhotosScreen(state: Screen.WorkshopPhotos, students: List<Student>, workshop: Workshop?, traces: List<Trace>, vm: AppViewModel) {
    val own = traces.filter { it.workshopId == state.workshopId && vm.inPhotosPeriod(it) }
    val kids = own.map { it.studentId }.distinct().size
    var filter by remember(state) { mutableStateOf(PassFilter.ALL) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SecondaryButton("← Photos", { vm.go(Screen.Teacher(TeacherTab.PHOTOS)) })
        Heading(workshop?.title ?: SOUVENIRS)
        if (vm.photosPeriod != 0) Chip("P${vm.photosPeriod}", true) { vm.photosPeriod = 0 }
        Spacer(Modifier.weight(1f))
        Text(
            "$kids/${plural(students.size, "élève")} ${if (kids > 1) "sont passés" else "est passé"}",
            color = Navy,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PassFilter.entries.forEach { f -> Chip(f.label, filter == f) { filter = f } }
    }
    val passed = own.map { it.studentId }.toSet()
    val shown = when (filter) {
        PassFilter.ALL -> students
        PassFilter.NOT_YET -> students.filter { it.id !in passed }
        PassFilter.DONE -> students.filter { it.id in passed }
    }
    if (shown.isEmpty()) Hint(if (filter == PassFilter.NOT_YET) "Tous les élèves sont passés." else "Personne pour l’instant.")
    CardGrid(shown, 2) { s, m ->
        val mine = own.filter { it.studentId == s.id }
        RowCard(m) {
            StudentFace(s, 48.dp)
            Text(
                s.firstName,
                color = Navy,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(110.dp),
            )
            if (mine.isEmpty()) {
                Text("— pas encore", color = Muted, fontSize = 15.sp)
            } else {
                mine.take(4).forEach { t -> Thumb(t, 72.dp, vm) { vm.go(Screen.PhotoView(t.id, state)) } }
                if (mine.size > 4) Hint("+${mine.size - 4}")
            }
        }
    }
}

// ---------- Les traces d'un élève (B6) ----------

@Composable
fun StudentPhotosScreen(state: Screen.StudentPhotos, student: Student?, workshops: List<Workshop>, traces: List<Trace>, vm: AppViewModel) {
    val own = traces.filter { it.studentId == state.studentId && vm.inPhotosPeriod(it) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SecondaryButton("← Photos", { vm.go(Screen.Teacher(TeacherTab.PHOTOS)) })
        if (student != null) StudentFace(student, 48.dp)
        Heading("${student?.firstName.orEmpty()} · ${photos(own.size)}")
        if (vm.photosPeriod != 0) Chip("P${vm.photosPeriod}", true) { vm.photosPeriod = 0 }
    }
    if (own.isEmpty()) Hint("Pas encore de photo.")
    // Groupé par atelier, l'atelier de la photo la plus récente d'abord.
    own.groupBy { it.workshopId }.forEach { (wid, list) ->
        WhitePanel {
            PanelTitle(workshops.firstOrNull { it.id == wid }?.title ?: SOUVENIRS)
            list.chunked(6).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    line.forEach { t ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Thumb(t, 140.dp, vm) { vm.go(Screen.PhotoView(t.id, state)) }
                            Hint(dayFormat.format(Date(t.takenAt)))
                        }
                    }
                }
            }
        }
    }
}

// ---------- Une photo en grand, trier (B7) ----------

@Composable
fun PhotoViewScreen(state: Screen.PhotoView, trace: Trace?, student: Student?, workshop: Workshop?, vm: AppViewModel) {
    if (trace == null) {
        SecondaryButton("← Retour", { vm.go(state.back) })
        Hint("Cette photo n’existe plus.")
        return
    }
    var confirm by remember(trace.id) { mutableStateOf(false) }
    val title = workshop?.title ?: if (trace.workshopId == null) SOUVENIRS else "Atelier supprimé"
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        PhotoImage(
            vm.photos.photo(trace.file),
            Modifier
                .weight(0.64f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(Night),
            maxSide = 2048,
            contentScale = ContentScale.Fit,
        )
        Column(
            Modifier
                .weight(0.36f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SecondaryButton("← Retour", { vm.go(state.back) })
            WhitePanel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (student != null) StudentFace(student, 56.dp)
                    Text(student?.firstName.orEmpty(), color = Navy, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
                PanelTitle(title)
                Hint(fullFormat.format(Date(trace.takenAt)) + if (trace.period in Periods.ALL) " · P${trace.period}" else "")
                // Compétences au moment de la photo (Q4), même si l'atelier a changé depuis.
                trace.competencies.forEach { id ->
                    val c = vm.referentiel[id]
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(c?.text ?: id, color = Navy, fontSize = 15.sp)
                        if (c != null) DomainTag(c.domainCode)
                    }
                }
            }
            DangerZone {
                if (!confirm) {
                    DangerButton("Supprimer cette photo", { confirm = true })
                } else {
                    Text(
                        "Supprimer cette photo de ${student?.firstName.orEmpty()} ($title, ${dayFormat.format(Date(trace.takenAt))}) ? Elle sera effacée de la tablette.",
                        color = Navy,
                        fontSize = 16.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DangerButton("Supprimer", { vm.deleteTrace(trace, state.back) })
                        SecondaryButton("Annuler", { confirm = false })
                    }
                }
            }
        }
    }
}
