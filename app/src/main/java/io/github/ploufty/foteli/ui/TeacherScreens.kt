package io.github.ploufty.foteli.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ploufty.foteli.data.ImageKeys
import io.github.ploufty.foteli.data.Periods
import io.github.ploufty.foteli.data.Settings
import io.github.ploufty.foteli.data.Student
import io.github.ploufty.foteli.data.StudentLook
import io.github.ploufty.foteli.data.Trace
import kotlinx.coroutines.launch

/** Cadre de l'espace enseignant : trois onglets, Réglages et Aide en retrait, et « Donner aux enfants ». */
@Composable
fun TeacherFrame(tab: TeacherTab?, vm: AppViewModel, scroll: Boolean = true, content: @Composable () -> Unit) {
    val focus = LocalFocusManager.current
    Column(
        Modifier
            .fillMaxSize()
            .background(Field)
            // Toucher à côté d'un champ referme le clavier.
            .pointerInput(Unit) { detectTapGestures { focus.clearFocus() } },
    ) {
        TeacherBar(tab, vm)
        if (scroll) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(vm.scrollOf(vm.screen) ?: rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CameraBanner()
                // Rappels sur l'onglet d'arrivée seulement : ailleurs, ils repoussaient le contenu.
                if (vm.screen == Screen.Teacher(TeacherTab.CLASS)) RetentionReminder(vm)
                content()
            }
        } else {
            // L'écran gère lui-même ses zones qui défilent (éditeur d'atelier en deux colonnes).
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CameraBanner()
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            }
        }
    }
}

@Composable
private fun TeacherBar(tab: TeacherTab?, vm: AppViewModel) {
    // Sur un écran étroit, les onglets gardent leur nom et perdent leur icône.
    val wide = LocalConfiguration.current.screenWidthDp >= 900
    val classMode = LocalClassMode.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Navy)
            .padding(horizontal = if (wide) 24.dp else 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TabButton("Élèves", FoteliIcons.Students.takeIf { wide }, tab == TeacherTab.CLASS) { vm.leave(Screen.Teacher(TeacherTab.CLASS)) }
        TabButton("Ateliers", FoteliIcons.Workshops.takeIf { wide }, tab == TeacherTab.WORKSHOPS) { vm.leave(Screen.Teacher(TeacherTab.WORKSHOPS)) }
        TabButton("Photos", FoteliIcons.Camera.takeIf { wide }, tab == TeacherTab.PHOTOS) { vm.leave(Screen.Teacher(TeacherTab.PHOTOS)) }
        Spacer(Modifier.weight(1f))
        if (classMode.active) SmallTab("Déverrouiller", FoteliIcons.Unlock, selected = false, onClick = classMode.stop)
        SmallTab("Réglages", FoteliIcons.Settings, tab == TeacherTab.SETTINGS) { vm.leave(Screen.Teacher(TeacherTab.SETTINGS)) }
        SmallTab("Aide", FoteliIcons.Help, vm.screen == Screen.Help) { vm.leave(Screen.Help) }
        GiveButton(vm)
    }
}

/** Un seul geste pour confier la tablette : accueil des élèves, tablette verrouillée (mode classe) sauf refus de l'enseignant. */
@Composable
private fun GiveButton(vm: AppViewModel) {
    val classMode = LocalClassMode.current
    var asking by remember { mutableStateOf(false) }
    fun give() {
        when {
            classMode.active || !vm.lockOnGive -> vm.leave(Screen.Home)
            vm.classModeKnown -> classMode.start()
            else -> asking = true
        }
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Yellow)
            .clickable { give() }
            .heightIn(min = 52.dp)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (vm.lockOnGive || classMode.active) Icon(FoteliIcons.Lock, contentDescription = null, tint = Navy)
        Text("Donner aux enfants", color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
    }
    if (asking) {
        // Une seule fois : ensuite, le choix se change dans Réglages › Mode classe.
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text("Verrouiller aussi la tablette ?") },
            text = {
                Text(
                    "Verrouillée, la tablette empêche les enfants de sortir de Foteli. Android demande une confirmation. " +
                        "Avant la première fois, un petit réglage est à faire : il est expliqué dans Réglages › Mode classe.",
                    fontSize = 16.sp,
                )
            },
            confirmButton = {
                PrimaryButton("Verrouiller et donner", {
                    asking = false
                    classMode.start()
                })
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("Voir le réglage", {
                        asking = false
                        vm.leave(Screen.Teacher(TeacherTab.SETTINGS))
                    })
                    SecondaryButton("Donner sans verrouiller", {
                        asking = false
                        vm.chooseLockOnGive(false)
                        vm.leave(Screen.Home)
                    })
                }
            },
        )
    }
}

/** Sans l'appareil photo, les enfants ne peuvent rien faire : l'enseignant le voit et le règle en un geste. */
@Composable
private fun CameraBanner() {
    val access = LocalCameraAccess.current
    if (access.allowed) return
    NoteBanner {
        PanelTitle("L’appareil photo n’est pas autorisé")
        Hint("Sans lui, les enfants ne peuvent pas prendre de photos (l’accueil affiche la lune). Foteli n’utilise l’appareil photo que dans l’appli : les photos ne vont jamais dans la galerie.")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton("Autoriser l’appareil photo", access.request)
            SecondaryButton("Rien ne s’affiche ? Ouvrir les réglages Android", access.openSystemSettings)
        }
    }
}

/** « 1 élève », « 3 élèves ». */
internal fun plural(n: Int, word: String) = if (n > 1) "$n ${word}s" else "$n $word"

internal fun photos(n: Int) = plural(n, "photo")

/** Bandeau jaune : un conseil ou un rappel à l'enseignant. */
@Composable
internal fun NoteBanner(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Note)
            .border(1.dp, NoteLine, RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun TabButton(text: String, icon: ImageVector?, selected: Boolean, onClick: () -> Unit) {
    val color = if (selected) Navy else OnBar
    Row(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .drawBehind {
                val line = 4.dp.toPx()
                if (selected) drawRect(Blue, Offset(0f, size.height - line), Size(size.width, line))
            }
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = if (icon != null) 20.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = color)
        Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
    }
}

/** Bouton en retrait de la barre : petite icône et son nom dessous. */
@Composable
private fun SmallTab(text: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val color = if (selected) Navy else OnBar
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .heightIn(min = 52.dp)
            .widthIn(min = 60.dp)
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(text, color = color, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
internal fun Heading(text: String) = Text(text, color = Navy, fontFamily = TitleFont, fontWeight = FontWeight.SemiBold, fontSize = 24.sp)

@Composable
internal fun Hint(text: String) = Text(text, color = Muted, fontSize = 15.sp)

@Composable
internal fun PanelTitle(text: String, modifier: Modifier = Modifier) = Text(text, color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = modifier)

/** Titre d'un écran ouvert depuis un onglet : retour à gauche, action principale à droite ([trailing]). */
@Composable
internal fun BackTitle(back: String, title: String, onBack: () -> Unit, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SecondaryButton("← $back", onBack)
        Heading(title)
        trailing()
    }
}

/** Encadré blanc de l'espace enseignant. */
internal fun Modifier.card() = this
    .clip(RoundedCornerShape(14.dp))
    .background(Color.White)
    .border(1.dp, Line, RoundedCornerShape(14.dp))

/** Grille de [columns] colonnes égales ; la dernière ligne garde la même largeur de case. */
@Composable
internal fun <T> CardGrid(items: List<T>, columns: Int, gap: Dp = 12.dp, cell: @Composable (T, Modifier) -> Unit) {
    items.chunked(columns).forEach { line ->
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            line.forEach { cell(it, Modifier.weight(1f)) }
            repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
internal fun WhitePanel(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .card()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

// ---------- Élèves ----------

@Composable
fun ClassTab(students: List<Student>, traces: List<Trace>, vm: AppViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading("Mes élèves (${students.size})")
        Box(Modifier.weight(1f)) {
            if (students.isNotEmpty()) Hint("Touchez un élève pour voir ses photos ou changer son image")
        }
        PrimaryButton("+ Ajouter des élèves", { vm.go(Screen.BulkAdd) })
    }
    BackupReminder(vm)
    if (students.isEmpty()) {
        Hint("Commencez par « Ajouter des élèves » : un prénom par ligne, un avatar est attribué automatiquement à chacun.")
    }
    CardGrid(students, if (LocalConfiguration.current.screenWidthDp >= 1000) 4 else 3) { s, m ->
        Row(
            modifier = m
                .card()
                .clickable { vm.go(Screen.EditStudent(s.id)) }
                .heightIn(min = 112.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StudentFace(s, 76.dp)
            Column(Modifier.weight(1f)) {
                Text(s.firstName, color = Navy, fontFamily = TitleFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val n = traces.count { it.studentId == s.id }
                Hint(if (n == 0) "aucune photo" else photos(n))
            }
            Icon(FoteliIcons.Next, contentDescription = null, tint = Blue, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun EditStudentScreen(student: Student?, traces: List<Trace>, vm: AppViewModel) {
    val initialRobot = remember(student) { student?.robot ?: vm.freeRobots().firstOrNull() ?: 0 }
    var name by remember(student) { mutableStateOf(student?.firstName.orEmpty()) }
    var look by remember(student) { mutableStateOf(student?.look ?: StudentLook.ROBOT) }
    var robot by remember(student) { mutableIntStateOf(initialRobot) }
    val free = remember(student) { vm.freeRobots(exceptStudentId = student?.id).toSet() }
    val focus = LocalFocusManager.current
    var photo by remember(student) { mutableStateOf(student?.photo) }
    val context = LocalContext.current
    // Photo importée de la tablette (sélecteur Android, aucune autorisation) : recadrée et copiée dans Foteli.
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val target = vm.photos.newPending()
            if (saveFaceImage({ context.contentResolver.openInputStream(uri) }, target)) photo = ImageKeys.PENDING + target.name
        }
    }

    BackTitle("Élèves", if (student == null) "Ajouter un élève" else "Modifier ${student.firstName}", { vm.go(Screen.Teacher(TeacherTab.CLASS)) }) {
        Spacer(Modifier.weight(1f))
        val own = traces.count { it.studentId == student?.id }
        if (student != null && own > 0) SecondaryButton("Voir ${if (own > 1) "ses" else "sa"} ${photos(own)}", { vm.go(Screen.StudentPhotos(student.id)) })
        // En haut : visible sans faire défiler tous les avatars.
        PrimaryButton(
            "Enregistrer",
            { vm.saveStudent(student?.id, name, look, robot, photo) },
            enabled = name.isNotBlank() && (look != StudentLook.PHOTO || photo != null),
        )
    }
    WhitePanel {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Prénom") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            modifier = Modifier.width(420.dp),
        )
        Text("Sur l’accueil, l’élève est représenté par", color = Navy, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Un avatar", look == StudentLook.ROBOT) { look = StudentLook.ROBOT }
            Chip("Sa photo", look == StudentLook.PHOTO) { look = StudentLook.PHOTO }
            Chip("Son prénom en grand", look == StudentLook.NAME) { look = StudentLook.NAME }
        }
        if (look == StudentLook.PHOTO) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val p = photo
                if (p != null) {
                    StudentFace(Student(firstName = name, look = StudentLook.PHOTO, robot = 0, photo = p), 120.dp)
                } else {
                    Hint("Pas encore de photo.")
                }
                SecondaryButton("📷 Prendre la photo", {
                    vm.openTeacherCamera { file ->
                        val target = vm.photos.newPending()
                        if (saveFaceImage({ file.inputStream() }, target)) photo = ImageKeys.PENDING + target.name
                        file.delete()
                    }
                })
                SecondaryButton("🖼 Importer une photo", {
                    importer.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                })
            }
            Hint("Facultatif : privilégiez un avatar, un visage est une donnée plus sensible. La photo est recadrée, rangée dans Foteli (jamais dans la galerie) et incluse dans la sauvegarde chiffrée.")
        }
        if (look == StudentLook.ROBOT) {
            Text("Choisir un avatar (ceux déjà donnés sont grisés)", color = Navy, fontWeight = FontWeight.Bold)
            CardGrid((0 until Robots.COUNT) + vm.customRobots, 8, gap = 8.dp) { i, m ->
                val available = i in free
                Box(
                    m
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (robot == i) ActionSoft else Field)
                        .border(2.dp, if (robot == i) Blue else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable(enabled = available) { robot = i }
                        .padding(4.dp),
                ) {
                    RobotAvatar(i, Modifier.fillMaxSize().alpha(if (available) 1f else 0.2f))
                }
            }
        } else if (look == StudentLook.NAME && name.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Hint("Aperçu :")
                StudentFace(Student(firstName = name.trim(), look = StudentLook.NAME, robot = 0), 120.dp)
            }
        }
    }
    if (student != null) {
        var confirm by remember(student) { mutableStateOf("") }
        val own = traces.filter { it.studentId == student.id }
        val inWorkshops = own.mapNotNull { it.workshopId }.distinct().size
        DangerZone {
            Text(
                if (own.isEmpty()) {
                    "Supprimer ${student.firstName} : aucune photo de cet élève pour l’instant. C’est définitif."
                } else {
                    "Supprimer ${student.firstName} efface aussi ${if (own.size > 1) "ses" else "sa"} ${photos(own.size)}" +
                        (if (inWorkshops > 0) " (dans ${plural(inWorkshops, "atelier")})" else "") +
                        ". C’est définitif."
                },
                color = Navy,
                fontSize = 16.sp,
            )
            OutlinedTextField(
                value = confirm,
                onValueChange = { confirm = it },
                label = { Text("Pour confirmer, tapez le prénom « ${student.firstName} »") },
                singleLine = true,
                modifier = Modifier.width(480.dp),
            )
            DangerButton("Supprimer ${student.firstName}", { vm.deleteStudent(student.id) }, enabled = confirm.trim() == student.firstName)
        }
    }
}

@Composable
fun BulkAddScreen(vm: AppViewModel) {
    var text by remember { mutableStateOf("") }
    val count = text.lines().count { it.isNotBlank() }
    BackTitle("Élèves", "Ajouter des élèves", { vm.go(Screen.Teacher(TeacherTab.CLASS)) }) {
        Spacer(Modifier.weight(1f))
        SecondaryButton("Un seul élève, avec son image", { vm.go(Screen.EditStudent(null)) })
    }
    WhitePanel {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Un prénom par ligne") },
            modifier = Modifier
                .width(420.dp)
                .height(260.dp),
        )
        Hint("Chaque élève reçoit automatiquement un avatar différent. Vous pourrez ensuite le changer ou choisir le prénom en grand.")
        PrimaryButton(if (count > 1) "Ajouter ces $count élèves" else "Ajouter cet élève", { vm.addStudents(text) }, enabled = count > 0)
    }
}

// ---------- Réglages ----------

@Composable
fun SettingsTab(settings: Settings?, students: List<Student>, workshopCount: Int, traces: List<Trace>, vm: AppViewModel) {
    val scope = rememberCoroutineScope()
    var className by remember { mutableStateOf(settings?.className.orEmpty()) }
    LaunchedEffect(settings?.className) { className = settings?.className.orEmpty() }

    Heading("Réglages")
    BackupPanel(vm)
    PrivacyPanel(vm)
    ClassModePanel(vm)
    RobotsPanel(students, vm)
    WhitePanel {
        PanelTitle("Nom de la classe")
        Hint("En-tête des extractions de photos et nom des sauvegardes.")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = className, onValueChange = { className = it }, singleLine = true, modifier = Modifier.width(420.dp))
            SecondaryButton("Enregistrer", { vm.renameClass(className) })
        }
    }
    WhitePanel {
        val auto = settings?.period ?: 0
        PanelTitle("Période en cours : P${Periods.current(auto)}")
        Hint("Chaque photo est rangée dans une période (P1 à P5). En automatique, Foteli la déduit du mois ; choisissez-la si vos vacances tombent autrement.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Automatique", auto == 0) { vm.setPeriod(0) }
            Periods.ALL.forEach { p -> Chip("P$p", auto == p) { vm.setPeriod(p) } }
        }
    }
    WhitePanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                PanelTitle("Mode libre (Souvenirs)")
                Hint("Ajoute une carte « Photo libre » pour les enfants : ils photographient ce qu’ils veulent, sans compétence. Pensez à le désactiver pendant les séances d’ateliers.")
                Hint("Souvenirs déjà pris : ${photos(traces.count { it.workshopId == null })}.")
            }
            Switch(checked = settings?.freeMode == true, onCheckedChange = { vm.setFreeMode(it) })
        }
        if (settings?.freeMode == true) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Hint("Caméra :")
                Chip("Arrière", settings?.freeModeFrontCamera != true) { vm.setFreeModeFrontCamera(false) }
                Chip("Avant", settings?.freeModeFrontCamera == true) { vm.setFreeModeFrontCamera(true) }
            }
        }
    }
    WhitePanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                PanelTitle("Fermeture automatique de l’espace enseignant")
                Hint("Retour à l’accueil des élèves après 5 minutes sans action.")
            }
            Switch(checked = settings?.autoCloseTeacher != false, onCheckedChange = { vm.setAutoClose(it) })
        }
    }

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

/** Robots de la classe : les 32 intégrés, plus ceux que l'enseignant ajoute depuis les images de la tablette. */
@Composable
private fun RobotsPanel(students: List<Student>, vm: AppViewModel) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(50)) { vm.importRobots(it) }
    WhitePanel {
        PanelTitle("Avatars")
        Hint("${Robots.COUNT} avatars intégrés + ${vm.customRobots.size} ajouté${if (vm.customRobots.size > 1) "s" else ""}. Conseil : images carrées en PNG, fond transparent, un avatar par image.")
        PrimaryButton("+ Ajouter des avatars (images de la tablette)", {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        })
        val used = students.filter { it.look == StudentLook.ROBOT }.map { it.robot }.toSet()
        CardGrid(vm.customRobots, 8, gap = 8.dp) { id, m ->
            Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
                RobotAvatar(id, Modifier.fillMaxWidth().aspectRatio(1f))
                if (id in used) Hint("donné") else SecondaryButton("Retirer", { vm.deleteRobot(id) })
            }
        }
    }
}
