package com.alaa.legacyrouteropener.presentation.home.view.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alaa.legacyrouteropener.domain.model.HardwarePreset
import com.alaa.legacyrouteropener.ui.theme.LocalBridgeColors

@Composable
internal fun PresetPicker(id: String, msg: (String) -> String, choose: (HardwarePreset) -> Unit) {
    val colors = LocalBridgeColors.current
    var expanded by remember { mutableStateOf(false) }
    Text(msg("device_type"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, colors.strongBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.text)
        ) {
            Text(msg("preset_${id}_name"), modifier = Modifier.weight(1f))
            Text("▾", color = colors.muted)
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            HardwarePreset.entries.forEach { preset ->
                DropdownMenuItem(
                    text = { Text(msg("preset_${preset.id}_name")) },
                    onClick = {
                        choose(preset)
                        expanded = false
                    }
                )
            }
        }
    }
    Text(msg("preset_${id}_help"), color = colors.muted, fontSize = 13.sp)
}
