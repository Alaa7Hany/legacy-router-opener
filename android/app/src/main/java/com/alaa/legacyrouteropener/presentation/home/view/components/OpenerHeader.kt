package com.alaa.legacyrouteropener.presentation.home.view.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alaa.legacyrouteropener.domain.model.AppLanguage
import com.alaa.legacyrouteropener.presentation.components.BridgeIcons
import com.alaa.legacyrouteropener.ui.theme.LocalBridgeColors

@Composable
internal fun OpenerHeader(
    selectedLanguage: AppLanguage,
    msg: (String) -> String,
    onChooseLanguage: (AppLanguage) -> Unit
) {
    val colors = LocalBridgeColors.current
    var languageMenu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            msg("app_title"),
            modifier = Modifier.weight(1f),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 25.sp
        )
        Box {
            TextButton(
                onClick = { languageMenu = true },
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                Icon(BridgeIcons.Globe, null, Modifier.size(17.dp), tint = colors.muted)
                Spacer(Modifier.width(4.dp))
                Text(msg("language_label"), fontSize = 13.sp, color = colors.muted)
            }
            DropdownMenu(expanded = languageMenu, onDismissRequest = { languageMenu = false }) {
                for (language in AppLanguage.entries) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                language.displayName,
                                fontWeight = if (selectedLanguage == language) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            onChooseLanguage(language)
                            languageMenu = false
                        }
                    )
                }
            }
        }
    }
}
