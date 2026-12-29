package com.jarvis.assistant.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.data.TranscriptEntry
import com.jarvis.assistant.ui.theme.JarvisTypography
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Read-only transcript of the last 100 caption lines with a clear action.
 */
@Composable
fun TranscriptView(
    transcript: List<TranscriptEntry>,
    onClear: () -> Unit,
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
        SettingsTopBar(title = "transcript", backLabel = "done", onBack = onBack)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${transcript.size} lines",
                style = JarvisTypography.statusMono,
                color = palette.secondary
            )
            Text(
                text = if (transcript.isEmpty()) "" else "clear",
                style = JarvisTypography.statusMono,
                color = palette.primary,
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClear
                    )
                    .padding(vertical = 6.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        HairlineDivider()

        if (transcript.isEmpty()) {
            Text(
                text = "nothing recorded yet",
                style = JarvisTypography.bodyLight,
                color = palette.secondary,
                modifier = Modifier.padding(vertical = 18.dp)
            )
        } else {
            transcript.forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = entry.role.label(),
                        style = JarvisTypography.statusMono,
                        color = palette.primary
                    )
                    Text(
                        text = timeFormat.format(Date(entry.timestampMs)),
                        style = JarvisTypography.statusMono,
                        color = palette.secondary
                    )
                }
                Text(
                    text = entry.text,
                    style = JarvisTypography.bodyLight,
                    color = palette.secondary,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                HairlineDivider()
            }
        }
    }
}
