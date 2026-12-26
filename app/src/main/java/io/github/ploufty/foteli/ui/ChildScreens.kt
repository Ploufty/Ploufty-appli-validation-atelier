package io.github.ploufty.foteli.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import io.github.ploufty.foteli.data.Student
import io.github.ploufty.foteli.data.StudentLook
import io.github.ploufty.foteli.data.Trace
import io.github.ploufty.foteli.data.Workshop

private const val LONG_PRESS_MS = 3_000L

/** Côté du coin caché (en haut à droite) qui ouvre l'accès enseignant. */
private val TEACHER_CORNER = 96.dp

/** Accueil enfant : la grille des élèves, qui tient toujours sur un seul écran. */
@Composable
fun HomeScreen(students: List<Student>, canPlay: Boolean, vm: AppViewModel) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Paper)
            // Accès enseignant : appui long de 3 s dans le coin haut droit, invisible pour les enfants.
            // Écouté sur tout l'écran : la carte d'élève placée sous ce coin reste touchable.
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false).position
                    val corner = TEACHER_CORNER.toPx()
                    if (down.x < size.width - corner || down.y > corner) return@awaitEachGesture
                    // null = 3 s écoulées. Un doigt levé ou un geste interrompu avant n'ouvre rien.
                    val ended = withTimeoutOrNull(LONG_PRESS_MS) {
                        waitForUpOrCancellation()
                        true
                    }
                    if (ended == null) {
                        vm.teacherAccessHelpSeen()
                        vm.go(Screen.PinEntry)
                    }
                }
            },
    ) {
        if (students.isEmpty()) {
            Text(
                "Aucun élève pour l’instant.\nEnseignant : appui long de 3 secondes en haut à droite.",
                color = Muted,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            // Aucun atelier actif et mode libre désactivé : la lune dort, les élèves ne répondent pas.
            Box(Modifier.fillMaxSize().alpha(if (canPlay) 1f else 0.35f)) {
                StudentGrid(students, enabled = canPlay) { vm.go(Screen.ChooseWorkshop(it.id)) }
            }
            if (!canPlay) SleepingMoon(Modifier.align(Alignment.Center).size(220.dp))
        }
        // Première arrivée sur l'accueil après la création de la classe : l'enseignant apprend le geste caché.
        if (!vm.teacherAccessKnown) TeacherAccessTip { vm.teacherAccessHelpSeen() }
        // Repère pour le lecteur d'écran ; ne capte aucun toucher.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(TEACHER_CORNER)
                .semantics { contentDescription = "Espace enseignant : appui long de 3 secondes" },
        )
    }
}

/**
 * Explication unique de l'accès enseignant, avec un cercle qui pulse sur le coin à presser.
 * Le coin reste actif par-dessus : l'enseignant peut essayer le geste tout de suite.
 */
@Composable
private fun TeacherAccessTip(onDone: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "coin").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "coin",
    )
    Box(
        Modifier
            .fillMaxSize()
            .background(Navy.copy(alpha = 0.55f))
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(80.dp)
                .alpha(pulse)
                .border(6.dp, Yellow, CircleShape),
        )
        Column(
            Modifier
                .align(Alignment.Center)
                .widthIn(max = 560.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Pour revenir dans l’espace enseignant", color = Navy, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Text("1. Appuyez 3 secondes sur le coin en haut à droite (le cercle jaune).", color = Navy, fontSize = 18.sp)
            Text("2. Tapez votre code PIN.", color = Navy, fontSize = 18.sp)
            Text(
                "Ce coin n’est jamais signalé aux enfants. Ce message ne s’affichera plus : notez le geste à côté de votre code de secours si besoin.",
                color = Muted,
                fontSize = 15.sp,
            )
            PrimaryButton("J’ai compris", onDone)
        }
    }
}

@Composable
private fun StudentGrid(students: List<Student>, enabled: Boolean, onPick: (Student) -> Unit) {
    val n = students.size
    val columns = when {
        n <= 6 -> n
        n <= 12 -> 6
        n <= 21 -> 7
        else -> 8
    }
    val rows = (n + columns - 1) / columns
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        for (r in 0 until rows) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                for (c in 0 until columns) {
                    val index = r * columns + c
                    if (index < n) {
                        StudentCard(students[index], enabled, Modifier.weight(1f).fillMaxHeight()) { onPick(students[index]) }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentCard(student: Student, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    BoxWithConstraints(
        modifier = modifier
            .shadow(3.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = student.firstName }
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val face = min(maxWidth, maxHeight * 0.72f)
        val nameWidth = maxWidth
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StudentFace(student, face)
            if (student.look != StudentLook.NAME) {
                // Un prénom long (« Maximilien ») rétrécit au lieu d'être coupé quand la classe est nombreuse.
                val nameSize = (nameWidth.value / student.firstName.length.coerceAtLeast(1) * 1.65f).coerceAtMost(22f).sp
                Text(student.firstName, color = Navy, fontFamily = TitleFont, fontSize = nameSize, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SleepingMoon(modifier: Modifier) {
    Canvas(modifier.semantics { contentDescription = "Pas d’atelier pour le moment" }) {
        val r = size.minDimension / 2.2f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Color(0xFFFFE8A3), r, c)
        drawCircle(Paper, r * 0.9f, Offset(c.x + r * 0.45f, c.y - r * 0.3f))
        drawCircle(Color(0xFF5C7CFA), r * 0.09f, Offset(c.x + r * 0.55f, c.y - r * 1.05f))
        drawCircle(Color(0xFF5C7CFA), r * 0.06f, Offset(c.x + r * 0.85f, c.y - r * 1.3f))
    }
}

/** L'enfant reconnaît son atelier grâce à l'image (mode B, docs/v0/parcours.md A). Coche verte : il l'a déjà fait. */
@Composable
fun ChooseWorkshopScreen(student: Student?, workshops: List<Workshop>, traces: List<Trace>, freeMode: Boolean, vm: AppViewModel) {
    val active = workshops.filter { it.active }
    val sid = student?.id ?: 0L
    val done = traces.filter { it.studentId == sid }.mapNotNull { it.workshopId }.toSet()
    val config = LocalConfiguration.current
    // La photo libre a son propre bouton sous les ateliers ; s'il manque de place, elle devient une carte comme les autres.
    val freeApart = freeMode && active.size in 1..3 && config.screenHeightDp >= 600
    // null = carte « Photo libre »
    val cards: List<Workshop?> = active + if (freeMode && !freeApart) listOf(null) else emptyList()
    Column(
        Modifier
            .fillMaxSize()
            .background(Paper)
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { BackToStudents { vm.go(Screen.Home) } }
            if (config.screenWidthDp >= 840) StepTrail(student)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                if (student != null) StudentFace(student, 96.dp)
            }
        }
        val columns = cards.size.coerceIn(1, 3)
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        ) {
            cards.chunked(columns).forEach { line ->
                Row(
                    Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                ) {
                    line.forEach { w ->
                        val m = Modifier.weight(1f, fill = false).fillMaxHeight().aspectRatio(1.05f)
                        if (w != null) {
                            ChoiceCard(w.title, Color.White, w.id in done, m, { vm.go(Screen.Camera(sid, w.id)) }) { WorkshopArt(w.image, it) }
                        } else {
                            ChoiceCard("Photo libre", FreeSoft, false, m, { vm.go(Screen.Camera(sid, null)) }) {
                                Box(it.background(Free), contentAlignment = Alignment.Center) { FreePhotoIcon(Modifier.fillMaxSize(0.6f)) }
                            }
                        }
                    }
                }
            }
        }
        if (freeApart) {
            Box(
                Modifier
                    .size(width = 340.dp, height = 116.dp)
                    .shadow(4.dp, RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
                    .background(Free)
                    .clickable { vm.go(Screen.Camera(sid, null)) }
                    .semantics { contentDescription = "Photo libre" },
                contentAlignment = Alignment.Center,
            ) { FreePhotoIcon(Modifier.size(92.dp)) }
        }
    }
}

/** Retour aux visages de la classe : la flèche, et ce que l'enfant va retrouver. */
@Composable
private fun BackToStudents(onClick: () -> Unit) {
    Row(
        Modifier
            .size(width = 148.dp, height = 88.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Retour aux élèves" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(FoteliIcons.Back, contentDescription = null, tint = Navy, modifier = Modifier.size(38.dp))
        Icon(FoteliIcons.Students, contentDescription = null, tint = Navy, modifier = Modifier.size(48.dp))
    }
}

/** Le chemin en quatre images : moi, mon atelier (ici), ma photo, c'est fini. Rien à toucher. */
@Composable
private fun StepTrail(student: Student?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Step(60.dp, ActionSoft, Blue, 3.dp) { if (student != null) StudentFace(student, 40.dp) }
        StepLink()
        Step(76.dp, Color.White, Yellow, 5.dp) { Icon(FoteliIcons.Workshops, contentDescription = null, tint = Navy, modifier = Modifier.size(36.dp)) }
        StepLink()
        Step(60.dp, Line, Edge, 3.dp) { Icon(FoteliIcons.Camera, contentDescription = null, tint = Muted, modifier = Modifier.size(28.dp)) }
        StepLink()
        Step(60.dp, Line, Edge, 3.dp) { Icon(FoteliIcons.Check, contentDescription = null, tint = Muted, modifier = Modifier.size(28.dp)) }
    }
}

@Composable
private fun Step(size: Dp, fill: Color, edge: Color, width: Dp, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .border(width, edge, CircleShape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun StepLink() = Box(Modifier.size(width = 32.dp, height = 6.dp).clip(CircleShape).background(Edge))

/** Grosse carte à toucher : une image, et son nom en petit pour l'adulte. [done] : l'enfant a déjà sa photo. */
@Composable
private fun ChoiceCard(label: String, color: Color, done: Boolean, modifier: Modifier, onClick: () -> Unit, picture: @Composable (Modifier) -> Unit) {
    Box(modifier) {
        Column(
            Modifier
                .fillMaxSize()
                .shadow(4.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(color)
                .clickable(onClick = onClick)
                .semantics { contentDescription = if (done) "$label, déjà fait" else label }
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            picture(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Text(label, color = Ink3, fontSize = 15.sp, maxLines = 1)
        }
        if (done) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(Green),
                contentAlignment = Alignment.Center,
            ) { Icon(FoteliIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp)) }
        }
    }
}

/** « C'est moi » : le robot (ou le prénom) de l'enfant dans une bulle blanche. */
@Composable
internal fun StudentBubble(student: Student, size: Dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) { StudentFace(student, size * 0.83f) }
}
