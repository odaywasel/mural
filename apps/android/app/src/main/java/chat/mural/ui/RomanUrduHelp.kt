package chat.mural.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chat.mural.R
import chat.mural.core.UrduRomanization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** True when a language or displayed text should render right-to-left. */
internal fun shouldUseRtl(languageID: String, text: String): Boolean =
    languageID == "ur" && UrduRomanization.containsArabicScript(text)

/** Clears negative letter-spacing so Perso-Arabic Urdu cursive joining stays intact, and enforces RTL direction. */
internal fun rtlTextStyle(base: TextStyle): TextStyle =
    base.copy(textDirection = TextDirection.Rtl, letterSpacing = 0.sp)

/** Applies LayoutDirection.Rtl only to the wrapped Urdu text block while keeping app menus LTR. */
@Composable
internal fun RtlTextBlock(enabled: Boolean, content: @Composable () -> Unit) {
    if (enabled) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, content = content)
    else content()
}

/** Keeps Urdu Arabic-script text intact, with an optional Roman Urdu reading toggle modeled on PinyinHelp. */
@Composable
fun RomanUrduHelp(text: String, defaultExpanded: Boolean = true) {
    var expanded by rememberSaveable { mutableStateOf(defaultExpanded) }
    val reading by produceState<Pair<String, String?>?>(null, text) {
        value = text to withContext(Dispatchers.Default) { UrduRomanization.reading(text) }
    }
    val displayed = reading?.takeIf { it.first == text }?.second ?: return
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.testTag("roman-urdu-toggle"),
            colors = ButtonDefaults.textButtonColors(contentColor = MuralColors.Secondary),
            contentPadding = PaddingValues(horizontal = 8.dp)) {
            MuralIcon(MuralSymbol.ChevronDown, Modifier.size(12.dp).rotate(if (expanded) 180f else 0f))
            Spacer(Modifier.width(5.dp))
            Text(stringResource(if (expanded) R.string.talk_roman_urdu_hide else R.string.talk_roman_urdu_show), style = MaterialTheme.typography.labelMedium)
        }
        if (expanded) SelectionContainer {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(displayed, color = MuralColors.Secondary, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                    modifier = Modifier.testTag("roman-urdu-reading"))
            }
        }
    }
}
