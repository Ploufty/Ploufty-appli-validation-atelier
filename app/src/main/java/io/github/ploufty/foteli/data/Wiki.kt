package io.github.ploufty.foteli.data

/** Une ligne du wiki : [level] = retrait, [marker] = « • », « 1. »… ou vide, [text] peut contenir du **gras**. */
data class WikiLine(val level: Int, val marker: String, val text: String)

/** Une page du wiki. Chaque élément de [items] regroupe une ligne et ses sous-points : ils se lisent ensemble. */
data class WikiPage(val title: String, val items: List<List<WikiLine>>)

/**
 * Le wiki affiché dans l'appli est docs/wiki.md, embarqué à la compilation : un seul texte à tenir à jour.
 * Mise en forme comprise : « ## » = page, « - » et « 1. » = points (2 espaces de retrait = sous-point), **gras**.
 * Les images ne sont pas affichées et les liens gardent seulement leur texte. Pas de tableau dans wiki.md.
 */
object Wiki {
    const val ASSET = "wiki.md"
    private val LINE = Regex("""^( *)(- |\d+\. )?(.*)$""")
    private val LINK = Regex("""\[([^\]]+)\]\([^)]*\)""")

    fun parse(markdown: String): List<WikiPage> =
        markdown.replace("\r\n", "\n").split("\n## ").drop(1).map { block ->
            val lines = block.lines()
            val items = mutableListOf<MutableList<WikiLine>>()
            lines.drop(1).filter { it.isNotBlank() && !it.startsWith("![") && it != "---" }.forEach { raw ->
                val (indent, mark, text) = LINE.matchEntire(raw)!!.destructured
                val line = WikiLine(indent.length / 2, if (mark == "- ") "•" else mark.trim(), text.replace(LINK, "$1").replace("`", "").trim())
                if (line.level == 0 || items.isEmpty()) items.add(mutableListOf(line)) else items.last().add(line)
            }
            WikiPage(lines.first().trim(), items)
        }

    /** Pages réduites aux éléments qui contiennent tous les mots tapés (débuts de mots, sans accents). */
    fun search(pages: List<WikiPage>, query: String): List<WikiPage> {
        val tokens = Referentiel.searchTokens(query)
        if (tokens.isEmpty()) return emptyList()
        return pages.mapNotNull { page ->
            val found = page.items.filter { item ->
                val words = Referentiel.words(page.title + " " + item.joinToString(" ") { it.text })
                tokens.all { t -> words.any { it.startsWith(t) } }
            }
            if (found.isEmpty()) null else page.copy(items = found)
        }
    }
}
