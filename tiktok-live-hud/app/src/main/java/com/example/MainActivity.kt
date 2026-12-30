package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.FloatingOverlayService
import com.example.stream.TikTokLiveManager
import com.example.ui.components.CustomizationBottomSheet
import com.example.ui.components.LiveStreamDashboard
import com.example.ui.components.PermissionDialog
import com.example.ui.components.StreamConnectionCard
import com.example.ui.overlay.FloatingHudView
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.TikTokCyan
import com.example.ui.theme.TikTokPink
import com.example.ui.theme.TikTokPurple

class MainActivity : ComponentActivity() {

    private lateinit var liveManager: TikTokLiveManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        liveManager = TikTokLiveManager.getInstance(this)

        val shouldOpenSettingsOnLaunch = intent?.getBooleanExtra("open_settings", false) ?: false

        setContent {
            MyApplicationTheme {
                MainScreen(
                    liveManager = liveManager,
                    initialOpenSettings = shouldOpenSettingsOnLaunch
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    liveManager: TikTokLiveManager,
    initialOpenSettings: Boolean = false
) {
    val context = LocalContext.current
    val streamState by liveManager.streamState.collectAsState()
    val settings by liveManager.settings.collectAsState()

    val soundFileManager = remember { com.example.audio.SoundFileManager.getInstance(context) }
    val recorderManager = remember { com.example.audio.AudioRecorderManager(context) }

    var hasOverlayPermission by remember {
        mutableStateOf(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.canDrawOverlays(context) else true)
    }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var showCustomizationSheet by remember { mutableStateOf(initialOpenSettings) }
    var showRecorderDialog by remember { mutableStateOf(false) }
    var isOverlayServiceActive by remember { mutableStateOf(false) }
    var showInAppHudPreview by remember { mutableStateOf(false) }

    // Audio file import launcher (SAF Zero-Permission)
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val imported = soundFileManager.importAudioFile(uri)
            if (imported != null) {
                Toast.makeText(context, "Аудіо «${imported.title}» успішно імпортовано!", Toast.LENGTH_SHORT).show()
                liveManager.previewCustomSound(imported.filePath)
            } else {
                Toast.makeText(context, "Не вдалося імпортувати файл", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Microphone permission launcher for voice recording
    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showRecorderDialog = true
        } else {
            Toast.makeText(context, "Для запису звуку потрібен дозвіл до мікрофона", Toast.LENGTH_LONG).show()
        }
    }

    // Overlay permission launcher
    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
        hasOverlayPermission = granted
        if (granted) {
            Toast.makeText(context, "Дозвіл накладання надано! Тепер панель готова до роботи", Toast.LENGTH_LONG).show()
            // Auto open floating HUD
            FloatingOverlayService.start(context)
            isOverlayServiceActive = true
        } else {
            Toast.makeText(context, "Дозвіл не надано. Панель не зможе показуватися поверх TikTok", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "TikTok Live HUD",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 19.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(TikTokPink)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "LIVE",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                },
                actions = {
                    // Customization button ("і кнопка добавить customization options")
                    IconButton(
                        onClick = { showCustomizationSheet = true },
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .testTag("appbar_customization_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Опції кастомізації",
                            tint = TikTokCyan
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = DarkSurface
                )
            )
        },
        containerColor = DarkBackground
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // 1. Primary Action: Open Panel Button ("кнопка відкрити панель")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = DarkSurface
                    ),
                    shape = RoundedCornerShape(22.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(listOf(TikTokCyan, TikTokPink))
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(TikTokCyan, TikTokPink))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = null,
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (isOverlayServiceActive) "Плаваюча панель активна" else "Плаваюча панель поверх додатків",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = if (hasOverlayPermission)
                                "Дозвіл надано! Панель відображатиме лайки, звук та троянди поверх екрана."
                            else
                                "Натисніть кнопку нижче, щоб надати системний дозвіл та відкрити панель.",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                        )

                        // The "Open Panel" button requested by the user
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                                    // When pressed, request permission to show over other apps in Android
                                    showPermissionDialog = true
                                } else {
                                    hasOverlayPermission = true
                                    if (isOverlayServiceActive) {
                                        FloatingOverlayService.stop(context)
                                        isOverlayServiceActive = false
                                        Toast.makeText(context, "Плаваючу панель закрито", Toast.LENGTH_SHORT).show()
                                    } else {
                                        FloatingOverlayService.start(context)
                                        isOverlayServiceActive = true
                                        Toast.makeText(context, "Плаваючу панель відкрито на екрані!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("open_panel_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isOverlayServiceActive) Color(0xFFEF4444) else TikTokCyan
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(
                                imageVector = if (isOverlayServiceActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = if (isOverlayServiceActive) Color.White else Color(0xFF0F172A),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isOverlayServiceActive)
                                    "Закрити плаваючу панель (Stop HUD)"
                                else
                                    "Відкрити панель (Open HUD)",
                                color = if (isOverlayServiceActive) Color.White else Color(0xFF0F172A),
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp
                            )
                        }

                        // Status pill
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (hasOverlayPermission) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (hasOverlayPermission) Color(0xFF10B981) else Color(0xFFF59E0B),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (hasOverlayPermission)
                                    "Дозвіл «Показувати поверх інших додатків» увімкнено"
                                else
                                    "Потрібно надати дозвіл показу поверх інших додатків",
                                color = if (hasOverlayPermission) Color(0xFF10B981) else Color(0xFFF59E0B),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // 2. TikTok Live Stream Connection Card or Live Dashboard
                // "і коли дозловили то показує потключись через стрим тиктока і коли подкючено то показується скількі лайков..."
                if (hasOverlayPermission) {
                    if (!streamState.isConnected) {
                        // Show "Підключись через стрім тіктока"
                        StreamConnectionCard(
                            streamState = streamState,
                            onConnect = { username ->
                                liveManager.connectToStream(username)
                            }
                        )
                    } else {
                        // Connected! Show Live Likes, Sound Controls, and Rose Alerts
                        LiveStreamDashboard(
                            streamState = streamState,
                            settings = settings,
                            onToggleSoundMute = { liveManager.toggleSoundMute() },
                            onSimulateRose = { count ->
                                liveManager.onGiftReceived(
                                    senderName = "Глядач_Лайв",
                                    giftName = "Роза 🌹",
                                    count = count,
                                    diamonds = count
                                )
                            },
                            onSimulateLikes = { count ->
                                liveManager.onLikesReceived(count)
                            },
                            onSimulateCustomGift = { giftName ->
                                liveManager.onGiftReceived(
                                    senderName = "Топ_Донатер",
                                    giftName = giftName,
                                    count = 1,
                                    diamonds = 10
                                )
                            },
                            onDisconnect = {
                                liveManager.disconnect()
                            }
                        )
                    }
                } else {
                    // Prompt banner before permission is granted
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Крок 1: Надайте дозвіл накладання",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Після надання дозволу відкриється форма підключення до трансляції TikTok та активується плаваючий віджет.",
                                color = Color(0xFF94A3B8),
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { showPermissionDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Надати дозвіл зараз", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 3. Customization Options Quick Access Card ("і кнопка добавить customization options")
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCustomizationSheet = true }
                        .testTag("customization_card"),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1E293B)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = TikTokPurple,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Опції кастомізації",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "Звук рози, інтервал лайків, гучність, тема",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Button(
                            onClick = { showCustomizationSheet = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("open_customization_button")
                        ) {
                            Text("Змінити", color = TikTokCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 4. In-App HUD Preview Toggle
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Вбудований прев'ю HUD на цьому екрані",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Зручно тестувати безпосередньо в додатку",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp
                                )
                            }
                            Button(
                                onClick = { showInAppHudPreview = !showInAppHudPreview },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (showInAppHudPreview) TikTokPink else Color(0xFF1E293B)
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (showInAppHudPreview) "Сховати" else "Показати",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (showInAppHudPreview) {
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF0F172A))
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                FloatingHudView(
                                    streamState = streamState,
                                    settings = settings,
                                    onToggleMute = { liveManager.toggleSoundMute() },
                                    onSimulateRose = {
                                        liveManager.onGiftReceived("Глядач_Прев'ю", "Роза 🌹", 1, 1)
                                    },
                                    onSimulateLikes = { count ->
                                        liveManager.onLikesReceived(count)
                                    },
                                    onOpenCustomization = { showCustomizationSheet = true },
                                    onCloseHud = { showInAppHudPreview = false }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // Permission Request Dialog
            if (showPermissionDialog) {
                PermissionDialog(
                    onDismiss = { showPermissionDialog = false },
                    onRequestPermission = {
                        showPermissionDialog = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            overlayPermissionLauncher.launch(intent)
                        } else {
                            hasOverlayPermission = true
                        }
                    }
                )
            }

            // Customization Options Bottom Sheet
            if (showCustomizationSheet) {
                CustomizationBottomSheet(
                    currentSettings = settings,
                    soundFileManager = soundFileManager,
                    onSaveSettings = { updated ->
                        liveManager.updateSettings(updated)
                    },
                    onPreviewSound = { soundType ->
                        liveManager.previewSound(soundType)
                    },
                    onPreviewCustomFile = { path ->
                        liveManager.previewCustomSound(path)
                    },
                    onRequestRecordAudio = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            if (androidx.core.content.ContextCompat.checkSelfPermission(
                                    context,
                                    android.Manifest.permission.RECORD_AUDIO
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            ) {
                                showRecorderDialog = true
                            } else {
                                recordAudioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                            }
                        } else {
                            showRecorderDialog = true
                        }
                    },
                    onRequestImportAudio = {
                        audioPickerLauncher.launch("audio/*")
                    },
                    onDismiss = { showCustomizationSheet = false }
                )
            }

            // Sound Recorder Dialog ("звуки потрібно записати")
            if (showRecorderDialog) {
                com.example.ui.components.SoundRecorderDialog(
                    recorderManager = recorderManager,
                    soundFileManager = soundFileManager,
                    onPreviewSound = { path ->
                        liveManager.previewCustomSound(path)
                    },
                    onSoundSaved = { item, assignTo ->
                        Toast.makeText(context, "Звук «${item.title}» збережено!", Toast.LENGTH_SHORT).show()
                        when (assignTo) {
                            "ROSE" -> {
                                liveManager.updateSettings(
                                    settings.copy(
                                        customRoseSoundPath = item.filePath,
                                        customRoseSoundTitle = item.title
                                    )
                                )
                                Toast.makeText(context, "Встановлено для подарунка Рози 🌹", Toast.LENGTH_SHORT).show()
                            }
                            "LIKE" -> {
                                liveManager.updateSettings(
                                    settings.copy(
                                        customLikeSoundPath = item.filePath,
                                        customLikeSoundTitle = item.title
                                    )
                                )
                                Toast.makeText(context, "Встановлено для сигналу Лайків ❤️", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onDismiss = { showRecorderDialog = false }
                )
            }
        }
    }
}
