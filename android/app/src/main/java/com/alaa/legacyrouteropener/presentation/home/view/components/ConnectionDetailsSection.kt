package com.alaa.legacyrouteropener.presentation.home.view.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alaa.legacyrouteropener.domain.model.TlsInfo
import com.alaa.legacyrouteropener.presentation.components.BridgeLink
import com.alaa.legacyrouteropener.presentation.components.bidiIsolate
import com.alaa.legacyrouteropener.ui.theme.LocalBridgeColors

@Composable
internal fun ConnectionDetailsSection(
    tlsInfo: TlsInfo?,
    logsProvider: () -> List<String>,
    msg: (String) -> String,
    onClear: () -> Unit
) {
    val colors = LocalBridgeColors.current
    val logEntries = logsProvider()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            tlsInfo?.let { bidiIsolate(listOfNotNull(it.protocol, it.cipherSuite).joinToString(" · ")) }
                ?: msg("connection_idle"),
            modifier = Modifier.weight(1f),
            color = colors.muted,
            fontSize = 13.sp
        )
        BridgeLink(msg("clear"), onClick = onClear)
    }
    tlsInfo?.takeIf { it.peerSubject != null }?.let {
        Text(
            msg("identity_unverified") + " · " + bidiIsolate(it.peerSubject.orEmpty()),
            color = colors.warning,
            fontSize = 13.sp
        )
    }
    val logs = rememberLazyListState()
    LaunchedEffect(logEntries) {
        if (logEntries.isNotEmpty()) logs.scrollToItem(logEntries.lastIndex)
    }
    Surface(
        color = colors.terminal,
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .height(185.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            LazyColumn(
                state = logs,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (logEntries.isEmpty()) item { Text(msg("logs_empty"), color = colors.muted, fontSize = 13.sp) }
                items(logEntries) { line ->
                    val color = when {
                        line.startsWith("[ERR]") -> colors.error
                        line.startsWith("[CACHE]") -> colors.info
                        line.startsWith("[2") -> colors.success
                        else -> colors.text
                    }
                    Text(
                        line,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontFamily = FontFamily.Monospace,
                        color = color
                    )
                }
            }
        }
    }
}
