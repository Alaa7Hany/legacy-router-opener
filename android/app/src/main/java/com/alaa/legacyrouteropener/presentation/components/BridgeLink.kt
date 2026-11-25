package com.alaa.legacyrouteropener.presentation.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alaa.legacyrouteropener.ui.theme.LocalBridgeColors

@Composable
internal fun BridgeLink(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled, contentPadding = PaddingValues(horizontal = 4.dp)) {
        Text(
            label,
            textDecoration = TextDecoration.Underline,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = LocalBridgeColors.current.link
        )
    }
}
