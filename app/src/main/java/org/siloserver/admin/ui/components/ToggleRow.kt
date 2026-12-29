package org.siloserver.admin.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.siloserver.admin.ui.theme.SiloBlue
import org.siloserver.admin.ui.theme.SiloBorder
import org.siloserver.admin.ui.theme.SiloMuted
import org.siloserver.admin.ui.theme.SiloSurfaceHigh
import org.siloserver.admin.ui.theme.SiloText

@Composable
fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = if (enabled) SiloText else SiloMuted)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SiloMuted)
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SiloBlue,
                checkedBorderColor = SiloBlue,
                uncheckedThumbColor = SiloMuted,
                uncheckedTrackColor = SiloSurfaceHigh,
                uncheckedBorderColor = SiloBorder,
                disabledCheckedTrackColor = SiloBlue.copy(alpha = 0.4f),
                disabledUncheckedTrackColor = SiloSurfaceHigh,
            ),
        )
    }
}
