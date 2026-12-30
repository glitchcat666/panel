package com.example.model

import com.example.audio.SoundType

data class GiftEvent(
    val id: String = System.currentTimeMillis().toString(),
    val senderName: String,
    val giftName: String,
    val count: Int,
    val diamondCost: Int,
    val timestamp: Long = System.currentTimeMillis()
)

data class LiveStreamState(
    val username: String = "",
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val errorMessage: String? = null,
    val roomTitle: String = "",
    val totalLikes: Long = 0L,
    val viewerCount: Int = 0,
    val roseCount: Int = 0,
    val lastLikeIncrement: Int = 0,
    val lastGift: GiftEvent? = null,
    val recentGifts: List<GiftEvent> = emptyList(),
    val isSoundMuted: Boolean = false,
    val roomId: String? = null,
    val isRealStream: Boolean = true,
    val isWaitingForStreamToStart: Boolean = false,
    val streamStatusText: String = "Очікування підключення",
    val specialEffectState: SpecialEffectState = SpecialEffectState()
)

enum class SpecialEffectStage {
    IDLE,
    ALARM_SIREN,    // 5-second countdown with pulsing red alarm siren
    SONIC_BOOM,     // broken sound barrier shockwave detonation
    WHITEOUT        // full-screen blinding white camera flash for 1 minute
}

data class SpecialEffectState(
    val stage: SpecialEffectStage = SpecialEffectStage.IDLE,
    val countdownSeconds: Int = 0,
    val triggerGiftName: String = "",
    val triggerSender: String = ""
)

data class SpecialGiftEffectSettings(
    val enabled: Boolean = true,
    val triggerOnBigGifts: Boolean = true,
    val minDiamonds: Int = 5,
    val sirenDurationSeconds: Int = 5,
    val whiteoutDurationSeconds: Int = 60,
    val allowEarlyCancel: Boolean = true
)

enum class HudTheme(val title: String, val primaryHex: Long, val accentHex: Long) {
    TIKTOK_NEON("TikTok Neon", 0xFF00F2FE, 0xFFFF0050),
    PURPLE_GLOW("Purple Glow", 0xFFA855F7, 0xFFEC4899),
    CYBER_EMERALD("Cyber Emerald", 0xFF10B981, 0xFF06B6D4),
    SUNSET_GOLD("Sunset Gold", 0xFFF59E0B, 0xFFEF4444)
}

data class HudCustomizationSettings(
    val soundAlertsEnabled: Boolean = true,
    val alertVolume: Float = 0.85f,
    val roseSound: SoundType = SoundType.ROSE_MAGIC,
    val likeSound: SoundType = SoundType.LIKE_POP,
    val playSoundOnRose: Boolean = true,
    val playSoundOnLikeInterval: Boolean = true,
    val likeInterval: Int = 50, // Play sound every 50 likes
    val vibrationEnabled: Boolean = true,
    val hudOpacity: Float = 0.92f,
    val hudTheme: HudTheme = HudTheme.TIKTOK_NEON,
    val showViewers: Boolean = true,
    val autoReconnect: Boolean = true,
    val customRoseSoundPath: String? = null,
    val customRoseSoundTitle: String? = null,
    val customLikeSoundPath: String? = null,
    val customLikeSoundTitle: String? = null,
    val specialEffectSettings: SpecialGiftEffectSettings = SpecialGiftEffectSettings()
)
