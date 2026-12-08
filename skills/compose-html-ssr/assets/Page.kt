package conduit.page

import androidx.compose.runtime.Composable
import conduit.web.Styles
import org.jetbrains.compose.web.attributes.ScriptType
import org.jetbrains.compose.web.attributes.src
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.dom.Body
import org.jetbrains.compose.web.dom.Head
import org.jetbrains.compose.web.dom.Html
import org.jetbrains.compose.web.dom.Link
import org.jetbrains.compose.web.dom.Meta
import org.jetbrains.compose.web.dom.Script
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Title

// The `browser` module's name: scripts/bundle names the entry module after it.
const val BROWSER_BUNDLE: String = "/browser.mjs"

@Composable
fun Page(title: String, content: @Composable () -> Unit) {
  Html(attrs = { lang("en") }) {
    Head {
      Meta(attrs = { attr("charset", "utf-8") })
      Meta(
        attrs = {
          attr("name", "viewport")
          attr("content", "width=device-width, initial-scale=1")
        },
      )
      // An empty inline icon, so the browser does not ask for /favicon.ico.
      Link(
        attrs = {
          attr("rel", "icon")
          attr("href", "data:,")
        },
      )
      Title { Text(title) }
      Style(Styles)
    }
    Body {
      content()
      Script(
        attrs = {
          type(ScriptType.Module)
          src(BROWSER_BUNDLE)
        },
      )
    }
  }
}
