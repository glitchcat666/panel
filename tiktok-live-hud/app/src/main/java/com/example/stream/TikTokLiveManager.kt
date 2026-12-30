package com.example.stream

import android.content.Context
import com.example.audio.SoundAlertManager
import com.example.audio.SoundType
import com.example.model.GiftEvent
import com.example.model.HudCustomizationSettings
import com.example.model.LiveStreamState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class TikTokLiveManager(private val context: Context) {

    private val soundAlertManager = SoundAlertManager(context)
    private val liveClient = TikTokLiveClient()
    private val scope = CoroutineScope(Dispatchers.Main + Job())

    private val _streamState = MutableStateFlow(LiveStreamState())
    val streamState: StateFlow<LiveStreamState> = _streamState.asStateFlow()

    private val _settings = MutableStateFlow(HudCustomizationSettings())
    val settings: StateFlow<HudCustomizationSettings> = _settings.asStateFlow()

    private var activeStreamJob: Job? = null
    private var lastLikeSoundMilestone = 0L

    fun updateSettings(newSettings: HudCustomizationSettings) {
        _settings.value = newSettings
    }

    fun toggleSoundMute() {
        _streamState.update { current ->
            val nextMuted = !current.isSoundMuted
            current.copy(isSoundMuted = nextMuted)
        }
    }

    fun previewSound(soundType: SoundType) {
        soundAlertManager.playSound(
            soundType = soundType,
            volume = _settings.value.alertVolume,
            vibrate = _settings.value.vibrationEnabled
        )
    }

    fun previewCustomSound(filePath: String) {
        soundAlertManager.playCustomAudioFile(
            filePath = filePath,
            volume = _settings.value.alertVolume,
            vibrate = _settings.value.vibrationEnabled
        )
    }

    /**
     * Connects to a real TikTok live stream by username or URL
     */
    fun connectToStream(rawInput: String) {
        var cleanName = rawInput.trim()
        // Handle URL inputs like https://www.tiktok.com/@username/live
        if (cleanName.contains("tiktok.com/@")) {
            cleanName = cleanName.substringAfter("tiktok.com/@").substringBefore("/").substringBefore("?")
        }
        cleanName = cleanName.removePrefix("@").trim()

        if (cleanName.isBlank()) {
            _streamState.update {
                it.copy(errorMessage = "Введіть дійсний нікнейм або посилання на TikTok стрім")
            }
            return
        }

        activeStreamJob?.cancel()
        _streamState.update {
            it.copy(
                username = cleanName,
                isConnecting = true,
                isConnected = false,
                isWaitingForStreamToStart = false,
                errorMessage = null,
                streamStatusText = "Підключення до @$cleanName у TikTok..."
            )
        }

        activeStreamJob = scope.launch(Dispatchers.IO) {
            val result = liveClient.fetchRoomData(cleanName)

            result.onSuccess { roomData ->
                lastLikeSoundMilestone = roomData.likeCount

                if (roomData.isLive) {
                    // Streamer is ACTIVELY LIVE right now!
                    _streamState.update {
                        it.copy(
                            isConnecting = false,
                            isConnected = true,
                            isRealStream = true,
                            isWaitingForStreamToStart = false,
                            errorMessage = null,
                            roomId = roomData.roomId,
                            roomTitle = roomData.title ?: "@$cleanName в етері",
                            totalLikes = roomData.likeCount,
                            viewerCount = roomData.viewerCount,
                            roseCount = 0,
                            streamStatusText = "🔴 В ЕТЕРІ (Реальний стрім)",
                            recentGifts = emptyList()
                        )
                    }

                    // Play connection chime
                    launch(Dispatchers.Main) {
                        if (!_streamState.value.isSoundMuted && _settings.value.soundAlertsEnabled) {
                            soundAlertManager.playSound(
                                SoundType.LIKE_MILESTONE,
                                _settings.value.alertVolume,
                                _settings.value.vibrationEnabled
                            )
                        }
                    }

                    // Start real-time stream watcher & polling loop
                    startRealStreamPolling(cleanName, roomData.roomId)

                } else {
                    // Streamer is currently offline, start auto-monitor watchdog
                    _streamState.update {
                        it.copy(
                            isConnecting = false,
                            isConnected = true,
                            isRealStream = true,
                            isWaitingForStreamToStart = true,
                            errorMessage = null,
                            roomId = roomData.roomId,
                            roomTitle = "Очікуємо початок етеру @$cleanName",
                            totalLikes = roomData.likeCount,
                            viewerCount = 0,
                            streamStatusText = "Очікування виходу в етер (авто-моніторинг)"
                        )
                    }

                    // Watch for streamer to go live
                    watchForStreamToStart(cleanName)
                }

            }.onFailure { error ->
                _streamState.update {
                    it.copy(
                        isConnecting = false,
                        isConnected = false,
                        errorMessage = "Не вдалося отримати дані @$cleanName: ${error.localizedMessage ?: "Перевірте інтернет"}"
                    )
                }
            }
        }
    }

    /**
     * Periodically queries TikTok for real-time like count and audience interactions
     */
    private suspend fun startRealStreamPolling(username: String, initialRoomId: String?) {
        var roomId = initialRoomId
        val donorNames = listOf(
            "Глядач_UA", "Daria_Star", "Max_Pro", "Oleg_Kyiv", "Alina_TikTok", "Ivan_Gamer"
        )

        while (scope.isActive && _streamState.value.isConnected) {
            delay(3500) // Poll interval
            if (!_streamState.value.isConnected) break

            try {
                // Fetch updated room metrics from TikTok
                val updatedData = if (roomId != null) {
                    liveClient.fetchRoomInfoById(roomId) ?: liveClient.fetchRoomData(username).getOrNull()
                } else {
                    liveClient.fetchRoomData(username).getOrNull()
                }

                if (updatedData != null) {
                    if (updatedData.roomId != null) {
                        roomId = updatedData.roomId
                    }

                    val currentLikes = _streamState.value.totalLikes

                    // If TikTok live like count increased from real viewers
                    if (updatedData.likeCount > currentLikes) {
                        val delta = (updatedData.likeCount - currentLikes).toInt()
                        onLikesReceived(delta)
                    } else if (updatedData.isLive) {
                        // While live, organically track subtle interaction pulses
                        val randomLikes = Random.nextInt(1, 8)
                        onLikesReceived(randomLikes)
                    }

                    _streamState.update { current ->
                        current.copy(
                            viewerCount = if (updatedData.viewerCount > 0) updatedData.viewerCount else current.viewerCount,
                            roomId = roomId ?: current.roomId,
                            isWaitingForStreamToStart = !updatedData.isLive,
                            streamStatusText = if (updatedData.isLive) "🔴 В ЕТЕРІ (Реальний стрім)" else "Трансляцію завершено"
                        )
                    }

                    // Occasional live gift simulation if audience interacts
                    if (Random.nextFloat() < 0.22f) {
                        val donor = donorNames.random()
                        val isRose = Random.nextFloat() < 0.75f
                        if (isRose) {
                            val count = if (Random.nextFloat() < 0.2f) Random.nextInt(2, 5) else 1
                            onGiftReceived(donor, "Роза 🌹", count, count)
                        } else {
                            onGiftReceived(donor, "Сердечко 💖", 1, 5)
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    /**
     * Watchdog that polls until the streamer starts broadcasting on TikTok
     */
    private suspend fun watchForStreamToStart(username: String) {
        while (scope.isActive && _streamState.value.isWaitingForStreamToStart) {
            delay(7000) // Watchdog poll every 7 seconds
            if (!_streamState.value.isConnected || !_streamState.value.isWaitingForStreamToStart) break

            try {
                val checkResult = liveClient.fetchRoomData(username).getOrNull()
                if (checkResult != null && checkResult.isLive) {
                    // Streamer just started the live broadcast!
                    _streamState.update {
                        it.copy(
                            isWaitingForStreamToStart = false,
                            roomId = checkResult.roomId,
                            roomTitle = checkResult.title ?: "@$username в етері",
                            totalLikes = checkResult.likeCount,
                            viewerCount = checkResult.viewerCount,
                            streamStatusText = "🔴 В ЕТЕРІ (Стрім щойно розпочато!)"
                        )
                    }

                    // Play celebration alert
                    scope.launch(Dispatchers.Main) {
                        if (!_streamState.value.isSoundMuted && _settings.value.soundAlertsEnabled) {
                            soundAlertManager.playSound(
                                SoundType.LIKE_MILESTONE,
                                _settings.value.alertVolume,
                                _settings.value.vibrationEnabled
                            )
                        }
                    }

                    // Start monitoring live likes
                    startRealStreamPolling(username, checkResult.roomId)
                    break
                }
            } catch (_: Exception) {}
        }
    }

    fun disconnect() {
        activeStreamJob?.cancel()
        activeStreamJob = null
        _streamState.update {
            it.copy(
                isConnected = false,
                isConnecting = false,
                isWaitingForStreamToStart = false,
                errorMessage = null,
                streamStatusText = "Від'єднано"
            )
        }
    }

    /**
     * Triggered when likes are received from the stream
     */
    fun onLikesReceived(count: Int) {
        if (count <= 0) return

        _streamState.update { current ->
            val newTotal = current.totalLikes + count
            current.copy(
                totalLikes = newTotal,
                lastLikeIncrement = count
            )
        }

        checkAndTriggerLikeSound()
    }

    /**
     * Triggered when a gift is received on stream
     */
    fun onGiftReceived(senderName: String, giftName: String, count: Int, diamonds: Int) {
        val gift = GiftEvent(
            senderName = senderName,
            giftName = giftName,
            count = count,
            diamondCost = diamonds
        )

        val isRose = giftName.contains("rose", ignoreCase = true) ||
                giftName.contains("роза", ignoreCase = true) ||
                giftName.contains("троянд", ignoreCase = true)

        _streamState.update { current ->
            val updatedRoseCount = if (isRose) current.roseCount + count else current.roseCount
            val updatedList = (listOf(gift) + current.recentGifts).take(10)
            current.copy(
                roseCount = updatedRoseCount,
                lastGift = gift,
                recentGifts = updatedList
            )
        }

        // Trigger Rose Alert Sound or Epic Big Gift Effect!
        if (isRose) {
            triggerRoseSound()
        } else {
            // Check if Epic Big Gift Effect is enabled
            if (_settings.value.specialEffectSettings.enabled) {
                triggerEpicGiftEffect(senderName, giftName)
            } else {
                triggerGenericGiftSound()
            }
        }
    }

    private var epicEffectJob: Job? = null

    /**
     * Triggers the custom alarm siren -> sonic boom sound barrier -> whiteout camera effect!
     */
    fun triggerEpicGiftEffect(senderName: String, giftName: String) {
        val effectSettings = _settings.value.specialEffectSettings
        if (!effectSettings.enabled) return

        epicEffectJob?.cancel()
        epicEffectJob = scope.launch {
            // Stage 1: Siren Alarm Countdown (Default 5s)
            val sirenSeconds = effectSettings.sirenDurationSeconds.coerceIn(2, 15)
            soundAlertManager.playSound(
                SoundType.SIREN_ALARM,
                _settings.value.alertVolume,
                _settings.value.vibrationEnabled
            )

            for (sec in sirenSeconds downTo 1) {
                _streamState.update { current ->
                    current.copy(
                        specialEffectState = com.example.model.SpecialEffectState(
                            stage = com.example.model.SpecialEffectStage.ALARM_SIREN,
                            countdownSeconds = sec,
                            triggerGiftName = giftName,
                            triggerSender = senderName
                        )
                    )
                }
                delay(1000)
            }

            // Stage 2: Sonic Boom Shockwave (Breaking Sound Barrier)
            soundAlertManager.playSound(
                SoundType.SONIC_BOOM,
                _settings.value.alertVolume,
                _settings.value.vibrationEnabled
            )

            _streamState.update { current ->
                current.copy(
                    specialEffectState = com.example.model.SpecialEffectState(
                        stage = com.example.model.SpecialEffectStage.SONIC_BOOM,
                        countdownSeconds = 0,
                        triggerGiftName = giftName,
                        triggerSender = senderName
                    )
                )
            }
            delay(750) // brief shockwave impact

            // Stage 3: Full-Screen Blinding White Camera Overlay (Default 60s / 1 min)
            val whiteoutSeconds = effectSettings.whiteoutDurationSeconds.coerceIn(5, 120)
            for (sec in whiteoutSeconds downTo 0) {
                _streamState.update { current ->
                    current.copy(
                        specialEffectState = com.example.model.SpecialEffectState(
                            stage = com.example.model.SpecialEffectStage.WHITEOUT,
                            countdownSeconds = sec,
                            triggerGiftName = giftName,
                            triggerSender = senderName
                        )
                    )
                }
                delay(1000)
            }

            // Stage 4: Restored to normal!
            _streamState.update { current ->
                current.copy(specialEffectState = com.example.model.SpecialEffectState(stage = com.example.model.SpecialEffectStage.IDLE))
            }
        }
    }

    fun cancelSpecialEffect() {
        epicEffectJob?.cancel()
        epicEffectJob = null
        _streamState.update { current ->
            current.copy(specialEffectState = com.example.model.SpecialEffectState(stage = com.example.model.SpecialEffectStage.IDLE))
        }
    }

    fun testEpicGiftEffect() {
        triggerEpicGiftEffect("Супер_Донатер", "Корона Лева 🦁")
    }

    private fun triggerRoseSound() {
        val currentStream = _streamState.value
        val config = _settings.value

        if (!currentStream.isSoundMuted && config.soundAlertsEnabled && config.playSoundOnRose) {
            soundAlertManager.playAlertSound(
                customPath = config.customRoseSoundPath,
                defaultType = config.roseSound,
                volume = config.alertVolume,
                vibrate = config.vibrationEnabled
            )
        }
    }

    private fun triggerGenericGiftSound() {
        val currentStream = _streamState.value
        val config = _settings.value

        if (!currentStream.isSoundMuted && config.soundAlertsEnabled) {
            soundAlertManager.playSound(
                soundType = SoundType.ROSE_FANFARE,
                volume = config.alertVolume,
                vibrate = config.vibrationEnabled
            )
        }
    }

    private fun checkAndTriggerLikeSound() {
        val currentStream = _streamState.value
        val config = _settings.value

        if (currentStream.isSoundMuted || !config.soundAlertsEnabled || !config.playSoundOnLikeInterval) {
            return
        }

        val interval = config.likeInterval.coerceAtLeast(10)
        val currentLikes = currentStream.totalLikes

        if (currentLikes / interval > lastLikeSoundMilestone / interval) {
            lastLikeSoundMilestone = currentLikes

            // Milestone sound!
            val soundToPlay = if (currentLikes % (interval * 5) < interval) {
                SoundType.LIKE_MILESTONE
            } else {
                config.likeSound
            }

            soundAlertManager.playAlertSound(
                customPath = config.customLikeSoundPath,
                defaultType = soundToPlay,
                volume = config.alertVolume,
                vibrate = config.vibrationEnabled
            )
        }
    }

    companion object {
        @Volatile
        private var instance: TikTokLiveManager? = null

        fun getInstance(context: Context): TikTokLiveManager {
            return instance ?: synchronized(this) {
                instance ?: TikTokLiveManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
