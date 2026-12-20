package com.mehar.jarvis.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mehar.jarvis.dashboard.R
import com.mehar.jarvis.dashboard.theme.MeharColors
import com.mehar.jarvis.dashboard.theme.neonGlassCard

/**
 * Prompt bar matching the reference: glass pill with text field, circular transcript button
 * and gradient send button. IME padding is handled by the parent route container so the bar
 * is not pushed up twice when the keyboard opens.
 */
@Composable
fun AssistantInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onOpenChatHistory: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canSend = value.isNotBlank()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .neonGlassCard(20.dp)
            .padding(start = 6.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.prompt_hint),
                    color = MeharColors.TextMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                cursorColor = MeharColors.NeonCyan,
                focusedTextColor = MeharColors.TextPrimary,
                unfocusedTextColor = MeharColors.TextPrimary
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f)
        )

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xFF0A1026))
                .border(1.dp, MeharColors.NeonPurple.copy(alpha = 0.8f), CircleShape)
                .clickable(onClick = onOpenChatHistory),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.ChatBubbleOutline,
                contentDescription = stringResource(R.string.cd_chat_history),
                tint = MeharColors.NeonCyan,
                modifier = Modifier.size(20.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    if (canSend) {
                        Brush.linearGradient(
                            listOf(MeharColors.NeonPurple, Color(0xFF4F46E5), MeharColors.NeonMagenta)
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(Color(0xFF1E293B), Color(0xFF1E293B))
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (canSend) MeharColors.NeonCyan.copy(alpha = 0.7f) else Color(0xFF334155),
                    shape = CircleShape
                )
                .clickable(enabled = canSend, onClick = onSend),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = stringResource(R.string.cd_send_message),
                tint = if (canSend) Color.White else MeharColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
