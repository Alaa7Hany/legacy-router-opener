package com.alaa.legacyrouteropener.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alaa.legacyrouteropener.ui.theme.LocalBridgeColors

@Composable
internal fun InlineNote(text: String, accent: Color = LocalBridgeColors.current.strongBorder) {
    val colors = LocalBridgeColors.current
    Surface(
        color = colors.alternate,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, accent),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    ) {
        Text(text, modifier = Modifier.padding(10.dp), fontSize = 13.sp, color = colors.text)
    }
}
