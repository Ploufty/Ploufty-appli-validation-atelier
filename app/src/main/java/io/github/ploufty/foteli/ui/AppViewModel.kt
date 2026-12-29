package io.github.ploufty.foteli.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import io.github.ploufty.foteli.data.Backup
import io.github.ploufty.foteli.data.BackupContent
import io.github.ploufty.foteli.data.BackupCrypto
import io.github.ploufty.foteli.data.FoteliDatabase
import io.github.ploufty.foteli.data.ImageKeys
import io.github.ploufty.foteli.data.Periods
import io.github.ploufty.foteli.data.PhotoQuality
import io.github.ploufty.foteli.data.PhotoStore
import io.github.ploufty.foteli.data.Referentiel
import io.github.ploufty.foteli.data.Settings
import io.github.ploufty.foteli.data.Student
import io.github.ploufty.foteli.data.StudentLook
import io.github.ploufty.foteli.data.Trace
import io.github.ploufty.foteli.data.Workshop
import io.github.ploufty.foteli.security.BackupPassword
import io.github.ploufty.foteli.security.PinRules
import io.github.ploufty.foteli.security.RescueCode
import io.github.ploufty.foteli.security.Secrets
import java.io.File
import java.io.FileOutputStream
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Écrans de l'appli (parcours : docs/v0/parcours.md). */
sealed interface Screen {
    data object Loading : Screen

    // Premier lancement, et changement de PIN après « Code oublié ? » (reset = true)
    data object Welcome : Screen
    data class ChoosePin(val reset: Boolean, val error: String? = null) : Screen
    data class ConfirmPin(val first: String, val reset: Boolean) : Screen
    data class ShowRescue(val code: String, val reset: Boolean) : Screen
    data object ClassName : Screen

    /** Écrans touchés par les enfants. */
    sealed interface InChildSpace : Screen

    /** Écrans de l'espace enseignant : appareil photo demandé ici, fermeture automatique après 5 min. */
    sealed interface InTeacherSpace : Screen

    // Espace élève
    data object Home : InChildSpace
    /** L'enfant a touché son robot : il choisit son atelier (mode B). */
    data class ChooseWorkshop(val studentId: Long) : InChildSpace
    /** Appareil photo pour l'atelier choisi (workshopId = null : photo libre, rangée dans Souvenirs). */
    data class Camera(val studentId: Long, val workshopId: Long?) : InChildSpace
    /** Photo prise, pas encore validée : ✅ l'enregistre, ↻ l'efface. [issue] : photo sombre ou floue, ↻ mis en avant. */
    data class Review(val studentId: Long, val workshopId: Long?, val file: String, val issue: PhotoQuality.Issue? = null) : InChildSpace
    /** Coche de réussite, puis retour à l'accueil. */
    data class Bravo(val studentId: Long) : InChildSpace

    // Accès enseignant
    data object PinEntry : Screen
    data object RescueEntry : Screen

    // Espace enseignant
    data class Teacher(val tab: TeacherTab = TeacherTab.CLASS) : InTeacherSpace
    data class EditStudent(val studentId: Long?) : InTeacherSpace
    data object BulkAdd : InTeacherSpace
    data class EditWorkshop(val workshopId: Long?) : InTeacherSpace
    /** Qui est passé à cet atelier (workshopId = null : Souvenirs). */
    data class WorkshopPhotos(val workshopId: Long?) : InTeacherSpace
    data class StudentPhotos(val studentId: Long) : InTeacherSpace
    /** Une photo en grand ; [back] : l'écran d'où l'on vient. */
    data class PhotoView(val traceId: Long, val back: Screen) : InTeacherSpace
    /** Restaurer une sauvegarde choisie par l'enseignant ([firstLaunch] : depuis l'écran de bienvenue). */
    data class Restore(val uri: String, val firstLaunch: Boolean) : Screen
    /** Wiki de l'enseignant (docs/wiki.md), bouton « Aide ». */
    data object Help : InTeacherSpace
}

enum class TeacherTab { CLASS, WORKSHOPS, PHOTOS, SETTINGS }

/** Onglet Photos : tableau de suivi, par atelier, ou par élève. */
enum class PhotosView(val label: String) { BOARD("Tableau"), WORKSHOP("Par atelier"), STUDENT("Par élève") }

/** Appareil photo de l'enseignant (photo du modèle), affiché par-dessus l'écran en cours. */
class TeacherCameraRequest(val front: Boolean, val onPhoto: (File) -> Unit)

/** Au-delà, les cartes deviennent trop petites pour les enfants (docs/v0/verification.md E4). */
const val MAX_COMFORTABLE_CARDS = 6

private const val CHILD_IDLE_MS = 60_000L
private const val TEACHER_IDLE_MS = 5 * 60_000L

/**
 * Côté enfants, un écran qui vient d'apparaître ne répond pas tout de suite : le deuxième coup d'un
 * double appui ne choisit pas un atelier, ne prend pas une photo et ne la valide pas par erreur.
 */
private const val CHILD_TAP_GUARD_MS = 700L

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val db = FoteliDatabase.get(app)
    private val dao = db.dao()
    val photos = PhotoStore(app.filesDir)
    private val collator = Collator.getInstance(Locale.FRENCH)

    var screen by mutableStateOf<Screen>(Screen.Loading)
        private set

    val settings: StateFlow<Settings?> =
        dao.settings().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val students: StateFlow<List<Student>> =
        dao.students()
            .map { list -> list.sortedWith(compareBy(collator) { it.firstName }) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Ateliers (archivés compris), sans les modèles. */
    val workshops: StateFlow<List<Workshop>> =
        dao.workshops().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Modèles d'ateliers : jamais montrés aux enfants. */
    val templates: StateFlow<List<Workshop>> =
        dao.templates().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val traces: StateFlow<List<Trace>> =
        dao.traces().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val referentiel: Referentiel by lazy { Referentiel.get(app) }

    var teacherCamera by mutableStateOf<TeacherCameraRequest?>(null)
        private set

    private var lastInteraction = System.currentTimeMillis()

    // Réglage de confort de l'enseignant (aucune donnée d'élève) : niveaux retenus pour chercher les compétences.
    private val prefs = app.getSharedPreferences("foteli-preferences", Context.MODE_PRIVATE)
    var searchLevels by mutableStateOf(prefs.getStringSet("niveaux", null)?.toSet() ?: setOf("PS", "MS", "GS"))
        private set

    /** Mode classe : écran allumé (décision T2, activé par défaut) et marche à suivre déjà lue. */
    var keepScreenOn by mutableStateOf(prefs.getBoolean("ecran_allume", true))
        private set
    var classModeKnown by mutableStateOf(prefs.getBoolean("mode_classe_explique", false))
        private set

    fun chooseKeepScreenOn(on: Boolean) {
        keepScreenOn = on
        prefs.edit().putBoolean("ecran_allume", on).apply()
    }

    /** « Donner aux enfants » verrouille aussi la tablette (mode classe). */
    var lockOnGive by mutableStateOf(prefs.getBoolean("verrouiller_en_donnant", true))
        private set

    fun chooseLockOnGive(on: Boolean) {
        lockOnGive = on
        prefs.edit().putBoolean("verrouiller_en_donnant", on).apply()
    }

    fun classModeHelpSeen() {
        classModeKnown = true
        prefs.edit().putBoolean("mode_classe_explique", true).apply()
    }

    /** Le geste caché d'accès enseignant a été expliqué (une seule fois, sur l'accueil). */
    var teacherAccessKnown by mutableStateOf(prefs.getBoolean("acces_enseignant_explique", false))
        private set

    fun teacherAccessHelpSeen() {
        teacherAccessKnown = true
        prefs.edit().putBoolean("acces_enseignant_explique", true).apply()
    }

    // ---------- Sauvegarde (docs/v0/donnees.md § 6) ----------

    private val backupPassword = BackupPassword(prefs)
    var hasBackupPassword by mutableStateOf(backupPassword.isSet())
        private set
    var lastBackup by mutableStateOf(prefs.getLong("derniere_sauvegarde", 0L))
        private set
    var backupBusy by mutableStateOf(false)
        private set
    var backupMessage by mutableStateOf<String?>(null)
    private var pendingRestore: BackupContent? = null

    private val restoreStaging get() = File(getApplication<Application>().cacheDir, "restauration")

    /** Restauration abandonnée : ses photos déchiffrées ne restent pas sur la tablette. */
    private fun dropPendingRestore() {
        pendingRestore = null
        restoreStaging.deleteRecursively()
    }

    fun setBackupPassword(password: String) {
        backupPassword.save(password)
        hasBackupPassword = true
    }

    fun backupFileName(): String {
        val name = settings.value?.className.orEmpty().replace(Regex("[^\\p{L}\\p{N}]+"), "-").trim('-').ifEmpty { "classe" }
        val day = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.FRENCH).format(java.util.Date())
        return "foteli-$name-$day.foteli"
    }

    /** Écrit la sauvegarde là où l'enseignant l'a choisi (clé USB, dossier de la tablette…). */
    fun backupTo(uri: android.net.Uri) {
        val password = backupPassword.read() ?: run { backupMessage = "Choisissez d’abord le mot de passe de sauvegarde."; return }
        backupBusy = true
        backupMessage = "Sauvegarde en cours…"
        viewModelScope.launch {
            backupMessage = try {
                val s = dao.settingsNow() ?: Settings()
                val content = BackupContent(
                    date = System.currentTimeMillis(),
                    className = s.className,
                    freeMode = s.freeMode,
                    freeModeFrontCamera = s.freeModeFrontCamera,
                    autoCloseTeacher = s.autoCloseTeacher,
                    period = s.period,
                    students = dao.studentsNow(),
                    workshops = dao.workshopsNow(),
                    traces = dao.tracesNow(),
                )
                withContext(Dispatchers.IO) {
                    val out = getApplication<Application>().contentResolver.openOutputStream(uri) ?: error("Emplacement inaccessible.")
                    Backup.write(out, password, content, photos)
                }
                lastBackup = content.date
                prefs.edit().putLong("derniere_sauvegarde", content.date).apply()
                "Sauvegarde terminée (${content.students.size} élèves, ${content.traces.size} photos). Ce fichier contient les photos des élèves : rangez-le en lieu sûr."
            } catch (e: Exception) {
                "La sauvegarde a échoué : ${e.message ?: "erreur inconnue"}. Rien n’a été modifié sur la tablette."
            } finally {
                backupBusy = false
            }
        }
    }

    /** Ouvre la sauvegarde avec son mot de passe ; rien n'est remplacé avant la confirmation. */
    suspend fun readBackup(state: Screen.Restore, password: String): Result<BackupContent> {
        backupBusy = true
        pendingRestore = null
        return try {
            val content = withContext(Dispatchers.IO) {
                val input = getApplication<Application>().contentResolver.openInputStream(android.net.Uri.parse(state.uri))
                    ?: error("Fichier inaccessible.")
                input.use { Backup.read(it, password, restoreStaging) }
            }
            pendingRestore = content
            Result.success(content)
        } catch (e: BackupCrypto.WrongPasswordException) {
            Result.failure(Exception("Mot de passe incorrect, ou fichier abîmé."))
        } catch (e: BackupCrypto.NotABackupException) {
            Result.failure(Exception("Ce fichier n’est pas une sauvegarde Foteli."))
        } catch (e: Exception) {
            Result.failure(Exception("Lecture impossible : ${e.message ?: "erreur inconnue"}."))
        } finally {
            // Lecture ratée, ou écran quitté pendant la lecture.
            if (pendingRestore == null) dropPendingRestore()
            backupBusy = false
        }
    }

    /** Remplace toute la classe par la sauvegarde lue. Le PIN et le code de secours ne changent pas. */
    fun applyRestore(state: Screen.Restore, password: String) {
        val content = pendingRestore ?: return
        backupBusy = true
        viewModelScope.launch {
            db.withTransaction {
                dao.deleteAllTraces()
                dao.deleteAllStudents()
                dao.deleteAllWorkshops()
                dao.insertStudents(content.students)
                dao.insertWorkshops(content.workshops)
                dao.insertTraces(content.traces)
                val s = dao.settingsNow() ?: Settings()
                dao.saveSettings(
                    s.copy(
                        className = content.className,
                        freeMode = content.freeMode,
                        freeModeFrontCamera = content.freeModeFrontCamera,
                        autoCloseTeacher = content.autoCloseTeacher,
                        period = content.period,
                    ),
                )
            }
            customRobots = withContext(Dispatchers.IO) {
                photos.replaceAllFrom(restoreStaging)
                photos.customRobotIds()
            }
            prefs.edit().putInt("robot_suivant", (customRobots.maxOrNull() ?: (Robots.FIRST_CUSTOM - 1)) + 1).apply()
            setBackupPassword(password)
            pendingRestore = null
            backupBusy = false
            go(if (state.firstLaunch) Screen.ChoosePin(reset = false) else Screen.Teacher(TeacherTab.CLASS))
        }
    }

    /** Captures automatiques uniquement : recherche déjà tapée à l'ouverture de l'éditeur. */
    var demoSearch: String = ""
        private set

    fun chooseSearchLevels(levels: Set<String>) {
        if (levels.isEmpty()) return
        searchLevels = levels
        prefs.edit().putStringSet("niveaux", levels).apply()
    }
    private var saving = false

    init {
        viewModelScope.launch {
            // Une photo jamais validée (appli fermée en cours de route) ne survit pas.
            // De même pour une restauration jamais confirmée.
            withContext(Dispatchers.IO) {
                photos.clearPending()
                restoreStaging.deleteRecursively()
            }
            customRobots = withContext(Dispatchers.IO) { photos.customRobotIds() }
            val s = dao.settingsNow()
            if (screen == Screen.Loading) {
                screen = if (s?.setupDone == true) Screen.Home else Screen.Welcome
            }
        }
        // Retours automatiques : 1 min côté enfant, 5 min côté enseignant (désactivable).
        viewModelScope.launch {
            while (true) {
                delay(1_000)
                val idle = System.currentTimeMillis() - lastInteraction
                when (screen) {
                    is Screen.ChooseWorkshop, is Screen.Camera, is Screen.Review, is Screen.Bravo, Screen.PinEntry, Screen.RescueEntry ->
                        if (idle > CHILD_IDLE_MS) go(Screen.Home)
                    is Screen.InTeacherSpace ->
                        if (settings.value?.autoCloseTeacher != false && idle > TEACHER_IDLE_MS) go(Screen.Home)
                    else -> Unit
                }
            }
        }
    }

    fun touch() {
        lastInteraction = System.currentTimeMillis()
    }

    private var shownAt = 0L

    /** Vrai juste après un changement d'écran côté enfants : les touchers sont ignorés. */
    fun ignoreTouches() = screen is Screen.InChildSpace && SystemClock.elapsedRealtime() - shownAt < CHILD_TAP_GUARD_MS

    /** Éditeur d'atelier : des changements ne sont pas enregistrés. */
    var unsavedWorkshop = false

    /** Écran demandé pendant une saisie non enregistrée, en attente de « Quitter sans enregistrer ? ». */
    var pendingLeave by mutableStateOf<Screen?>(null)
        private set

    /** Quitter l'écran à la demande de l'enseignant ; [go] quitte sans rien demander. */
    fun leave(target: Screen) {
        if (unsavedWorkshop) pendingLeave = target else go(target)
    }

    fun stay() {
        touch()
        pendingLeave = null
    }

    /** Rubrique ouverte dans les Réglages (null : la première, ou le sommaire sur petit écran). */
    var settingsSection by mutableStateOf<SettingsSection?>(null)
        private set

    fun openSettings(section: SettingsSection?) {
        settingsSection = section
        leave(Screen.Teacher(TeacherTab.SETTINGS))
    }

    private val scrolls = mutableMapOf<Screen, ScrollState>()

    /** Position de défilement des onglets et des listes de photos, retrouvée au retour (null : toujours en haut, comme Réglages). */
    fun scrollOf(s: Screen): ScrollState? =
        if ((s is Screen.Teacher && s.tab != TeacherTab.SETTINGS) || s is Screen.WorkshopPhotos || s is Screen.StudentPhotos) scrolls.getOrPut(s) { ScrollState(0) } else null

    fun go(target: Screen) {
        touch()
        shownAt = SystemClock.elapsedRealtime()
        // Une photo non validée est effacée immédiatement (↻, retour, inactivité) : docs/v0/donnees.md § 7.
        val previous = screen
        if (previous is Screen.Review && target !is Screen.Bravo) File(previous.file).delete()
        // Jamais pendant une lecture ou une restauration en cours : elles nettoient elles-mêmes à la fin.
        if (previous is Screen.Restore && !backupBusy) dropPendingRestore()
        if (target == Screen.Home) {
            photos.clearPending()
            scrolls.clear()
        }
        teacherCamera = null
        unsavedWorkshop = false
        pendingLeave = null
        screen = target
    }

    /** Bouton retour d'Android : jamais de sortie de l'appli depuis l'espace élève. */
    fun onBack() {
        if (teacherCamera != null) {
            closeTeacherCamera()
            return
        }
        when (val s = screen) {
            is Screen.ChooseWorkshop, Screen.PinEntry, Screen.RescueEntry, is Screen.Bravo -> go(Screen.Home)
            is Screen.Camera -> go(Screen.ChooseWorkshop(s.studentId))
            is Screen.Review -> retake(s)
            is Screen.EditStudent, Screen.BulkAdd -> go(Screen.Teacher(TeacherTab.CLASS))
            is Screen.EditWorkshop -> leave(Screen.Teacher(TeacherTab.WORKSHOPS))
            is Screen.WorkshopPhotos, is Screen.StudentPhotos -> go(Screen.Teacher(TeacherTab.PHOTOS))
            is Screen.PhotoView -> go(s.back)
            Screen.Help -> go(Screen.Teacher())
            is Screen.Restore -> go(if (s.firstLaunch) Screen.Welcome else Screen.Teacher(TeacherTab.SETTINGS))
            is Screen.Teacher -> go(Screen.Home)
            else -> Unit
        }
    }

    // ---------- Premier lancement et nouveau PIN ----------

    fun choosePin(pin: String, reset: Boolean) {
        screen = when {
            !PinRules.isWellFormed(pin) -> Screen.ChoosePin(reset, "Le code doit avoir 4 chiffres.")
            PinRules.isWeak(pin) -> Screen.ChoosePin(reset, "Code trop facile à deviner. Choisissez-en un autre.")
            else -> Screen.ConfirmPin(pin, reset)
        }
    }

    fun confirmPin(pin: String, state: Screen.ConfirmPin) {
        if (pin != state.first) {
            screen = Screen.ChoosePin(state.reset, "Les deux codes ne correspondent pas. Recommencez.")
            return
        }
        viewModelScope.launch {
            val code = RescueCode.generate()
            val (pinHash, rescueHash) = withContext(Dispatchers.Default) {
                Secrets.hash(pin) to Secrets.hash(RescueCode.normalize(code))
            }
            val current = dao.settingsNow() ?: Settings()
            dao.saveSettings(
                current.copy(pinHash = pinHash, rescueHash = rescueHash, failedPinAttempts = 0, pinLockedUntil = 0),
            )
            go(Screen.ShowRescue(code, state.reset))
        }
    }

    /** L'enseignant confirme avoir recopié son code de secours. */
    fun rescueNoted(state: Screen.ShowRescue) {
        val restoredName = settings.value?.className.orEmpty()
        when {
            state.reset -> go(Screen.Teacher())
            // Classe restaurée au premier lancement : son nom est déjà connu.
            restoredName.isNotBlank() -> saveClassName(restoredName)
            else -> go(Screen.ClassName)
        }
    }

    fun saveClassName(name: String) {
        viewModelScope.launch {
            val current = dao.settingsNow() ?: Settings()
            dao.saveSettings(current.copy(className = name.trim(), setupDone = true))
            go(Screen.Teacher(TeacherTab.CLASS))
        }
    }

    // ---------- Photos des enfants ----------

    /** La photo est prise : l'enfant la regarde avant de la valider. */
    fun photoTaken(from: Screen.Camera, file: File, issue: PhotoQuality.Issue?) {
        if (screen != from) {
            // L'enfant est déjà reparti (retour, inactivité) : la photo n'est pas gardée.
            file.delete()
            return
        }
        go(Screen.Review(from.studentId, from.workshopId, file.path, issue))
    }

    fun retake(review: Screen.Review) {
        go(Screen.Camera(review.studentId, review.workshopId))
    }

    /** ✅ : la trace est enregistrée avec une copie des compétences de l'atelier (Q4). */
    fun validate(review: Screen.Review) {
        if (saving || screen != review) return
        saving = true
        viewModelScope.launch {
            try {
                val name = withContext(Dispatchers.IO) { photos.keepPhoto(File(review.file)) }
                if (name != null) {
                    val workshop = workshops.value.firstOrNull { it.id == review.workshopId }
                    dao.insertTrace(
                        Trace(
                            studentId = review.studentId,
                            workshopId = workshop?.id,
                            file = name,
                            competencies = workshop?.competencies.orEmpty(),
                            period = Periods.current(settings.value?.period ?: 0),
                        ),
                    )
                    go(Screen.Bravo(review.studentId))
                } else {
                    go(Screen.Camera(review.studentId, review.workshopId))
                }
            } finally {
                saving = false
            }
        }
    }

    fun bravoDone(bravo: Screen.Bravo) {
        if (screen == bravo) go(Screen.Home)
    }

    /** Vue choisie dans l'onglet Photos, gardée pendant la séance. */
    var photosView by mutableStateOf(PhotosView.BOARD)

    /** Filtre de période de l'onglet Photos : 0 = toutes. */
    var photosPeriod by mutableStateOf(0)

    fun inPhotosPeriod(trace: Trace) = photosPeriod == 0 || trace.period == photosPeriod

    /** Limitation de la conservation (RGPD art. 5.1.e) : efface les photos prises avant [before]. */
    fun deleteTracesBefore(before: Long) {
        viewModelScope.launch {
            val files = dao.traceFilesBefore(before)
            dao.deleteTracesBefore(before)
            withContext(Dispatchers.IO) { photos.deletePhotos(files) }
        }
    }

    /** Tri par l'enseignant (B7) : la photo est effacée de la tablette. */
    fun deleteTrace(trace: Trace, back: Screen) {
        viewModelScope.launch {
            dao.deleteTrace(trace.id)
            withContext(Dispatchers.IO) { photos.deletePhotos(listOf(trace.file)) }
            go(back)
        }
    }

    fun openTeacherCamera(front: Boolean = false, onPhoto: (File) -> Unit) {
        touch()
        teacherCamera = TeacherCameraRequest(front, onPhoto)
    }

    fun closeTeacherCamera() {
        touch()
        teacherCamera = null
    }

    // ---------- Accès enseignant ----------

    /** Vérifie le PIN. Renvoie un message d'erreur, ou null si le code est juste. */
    suspend fun tryPin(pin: String): String? = tryCode(pin, Settings::pinHash, "Code incorrect.", Screen.Teacher())

    /** Code de secours : mêmes règles de blocage que le PIN (essais faux cumulés). */
    suspend fun tryRescue(input: String): String? =
        tryCode(RescueCode.normalize(input), Settings::rescueHash, "Code de secours incorrect.", Screen.ChoosePin(reset = true))

    private suspend fun tryCode(code: String, hash: (Settings) -> String, wrong: String, next: Screen): String? {
        val s = dao.settingsNow() ?: return "Réglages introuvables."
        if (s.pinLockedUntil > System.currentTimeMillis()) return null
        if (!withContext(Dispatchers.Default) { Secrets.verify(code, hash(s)) }) {
            recordFailure(s)
            return wrong
        }
        dao.saveSettings(s.copy(failedPinAttempts = 0, pinLockedUntil = 0))
        go(next)
        return null
    }

    private suspend fun recordFailure(s: Settings) {
        val failed = s.failedPinAttempts + 1
        val lock = PinRules.lockDurationMillis(failed)
        dao.saveSettings(
            s.copy(
                failedPinAttempts = failed,
                pinLockedUntil = if (lock > 0) System.currentTimeMillis() + lock else s.pinLockedUntil,
            ),
        )
    }

    suspend fun checkPin(pin: String): Boolean {
        val s = dao.settingsNow() ?: return false
        return withContext(Dispatchers.Default) { Secrets.verify(pin, s.pinHash) }
    }

    // ---------- Classe ----------

    fun freeRobots(exceptStudentId: Long? = null): List<Int> {
        val used = students.value.filter { it.look == StudentLook.ROBOT && it.id != exceptStudentId }.map { it.robot }.toSet()
        return ((0 until Robots.COUNT) + customRobots).filter { it !in used }
    }

    /** Robots ajoutés par l'enseignant (numéros à partir de [Robots.FIRST_CUSTOM]). */
    var customRobots by mutableStateOf(emptyList<Int>())
        private set

    fun importRobots(uris: List<android.net.Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                var next = maxOf(prefs.getInt("robot_suivant", Robots.FIRST_CUSTOM), Robots.FIRST_CUSTOM)
                uris.forEach { uri -> if (saveRobotImage(getApplication(), uri, photos.robotFile(next))) next++ }
                prefs.edit().putInt("robot_suivant", next).apply()
            }
            customRobots = withContext(Dispatchers.IO) { photos.customRobotIds() }
        }
    }

    /** Retire un robot ajouté, seulement s'il n'est donné à aucun élève. */
    fun deleteRobot(id: Int) {
        if (students.value.any { it.look == StudentLook.ROBOT && it.robot == id }) return
        viewModelScope.launch {
            customRobots = withContext(Dispatchers.IO) {
                photos.robotFile(id).delete()
                photos.customRobotIds()
            }
        }
    }

    fun saveStudent(id: Long?, firstName: String, look: StudentLook, robot: Int, photo: String? = null) {
        val name = firstName.trim()
        if (name.isEmpty() || (look == StudentLook.PHOTO && photo == null)) return
        viewModelScope.launch {
            val existing = students.value.firstOrNull { it.id == id }
            // La photo n'est gardée que si l'élève est représenté par elle.
            val face = if (look == StudentLook.PHOTO) withContext(Dispatchers.IO) { photo?.let { photos.keepFace(it) } } else null
            if (existing?.photo != null && existing.photo != face) withContext(Dispatchers.IO) { photos.deleteFace(existing.photo) }
            if (existing != null) {
                dao.updateStudent(existing.copy(firstName = name, look = look, robot = robot, photo = face))
            } else {
                dao.insertStudents(listOf(Student(firstName = name, look = look, robot = robot, photo = face)))
            }
            go(Screen.Teacher(TeacherTab.CLASS))
        }
    }

    /** Ajout groupé : un prénom par ligne, un robot libre attribué à chacun. */
    fun addStudents(text: String) {
        val names = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (names.isEmpty()) return
        viewModelScope.launch {
            val free = freeRobots().toMutableList()
            val list = names.map { name ->
                val robot = free.removeFirstOrNull()
                if (robot != null) {
                    Student(firstName = name, look = StudentLook.ROBOT, robot = robot)
                } else {
                    Student(firstName = name, look = StudentLook.NAME, robot = 0)
                }
            }
            dao.insertStudents(list)
            go(Screen.Teacher(TeacherTab.CLASS))
        }
    }

    fun deleteStudent(id: Long) {
        viewModelScope.launch {
            val files = dao.traceFilesOfStudent(id)
            dao.deleteTracesOfStudent(id)
            val face = students.value.firstOrNull { it.id == id }?.photo
            withContext(Dispatchers.IO) {
                photos.deletePhotos(files)
                photos.deleteFace(face)
            }
            dao.deleteStudent(id)
            go(Screen.Teacher(TeacherTab.CLASS))
        }
    }

    // ---------- Réglages ----------

    private fun updateSettings(change: (Settings) -> Settings) {
        viewModelScope.launch { dao.settingsNow()?.let { dao.saveSettings(change(it)) } }
    }

    fun renameClass(name: String) = updateSettings { it.copy(className = name.trim()) }

    fun setAutoClose(enabled: Boolean) = updateSettings { it.copy(autoCloseTeacher = enabled) }

    /** 0 = période automatique (d'après la date), 1 à 5 = période choisie. */
    fun setPeriod(period: Int) = updateSettings { it.copy(period = period) }

    fun setFreeMode(enabled: Boolean) = updateSettings { it.copy(freeMode = enabled) }

    fun setFreeModeFrontCamera(front: Boolean) = updateSettings { it.copy(freeModeFrontCamera = front) }

    /** « Tout effacer » : élèves, ateliers, photos, avatars ajoutés et nom de classe ; PIN, code de secours et réglages restent. */
    fun wipeClass() {
        viewModelScope.launch {
            dao.deleteAllTraces()
            dao.deleteAllStudents()
            dao.deleteAllWorkshops()
            dao.settingsNow()?.let { dao.saveSettings(it.copy(className = "")) }
            withContext(Dispatchers.IO) { photos.deleteAll() }
            customRobots = emptyList()
            go(Screen.Teacher(TeacherTab.CLASS))
        }
    }

    // ---------- Ateliers ----------

    /** Enregistre l'atelier. [activate] : « Enregistrer et activer ». */
    fun saveWorkshop(id: Long?, title: String, image: String, competencies: List<String>, frontCamera: Boolean, activate: Boolean) {
        val name = title.trim()
        if (name.isEmpty() || competencies.isEmpty()) return
        viewModelScope.launch {
            val existing = workshops.value.firstOrNull { it.id == id }
            val finalImage = withContext(Dispatchers.IO) { photos.keepImage(image) }
            if (existing != null) {
                dao.updateWorkshop(
                    existing.copy(
                        title = name,
                        image = finalImage,
                        competencies = competencies,
                        frontCamera = frontCamera,
                        active = existing.active || activate,
                        // « Enregistrer et montrer aux enfants » sur un atelier archivé le ressort des archives.
                        archived = existing.archived && !activate,
                    ),
                )
                if (existing.image != finalImage) withContext(Dispatchers.IO) { photos.deleteImage(existing.image) }
            } else {
                dao.insertWorkshop(Workshop(title = name, image = finalImage, competencies = competencies, frontCamera = frontCamera, active = activate))
            }
            go(Screen.Teacher(TeacherTab.WORKSHOPS))
        }
    }

    fun setWorkshopActive(id: Long, active: Boolean) {
        viewModelScope.launch { dao.setWorkshopActive(id, active) }
    }

    fun deactivateAllWorkshops() {
        viewModelScope.launch { dao.deactivateAllWorkshops() }
    }

    /** Puzzle 6 → Puzzle 12 : copie inactive, ouverte aussitôt pour la modifier. */
    fun duplicateWorkshop(id: Long) {
        val source = workshops.value.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            val image = withContext(Dispatchers.IO) { photos.copyImage(source.image) }
            val newId = dao.insertWorkshop(
                source.copy(id = 0, title = "${source.title} (copie)", image = image, active = false, createdAt = System.currentTimeMillis()),
            )
            openNewWorkshop(newId)
        }
    }

    /** Ouvre l'atelier qui vient d'être inséré, une fois arrivé dans [workshops] (sinon l'éditeur s'ouvrirait vide). */
    private suspend fun openNewWorkshop(id: Long) {
        workshops.first { list -> list.any { it.id == id } }
        go(Screen.EditWorkshop(id))
    }

    /** Atelier terminé : rangé à part et désactivé ; ses photos restent dans le suivi. */
    fun setWorkshopArchived(id: Long, archived: Boolean) {
        viewModelScope.launch { dao.setWorkshopArchived(id, archived) }
    }

    /** Garde une copie de l'atelier comme modèle (avec sa propre photo du modèle). */
    fun saveAsTemplate(id: Long) {
        val source = workshops.value.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            val image = withContext(Dispatchers.IO) { photos.copyImage(source.image) }
            dao.insertWorkshop(
                source.copy(id = 0, image = image, active = false, archived = false, template = true, createdAt = System.currentTimeMillis()),
            )
        }
    }

    /** Nouvel atelier inactif à partir d'un modèle, ouvert aussitôt pour le modifier. */
    fun createFromTemplate(id: Long) {
        val source = templates.value.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            val image = withContext(Dispatchers.IO) { photos.copyImage(source.image) }
            val newId = dao.insertWorkshop(
                source.copy(id = 0, image = image, active = false, archived = false, template = false, createdAt = System.currentTimeMillis()),
            )
            openNewWorkshop(newId)
        }
    }

    /** Un modèle n'a aucune photo d'élève : seule sa photo du modèle est effacée. */
    fun deleteTemplate(id: Long) {
        val template = templates.value.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            dao.deleteWorkshop(id)
            withContext(Dispatchers.IO) { photos.deleteImage(template.image) }
        }
    }

    fun deleteWorkshop(id: Long) {
        val workshop = workshops.value.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            val files = dao.traceFilesOfWorkshop(id)
            dao.deleteTracesOfWorkshop(id)
            withContext(Dispatchers.IO) {
                photos.deletePhotos(files)
                photos.deleteImage(workshop.image)
            }
            dao.deleteWorkshop(id)
            go(Screen.Teacher(TeacherTab.WORKSHOPS))
        }
    }

    // ---------- Démonstration (versions de test uniquement, pour les captures automatiques) ----------

    fun seedDemo(target: String?) {
        // Classe de démonstration : l'explication n'apparaît que sur sa propre capture (sans rien enregistrer).
        teacherAccessKnown = target != "astuce"
        viewModelScope.launch {
            if (dao.settingsNow()?.setupDone != true) {
                val pin = withContext(Dispatchers.Default) { Secrets.hash("1234") }
                dao.saveSettings(Settings(className = "MS-GS Démo 2026-2027", pinHash = pin, rescueHash = pin, setupDone = true))
                val names = listOf("Adem", "Amir", "Assia", "Ava", "Eliott", "Inès", "Jade", "Lina", "Malo", "Nelia", "Noah", "Sacha")
                dao.insertStudents(
                    names.mapIndexed { i, n ->
                        if (n == "Jade") Student(firstName = n, look = StudentLook.NAME, robot = 0)
                        else Student(firstName = n, look = StudentLook.ROBOT, robot = (i * 7) % Robots.COUNT)
                    },
                )
                dao.saveSettings((dao.settingsNow() ?: Settings()).copy(freeMode = true))
                listOf(
                    Workshop(title = "Puzzle 12 pièces", image = "puzzle", competencies = listOf("MAT-FOR-MS-04"), active = true),
                    Workshop(title = "Construction Kapla", image = "kapla", competencies = listOf("MAT-FOR-MS-03", "TES-ESP-GS-01"), active = true),
                    Workshop(title = "Collier de perles", image = "perles", competencies = listOf("MAT-MOT-MS-04"), active = true),
                    Workshop(title = "Spirales", image = "graphisme", competencies = listOf("ART-GRA-MS-02"), active = false),
                    Workshop(title = "Puzzle 6 pièces", image = "puzzle", competencies = listOf("MAT-FOR-MS-04"), archived = true),
                    Workshop(title = "Peinture libre", image = "peinture", competencies = listOf("ART-GRA-MS-02"), template = true),
                ).forEach { dao.insertWorkshop(it) }
                // Quelques photos factices (dessins) pour montrer les compteurs.
                val kids = dao.studentsNow().sortedWith(compareBy(collator) { it.firstName })
                val ws = dao.workshopsNow()
                listOf(0 to 0, 1 to 0, 2 to 0, 3 to 1, 4 to 1, 0 to 2, 5 to null).forEachIndexed { i, (k, w) ->
                    val file = photos.newPending()
                    withContext(Dispatchers.IO) { drawDemoPhoto(file, i) }
                    val workshop = w?.let { ws[it] }
                    photos.keepPhoto(file)?.let { name ->
                        dao.insertTrace(
                            Trace(studentId = kids[k].id, workshopId = workshop?.id, file = name, competencies = workshop?.competencies.orEmpty(), period = Periods.current(0)),
                        )
                    }
                }
            }
            val firstStudent = dao.studentsNow().minWith(compareBy(collator) { it.firstName }).id
            val ws = dao.workshopsNow()
            go(
                when (target) {
                    "teacher" -> Screen.Teacher(TeacherTab.CLASS)
                    "edit" -> Screen.EditStudent(null)
                    "workshops" -> Screen.Teacher(TeacherTab.WORKSHOPS)
                    "edit-workshop" -> Screen.EditWorkshop(ws.getOrNull(1)?.id)
                    "search" -> {
                        demoSearch = "kapla"
                        Screen.EditWorkshop(null)
                    }
                    "choose" -> Screen.ChooseWorkshop(firstStudent)
                    "camera" -> {
                        // Photo du modèle pour montrer le repère de cadrage.
                        val w = ws.first()
                        if (!ImageKeys.isPhoto(w.image)) {
                            val model = photos.newPending()
                            withContext(Dispatchers.IO) { drawDemoPhoto(model, 3) }
                            dao.updateWorkshop(w.copy(image = photos.keepImage(ImageKeys.PENDING + model.name)))
                        }
                        Screen.Camera(firstStudent, w.id)
                    }
                    "review", "review-blurry" -> {
                        val file = photos.newPending()
                        withContext(Dispatchers.IO) { drawDemoPhoto(file, 1) }
                        Screen.Review(firstStudent, ws.first().id, file.path, if (target == "review-blurry") PhotoQuality.Issue.BLURRY else null)
                    }
                    "bravo" -> Screen.Bravo(firstStudent)
                    "photos" -> Screen.Teacher(TeacherTab.PHOTOS)
                    "photos-board" -> Screen.Teacher(TeacherTab.PHOTOS)
                    "photos-workshop" -> Screen.WorkshopPhotos(ws.first().id)
                    "photo" -> Screen.PhotoView(dao.tracesNow().first().id, Screen.WorkshopPhotos(ws.first().id))
                    "pin" -> Screen.PinEntry
                    "wiki" -> Screen.Help
                    "settings" -> Screen.Teacher(TeacherTab.SETTINGS)
                    "settings-classroom" -> {
                        settingsSection = SettingsSection.CLASSROOM
                        Screen.Teacher(TeacherTab.SETTINGS)
                    }
                    else -> Screen.Home
                },
            )
        }
    }

    /** Dessin coloré qui tient lieu de photo dans la classe de démonstration. */
    private fun drawDemoPhoto(file: File, seed: Int) {
        val bitmap = Bitmap.createBitmap(1600, 1200, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(0xFFC9A77C.toInt())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val colors = listOf(0xFF4DABF7, 0xFFFFD43B, 0xFFFF6B6B, 0xFF69DB7C, 0xFFDA77F2).map { it.toInt() }
        val random = java.util.Random(seed.toLong())
        repeat(9) { k ->
            paint.color = colors[(k + seed) % colors.size]
            val x = 250f + random.nextInt(1100)
            val y = 200f + random.nextInt(800)
            if (k % 2 == 0) canvas.drawCircle(x, y, 90f + random.nextInt(60), paint)
            else canvas.drawRoundRect(x - 120, y - 80, x + 120, y + 80, 24f, 24f, paint)
        }
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        bitmap.recycle()
    }
}
