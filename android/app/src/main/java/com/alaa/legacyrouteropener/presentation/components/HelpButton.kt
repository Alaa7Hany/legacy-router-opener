package com.alaa.legacyrouteropener.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alaa.legacyrouteropener.ui.theme.LocalBridgeColors

@Composable
internal fun HelpButton(description: String, action: () -> Unit) {
    val colors = LocalBridgeColors.current
    IconButton(onClick = action, modifier = Modifier.semantics { contentDescription = description }) {
        Surface(
            color = colors.alternate,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, colors.strongBorder)
        ) {
            Box(Modifier.size(25.dp), contentAlignment = Alignment.Center) {
                Text("?", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
