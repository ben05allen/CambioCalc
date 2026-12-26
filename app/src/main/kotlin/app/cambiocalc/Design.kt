package app.cambiocalc

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val Lime = Color(0xFFDDF78E)
internal val Pine = Color(0xFF093D34)

internal val lightColors = lightColorScheme(
    primary = Color(0xFF006955), onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F4E7), onPrimaryContainer = Pine,
    secondary = Color(0xFF406459), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5F2EC), onSecondaryContainer = Pine,
    tertiary = Color(0xFFAD5010),
    background = Color(0xFFF2F6F4), onBackground = Color(0xFF102F29),
    surface = Color.White, onSurface = Color(0xFF102F29),
    surfaceVariant = Color(0xFFE6EFEB), onSurfaceVariant = Color(0xFF526861),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF5F9F7),
    surfaceContainer = Color(0xFFEEF4F1), surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFE6EFEB), surfaceTint = Color(0xFF006955),
    outline = Color(0xFF778C85), outlineVariant = Color(0xFFD8E5DF),
)

internal val darkColors = darkColorScheme(
    primary = Color(0xFF8AE5BF), onPrimary = Color(0xFF062F28),
    primaryContainer = Color(0xFF185242), onPrimaryContainer = Color(0xFFCAFAE4),
    secondary = Color(0xFFA6D2BF), onSecondary = Pine,
    secondaryContainer = Color(0xFF28483E), onSecondaryContainer = Color(0xFFD2F7E7),
    tertiary = Color(0xFFFFB675),
    background = Color(0xFF0A1714), onBackground = Color(0xFFEDF9F3),
    surface = Color(0xFF152722), onSurface = Color(0xFFEDF9F3),
    surfaceVariant = Color(0xFF30463F), onSurfaceVariant = Color(0xFFADC4BA),
    surfaceContainerLowest = Color(0xFF081410), surfaceContainerLow = Color(0xFF10211D),
    surfaceContainer = Color(0xFF1E342D), surfaceContainerHigh = Color(0xFF243B34),
    surfaceContainerHighest = Color(0xFF30463F), surfaceTint = Color(0xFF8AE5BF),
    outline = Color(0xFF89A59A), outlineVariant = Color(0xFF334B43),
)

private val featureColors = darkColors.copy(
    primary = Lime, onPrimary = Pine, onSurface = Color.White,
    onSurfaceVariant = Color(0xFFD0E9DF), surfaceContainer = Color.White.copy(alpha = .12f),
)

private fun headingStyle(size: Int, spacing: Float) = TextStyle(
    fontSize = size.sp, lineHeight = (size + 6).sp, fontWeight = FontWeight.Bold,
    letterSpacing = spacing.sp, fontFeatureSettings = "tnum",
)

internal val cambioTypography = Typography(
    displaySmall = headingStyle(36, -1.2f),
    headlineMedium = headingStyle(28, -.8f),
    headlineSmall = headingStyle(24, -.6f),
    titleLarge = headingStyle(22, -.5f),
    titleMedium = headingStyle(17, -.2f),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
)

internal val cambioShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
internal fun AppPage(maxWidth: Dp = 520.dp, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Box(
            Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(Modifier.widthIn(max = maxWidth).fillMaxSize().padding(horizontal = 20.dp), content = content)
        }
    }
}

@Composable
internal fun ScrollPage(
    maxWidth: Dp = 520.dp,
    scroll: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    AppPage(maxWidth) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(scroll).padding(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
internal fun PageHeader(
    title: String,
    leading: (@Composable () -> Unit)? = null,
    action: @Composable () -> Unit = {},
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = leading != null && maxWidth < 300.dp * LocalDensity.current.fontScale
        val heading: @Composable (Modifier) -> Unit = { modifier ->
            Text(title, modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        }
        Column {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                leading?.invoke()
                if (stacked) Spacer(Modifier.weight(1f)) else heading(Modifier.weight(1f))
                action()
            }
            if (stacked) heading(Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun BackButton(onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(0.dp)) {
        Icon(painterResource(R.drawable.ic_back), null, Modifier.size(18.dp))
        Text(stringResource(R.string.chart_back))
    }
}

@Composable
internal fun Panel(
    padding: Dp = 18.dp,
    verticalPadding: Dp = padding,
    spacing: Dp = 12.dp,
    alignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            Modifier.padding(horizontal = padding, vertical = verticalPadding), verticalArrangement = Arrangement.spacedBy(spacing),
            horizontalAlignment = alignment, content = content,
        )
    }
}

// Fine offset curves echo the feather on the owl, without depicting rate data.
@Composable
internal fun FeaturePanel(content: @Composable ColumnScope.() -> Unit) {
    MaterialTheme(colorScheme = featureColors) {
        Surface(
            Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
            color = Pine, contentColor = Color.White,
        ) {
            Column(
                Modifier.drawBehind {
                    drawRect(Brush.linearGradient(listOf(Pine, Color(0xFF096652))))
                    val w = size.width
                    val h = size.height
                    repeat(15) { index ->
                        val shift = index * w * .024f
                        val curve = Path().apply {
                            moveTo(w * .43f + shift, h)
                            cubicTo(w * .86f + shift, h * .86f, w * .66f + shift, h * .12f, w * 1.06f + shift, 0f)
                        }
                        drawPath(curve, Lime.copy(alpha = .13f), style = Stroke(1.dp.toPx()))
                    }
                }.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoiceBar(options: List<T>, selected: T, onSelect: (T) -> Unit, label: @Composable (T) -> String) {
    val fontScale = LocalDensity.current.fontScale
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
        FlowRow(
            Modifier.fillMaxWidth().selectableGroup().padding(4.dp),
            maxItemsInEachRow = when {
                fontScale >= 1.7f -> 2
                fontScale >= 1.3f -> 3
                else -> options.size
            },
        ) {
            for (option in options) {
                val active = option == selected
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small,
                    color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                    contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Box(
                        Modifier.selectable(active, role = Role.RadioButton, onClick = { onSelect(option) })
                            .heightIn(min = 48.dp).padding(4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label(option), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
