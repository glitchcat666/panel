package com.example.ui.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HudCustomizationSettings
import com.example.model.LiveStreamState

@Composable
fun FloatingHudView(
    streamState: LiveStreamState,
    settings: HudCustomizationSettings,
    onToggleMute: () -> Unit,
    onSimulateRose: () -> Unit,
    onSimulateLikes: (Int) -> Unit,
    onOpenCustomization: () -> Unit,
    onCloseHud: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(true) }

    // Pulse animation for live status
    val infiniteTransition = rememberInfiniteTransition(label = "hud_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Rose alert bounce
    val roseScale = remember { Animatable(1f) }
    LaunchedEffect(streamState.roseCount) {
        if (streamState.roseCount > 0) {
            roseScale.animateTo(1.35f, tween(150))
            roseScale.animateTo(1.0f, tween(200))
        }
    }

    // Likes bounce
    val likeScale = remember { Animatable(1f) }
    LaunchedEffect(streamState.totalLikes) {
        if (streamState.totalLikes > 0) {
            likeScale.animateTo(1.22f, tween(100))
            likeScale.animateTo(1.0f, tween(150))
        }
    }

    val primaryColor = Color(settings.hudTheme.primaryHex)
    val accentColor = Color(settings.hudTheme.accentHex)
    val bgAlpha = settings.hudOpacity.coerceIn(0.4f, 1f)
    val cardBackground = Color(0xFF0F172A).copy(alpha = bgAlpha)

    Surface(
        modifier = modifier
            .widthIn(max = 340.dp)
            .animateContentSize()
            .clip(RoundedCornerShape(22.dp))
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(primaryColor, accentColor)),
                shape = RoundedCornerShape(22.dp)
            ),
        color = cardBackground,
        shadowElevation = 14.dp,
        tonalElevation = 6.dp
    ) {
        if (!isExpanded) {
            // Minimized Floating Badge Mode
            Row(
                modifier = Modifier
                    .clickable { isExpanded = true }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(if (streamState.isConnected) Color(0xFFFF0050) else Color.Gray)
                )

                // Like counter badge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Likes",
                        tint = Color(0xFFFF0050),
                        modifier = Modifier
                            .size(18.dp)
                            .scale(likeScale.value)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${streamState.totalLikes}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                // Rose counter badge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "🌹",
                        fontSize = 16.sp,
                        modifier = Modifier.scale(roseScale.value)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "${streamState.roseCount}",
                        color = primaryColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                // Sound status icon
                Icon(
                    imageVector = if (streamState.isSoundMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                    contentDescription = "Sound Status",
                    tint = if (streamState.isSoundMuted) Color(0xFFEF4444) else Color(0xFF10B981),
                    modifier = Modifier.size(18.dp)
                )

                IconButton(
                    onClick = { isExpanded = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = "Розгорнути HUD",
                        tint = Color.LightGray,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        } else {
            // Full Interactive HUD Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                // Top drag/header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val isActivelyLive = streamState.isConnected && !streamState.isWaitingForStreamToStart
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(
                                    if (isActivelyLive) Color(0xFFFF0050)
                                    else if (streamState.isWaitingForStreamToStart) Color(0xFFEAB308)
                                    else Color.Gray
                                )
                        )
                        Text(
                            text = if (isActivelyLive) "В ЕТЕРІ 🔴"
                            else if (streamState.isWaitingForStreamToStart) "ОЧІКУВАННЯ ⏳"
                            else "ОФЛАЙН",
                            color = if (isActivelyLive) Color(0xFFFF0050)
                            else if (streamState.isWaitingForStreamToStart) Color(0xFFEAB308)
                            else Color.LightGray,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Minimize button
                        IconButton(
                            onClick = { isExpanded = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Згорнути панель",
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Close button
                        IconButton(
                            onClick = onCloseHud,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Закрити панель",
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Streamer info
                Text(
                    text = if (streamState.username.isNotBlank()) "@${streamState.username}" else "TikTok Live HUD",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Stats Dashboard (Likes & Roses side-by-side)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Likes Card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hud_likes_card"),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = "Likes Icon",
                                    tint = Color(0xFFFF0050),
                                    modifier = Modifier
                                        .size(20.dp)
                                        .scale(likeScale.value)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Лайки",
                                    color = Color.LightGray,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${streamState.totalLikes}",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp
                            )
                            // Progress to next sound interval
                            val interval = settings.likeInterval.coerceAtLeast(10)
                            val progress = ((streamState.totalLikes % interval).toFloat() / interval).coerceIn(0f, 1f)
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = primaryColor,
                                trackColor = Color.DarkGray
                            )
                        }
                    }

                    // Rose Gifts Card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hud_roses_card"),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "🌹",
                                    fontSize = 18.sp,
                                    modifier = Modifier.scale(roseScale.value)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Троянди",
                                    color = Color.LightGray,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${streamState.roseCount}",
                                color = Color(0xFFFF4D79),
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Звук готовий",
                                color = Color(0xFF10B981),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Recent gift alert banner
                AnimatedVisibility(
                    visible = streamState.lastGift != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    streamState.lastGift?.let { gift ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF2E1065).copy(alpha = 0.7f))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "🎁", fontSize = 14.sp)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${gift.senderName}: ${gift.giftName} x${gift.count}!",
                                color = Color(0xFFE9D5FF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Sound On Stream Control ("щоб ставать звук на трансляції")
                Button(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("hud_toggle_sound_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (streamState.isSoundMuted) Color(0xFF334155) else primaryColor.copy(alpha = 0.9f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (streamState.isSoundMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                            contentDescription = "Перемикач звуку",
                            tint = if (streamState.isSoundMuted) Color(0xFFEF4444) else Color(0xFF0F172A),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (streamState.isSoundMuted) "Звук вимкнено (Натисніть увімкнути)" else "Звук активний на трансляції",
                            color = if (streamState.isSoundMuted) Color.White else Color(0xFF0F172A),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Fast test actions & Customization shortcut
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Send Rose Test
                    Button(
                        onClick = onSimulateRose,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("hud_test_rose_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("🌹 Тест Рози", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    // Send Likes Test
                    Button(
                        onClick = { onSimulateLikes(50) },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("hud_test_likes_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("+50 ❤️", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    // Customization Button
                    IconButton(
                        onClick = onOpenCustomization,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF334155))
                            .testTag("hud_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Налаштування кастомізації",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
