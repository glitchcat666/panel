package com.example.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.CustomSoundItem
import com.example.audio.SoundFileManager
import com.example.audio.SoundType
import com.example.model.HudCustomizationSettings
import com.example.model.HudTheme
import com.example.ui.theme.TikTokCyan
import com.example.ui.theme.TikTokPink
import com.example.ui.theme.TikTokPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationBottomSheet(
    currentSettings: HudCustomizationSettings,
    soundFileManager: SoundFileManager,
    onSaveSettings: (HudCustomizationSettings) -> Unit,
    onPreviewSound: (SoundType) -> Unit,
    onPreviewCustomFile: (String) -> Unit,
    onRequestRecordAudio: () -> Unit,
    onRequestImportAudio: () -> Unit,
    onTestEpicEffect: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customSounds by soundFileManager.customSounds.collectAsState()

    var soundAlertsEnabled by remember { mutableStateOf(currentSettings.soundAlertsEnabled) }
    var volume by remember { mutableFloatStateOf(currentSettings.alertVolume) }
    var roseSound by remember { mutableStateOf(currentSettings.roseSound) }
    var likeSound by remember { mutableStateOf(currentSettings.likeSound) }
    var customRoseSoundPath by remember { mutableStateOf(currentSettings.customRoseSoundPath) }
    var customRoseSoundTitle by remember { mutableStateOf(currentSettings.customRoseSoundTitle) }
    var customLikeSoundPath by remember { mutableStateOf(currentSettings.customLikeSoundPath) }
    var customLikeSoundTitle by remember { mutableStateOf(currentSettings.customLikeSoundTitle) }

    // Epic gift effect states
    var epicEffectEnabled by remember { mutableStateOf(currentSettings.specialEffectSettings.enabled) }
    var sirenSeconds by remember { mutableIntStateOf(currentSettings.specialEffectSettings.sirenDurationSeconds) }
    var whiteoutSeconds by remember { mutableIntStateOf(currentSettings.specialEffectSettings.whiteoutDurationSeconds) }

    var playSoundOnRose by remember { mutableStateOf(currentSettings.playSoundOnRose) }
    var playSoundOnLikeInterval by remember { mutableStateOf(currentSettings.playSoundOnLikeInterval) }
    var likeInterval by remember { mutableIntStateOf(currentSettings.likeInterval) }
    var vibrationEnabled by remember { mutableStateOf(currentSettings.vibrationEnabled) }
    var hudOpacity by remember { mutableFloatStateOf(currentSettings.hudOpacity) }
    var hudTheme by remember { mutableStateOf(currentSettings.hudTheme) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF131B2E),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = TikTokCyan,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Опції кастомізації звуків",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Закрити",
                        tint = Color.LightGray
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1. Audio Import & Recording Action Hub ("звуки нужно импортувати або записати")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, TikTokPurple.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "🎙️ Власні звуки: Запис або Імпорт",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Запишіть власний голос через мікрофон або додайте будь-який MP3/WAV файл із телефону",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Record Audio Button
                        Button(
                            onClick = onRequestRecordAudio,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("record_audio_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Записати", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                        }

                        // Import Audio File Button
                        Button(
                            onClick = onRequestImportAudio,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("import_audio_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileOpen,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Імпортувати", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                        }
                    }

                    // Display list of custom sounds if any exist
                    if (customSounds.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Збережені кастомні звуки (${customSounds.size}):",
                            color = Color(0xFFCBD5E1),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            customSounds.forEach { soundItem ->
                                val isRoseActive = customRoseSoundPath == soundItem.filePath
                                val isLikeActive = customLikeSoundPath == soundItem.filePath

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF0F172A))
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = { onPreviewCustomFile(soundItem.filePath) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = "Прослухати",
                                                    tint = TikTokCyan,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Column {
                                                Text(
                                                    text = soundItem.title,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (soundItem.isRecorded) "🎙️ Запис (${soundItem.durationSeconds}с)" else "📁 Імпортований аудіофайл",
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            // Assign to Rose button
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isRoseActive) Color(0xFFE11D48) else Color(0xFF334155))
                                                    .clickable {
                                                        if (isRoseActive) {
                                                            customRoseSoundPath = null
                                                            customRoseSoundTitle = null
                                                        } else {
                                                            customRoseSoundPath = soundItem.filePath
                                                            customRoseSoundTitle = soundItem.title
                                                        }
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = if (isRoseActive) "✓ Роза 🌹" else "+ Роза 🌹",
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            // Assign to Likes button
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isLikeActive) Color(0xFF2563EB) else Color(0xFF334155))
                                                    .clickable {
                                                        if (isLikeActive) {
                                                            customLikeSoundPath = null
                                                            customLikeSoundTitle = null
                                                        } else {
                                                            customLikeSoundPath = soundItem.filePath
                                                            customLikeSoundTitle = soundItem.title
                                                        }
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = if (isLikeActive) "✓ Лайки ❤️" else "+ Лайки ❤️",
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            // Delete custom sound
                                            IconButton(
                                                onClick = {
                                                    if (customRoseSoundPath == soundItem.filePath) {
                                                        customRoseSoundPath = null
                                                        customRoseSoundTitle = null
                                                    }
                                                    if (customLikeSoundPath == soundItem.filePath) {
                                                        customLikeSoundPath = null
                                                        customLikeSoundTitle = null
                                                    }
                                                    soundFileManager.deleteCustomSound(soundItem)
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Видалити",
                                                    tint = Color.Gray,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sound Volume Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Гучність звукових сповіщень",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${(volume * 100).toInt()}%",
                            color = TikTokCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Slider(
                        value = volume,
                        onValueChange = { volume = it },
                        valueRange = 0.0f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = TikTokCyan,
                            activeTrackColor = TikTokCyan,
                            inactiveTrackColor = Color.DarkGray
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Rose Gift Sound Selection ("коли надислави розу подарунок в стриме то відтворює звук")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Звуковий сигнал для Рози 🌹",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (customRoseSoundPath != null)
                                    "Активно: Кастомний «$customRoseSoundTitle»"
                                else
                                    "Відтворюється при подарунку троянди",
                                color = if (customRoseSoundPath != null) Color(0xFFFF4D79) else Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = if (customRoseSoundPath != null) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        Switch(
                            checked = playSoundOnRose,
                            onCheckedChange = { playSoundOnRose = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = TikTokPink)
                        )
                    }

                    if (playSoundOnRose) {
                        Spacer(modifier = Modifier.height(10.dp))

                        // Custom sound choice for rose if set
                        if (customRoseSoundPath != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFE11D48).copy(alpha = 0.2f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = TikTokPink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Кастомний звук: $customRoseSoundTitle",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { customRoseSoundPath?.let { onPreviewCustomFile(it) } },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Тест",
                                            tint = TikTokCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            customRoseSoundPath = null
                                            customRoseSoundTitle = null
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Скинути на стандартний",
                                            tint = Color.LightGray,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Text(
                            text = "Або виберіть синтезований звук за замовчуванням:",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )

                        val roseOptions = listOf(
                            SoundType.ROSE_MAGIC,
                            SoundType.ROSE_FANFARE,
                            SoundType.ROSE_HARP
                        )
                        roseOptions.forEach { sound ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        roseSound = sound
                                        customRoseSoundPath = null
                                        customRoseSoundTitle = null
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = roseSound == sound && customRoseSoundPath == null,
                                    onClick = {
                                        roseSound = sound
                                        customRoseSoundPath = null
                                        customRoseSoundTitle = null
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = TikTokPink)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sound.title,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = sound.description,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(
                                    onClick = { onPreviewSound(sound) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Прослухати звук",
                                        tint = TikTokCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Likes Sound Selection ("скільки лайков щоб ставать звук на трансляції")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Звук для лайків на трансляції ❤️",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (customLikeSoundPath != null)
                                    "Активно: Кастомний «$customLikeSoundTitle» (кожні $likeInterval)"
                                else
                                    "Грати кожні $likeInterval лайків",
                                color = if (customLikeSoundPath != null) TikTokCyan else Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = if (customLikeSoundPath != null) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        Switch(
                            checked = playSoundOnLikeInterval,
                            onCheckedChange = { playSoundOnLikeInterval = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = TikTokCyan)
                        )
                    }

                    if (playSoundOnLikeInterval) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Інтервал лайків для звукового сигналу:",
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val intervals = listOf(25, 50, 100, 200, 500)
                            intervals.forEach { num ->
                                val selected = likeInterval == num
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) TikTokCyan else Color(0xFF0F172A))
                                        .clickable { likeInterval = num }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$num",
                                        color = if (selected) Color(0xFF0F172A) else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Custom sound choice for likes if set
                        if (customLikeSoundPath != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF2563EB).copy(alpha = 0.2f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = TikTokCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Кастомний звук: $customLikeSoundTitle",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { customLikeSoundPath?.let { onPreviewCustomFile(it) } },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Тест",
                                            tint = TikTokCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            customLikeSoundPath = null
                                            customLikeSoundTitle = null
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Скинути на стандартний",
                                            tint = Color.LightGray,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        val likeOptions = listOf(
                            SoundType.LIKE_POP,
                            SoundType.LIKE_COIN,
                            SoundType.LIKE_MILESTONE
                        )
                        likeOptions.forEach { sound ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        likeSound = sound
                                        customLikeSoundPath = null
                                        customLikeSoundTitle = null
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = likeSound == sound && customLikeSoundPath == null,
                                    onClick = {
                                        likeSound = sound
                                        customLikeSoundPath = null
                                        customLikeSoundTitle = null
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = TikTokCyan)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sound.title,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = sound.description,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(
                                    onClick = { onPreviewSound(sound) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Прослухати звук",
                                        tint = TikTokCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // HUD Appearance & Theme Options
            // 4. Epic Big Gift Effect Editor ("ефект кастомний з редактора: тривога звук -> через 5с сривання/звуковий бар'єр -> камера все біле 1 хв")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFEF4444).copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "💥 Редактор ефекту великого подарунка",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Сирена ➔ Звуковий бар'єр ➔ Біла камера (Flashbang)",
                                color = Color(0xFFFCA5A5),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Switch(
                            checked = epicEffectEnabled,
                            onCheckedChange = { epicEffectEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFFEF4444))
                        )
                    }

                    if (epicEffectEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))

                        // Siren duration slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Час сирени перед зламом бар'єра:",
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp
                            )
                            Text(
                                text = "$sirenSeconds сек",
                                color = Color.Yellow,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = sirenSeconds.toFloat(),
                            onValueChange = { sirenSeconds = it.toInt() },
                            valueRange = 2f..10f,
                            steps = 7,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.Yellow,
                                activeTrackColor = Color.Yellow,
                                inactiveTrackColor = Color.DarkGray
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Whiteout camera duration slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Тривалість білого екрана камери:",
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp
                            )
                            Text(
                                text = if (whiteoutSeconds == 60) "1 хвилина (60с)" else "$whiteoutSeconds сек",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = whiteoutSeconds.toFloat(),
                            onValueChange = { whiteoutSeconds = it.toInt() },
                            valueRange = 15f..120f,
                            steps = 6,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.DarkGray
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Test effect button
                        Button(
                            onClick = onTestEpicEffect,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "⚡ Протестувати ефект зараз (5с Сирена ➔ Удар ➔ Білий екран)",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // HUD Appearance & Theme Options
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Вигляд плаваючого вікна (HUD)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Theme selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HudTheme.values().forEach { theme ->
                            val isSelected = hudTheme == theme
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) Color(theme.primaryHex).copy(alpha = 0.25f) else Color(0xFF0F172A))
                                    .clickable { hudTheme = theme }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(theme.primaryHex))
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = theme.title.substringBefore(" "),
                                        color = if (isSelected) Color(theme.primaryHex) else Color.LightGray,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Opacity slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Прозорість панелі",
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp
                        )
                        Text(
                            text = "${(hudOpacity * 100).toInt()}%",
                            color = TikTokCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = hudOpacity,
                        onValueChange = { hudOpacity = it },
                        valueRange = 0.5f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = TikTokCyan,
                            activeTrackColor = TikTokCyan,
                            inactiveTrackColor = Color.DarkGray
                        )
                    )

                    // Vibration toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Тактильна вібрація під час сигналів",
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp
                        )
                        Switch(
                            checked = vibrationEnabled,
                            onCheckedChange = { vibrationEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = TikTokCyan)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Save and apply button
            Button(
                onClick = {
                    val updated = currentSettings.copy(
                        soundAlertsEnabled = soundAlertsEnabled,
                        alertVolume = volume,
                        roseSound = roseSound,
                        likeSound = likeSound,
                        customRoseSoundPath = customRoseSoundPath,
                        customRoseSoundTitle = customRoseSoundTitle,
                        customLikeSoundPath = customLikeSoundPath,
                        customLikeSoundTitle = customLikeSoundTitle,
                        playSoundOnRose = playSoundOnRose,
                        playSoundOnLikeInterval = playSoundOnLikeInterval,
                        likeInterval = likeInterval,
                        vibrationEnabled = vibrationEnabled,
                        hudOpacity = hudOpacity,
                        hudTheme = hudTheme,
                        specialEffectSettings = currentSettings.specialEffectSettings.copy(
                            enabled = epicEffectEnabled,
                            sirenDurationSeconds = sirenSeconds,
                            whiteoutDurationSeconds = whiteoutSeconds
                        )
                    )
                    onSaveSettings(updated)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_customization_button"),
                colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "Зберегти налаштування",
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
