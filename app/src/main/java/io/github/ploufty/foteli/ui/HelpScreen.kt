package io.github.ploufty.foteli.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ploufty.foteli.data.Referentiel
import io.github.ploufty.foteli.data.Wiki
import io.github.ploufty.foteli.data.WikiPage

/** Wiki de l'espace enseignant (bouton « ? ») : sommaire, recherche et pages de docs/wiki.md, sans Internet. */
@Composable
fun HelpScreen() {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val pages = remember {
        Wiki.parse(runCatching { context.assets.open(Wiki.ASSET).bufferedReader().readText() }.getOrDefault(""))
    }
    var query by rememberSaveable { mutableStateOf("") }
    // -1 : aucune page choisie (petit écran : sommaire ; tablette : première page).
    var open by rememberSaveable { mutableIntStateOf(-1) }
    val searching = Referentiel.searchTokens(query).isNotEmpty()
    val found = remember(query) { Wiki.search(pages, query) }
    val show: (WikiPage) -> Unit = { page ->
        focus.clearFocus()
        open = pages.indexOfFirst { it.title == page.title }
        query = ""
    }

    val search: @Composable () -> Unit = {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Rechercher dans le wiki") },
            singleLine = true,
            trailingIcon = if (query.isEmpty()) null else ({ TextButton({ query = "" }) { Text("Effacer") } }),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    val contents: @Composable (Int) -> Unit = { selected ->
        pages.forEachIndexed { i, page ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (i == selected) ActionSoft else Color.White)
                    .clickable { show(page) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(page.title, color = if (i == selected) ActionDark else Navy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
    val results: @Composable () -> Unit = {
        if (found.isEmpty()) Hint("Rien trouvé. Essayez un seul mot : « avatar », « flou », « clé USB »…")
        found.forEach { page ->
            WikiPanel(page)
            SecondaryButton("Lire toute la page", { show(page) })
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 700.dp
        if (wide) {
            val selected = open.coerceAtLeast(0)
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                WikiColumn(Modifier.width(300.dp)) {
                    Heading("Wiki")
                    search()
                    contents(if (searching) -1 else selected)
                }
                // Une nouvelle page (ou une nouvelle recherche) s'ouvre toujours en haut.
                key(selected, query) {
                    WikiColumn(Modifier.weight(1f)) {
                        if (searching) results() else pages.getOrNull(selected)?.let { WikiPanel(it) }
                    }
                }
            }
        } else {
            BackHandler(enabled = open >= 0 || query.isNotEmpty()) {
                open = -1
                query = ""
            }
            key(open) {
                WikiColumn(Modifier.fillMaxWidth()) {
                    val page = pages.getOrNull(open)
                    if (page != null) {
                        SecondaryButton("← Sommaire", { open = -1 })
                        WikiPanel(page)
                    } else {
                        Heading("Wiki")
                        search()
                        if (searching) results() else contents(-1)
                    }
                }
            }
        }
    }
}

@Composable
private fun WikiColumn(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun WikiPanel(page: WikiPage) {
    WhitePanel {
        Heading(page.title)
        page.items.flatten().forEach { line ->
            Row(Modifier.padding(start = (line.level * 20).dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (line.marker.isNotEmpty()) Text(line.marker, color = Blue, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(bold(line.text), color = Navy, fontSize = 16.sp, lineHeight = 24.sp, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** « **mot** » en gras. */
private fun bold(text: String) = buildAnnotatedString {
    text.split("**").forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) } else append(part)
    }
}
