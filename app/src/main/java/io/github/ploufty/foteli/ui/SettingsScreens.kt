package io.github.ploufty.foteli.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ploufty.foteli.data.Periods
import io.github.ploufty.foteli.data.Settings
import io.github.ploufty.foteli.data.Student
import io.github.ploufty.foteli.data.StudentLook
import io.github.ploufty.foteli.data.Trace
import kotlinx.coroutines.launch

/** Rubriques des Réglages, dans l'ordre du sommaire. « Tout effacer » est à part, en bas. */
enum class SettingsSection(val label: String, val icon: ImageVector) {
    BACKUP("Sauvegarde", FoteliIcons.Save),
    CLASSROOM("Pendant la classe", FoteliIcons.Lock),
    CLASS("Ma classe", FoteliIcons.Students),
    ROBOTS("Avatars", FoteliIcons.Robot),
    PRIVACY("Confidentialité", FoteliIcons.Shield),
    ERASE("Tout effacer", FoteliIcons.Trash),
}

/** Réglages : sommaire à gauche avec l'état de chaque rubrique, rubrique choisie à droite. Petit écran : l'un puis l'autre. */
@Composable
fun SettingsTab(settings: Settings?, students: List<Student>, workshopCount: Int, traces: List<Trace>, vm: AppViewModel) {
    val status: (SettingsSection) -> String = { s ->
        when (s) {
            SettingsSection.BACKUP -> if (vm.lastBackup == 0L) "jamais faite" else since(vm.lastBackup)
            SettingsSection.CLASSROOM -> if (vm.lockOnGive) "verrouillage activé" else "sans verrouillage"
            SettingsSection.CLASS -> listOf(settings?.className.orEmpty(), "période ${Periods.current(settings?.period ?: 0)}").filter { it.isNotBlank() }.joinToString(", ")
            SettingsSection.ROBOTS -> "${Robots.COUNT} fournis" + if (vm.customRobots.isEmpty()) "" else " + ${vm.customRobots.size}"
            SettingsSection.PRIVACY -> oldPhotos(traces).let { if (it > 0) "${photos(it)} à effacer" else "rien à effacer" }
            SettingsSection.ERASE -> ""
        }
    }
    val menu: @Composable (SettingsSection?) -> Unit = { current ->
        SettingsSection.entries.forEach { s ->
            val late = (s == SettingsSection.BACKUP && backupLate(vm.lastBackup)) || (s == SettingsSection.PRIVACY && oldPhotos(traces) > 0)
            SectionButton(s, status(s), late, s == current) { vm.openSettings(s) }
        }
    }
    val page: @Composable (SettingsSection) -> Unit = { s ->
        // Une nouvelle rubrique s'ouvre toujours en haut.
        key(s) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                if (s == SettingsSection.ERASE) {
                    EraseClass(students, workshopCount, traces, vm)
                } else {
                    WhitePanel {
                        Heading(s.label)
                        when (s) {
                            SettingsSection.BACKUP -> BackupSettings(vm)
                            SettingsSection.CLASSROOM -> ClassroomSettings(settings, traces, vm)
                            SettingsSection.CLASS -> ClassSettings(settings, vm)
                            SettingsSection.ROBOTS -> RobotSettings(students, vm)
                            SettingsSection.PRIVACY -> PrivacySettings(vm)
                            SettingsSection.ERASE -> Unit
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val chosen = vm.settingsSection
        if (maxWidth >= 700.dp) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                Column(
                    Modifier
                        .width(290.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) { menu(chosen ?: SettingsSection.BACKUP) }
                Column(Modifier.weight(1f)) { page(chosen ?: SettingsSection.BACKUP) }
            }
        } else if (chosen == null) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Heading("Réglages")
                menu(null)
            }
        } else {
            BackHandler { vm.openSettings(null) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("← Réglages", { vm.openSettings(null) })
                page(chosen)
            }
        }
    }
}

@Composable
private fun SectionButton(section: SettingsSection, status: String, late: Boolean, selected: Boolean, onClick: () -> Unit) {
    val danger = section == SettingsSection.ERASE
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = if (danger) 16.dp else 0.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (!selected) Color.Transparent else if (danger) RedSoft else ActionSoft)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .heightIn(min = if (danger) 56.dp else 68.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(section.icon, contentDescription = null, tint = if (danger) Red else Blue)
        Column {
            Text(section.label, color = if (danger) Red else Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            if (status.isNotEmpty()) Text(status, color = if (late) LateInk else Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Un réglage oui / non : ce qu'il fait, et son interrupteur. */
@Composable
internal fun SwitchRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    HorizontalDivider(color = Line)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(Modifier.weight(1f)) {
            PanelTitle(title)
            Hint(detail)
        }
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.semantics { contentDescription = title })
    }
}

@Composable
private fun ClassroomSettings(settings: Settings?, traces: List<Trace>, vm: AppViewModel) {
    LockSettings(vm)
    SwitchRow("Garder l’écran allumé", "Quand la tablette est verrouillée. Pensez à la brancher pour une longue séance.", vm.keepScreenOn) { vm.chooseKeepScreenOn(it) }
    SwitchRow(
        "Photo libre",
        "Un bouton violet pour photographier ce qu’ils veulent, sans compétence. Souvenirs déjà pris : ${photos(traces.count { it.workshopId == null })}.",
        settings?.freeMode == true,
    ) { vm.setFreeMode(it) }
    if (settings?.freeMode == true) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Hint("Caméra de la photo libre :")
            Chip("Arrière", !settings.freeModeFrontCamera) { vm.setFreeModeFrontCamera(false) }
            Chip("Avant", settings.freeModeFrontCamera) { vm.setFreeModeFrontCamera(true) }
        }
    }
    SwitchRow("Fermer mon espace tout seul", "Retour à l’accueil des élèves après 5 minutes sans action.", settings?.autoCloseTeacher != false) { vm.setAutoClose(it) }
}

@Composable
private fun ClassSettings(settings: Settings?, vm: AppViewModel) {
    var className by remember { mutableStateOf(settings?.className.orEmpty()) }
    LaunchedEffect(settings?.className) { className = settings?.className.orEmpty() }
    PanelTitle("Nom de la classe")
    Hint("Il sert à nommer vos sauvegardes.")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(value = className, onValueChange = { className = it }, singleLine = true, modifier = Modifier.weight(1f).semantics { contentDescription = "Nom de la classe" })
        PrimaryButton("Enregistrer", { vm.renameClass(className) }, enabled = className.trim() != settings?.className.orEmpty())
    }
    HorizontalDivider(color = Line)
    val auto = settings?.period ?: 0
    PanelTitle("Période en cours : P${Periods.current(auto)}")
    Hint("Chaque photo est rangée dans une période. En automatique, Foteli la déduit du mois ; choisissez-la si vos vacances tombent autrement.")
    (listOf(0) + Periods.ALL).chunked(6).forEach { line ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            line.forEach { p -> Chip(if (p == 0) "Automatique" else "P$p", auto == p) { vm.setPeriod(p) } }
        }
    }
}

/** Avatars de la classe : ceux fournis, plus ceux que l'enseignant ajoute depuis les images de la tablette. */
@Composable
private fun RobotSettings(students: List<Student>, vm: AppViewModel) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(50)) { vm.importRobots(it) }
    Hint("${Robots.COUNT} avatars sont fournis. Vous pouvez ajouter les vôtres : images PNG carrées, fond transparent, un avatar par image.")
    PrimaryButton("+ Ajouter des avatars", {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    })
    val used = students.filter { it.look == StudentLook.ROBOT }.map { it.robot }.toSet()
    CardGrid(vm.customRobots, 6, gap = 8.dp) { id, m ->
        Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
            RobotAvatar(id, Modifier.fillMaxWidth().aspectRatio(1f))
            if (id in used) Hint("donné") else SecondaryButton("Retirer", { vm.deleteRobot(id) })
        }
    }
}

@Composable
private fun EraseClass(students: List<Student>, workshopCount: Int, traces: List<Trace>, vm: AppViewModel) {
    val scope = rememberCoroutineScope()
    var word by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    DangerZone {
        Text(
            "Tout effacer supprime toute la classe : ${plural(students.size, "élève")}, " +
                "${plural(workshopCount, "atelier")} et ${photos(traces.size)}, " +
                "avec les avatars ajoutés et le nom de la classe. Le code PIN et les réglages sont conservés. Rien ne pourra être récupéré sans sauvegarde.",
            color = Navy,
            fontSize = 16.sp,
        )
        Text(
            "Vos fichiers de sauvegarde ne sont pas effacés : ils contiennent les photos des élèves. Supprimez vous-même ceux qui ne servent plus.",
            color = Navy,
            fontSize = 16.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = word, onValueChange = { word = it }, label = { Text("Tapez EFFACER") }, singleLine = true, modifier = Modifier.width(240.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter(Char::isDigit).take(4) },
                label = { Text("Code PIN") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.width(180.dp),
            )
        }
        if (error != null) Text(error!!, color = Red, fontWeight = FontWeight.Bold)
        DangerButton("Tout effacer", {
            scope.launch {
                if (vm.checkPin(pin)) {
                    word = ""
                    pin = ""
                    error = null
                    vm.wipeClass()
                } else {
                    error = "Code PIN incorrect."
                }
            }
        }, enabled = word.trim() == "EFFACER" && pin.length == 4)
    }
}
