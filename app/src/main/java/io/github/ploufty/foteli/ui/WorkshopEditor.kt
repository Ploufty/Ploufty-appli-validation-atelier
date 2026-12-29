package io.github.ploufty.foteli.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ploufty.foteli.data.Competency
import io.github.ploufty.foteli.data.ImageKeys
import io.github.ploufty.foteli.data.Referentiel
import io.github.ploufty.foteli.data.Trace
import io.github.ploufty.foteli.data.Workshop

// ---------- Domaines : nom court et couleur ----------

private val domainStyles = mapOf(
    "LAN" to ("Langage" to DomLan),
    "EPS" to ("Activités physiques" to DomEps),
    "ART" to ("Arts" to DomArt),
    "MAT" to ("Maths" to DomMat),
    "TES" to ("Temps et espace" to DomTes),
    "VIV" to ("Vivant, matière, objets" to DomViv),
)

private fun domainLabel(code: String) = domainStyles[code]?.first ?: code
private fun domainColor(code: String) = domainStyles[code]?.second ?: Navy

/** Étiquette courte et colorée d'un domaine (« Maths », « Langage »…). */
@Composable
fun DomainTag(code: String) {
    val color = domainColor(code)
    Text(
        domainLabel(code),
        color = color,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

@Composable
private fun LevelBadge(level: String) {
    Text(
        level,
        color = Navy,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ActionSoft)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

/** Exemples proposés tant qu'aucune compétence n'a servi : un toucher lance la recherche. */
private val searchExamples = listOf("puzzle", "kapla", "perles", "peinture", "compter", "prénom", "parcours", "comptines")

// ---------- Créer / modifier un atelier ----------

/**
 * Atelier en trois étapes : 1. son nom, 2. ce que voient les enfants, 3. ce qu'ils apprennent.
 * Enregistrer est toujours en haut. Sur un petit écran, les étapes s'empilent et Enregistrer vient à la fin.
 */
@Composable
fun EditWorkshopScreen(workshop: Workshop?, workshops: List<Workshop>, traces: List<Trace>, vm: AppViewModel) {
    var title by remember(workshop) { mutableStateOf(workshop?.title.orEmpty()) }
    var image by remember(workshop) { mutableStateOf(workshop?.image ?: WorkshopImage.PUZZLE.key) }
    // Photo du modèle (enregistrée ou tout juste prise), gardée même si une illustration est choisie entre-temps.
    var model by remember(workshop) { mutableStateOf(workshop?.image?.takeIf { ImageKeys.isPhoto(it) }) }
    var selected by remember(workshop) { mutableStateOf(workshop?.competencies.orEmpty()) }
    var front by remember(workshop) { mutableStateOf(workshop?.frontCamera ?: false) }
    val changed = title != workshop?.title.orEmpty() || image != (workshop?.image ?: WorkshopImage.PUZZLE.key) ||
        selected != workshop?.competencies.orEmpty() || front != (workshop?.frontCamera ?: false)
    SideEffect { vm.unsavedWorkshop = changed }
    vm.pendingLeave?.let { target ->
        AlertDialog(
            onDismissRequest = { vm.stay() },
            title = { Text("Quitter sans enregistrer ?") },
            text = { Text("Les changements de cet atelier seront perdus.", fontSize = 16.sp) },
            confirmButton = { DangerButton("Quitter sans enregistrer", { vm.go(target) }) },
            dismissButton = { SecondaryButton("Continuer l’atelier", { vm.stay() }) },
        )
    }
    val toggle: (String) -> Unit = { id -> selected = if (id in selected) selected - id else selected + id }

    // Taille de l'écran, pas de la place restante : le clavier ne doit pas changer la disposition pendant la saisie.
    val screen = LocalConfiguration.current
    val wide = screen.screenWidthDp >= 900 && screen.screenHeightDp >= 480
    val others = workshops.filter { it.id != workshop?.id }
    val missing = when {
        title.isBlank() && selected.isEmpty() -> "Il manque un nom et au moins une compétence."
        title.isBlank() -> "Il manque le nom."
        selected.isEmpty() -> "Il manque au moins une compétence."
        else -> null
    }
    val save: @Composable () -> Unit = {
        SaveButtons(workshop, missing == null) { show -> vm.saveWorkshop(workshop?.id, title, image, selected, front, activate = show) }
    }
    val steps: @Composable () -> Unit = {
        NameStep(title) { title = it }
        PictureStep(
            image = image,
            model = model,
            onImage = { image = it },
            onPhoto = {
                vm.openTeacherCamera { file ->
                    val key = ImageKeys.PENDING + file.name
                    model = key
                    image = key
                }
            },
            front = front,
            onFront = { front = it },
        )
    }

    Column(
        if (wide) Modifier.fillMaxSize() else Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BackTitle("Ateliers", if (workshop == null) "Nouvel atelier" else "Modifier l’atelier", { vm.leave(Screen.Teacher(TeacherTab.WORKSHOPS)) }) {
            Spacer(Modifier.weight(1f))
            if (workshop != null) DeleteWorkshopMenu(workshop, traces, vm)
            if (wide) save()
        }
        if (missing != null) Hint(missing)
        if (wide) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Column(
                    Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) { steps() }
                SkillsStep(selected, toggle, others, vm, Modifier.weight(0.62f).fillMaxHeight())
            }
        } else {
            steps()
            SkillsStep(selected, toggle, others, vm, Modifier.fillMaxWidth().height(560.dp))
            save()
        }
    }
}

/** Montré aux enfants ou non : un atelier déjà montré n'a qu'un bouton. */
@Composable
private fun SaveButtons(workshop: Workshop?, ready: Boolean, onSave: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (workshop?.active == true) {
            PrimaryButton("Enregistrer", { onSave(false) }, enabled = ready)
        } else {
            SecondaryButton("Garder caché", { onSave(false) }, enabled = ready)
            PrimaryButton("Enregistrer et montrer aux enfants", { onSave(true) }, enabled = ready)
        }
    }
}

/** Numéro et titre d'une étape. */
@Composable
private fun StepTitle(number: Int, title: String, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(Navy), contentAlignment = Alignment.Center) {
            Text("$number", color = Color.White, fontFamily = TitleFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        }
        Text(title, color = Navy, fontFamily = TitleFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
private fun NameStep(title: String, onTitle: (String) -> Unit) {
    val focus = LocalFocusManager.current
    WhitePanel {
        StepTitle(1, "Son nom")
        OutlinedTextField(
            value = title,
            onValueChange = onTitle,
            label = { Text("Exemple : Puzzle 12 pièces") },
            singleLine = true,
            // « OK » sur le clavier le referme.
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PictureStep(image: String, model: String?, onImage: (String) -> Unit, onPhoto: () -> Unit, front: Boolean, onFront: (Boolean) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    WhitePanel {
        StepTitle(2, "Ce que voient les enfants")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            WorkshopArt(image, Modifier.weight(1f).aspectRatio(1.3f).clip(RoundedCornerShape(14.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(if (model == null) "Photographier" else "Reprendre", onPhoto, Modifier.fillMaxWidth())
                SecondaryButton("Autre image", { choosing = true }, Modifier.fillMaxWidth())
            }
        }
        Hint("Le mieux : une photo du modèle à reproduire.")
        SwitchRow("L’enfant se photographie lui-même", "Caméra avant, pour une posture ou un mime.", front, onFront)
    }
    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text("Choisir une image") },
            text = {
                val tiles = listOfNotNull(model?.let { it to "Votre photo" }) + WorkshopImage.entries.map { it.key to it.label }
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CardGrid(tiles, 3, gap = 10.dp) { (key, label), m ->
                        Column(
                            m
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (image == key) ActionSoft else Color.Transparent)
                                .border(3.dp, if (image == key) Blue else Color.Transparent, RoundedCornerShape(12.dp))
                                .clickable {
                                    onImage(key)
                                    choosing = false
                                }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            WorkshopArt(key, Modifier.fillMaxWidth().aspectRatio(1.4f).clip(RoundedCornerShape(8.dp)))
                            Text(label, color = Navy, fontSize = 14.sp, maxLines = 1)
                        }
                    }
                }
            },
            confirmButton = { SecondaryButton("Fermer", { choosing = false }) },
        )
    }
}

/** « ••• » de l'éditeur : supprimer l'atelier, après avoir retapé son nom. */
@Composable
private fun DeleteWorkshopMenu(workshop: Workshop, traces: List<Trace>, vm: AppViewModel) {
    var expanded by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) { Icon(FoteliIcons.More, contentDescription = "Autres actions", tint = Navy) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Supprimer l’atelier", color = Red, fontSize = 17.sp) },
                onClick = {
                    expanded = false
                    deleting = true
                },
            )
        }
    }
    if (!deleting) return
    var confirm by remember { mutableStateOf("") }
    val own = traces.filter { it.workshopId == workshop.id }
    val kids = own.map { it.studentId }.distinct().size
    AlertDialog(
        onDismissRequest = { deleting = false },
        title = { Text("Supprimer « ${workshop.title} » ?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (own.isEmpty()) {
                        "Aucune photo dans cet atelier pour l’instant."
                    } else {
                        "Cela efface aussi ${if (own.size > 1) "ses" else "sa"} ${photos(own.size)} " +
                            "(${plural(kids, "élève")}). Pour garder les photos, archivez plutôt l’atelier."
                    },
                    fontSize = 16.sp,
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = { Text("Pour confirmer, tapez « ${workshop.title} »") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { DangerButton("Supprimer l’atelier", { vm.deleteWorkshop(workshop.id) }, enabled = confirm.trim() == workshop.title) },
        dismissButton = { SecondaryButton("Annuler", { deleting = false }) },
    )
}

// ---------- Étape 3 : les compétences ----------

/**
 * Une seule recherche. Sans mot tapé : les compétences choisies, puis celles des autres ateliers.
 * « Tout le programme » parcourt les domaines.
 */
@Composable
private fun SkillsStep(selected: List<String>, onToggle: (String) -> Unit, others: List<Workshop>, vm: AppViewModel, modifier: Modifier) {
    val ref = vm.referentiel
    val focus = LocalFocusManager.current
    val levels = vm.searchLevels
    var query by remember { mutableStateOf(vm.demoSearch) }
    var typing by remember { mutableStateOf(false) }
    var browsing by remember { mutableStateOf(false) }
    val searching = Referentiel.searchTokens(query).isNotEmpty()

    Column(modifier.card().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Clavier ouvert : le titre et les choix laissent la place aux résultats.
        if (!typing) StepTitle(3, "Ce qu’ils apprennent") { LevelMenu(vm) }
        if (!typing && selected.isNotEmpty()) {
            PanelTitle("${plural(selected.size, "compétence")} ${if (selected.size > 1) "choisies" else "choisie"}")
            if (!searching && !browsing) {
                Column(
                    Modifier
                        .heightIn(max = 200.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    selected.forEach { id ->
                        val c = ref[id]
                        CompetencyRow(AnnotatedString(c?.text ?: id), c, true) { onToggle(id) }
                    }
                }
                HorizontalDivider(color = Line)
            }
        }
        if (browsing) {
            BrowseProgram(selected, onToggle, vm, Modifier.weight(1f)) { browsing = false }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Chercher : kapla, compter, peinture…") },
                    leadingIcon = { Icon(FoteliIcons.Search, contentDescription = null, tint = Muted) },
                    trailingIcon = {
                        if (query.isNotEmpty()) TextButton({ query = "" }) { Text("Effacer") }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { typing = it.isFocused }
                        .semantics { contentDescription = "Chercher une compétence" },
                )
                SecondaryButton("Tout le programme", {
                    focus.clearFocus()
                    query = ""
                    browsing = true
                })
            }
            if (searching) {
                val results = remember(query, levels) { ref.search(query, levels) }
                val terms = remember(query) { Referentiel.highlightTerms(query) }
                if (results.isEmpty()) {
                    Hint("Aucune compétence trouvée${if (levels.size < 3) " pour ${levels.sorted().joinToString(", ")}" else ""}. Essayez un autre mot, ou « Tout le programme ».")
                } else {
                    Hint(plural(results.size, "résultat"))
                    CompetencyList(results, selected, onToggle, terms, Modifier.weight(1f))
                }
            } else {
                // Les compétences des autres ateliers, les plus fréquentes d'abord.
                val used = remember(others, levels) {
                    others.flatMap { it.competencies }.groupingBy { it }.eachCount()
                        .entries.sortedByDescending { it.value }
                        .mapNotNull { ref[it.key] }
                        .filter { it.level in levels }
                }.filter { it.id !in selected }
                if (used.isEmpty()) {
                    Hint("Un mot de la classe suffit. Par exemple :")
                    searchExamples.chunked(4).forEach { line ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            line.forEach { ex -> Chip(ex, false) { query = ex } }
                        }
                    }
                } else {
                    Hint("Déjà utilisées dans vos ateliers")
                    CompetencyList(used, selected, onToggle, emptyList(), Modifier.weight(1f))
                }
            }
        }
    }
}

/** Niveaux cherchés : PS, MS, GS (au moins un). */
@Composable
private fun LevelMenu(vm: AppViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val all = listOf("PS", "MS", "GS")
    val levels = vm.searchLevels
    Box {
        SecondaryButton(all.filter { it in levels }.joinToString(", ") + "  ▾", { expanded = true })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            all.forEach { level ->
                DropdownMenuItem(
                    text = { Text(level, fontSize = 17.sp) },
                    leadingIcon = { Checkbox(checked = level in levels, onCheckedChange = null) },
                    // Le menu reste ouvert : on en coche souvent plusieurs.
                    onClick = { vm.chooseSearchLevels(if (level in levels) levels - level else levels + level) },
                )
            }
        }
    }
}

/** Le programme : domaine, puis sous-domaine, puis compétences. */
@Composable
private fun BrowseProgram(selected: List<String>, onToggle: (String) -> Unit, vm: AppViewModel, modifier: Modifier, onClose: () -> Unit) {
    val ref = vm.referentiel
    var domain by remember { mutableStateOf<String?>(null) }
    var subdomain by remember { mutableStateOf<String?>(null) }
    val d = domain
    val sd = subdomain
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SecondaryButton(if (d == null) "← Recherche" else if (sd == null) "← Domaines" else "← ${domainLabel(d)}", {
            if (sd != null) subdomain = null else if (d != null) domain = null else onClose()
        })
        PanelTitle(
            when {
                d == null -> "Tout le programme"
                sd == null -> ref.domainName(d)
                else -> ref.subdomains(d).firstOrNull { it.first == sd }?.second.orEmpty()
            },
            Modifier.weight(1f),
        )
    }
    if (d != null && sd != null) {
        val list = ref.list(d, sd, vm.searchLevels)
        if (list.isEmpty()) Hint("Rien à ces niveaux ici.")
        CompetencyList(list, selected, onToggle, emptyList(), modifier)
    } else {
        val lines = if (d == null) ref.domains.map { (code, _) -> code to domainLabel(code) } else ref.subdomains(d)
        LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(lines) { (code, name) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Field)
                        .clickable { if (d == null) domain = code else subdomain = code }
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, color = if (d == null) domainColor(code) else Navy, fontWeight = if (d == null) FontWeight.Bold else FontWeight.Normal, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Icon(FoteliIcons.Next, contentDescription = null, tint = Blue, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun CompetencyList(list: List<Competency>, selected: List<String>, onToggle: (String) -> Unit, terms: List<String>, modifier: Modifier) {
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(list, key = { it.id }) { c -> CompetencyRow(highlight(c.text, terms), c, c.id in selected) { onToggle(c.id) } }
    }
}

/** Une compétence à toucher pour l'ajouter ou la retirer. [c] null : elle n'est plus dans le référentiel. */
@Composable
private fun CompetencyRow(text: AnnotatedString, c: Competency?, on: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) ActionSoft else Field)
            .toggleable(on, role = Role.Checkbox) { onToggle() }
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (on) Green else Color.White)
                .border(2.dp, if (on) Green else Edge, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (on) {
                Icon(FoteliIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            } else {
                Text("+", color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        }
        Text(text, color = Navy, fontSize = 15.sp, modifier = Modifier.weight(1f))
        if (c != null) {
            DomainTag(c.domainCode)
            LevelBadge(c.level)
        }
    }
}

/** Met en gras les mots qui commencent par un terme cherché (mot tapé ou synonyme). */
private fun highlight(text: String, terms: List<String>): AnnotatedString {
    if (terms.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        Regex("[\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+").findAll(text).forEach { m ->
            val part = m.value
            val norm = Referentiel.normalize(part)
            if (part.first().isLetterOrDigit() && terms.any { norm.startsWith(it) }) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, background = Color(0xFFFFF1B8))) { append(part) }
            } else {
                append(part)
            }
        }
    }
}
