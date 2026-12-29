package com.jarvis.assistant.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.tools.ToolDispatcher
import com.jarvis.assistant.ui.theme.JarvisTypography
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Per-tool switches plus a read-only view of the in-memory tool audit log.
 */
@Composable
fun ToolPermissionsView(
    screenControl: Boolean,
    typeText: Boolean,
    openApp: Boolean,
    openUrl: Boolean,
    callContact: Boolean,
    auditEntries: List<ToolDispatcher.AuditEntry>,
    onScreenControlChange: (Boolean) -> Unit,
    onTypeTextChange: (Boolean) -> Unit,
    onOpenAppChange: (Boolean) -> Unit,
    onOpenUrlChange: (Boolean) -> Unit,
    onCallContactChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        SettingsTopBar(title = "tool permissions", backLabel = "done", onBack = onBack)

        Spacer(modifier = Modifier.height(20.dp))
        HairlineDivider()

        ToggleRow("screen control", screenControl, onScreenControlChange)
        HairlineDivider()
        ToggleRow("type text", typeText, onTypeTextChange)
        HairlineDivider()
        ToggleRow("open app", openApp, onOpenAppChange)
        HairlineDivider()
        ToggleRow("open url", openUrl, onOpenUrlChange)
        HairlineDivider()
        ToggleRow("call contact", callContact, onCallContactChange)
        HairlineDivider()

        Spacer(modifier = Modifier.height(26.dp))
        Text(
            text = "audit log",
            style = JarvisTypography.statusMono,
            color = palette.primary
        )
        Spacer(modifier = Modifier.height(12.dp))
        HairlineDivider()

        val recent = auditEntries.asReversed().take(30)
        if (recent.isEmpty()) {
            Text(
                text = "no tool calls yet",
                style = JarvisTypography.bodyLight,
                color = palette.secondary,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        } else {
            recent.forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timeFormat.format(Date(entry.timestampMs)),
                        style = JarvisTypography.statusMono,
                        color = palette.secondary
                    )
                    Text(
                        text = entry.tool,
                        style = JarvisTypography.bodyLight,
                        color = palette.primary,
                        modifier = Modifier.weight(1f, fill = false).padding(horizontal = 12.dp)
                    )
                    Text(
                        text = if (entry.ok) "ok" else "fail",
                        style = JarvisTypography.statusMono,
                        color = if (entry.ok) palette.secondary else palette.primary
                    )
                }
                HairlineDivider()
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val palette = LocalJarvisPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = JarvisTypography.bodyLight,
            color = palette.primary
        )
        MonochromeSwitch(checked = checked, onCheckedChange = onChange)
    }
}
