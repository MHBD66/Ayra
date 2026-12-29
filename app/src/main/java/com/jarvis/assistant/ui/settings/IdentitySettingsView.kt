package com.jarvis.assistant.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.data.JarvisConstants
import com.jarvis.assistant.ui.theme.JarvisTypography
import com.jarvis.assistant.ui.theme.LocalJarvisPalette

/**
 * Name and language settings; values feed PromptBuilder on every live session.
 */
@Composable
fun IdentitySettingsView(
    userName: String,
    language: String,
    onNameChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    val onePx = with(LocalDensity.current) { 1.toDp() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        SettingsTopBar(title = "name & language", backLabel = "done", onBack = onBack)

        Spacer(modifier = Modifier.height(24.dp))
        HairlineDivider()

        Text(
            text = "name",
            style = JarvisTypography.bodyLight,
            color = palette.primary,
            modifier = Modifier.padding(vertical = 18.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(onePx, palette.divider)
                .padding(horizontal = 14.dp, vertical = 16.dp)
        ) {
            if (userName.isEmpty()) {
                Text(
                    text = "your name",
                    style = JarvisTypography.bodyLight,
                    color = palette.secondary
                )
            }
            BasicTextField(
                value = userName,
                onValueChange = onNameChange,
                singleLine = true,
                textStyle = JarvisTypography.bodyLight.copy(color = palette.primary),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(palette.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(28.dp))
        HairlineDivider()

        Text(
            text = "language",
            style = JarvisTypography.bodyLight,
            color = palette.primary,
            modifier = Modifier.padding(vertical = 18.dp)
        )

        JarvisConstants.LANGUAGE_OPTIONS.forEach { (value, label) ->
            val selected = value == language
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onLanguageChange(value) }
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = JarvisTypography.bodyLight,
                    color = if (selected) palette.primary else palette.secondary
                )
                Text(
                    text = if (selected) "on" else "",
                    style = JarvisTypography.statusMono,
                    color = palette.primary
                )
            }
            HairlineDivider()
        }
    }
}
