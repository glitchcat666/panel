package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioRecorderManager
import com.example.audio.CustomSoundItem
import com.example.audio.SoundFileManager
import com.example.ui.theme.TikTokCyan
import com.example.ui.theme.TikTokPink
import java.io.File

@Composable
fun SoundRecorderDialog(
    recorderManager: AudioRecorderManager,
    soundFileManager: SoundFileManager,
    onPreviewSound: (String) -> Unit,
    onSoundSaved: (CustomSoundItem, assignTo: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val isRecording by recorderManager.isRecording.collectAsState()
    val recordingSeconds by recorderManager.recordingSeconds.collectAsState()

    var recordedFile by remember { mutableStateOf<File?>(null) }
    var soundTitle by remember { mutableStateOf("Мій звук") }
    var assignOption by remember { mutableStateOf("ROSE") } // "ROSE", "LIKE", "NONE"

    val infiniteTransition = rememberInfiniteTransition(label = "mic_record")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_pulse"
    )

    AlertDialog(
        onDismissRequest = {
            if (isRecording) {
                recorderManager.cancelRecording()
            }
            onDismiss()
        },
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Запис власного звуку",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = "Запишіть голос або звук для сповіщення на стрімі",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                // Big Microphone Visual Button
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .scale(if (isRecording) pulseScale else 1.0f)
                        .clip(CircleShape)
                        .background(
                            if (isRecording)
                                Brush.radialGradient(listOf(Color(0xFFEF4444), Color(0xFF7F1D1D)))
                            else
                                Brush.linearGradient(listOf(TikTokCyan, TikTokPink))
                        )
                        .border(
                            width = 2.dp,
                            color = if (isRecording) Color.Red else Color.Transparent,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = {
                            if (isRecording) {
                                val file = recorderManager.stopRecording()
                                recordedFile = file
                            } else {
                                recordedFile = null
                                recorderManager.startRecording()
                            }
                        },
                        modifier = Modifier.size(90.dp).testTag("record_mic_button")
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isRecording) "Зупинити запис" else "Почати запис",
                            tint = Color.White,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Timer display
                val minutes = recordingSeconds / 60
                val seconds = recordingSeconds % 60
                Text(
                    text = if (isRecording)
                        String.format("🔴 Запис... %02d:%02d", minutes, seconds)
                    else if (recordedFile != null)
                        "✅ Запис готовий (${recordingSeconds} сек)"
                    else
                        "Натисніть мікрофон для старту",
                    color = if (isRecording) Color(0xFFEF4444) else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                // When recording is finished, show title input and assignment options
                if (recordedFile != null && !isRecording) {
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = soundTitle,
                        onValueChange = { soundTitle = it },
                        label = { Text("Назва звуку") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("sound_title_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TikTokCyan,
                            unfocusedBorderColor = Color(0xFF334155),
                            cursorColor = TikTokCyan,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Playback preview button
                    Button(
                        onClick = {
                            recordedFile?.let { onPreviewSound(it.absolutePath) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = TikTokCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Прослухати запис ▶", color = Color.White, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Призначити цей звук для:",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val options = listOf(
                            "ROSE" to "🌹 Роза",
                            "LIKE" to "❤️ Лайки",
                            "NONE" to "📁 Тільки зберегти"
                        )
                        options.forEach { (key, label) ->
                            val selected = assignOption == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) TikTokPink else Color(0xFF1E293B))
                                    .clickable { assignOption = key }
                                    .padding(vertical = 8.dp)
                                    .border(
                                        width = if (selected) 1.dp else 0.dp,
                                        color = if (selected) Color.White else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (recordedFile != null && !isRecording) {
                Button(
                    onClick = {
                        val file = recordedFile ?: return@Button
                        val item = soundFileManager.saveRecordingAsCustomSound(
                            file = file,
                            title = soundTitle,
                            durationSeconds = recordingSeconds
                        )
                        onSoundSaved(item, assignOption)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("save_recorded_sound_button")
                ) {
                    Text(
                        text = "Зберегти та застосувати",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    if (isRecording) {
                        recorderManager.cancelRecording()
                    }
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Закрити", color = Color.LightGray)
            }
        },
        containerColor = Color(0xFF131B2E),
        shape = RoundedCornerShape(22.dp)
    )
}
