package dev.jj.thinkfirst

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A plain rounded button: the palest gray, or light turquoise when [on]. */
@Composable
fun Pill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, on: Boolean = false, label: String = text) {
    val fill by animateColorAsState(if (on) Look.TurquoiseLight else Look.Button, label = "pill")
    Box(
        modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(CircleShape)
            .background(fill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Look.Black, textAlign = TextAlign.Center,
            modifier = if (label == text) Modifier else Modifier.clearAndSetSemantics { contentDescription = label },
        )
    }
}
