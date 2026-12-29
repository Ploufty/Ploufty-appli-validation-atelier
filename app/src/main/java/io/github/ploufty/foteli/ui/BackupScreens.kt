package io.github.ploufty.foteli.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ploufty.foteli.data.BackupContent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch

private const val REMIND_DAYS = 14
private val dateFormat = SimpleDateFormat("d MMMM yyyy", Locale.FRENCH)

/** « jamais », « aujourd'hui », « il y a 12 jours ». */
internal fun since(time: Long): String {
    if (time == 0L) return "jamais"
    val days = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - time)
    return when (days) {
        0L -> "aujourd’hui"
        1L -> "hier"
        else -> "il y a $days jours"
    }
}

@Composable
private fun PasswordField(value: String, label: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.width(320.dp),
    )
}

/** Aucune sauvegarde, ou la dernière a au moins 14 jours. */
internal fun backupLate(last: Long) = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - last) >= REMIND_DAYS

/** Rappel dans l'espace enseignant après 14 jours sans sauvegarde (l'appli ne sauvegarde jamais seule). */
@Composable
fun BackupReminder(vm: AppViewModel) {
    val students by vm.students.collectAsStateWithLifecycle()
    if (students.isEmpty() || !backupLate(vm.lastBackup)) return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            if (vm.lastBackup == 0L) "Aucune sauvegarde pour le moment." else "Dernière sauvegarde : ${since(vm.lastBackup)}.",
            color = NoteInk,
            fontSize = 15.sp,
        )
        TextButton(onClick = { vm.openSettings(SettingsSection.BACKUP) }) {
            Text("Sauvegarder maintenant", color = Blue, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/** Réglages › Sauvegarde : mot de passe (une fois), sauvegarder, restaurer. */
@Composable
internal fun BackupSettings(vm: AppViewModel) {
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) vm.backupTo(uri)
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.go(Screen.Restore(uri.toString(), firstLaunch = false))
    }
    var changing by remember { mutableStateOf(false) }
    Hint("Si la tablette se perd ou se casse, ce fichier chiffré permet de tout retrouver (élèves, ateliers, photos, avatars). Rangez-le sur une clé USB ou l’ordinateur de l’école. Le code PIN n’y est jamais.")
    if (vm.lastBackup != 0L) Hint("Dernière sauvegarde : ${since(vm.lastBackup)} (${dateFormat.format(Date(vm.lastBackup))}).")
    when {
        // Première fois : le mot de passe et la sauvegarde en un seul bouton.
        !vm.hasBackupPassword -> PasswordSetup("Première fois : choisissez un mot de passe", "Sauvegarder ma classe") {
            vm.setBackupPassword(it)
            save.launch(vm.backupFileName())
        }
        changing -> PasswordSetup("Nouveau mot de passe", "Enregistrer le mot de passe") {
            vm.setBackupPassword(it)
            changing = false
        }
        else -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton("Sauvegarder ma classe", { save.launch(vm.backupFileName()) }, enabled = !vm.backupBusy)
            SecondaryButton("Changer le mot de passe", { changing = true })
        }
    }
    vm.backupMessage?.let { Text(it, color = Navy, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
    HorizontalDivider(color = Line)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) { Hint("Vous avez déjà un fichier de sauvegarde ?") }
        SecondaryButton("Restaurer", { restore.launch(arrayOf("*/*")) }, enabled = !vm.backupBusy)
    }
}

@Composable
private fun PasswordSetup(title: String, action: String, onDone: (String) -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    PanelTitle(title)
    Hint("8 caractères au moins. Notez-le à côté de votre code de secours, hors de la classe : sans lui, les sauvegardes sont illisibles. Foteli le retient pour les prochaines fois.")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PasswordField(first, "Mot de passe") { first = it }
        PasswordField(second, "Le même, encore une fois") { second = it }
    }
    if (second.isNotEmpty() && first != second) Text("Les deux mots de passe sont différents.", color = Red, fontWeight = FontWeight.Bold)
    PrimaryButton(action, { onDone(first) }, enabled = first.length >= 8 && first == second)
}

/** Restaurer : mot de passe, résumé de ce qui sera remplacé, confirmation rouge. */
@Composable
fun RestoreScreen(state: Screen.Restore, vm: AppViewModel) {
    val scope = rememberCoroutineScope()
    var password by remember(state) { mutableStateOf("") }
    var error by remember(state) { mutableStateOf<String?>(null) }
    var content by remember(state) { mutableStateOf<BackupContent?>(null) }
    val students by vm.students.collectAsStateWithLifecycle()
    val traces by vm.traces.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .background(Field)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BackTitle("Retour", "Restaurer une sauvegarde", { vm.onBack() })
        val c = content
        if (c == null) {
            WhitePanel {
                Text("Mot de passe de cette sauvegarde", color = Navy, fontWeight = FontWeight.Bold)
                PasswordField(password, "Mot de passe de sauvegarde") { password = it; error = null }
                error?.let { Text(it, color = Red, fontWeight = FontWeight.Bold) }
                PrimaryButton(if (vm.backupBusy) "Lecture…" else "Ouvrir la sauvegarde", {
                    scope.launch { vm.readBackup(state, password).onSuccess { content = it }.onFailure { error = it.message } }
                }, enabled = password.isNotEmpty() && !vm.backupBusy)
            }
        } else {
            WhitePanel {
                PanelTitle("« ${c.className} », sauvegarde du ${dateFormat.format(Date(c.date))}")
                Hint("${plural(c.students.size, "élève")} · ${plural(c.workshops.size, "atelier")} · ${photos(c.traces.size)}")
            }
            DangerZone {
                Text(
                    if (state.firstLaunch) {
                        "Foteli va être rempli avec cette sauvegarde. Vous choisirez ensuite un nouveau code PIN."
                    } else {
                        "Remplacer toutes les données actuelles (${plural(students.size, "élève")}, ${photos(traces.size)}) par cette sauvegarde ? Ce qui n’est pas dans la sauvegarde sera perdu."
                    },
                    color = Navy,
                    fontSize = 16.sp,
                )
                DangerButton(if (state.firstLaunch) "Restaurer" else "Remplacer par la sauvegarde", { vm.applyRestore(state, password) }, enabled = !vm.backupBusy)
            }
        }
    }
}
