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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import io.github.ploufty.foteli.data.ImageKeys
import io.github.ploufty.foteli.data.Periods
import io.github.ploufty.foteli.data.Settings
import io.github.ploufty.foteli.data.Student
import io.github.ploufty.foteli.data.StudentLook
import io.github.ploufty.foteli.data.Trace
import kotlinx.coroutines.launch

/** Cadre de l'espace enseignant : barre du haut, onglets, bouton « Mode élève ». */
@Composable
fun TeacherFrame(settings: Settings?, tab: TeacherTab?, vm: AppViewModel, scroll: Boolean = true, content: @Composable () -> Unit) {
    val focus = LocalFocusManager.current
    Column(
        Modifier
            .fillMaxSize()
            .background(Field)
            // Toucher à côté d'un champ referme le clavier.
            .pointerInput(Unit) { detectTapGestures { focus.clearFocus() } },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Navy)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                settings?.className.orEmpty(),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TabButton("Classe", tab == TeacherTab.CLASS) { vm.go(Screen.Teacher(TeacherTab.CLASS)) }
            TabButton("Ateliers", tab == TeacherTab.WORKSHOPS) { vm.go(Screen.Teacher(TeacherTab.WORKSHOPS)) }
            TabButton("Photos", tab == TeacherTab.PHOTOS) { vm.go(Screen.Teacher(TeacherTab.PHOTOS)) }
            TabButton("Réglages", tab == TeacherTab.SETTINGS) { vm.go(Screen.Teacher(TeacherTab.SETTINGS)) }
            Spacer(Modifier.width(8.dp))
            // Mode classe : la première fois, la marche à suivre (Réglages) ; ensuite, lancé en un geste.
            TabButton("?", vm.screen == Screen.Help) { vm.go(Screen.Help) }
            val classMode = LocalClassMode.current
            if (!classMode.active) {
                TabButton("🔒 Mode classe", selected = false) {
                    if (vm.classModeKnown) classMode.start() else vm.go(Screen.Teacher(TeacherTab.SETTINGS))
                }
            } else {
                TabButton("🔓 Quitter le mode classe", selected = false, onClick = classMode.stop)
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Yellow)
                    .clickable { vm.go(Screen.Home) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) { Text("Mode élève", color = Navy, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        }
        if (scroll) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CameraBanner()
                BackupReminder(vm)
                RetentionReminder(vm)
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

/** Sans l'appareil photo, les enfants ne peuvent rien faire : l'enseignant le voit et le règle en un geste. */
@Composable
private fun CameraBanner() {
    val access = LocalCameraAccess.current
    if (access.allowed) return
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Note)
            .border(1.dp, NoteLine, RoundedCornerShape(12.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("L’appareil photo n’est pas autorisé", color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Hint("Sans lui, les enfants ne peuvent pas prendre de photos (l’accueil affiche la lune). Foteli n’utilise l’appareil photo que dans l’appli : les photos ne vont jamais dans la galerie.")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton("Autoriser l’appareil photo", access.request)
            SecondaryButton("Rien ne s’affiche ? Ouvrir les réglages Android", access.openSystemSettings)
        }
    }
}

/** « 1 photo », « 3 photos ». */
internal fun photos(n: Int) = if (n > 1) "$n photos" else "$n photo"

@Composable
private fun TabButton(text: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text,
            color = when {
                selected -> Navy
                enabled -> OnBar
                else -> Color(0xFF8FA9A6)
            },
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
    }
}

@Composable
internal fun Heading(text: String) = Text(text, color = Navy, fontFamily = TitleFont, fontWeight = FontWeight.SemiBold, fontSize = 24.sp)

@Composable
internal fun Hint(text: String) = Text(text, color = Muted, fontSize = 15.sp)

@Composable
internal fun WhitePanel(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

// ---------- Classe ----------

@Composable
fun ClassTab(students: List<Student>, traces: List<Trace>, vm: AppViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading("Élèves (${students.size})")
        Spacer(Modifier.weight(1f))
        PrimaryButton("+ Ajouter un élève", { vm.go(Screen.EditStudent(null)) })
        SecondaryButton("+ Ajouter plusieurs élèves", { vm.go(Screen.BulkAdd) })
    }
    if (students.isEmpty()) {
        Hint("Commencez par « Ajouter plusieurs élèves » : un prénom par ligne, un avatar est attribué automatiquement à chacun.")
    }
    students.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { s ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.dp, Line, RoundedCornerShape(14.dp))
                        .clickable { vm.go(Screen.EditStudent(s.id)) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StudentFace(s, 56.dp)
                    Column(Modifier.weight(1f)) {
                        Text(s.firstName, color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Hint("${when (s.look) { StudentLook.ROBOT -> "avatar"; StudentLook.PHOTO -> "photo"; StudentLook.NAME -> "prénom en grand" }} · ${photos(traces.count { it.studentId == s.id })}")
                    }
                    Text("Modifier", color = Blue, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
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

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SecondaryButton("← Classe", { vm.go(Screen.Teacher(TeacherTab.CLASS)) })
        Heading(if (student == null) "Ajouter un élève" else "Modifier ${student.firstName}")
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
            ((0 until Robots.COUNT) + vm.customRobots).chunked(8).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    line.forEach { i ->
                        val available = i in free
                        Box(
                            Modifier
                                .weight(1f)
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
                }
            }
        } else if (name.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Hint("Aperçu :")
                StudentFace(Student(firstName = name.trim(), look = StudentLook.NAME, robot = 0), 120.dp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(
                "Enregistrer",
                { vm.saveStudent(student?.id, name, look, robot, photo) },
                enabled = name.isNotBlank() && (look != StudentLook.PHOTO || photo != null),
            )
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
                        (if (inWorkshops > 0) " (dans $inWorkshops atelier${if (inWorkshops > 1) "s" else ""})" else "") +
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
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SecondaryButton("← Classe", { vm.go(Screen.Teacher(TeacherTab.CLASS)) })
        Heading("Ajouter plusieurs élèves")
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
        PrimaryButton(if (count > 1) "Ajouter ces $count élèves" else "Ajouter", { vm.addStudents(text) }, enabled = count > 0)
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
        Text("Nom de la classe", color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Hint("En-tête des extractions de photos et nom des sauvegardes.")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = className, onValueChange = { className = it }, singleLine = true, modifier = Modifier.width(420.dp))
            SecondaryButton("Enregistrer", { vm.renameClass(className) })
        }
    }
    WhitePanel {
        val auto = settings?.period ?: 0
        Text("Période en cours : P${Periods.current(auto)}", color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Hint("Chaque photo est rangée dans une période (P1 à P5). En automatique, Foteli la déduit du mois ; choisissez-la si vos vacances tombent autrement.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Automatique", auto == 0) { vm.setPeriod(0) }
            Periods.ALL.forEach { p -> Chip("P$p", auto == p) { vm.setPeriod(p) } }
        }
    }
    WhitePanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Mode libre (Souvenirs)", color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp)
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
                Text("Fermeture automatique de l’espace enseignant", color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Hint("Retour au mode élève après 5 minutes sans action.")
            }
            Switch(checked = settings?.autoCloseTeacher != false, onCheckedChange = { vm.setAutoClose(it) })
        }
    }

    var word by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    DangerZone {
        Text(
            "Tout effacer supprime toute la classe : ${students.size} élève${if (students.size > 1) "s" else ""}, " +
                "$workshopCount atelier${if (workshopCount > 1) "s" else ""} et ${photos(traces.size)}, " +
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
        Text("Avatars", color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Hint("${Robots.COUNT} avatars intégrés + ${vm.customRobots.size} ajouté${if (vm.customRobots.size > 1) "s" else ""}. Conseil : images carrées en PNG, fond transparent, un avatar par image.")
        PrimaryButton("+ Ajouter des avatars (images de la tablette)", {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        })
        val used = students.filter { it.look == StudentLook.ROBOT }.map { it.robot }.toSet()
        vm.customRobots.chunked(8).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                line.forEach { id ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        RobotAvatar(id, Modifier.fillMaxWidth().aspectRatio(1f))
                        if (id in used) {
                            Hint("donné")
                        } else {
                            SecondaryButton("Retirer", { vm.deleteRobot(id) })
                        }
                    }
                }
                repeat(8 - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
