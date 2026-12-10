package com.melodix.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.melodixQueueStore by preferencesDataStore("melodix_queue")

data class SavedQueueItem(val uri: String, val title: String, val artist: String, val album: String? = null)
data class SavedPlaybackQueue(val items: List<SavedQueueItem>, val currentIndex: Int, val positionMs: Long)

class PlaybackQueueStore(private val context: Context) {
    private val key = stringPreferencesKey("queue_json")

    suspend fun save(queue: SavedPlaybackQueue) {
        val safeQueue = PlaybackQueuePolicy.normalize(queue)
        val root = JSONObject()
            .put("index", safeQueue.currentIndex)
            .put("position", safeQueue.positionMs)
        val array = JSONArray()
        safeQueue.items.forEach { item ->
            array.put(JSONObject().put("uri", item.uri).put("title", item.title)
                .put("artist", item.artist).put("album", item.album ?: JSONObject.NULL))
        }
        root.put("items", array)
        val encoded = root.toString()
        context.melodixQueueStore.edit { prefs ->
            // The queue is sampled periodically; avoid disk writes when nothing changed.
            if (prefs[key] != encoded) prefs[key] = encoded
        }
    }

    suspend fun load(): SavedPlaybackQueue? {
        val raw = context.melodixQueueStore.data.first()[key] ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val array = root.getJSONArray("items")
            val items = (0 until array.length()).map { index ->
                array.getJSONObject(index).let { item ->
                    SavedQueueItem(
                        uri = item.getString("uri"),
                        title = item.getString("title"),
                        artist = item.optString("artist", "Unknown artist"),
                        album = if (item.isNull("album")) null else item.optString("album").takeIf(String::isNotBlank)
                    )
                }
            }
            PlaybackQueuePolicy.normalize(
                SavedPlaybackQueue(items, root.optInt("index", 0), root.optLong("position", 0))
            )
        }.getOrNull()
    }

    fun toMediaItems(queue: SavedPlaybackQueue): List<MediaItem> =
        PlaybackQueuePolicy.normalize(queue).items.map { item ->
            MediaItem.Builder()
                .setUri(item.uri)
                .setMediaMetadata(
                    MediaMetadata.Builder().setTitle(item.title).setArtist(item.artist)
                        .setAlbumTitle(item.album).build()
                )
                .build()
        }
}
