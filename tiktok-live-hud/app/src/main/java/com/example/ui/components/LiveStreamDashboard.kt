package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HudCustomizationSettings
import com.example.model.LiveStreamState
import com.example.ui.theme.TikTokCyan
import com.example.ui.theme.TikTokPink

@Composable
fun LiveStreamDashboard(
    streamState: LiveStreamState,
    settings: HudCustomizationSettings,
    onToggleSoundMute: () -> Unit,
    onSimulateRose: (Int) -> Unit,
    onSimulateLikes: (Int) -> Unit,
    onSimulateCustomGift: (String) -> Unit,
    onTestEpicEffect: () -> Unit = {},
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Pulse animation for live broadcast dot
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_live")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_pulse"
    )

    // Animation for likes counter bounce
    val heartScale = remember { Animatable(1f) }
    LaunchedEffect(streamState.totalLikes) {
        if (streamState.totalLikes > 0) {
            heartScale.animateTo(1.25f, tween(100))
            heartScale.animateTo(1.0f, tween(120))
        }
    }

    // Animation for rose counter bounce
    val roseScale = remember { Animatable(1f) }
    LaunchedEffect(streamState.roseCount) {
        if (streamState.roseCount > 0) {
            roseScale.animateTo(1.35f, tween(150))
            roseScale.animateTo(1.0f, tween(180))
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Stream Header status card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131B2E)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val isActivelyLive = !streamState.isWaitingForStreamToStart
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(if (isActivelyLive) Color(0xFFFF0050) else Color(0xFFF59E0B))
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isActivelyLive) "🔴 В ЕТЕРІ" else "⏳ ОЧІКУВАННЯ ЕТЕРУ",
                                color = if (isActivelyLive) Color(0xFFFF0050) else Color(0xFFF59E0B),
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "@${streamState.username}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isActivelyLive) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = "Глядачі",
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${streamState.viewerCount} глядачів на трансляції",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp
                                )
                            } else {
                                Text(
                                    text = "Очікуємо початок стріму в TikTok (перевірка кожні 7с)",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDisconnect,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                    modifier = Modifier.testTag("disconnect_stream_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Від'єднатися",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Від'єднати", fontSize = 12.sp)
                }
            }
        }

        // Live Likes & Sound Control ("щоб ставать звук на трансляції")
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131B2E)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF0050).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Лайки",
                                tint = Color(0xFFFF0050),
                                modifier = Modifier
                                    .size(28.dp)
                                    .scale(heartScale.value)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Лічильник лайків",
                                color = Color(0xFF94A3B8),
                                fontSize = 13.sp
                            )
                            Text(
                                text = "${streamState.totalLikes}",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 28.sp
                            )
                        }
                    }

                    // Sound alert indicator badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (streamState.isSoundMuted) Color(0xFF334155) else Color(0xFF065F46))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (streamState.isSoundMuted) "Звук вимкн." else "Звук грає 🔔",
                            color = if (streamState.isSoundMuted) Color.LightGray else Color(0xFF34D399),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Progress to next like sound alert
                val interval = settings.likeInterval.coerceAtLeast(10)
                val currentInInterval = streamState.totalLikes % interval
                val progress = (currentInInterval.toFloat() / interval).coerceIn(0f, 1f)

                Text(
                    text = "До наступного звукового сигналу: ${interval - currentInInterval} лайків (кожні $interval)",
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = TikTokCyan,
                    trackColor = Color(0xFF1E293B)
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Master Sound on Live Stream Toggle Button ("щоб ставать звук на трансляції")
                Button(
                    onClick = onToggleSoundMute,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("toggle_stream_sound_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (streamState.isSoundMuted) Color(0xFF334155) else TikTokCyan
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (streamState.isSoundMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                        contentDescription = "Керування звуком",
                        tint = if (streamState.isSoundMuted) Color(0xFFEF4444) else Color(0xFF0F172A),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (streamState.isSoundMuted)
                            "Звук призупинено (Натисніть увімкнути звук на трансляції)"
                        else
                            "Звук активний на трансляції (Натисніть зупинити)",
                        color = if (streamState.isSoundMuted) Color.White else Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Rose Gifts Section ("коли надислави розу подарунок в стриме то відтворює звук")
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(listOf(Color(0xFFFF0050), Color(0xFFA855F7))),
                    shape = RoundedCornerShape(20.dp)
                ),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF191024)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "🌹",
                            fontSize = 32.sp,
                            modifier = Modifier.scale(roseScale.value)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Отримано Троянд (Rose)",
                                color = Color(0xFFE9D5FF),
                                fontSize = 13.sp
                            )
                            Text(
                                text = "${streamState.roseCount}",
                                color = Color(0xFFFF4D79),
                                fontWeight = FontWeight.Black,
                                fontSize = 28.sp
                            )
                        }
                    }

                    // Test Rose Sound Button
                    Button(
                        onClick = { onSimulateRose(1) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("simulate_rose_button")
                    ) {
                        Text("🌹 Тест Рози", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                val roseSoundName = settings.customRoseSoundTitle ?: settings.roseSound.title
                Text(
                    text = "Кожна подарована роза автоматично відтворює звуковий сигнал на вашому етері: «$roseSoundName».",
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }

        // Live Stream Test & Simulator Tools
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131B2E)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Швидке тестування реакцій стріму:",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSimulateLikes(10) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("+10 ❤️", fontSize = 12.sp, color = Color.White)
                    }

                    Button(
                        onClick = { onSimulateLikes(50) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("+50 ❤️", fontSize = 12.sp, color = Color.White)
                    }

                    Button(
                        onClick = { onSimulateRose(5) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBE185D)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("x5 🌹", fontSize = 12.sp, color = Color.White)
                    }

                    Button(
                        onClick = { onSimulateCustomGift("Панда 🐼") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("🐼 Панда", fontSize = 12.sp, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onTestEpicEffect,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("test_epic_effect_dashboard_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "💥 ТЕСТ: 5с Сирена ➔ Звуковий бар'єр ➔ Біла камера (1хв)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Recent Gifts Feed
        if (streamState.recentGifts.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131B2E)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Останні подарунки на трансляції:",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(streamState.recentGifts) { gift ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1E293B))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = gift.giftName,
                                        fontSize = 13.sp
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${gift.senderName} (x${gift.count})",
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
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
