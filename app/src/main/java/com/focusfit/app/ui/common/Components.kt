package com.focusfit.app.ui.common
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        subtitle?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Text(title, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
fun InfoCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}

@Composable
fun ComingSoon(title: String, milestone: String, description: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(milestone, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(description, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * A round, tinted badge holding an icon, or an emoji when there is no icon (sports and to-dos the user named),
 * so built-in and personal items look like one set.
 */
@Composable
fun IconBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    emoji: String?,
    modifier: Modifier = Modifier,
    container: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.secondaryContainer,
    content: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    androidx.compose.material3.Surface(
        modifier = modifier.size(40.dp),
        shape = androidx.compose.foundation.shape.CircleShape,
        color = container,
        contentColor = content,
    ) {
        Box(contentAlignment = Alignment.Center) {
            // App emojis (sports, sessions, suggestions) become icons; only the user's own stay emoji.
            val resolved = icon ?: emoji?.let(::emojiIcon)
            when {
                resolved != null -> androidx.compose.material3.Icon(resolved, contentDescription = null, modifier = Modifier.size(22.dp))
                emoji != null -> Text(emoji, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** A small rounded label with an icon, e.g. "🔥 5-day streak" in the Today header. */
@Composable
fun StatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    container: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
        color = container,
    ) {
        androidx.compose.foundation.layout.Row(
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            androidx.compose.material3.Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** A card or section heading with a small leading icon in the primary colour. */
@Composable
fun SectionTitle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
) {
    androidx.compose.foundation.layout.Row(modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(text, style = style, modifier = Modifier.padding(start = 8.dp))
    }
}

/** A line of text with a small leading icon, for lists such as exercise cues or weekly wins. */
@Composable
fun Bullet(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium) {
    androidx.compose.foundation.layout.Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
        androidx.compose.material3.Icon(
            icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp).size(16.dp),
        )
        Text(text, style = style, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Icon + text for the inside of a button. */
@Composable
fun IconLabel(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    androidx.compose.material3.Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
    Text(text, Modifier.padding(start = 6.dp))
}

/**
 * The big card at the top of each tab: a small upper-case [eyebrow], a large [title] and the
 * tab's key numbers, on a white (dark: near-black) card with a soft green wash at the top.
 */
@Composable
fun HeroCard(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    centered: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
    ) {
        Column(
            Modifier.fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(scheme.primaryContainer.copy(alpha = 0.6f), androidx.compose.ui.graphics.Color.Transparent),
                    ),
                )
                .padding(20.dp),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            Text(
                eyebrow.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurfaceVariant,
                letterSpacing = androidx.compose.ui.unit.TextUnit(1f, androidx.compose.ui.unit.TextUnitType.Sp),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.fillMaxWidth())
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth())
            }
            content()
        }
    }
}

/** A tile with a big number over a small label, for grids of key figures. */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier, accent: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A row of [StatTile]s sharing the width equally. */
@Composable
fun StatRow(vararg tiles: Pair<String, String>, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.forEach { (v, l) -> StatTile(v, l, Modifier.weight(1f)) }
    }
}

/** An app emoji shown as its Material icon (or as text when it has none), followed by [text]. */
@Composable
fun EmojiLabel(emoji: String, text: String, modifier: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge) {
    androidx.compose.foundation.layout.Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        val icon = emojiIcon(emoji)
        if (icon != null) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        } else {
            Text(emoji, style = style)
        }
        Text(text, style = style, modifier = Modifier.padding(start = 10.dp))
    }
}
