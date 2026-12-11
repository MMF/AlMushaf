package com.mfouad.almushaf.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * The brown field at the top of a sheet about one ayah (the word sheet, the tafsir): where
 * the ayah is, and a few actions on white discs.
 *
 * @param grip a pill to pull the sheet down by; left out where the header is not on a sheet
 * @param tag test tag of the title
 */
@Composable
fun SheetHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    grip: Boolean = true,
    tag: String = "",
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = AppTheme.colors
    Column(modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom)))) {
        if (grip) {
            Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 36.dp, height = 4.dp).clip(CircleShape).background(colors.onHero.copy(alpha = 0.45f)))
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = if (grip) 4.dp else 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }.testTag(tag)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onHero, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onHeroSecondary, maxLines = 1)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        }
    }
}

/** An action of a [SheetHeader]: a brown icon on a white disc; gold when the ayah already has it. */
@Composable
fun SheetHeaderAction(icon: ImageVector, label: String, tag: String, marked: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Color.White)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }.testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (marked) Color(0xFFB8860B) else Color(0xFF5A3A22), modifier = Modifier.size(20.dp))
    }
}
