// Copied from ktor-server-compose-html 0.1.0-SNAPSHOT (ktor-compose-html, 2026-11-17), unchanged
// but
// for formatting and the explicit `public` modifiers. Replace this file with the library when it is
// published.
package io.ktor.server.compose.html

import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.withCharset
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import kotlinx.io.writeString
import org.jetbrains.compose.web.renderHydratedDocumentToStream

/**
 * Renders [content] as a complete HTML document and responds with it.
 *
 * [content] must produce exactly one `Html` element. The output starts with a doctype and supports
 * [org.jetbrains.compose.web.HydrationRoot] islands that the browser hydrates with `hydrateRoot`.
 *
 * Rendering happens before anything is sent, so an exception thrown by [content] propagates from
 * this call (for example to `StatusPages`) without a partial body, and the response has a
 * `Content-Length`. Load data before calling this function: composables cannot suspend.
 *
 * @param status the response status
 * @param key stable key per page (never per URL or per user) for best-effort reuse of rendering
 *   storage, `null` to disable pooling
 * @param validateStrictly whether to use strict HTML validation, `null` for the Compose HTML
 *   default (enabled with the `COMPOSE_HTML_VALIDATE_STRICTLY=true` environment variable)
 * @param content the document content
 */
suspend fun ApplicationCall.respondComposeDocument(
  status: HttpStatusCode = HttpStatusCode.OK,
  key: String? = null,
  validateStrictly: Boolean? = null,
  content: @Composable () -> Unit,
) {
  val document = composeDocument(key, validateStrictly, content)
  response.status(status)
  respond(document)
}

/**
 * Renders [content] as a complete HTML document, to be sent with `call.respond(...)`.
 *
 * The document is rendered immediately, in the calling thread, so an exception thrown by [content]
 * propagates from this call. See [respondComposeDocument] for the parameters.
 */
fun composeDocument(
  key: String? = null,
  validateStrictly: Boolean? = null,
  content: @Composable () -> Unit,
): ComposeDocumentContent = ComposeDocumentContent(render(key, validateStrictly, content))

/**
 * A rendered Compose HTML document, created with [composeDocument].
 *
 * Holds the UTF-8 encoded document in memory. It is a [OutgoingContent.ByteArrayContent] so that
 * engines send it in a single write with a `Content-Length`. That holds as long as no plugin
 * replaces the content: the `Compression` plugin turns it into a stream without a length.
 *
 * [bytes] returns the array that is sent, without a copy: do not modify it.
 */
class ComposeDocumentContent
internal constructor(
  private val bytes: ByteArray,
) : OutgoingContent.ByteArrayContent() {

  override val contentType: ContentType = CONTENT_TYPE

  override val contentLength: Long = bytes.size.toLong()

  override fun bytes(): ByteArray = bytes

  override fun toString(): String = "ComposeDocumentContent [contentLength=$contentLength]"

  private companion object {
    val CONTENT_TYPE: ContentType = ContentType.Text.Html.withCharset(Charsets.UTF_8)
  }
}

/**
 * Renders in a mutable snapshot that is disposed afterwards, so state changes made during
 * server-side composition never leak into the global snapshot or into concurrent requests.
 *
 * Not a suspend function on purpose: the snapshot is bound to the current thread by
 * [Snapshot.enter], which is only safe because nothing suspends while it is entered.
 */
private fun render(
  key: String?,
  validateStrictly: Boolean?,
  content: @Composable () -> Unit,
): ByteArray {
  val buffer = Buffer()
  val sink: (String) -> Unit = { buffer.writeString(it) }
  val snapshot = Snapshot.takeMutableSnapshot()
  try {
    snapshot.enter {
      if (validateStrictly != null) {
        renderHydratedDocumentToStream(
          sink = sink,
          validateStrictly = validateStrictly,
          key = key,
          content = content,
        )
      } else {
        renderHydratedDocumentToStream(sink = sink, key = key, content = content)
      }
    }
  } finally {
    snapshot.dispose()
  }
  // The sink encodes UTF-8 into pooled segments, faster than a String or a Writer (JMH): one copy
  // at the end
  return buffer.readByteArray()
}
