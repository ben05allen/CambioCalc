package app.cambiocalc

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

internal enum class LegalDocument(val title: Int, val fileName: String) {
    PRIVACY(R.string.about_privacy_policy, "privacy.html"),
    TERMS(R.string.about_terms_of_service, "terms.html"),
}

@Composable
internal fun AboutSection(onOpenDocument: (LegalDocument) -> Unit) {
    val context = LocalContext.current
    val openLink = rememberAboutLinkHandler()
    val version = remember(context) {
        @Suppress("DEPRECATION") // The integer flags overload also supports Android 8.
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    var showingSupport by rememberSaveable { mutableStateOf(false) }

    HorizontalDivider()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.about_heading),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.about_version, version),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LegalDocument.entries.forEach { document ->
            TextButton(onClick = { onOpenDocument(document) }) {
                Text(stringResource(document.title))
            }
        }
        TextButton(onClick = { showingSupport = true }) {
            Text(stringResource(R.string.about_contact_support))
        }
    }

    if (showingSupport) {
        val email = stringResource(R.string.about_support_email)
        AlertDialog(
            onDismissRequest = { showingSupport = false },
            title = { Text(stringResource(R.string.about_contact_support)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.about_support_message))
                    SelectionContainer { Text(email) }
                }
            },
            confirmButton = {
                TextButton(onClick = { openLink("mailto:$email") }) {
                    Text(stringResource(R.string.about_email_support))
                }
            },
            dismissButton = {
                TextButton(onClick = { showingSupport = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }
}

private data class LegalParagraph(val isHeading: Boolean, val text: AnnotatedString)
private val legalParagraphPattern = Regex("<(h2|p)>(.*?)</\\1>", RegexOption.DOT_MATCHES_ALL)

@Composable
internal fun LegalDocumentScreen(document: LegalDocument, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val openLink = rememberAboutLinkHandler()
    val linkStyles = TextLinkStyles(
        style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
    )
    val paragraphs = remember(context, document, linkStyles, openLink) {
        val linkListener = LinkInteractionListener { link ->
            if (link is LinkAnnotation.Url) openLink(link.url)
        }
        // The bundled website articles use headings and paragraphs as their content blocks.
        val article = context.assets.open(document.fileName).bufferedReader().use { reader ->
            reader.readText().substringAfter("<article>").substringBefore("</article>")
        }
        legalParagraphPattern.findAll(article).map { match ->
            LegalParagraph(
                isHeading = match.groupValues[1] == "h2",
                text = AnnotatedString.fromHtml(
                    match.groupValues[2].trim(),
                    linkStyles = linkStyles,
                    linkInteractionListener = linkListener,
                ),
            )
        }.toList()
    }
    val siteUrl = stringResource(R.string.about_public_site_url).trimEnd('/')

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(document.title),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                )
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_close)) }
            }
            HorizontalDivider(Modifier.widthIn(max = 640.dp))
            Column(
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().weight(1f)
                    .verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                paragraphs.forEach { paragraph ->
                    if (paragraph.isHeading) {
                        Text(
                            text = paragraph.text,
                            modifier = Modifier.semantics { heading() },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    } else {
                        Text(paragraph.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            TextButton(onClick = { openLink("$siteUrl/legal/${document.fileName}") }) {
                Text(stringResource(R.string.about_view_online))
            }
        }
    }
}

@Composable
private fun rememberAboutLinkHandler(): (String) -> Unit {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val linkFailed = stringResource(R.string.about_link_failed)
    return remember(context, uriHandler, linkFailed) {
        { uri ->
            try {
                uriHandler.openUri(uri)
            } catch (_: IllegalArgumentException) {
                Toast.makeText(context, linkFailed, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
