package com.alaa.legacyrouteropener.presentation.home.view.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alaa.legacyrouteropener.domain.model.ProxyState
import com.alaa.legacyrouteropener.presentation.components.BridgeLink
import com.alaa.legacyrouteropener.presentation.components.HelpButton
import com.alaa.legacyrouteropener.presentation.components.InlineNote
import com.alaa.legacyrouteropener.presentation.components.bidiIsolate
import com.alaa.legacyrouteropener.presentation.home.contract.HomeIntent
import com.alaa.legacyrouteropener.ui.theme.LocalBridgeColors

@Composable
internal fun DeviceSettingsSection(
    state: ProxyState,
    addressFocus: FocusRequester,
    addressHelp: Boolean,
    onToggleAddressHelp: () -> Unit,
    msg: (String) -> String,
    onIntent: (HomeIntent) -> Unit
) {
    val colors = LocalBridgeColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(msg("device_address"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        HelpButton(msg("address_help_label"), onToggleAddressHelp)
    }
    if (addressHelp) {
        InlineNote(msg("address_help") + " " + msg("example") + " " + bidiIsolate("192.168.1.1:443"))
    }
    OutlinedTextField(
        value = state.routerIp,
        onValueChange = { onIntent(HomeIntent.UpdateRouterIp(it)) },
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(addressFocus)
            .semantics { contentDescription = msg("device_address") },
        singleLine = true,
        isError = state.validationError != null,
        textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
        placeholder = { Text("192.168.1.1") },
        supportingText = state.validationError?.let { error -> { Text(msg(error.messageKey)) } }
    )
    state.detectedGateway?.let { gateway ->
        BridgeLink(msg("use_detected") + " " + bidiIsolate(gateway)) {
            onIntent(HomeIntent.UseDetectedGateway)
        }
    }
    Spacer(Modifier.height(8.dp))
    PresetPicker(state.presetId, msg) { preset ->
        onIntent(HomeIntent.ChoosePreset(preset))
    }
    Spacer(Modifier.height(12.dp))
    OutlinedButton(
        onClick = { onIntent(HomeIntent.ApplyChanges) },
        border = BorderStroke(1.dp, colors.strongBorder),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.alternate,
            contentColor = colors.text
        )
    ) { Text(msg("apply")) }
    Spacer(Modifier.height(8.dp))
}
