package com.example.stream

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class TikTokLiveRoomData(
    val isLive: Boolean,
    val roomId: String?,
    val title: String?,
    val likeCount: Long,
    val viewerCount: Int,
    val streamerNickname: String?,
    val rawStatus: Int
)

class TikTokLiveClient {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val defaultUserAgent =
        "Mozilla/5.0 (Linux; Android 13; SM-S918B Build/TP1A.220624.014) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.6367.113 Mobile Safari/537.36 TikTok/34.5.3"

    /**
     * Checks if a TikTok streamer is currently LIVE and retrieves real stream metrics.
     */
    fun fetchRoomData(username: String): Result<TikTokLiveRoomData> {
        val cleanName = username.trim().removePrefix("@")
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Введіть нікнейм TikTok"))
        }

        // Method 1: TikTok live user room JSON API
        try {
            val apiUrl = "https://www.tiktok.com/api-live/user/room/?aid=1988&unique_id=$cleanName&sourceType=54"
            val request = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", defaultUserAgent)
                .header("Referer", "https://www.tiktok.com/@$cleanName/live")
                .header("Accept", "application/json, text/plain, */*")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyString = response.body?.string().orEmpty()
                    if (bodyString.isNotBlank() && bodyString.startsWith("{")) {
                        val parsed = parseApiJson(bodyString)
                        if (parsed != null) {
                            return Result.success(parsed)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fallthrough to Method 2
        }

        // Method 2: Scrape TikTok Web live page
        try {
            val pageUrl = "https://www.tiktok.com/@$cleanName/live"
            val request = Request.Builder()
                .url(pageUrl)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "uk,en;q=0.9")
                .build()

            httpClient.newCall(request).execute().use { response ->
                val html = response.body?.string().orEmpty()
                val parsed = parseWebHtml(html, cleanName)
                return Result.success(parsed)
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    /**
     * Fetches real-time room metrics by roomId directly from Webcast API
     */
    fun fetchRoomInfoById(roomId: String): TikTokLiveRoomData? {
        try {
            val url = "https://webcast.tiktok.com/webcast/room/info/?aid=1988&room_id=$roomId"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", defaultUserAgent)
                .header("Accept", "application/json")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val root = JSONObject(body)
                    val data = root.optJSONObject("data") ?: return null
                    val status = data.optInt("status", 4)
                    val isLive = status == 2
                    val likes = data.optLong("like_count", 0L)
                    val userCount = data.optInt("user_count", 0)
                    val title = data.optString("title", "")

                    return TikTokLiveRoomData(
                        isLive = isLive,
                        roomId = roomId,
                        title = title,
                        likeCount = likes,
                        viewerCount = userCount,
                        streamerNickname = null,
                        rawStatus = status
                    )
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun parseApiJson(jsonString: String): TikTokLiveRoomData? {
        try {
            val root = JSONObject(jsonString)
            val data = root.optJSONObject("data") ?: return null
            val liveRoom = data.optJSONObject("liveRoom") ?: return null
            val user = data.optJSONObject("user")

            val status = liveRoom.optInt("status", 4)
            val isLive = status == 2 // 2 means actively live in TikTok
            val roomId = liveRoom.optString("roomId").ifBlank {
                liveRoom.optString("room_id")
            }
            val title = liveRoom.optString("title", "Етер TikTok")
            val likeCount = liveRoom.optLong("likeCount", liveRoom.optLong("like_count", 0L))
            val userCount = liveRoom.optInt("userCount", liveRoom.optInt("user_count", 0))
            val nickname = user?.optString("nickname") ?: user?.optString("uniqueId")

            return TikTokLiveRoomData(
                isLive = isLive,
                roomId = if (roomId.isNotBlank()) roomId else null,
                title = title,
                likeCount = likeCount,
                viewerCount = userCount,
                streamerNickname = nickname,
                rawStatus = status
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    private fun parseWebHtml(html: String, username: String): TikTokLiveRoomData {
        var roomId: String? = null
        var isLive = false
        var likes = 0L
        var viewers = 0
        var title = "TikTok Live: @$username"
        var rawStatus = 4

        // Extract Room ID
        val roomIdRegex = Pattern.compile(""""roomId"\s*:\s*"(\d+)"""")
        val matcher = roomIdRegex.matcher(html)
        if (matcher.find()) {
            roomId = matcher.group(1)
        } else {
            val altRoomRegex = Pattern.compile(""""room_id"\s*:\s*"(\d+)"""")
            val m2 = altRoomRegex.matcher(html)
            if (m2.find()) {
                roomId = m2.group(1)
            }
        }

        // Extract Status: 2 = LIVE, 4 = offline
        val statusRegex = Pattern.compile(""""status"\s*:\s*([0-9]+)""")
        val statusMatcher = statusRegex.matcher(html)
        if (statusMatcher.find()) {
            val st = statusMatcher.group(1)?.toIntOrNull() ?: 4
            rawStatus = st
            if (st == 2) {
                isLive = true
            }
        }

        // Secondary check for live keywords in page
        if (!isLive && html.contains("\"liveRoom\"") && (html.contains("\"status\":2") || html.contains("LIVE_STATUS_LIVING"))) {
            isLive = true
            rawStatus = 2
        }

        // Extract Likes
        val likesRegex = Pattern.compile(""""likeCount"\s*:\s*(\d+)""")
        val likesMatcher = likesRegex.matcher(html)
        if (likesMatcher.find()) {
            likes = likesMatcher.group(1)?.toLongOrNull() ?: 0L
        } else {
            val altLikes = Pattern.compile(""""like_count"\s*:\s*(\d+)""")
            val mLikes2 = altLikes.matcher(html)
            if (mLikes2.find()) {
                likes = mLikes2.group(1)?.toLongOrNull() ?: 0L
            }
        }

        // Extract Viewers
        val viewersRegex = Pattern.compile(""""userCount"\s*:\s*(\d+)""")
        val vMatcher = viewersRegex.matcher(html)
        if (vMatcher.find()) {
            viewers = vMatcher.group(1)?.toIntOrNull() ?: 0
        }

        // Extract Title
        val titleRegex = Pattern.compile(""""title"\s*:\s*"([^"]+)"""")
        val tMatcher = titleRegex.matcher(html)
        if (tMatcher.find()) {
            val foundTitle = tMatcher.group(1)
            if (!foundTitle.isNullOrBlank() && foundTitle.length > 2) {
                title = foundTitle
            }
        }

        return TikTokLiveRoomData(
            isLive = isLive,
            roomId = roomId,
            title = title,
            likeCount = likes,
            viewerCount = viewers,
            streamerNickname = username,
            rawStatus = rawStatus
        )
    }
}
