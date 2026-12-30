package com.example.audio

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class SoundFileManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("tiktok_custom_sounds", Context.MODE_PRIVATE)
    private val _customSounds = MutableStateFlow<List<CustomSoundItem>>(emptyList())
    val customSounds: StateFlow<List<CustomSoundItem>> = _customSounds.asStateFlow()

    init {
        loadSounds()
    }

    private fun loadSounds() {
        val jsonStr = prefs.getString("sounds_list", null) ?: "[]"
        val list = mutableListOf<CustomSoundItem>()
        try {
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val path = obj.getString("filePath")
                val file = File(path)
                if (file.exists()) {
                    list.add(
                        CustomSoundItem(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            filePath = path,
                            isRecorded = obj.optBoolean("isRecorded", false),
                            durationSeconds = obj.optInt("durationSeconds", 0),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        _customSounds.value = list
    }

    private fun persistSounds(list: List<CustomSoundItem>) {
        try {
            val jsonArray = JSONArray()
            list.forEach { item ->
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("filePath", item.filePath)
                    put("isRecorded", item.isRecorded)
                    put("durationSeconds", item.durationSeconds)
                    put("createdAt", item.createdAt)
                }
                jsonArray.put(obj)
            }
            prefs.edit().putString("sounds_list", jsonArray.toString()).apply()
            _customSounds.value = list
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Imports an audio file selected by the user via Storage Access Framework
     */
    fun importAudioFile(uri: Uri): CustomSoundItem? {
        return try {
            val contentResolver = context.contentResolver
            var fileName = "imported_sound_${System.currentTimeMillis()}"

            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && cursor.moveToFirst()) {
                    val displayName = cursor.getString(nameIndex)
                    if (!displayName.isNullOrBlank()) {
                        fileName = displayName
                    }
                }
            }

            val soundsDir = File(context.filesDir, "imported_sounds").apply {
                if (!exists()) mkdirs()
            }
            val extension = fileName.substringAfterLast('.', "mp3")
            val baseName = fileName.substringBeforeLast('.')
            val targetFile = File(soundsDir, "sound_${System.currentTimeMillis()}.$extension")

            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            val newItem = CustomSoundItem(
                id = "custom_${System.currentTimeMillis()}",
                title = baseName.take(30),
                filePath = targetFile.absolutePath,
                isRecorded = false,
                durationSeconds = 0
            )

            val updated = _customSounds.value + newItem
            persistSounds(updated)
            newItem
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Saves a voice recording as a custom alert sound
     */
    fun saveRecordingAsCustomSound(file: File, title: String, durationSeconds: Int): CustomSoundItem {
        val soundTitle = if (title.isNotBlank()) title else "Запис ${System.currentTimeMillis() % 1000}"
        val newItem = CustomSoundItem(
            id = "rec_${System.currentTimeMillis()}",
            title = soundTitle,
            filePath = file.absolutePath,
            isRecorded = true,
            durationSeconds = durationSeconds
        )
        val updated = _customSounds.value + newItem
        persistSounds(updated)
        return newItem
    }

    /**
     * Deletes a custom sound item
     */
    fun deleteCustomSound(item: CustomSoundItem) {
        try {
            File(item.filePath).delete()
        } catch (_: Exception) {}
        val updated = _customSounds.value.filter { it.id != item.id }
        persistSounds(updated)
    }

    companion object {
        @Volatile
        private var instance: SoundFileManager? = null

        fun getInstance(context: Context): SoundFileManager {
            return instance ?: synchronized(this) {
                instance ?: SoundFileManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
