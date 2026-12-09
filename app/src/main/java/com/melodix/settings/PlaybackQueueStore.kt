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
data class SavedQueueItem(val uri:String,val title:String,val artist:String,val album:String?=null)
data class SavedPlaybackQueue(val items:List<SavedQueueItem>,val currentIndex:Int,val positionMs:Long)
class PlaybackQueueStore(private val context:Context) {
    private val key=stringPreferencesKey("queue_json")
    suspend fun save(queue:SavedPlaybackQueue) {
        val root=JSONObject().put("index",queue.currentIndex.coerceIn(0,queue.items.lastIndex.coerceAtLeast(0))).put("position",queue.positionMs.coerceAtLeast(0))
        val array=JSONArray()
        queue.items.forEach { array.put(JSONObject().put("uri",it.uri).put("title",it.title).put("artist",it.artist).put("album",it.album)) }
        root.put("items",array)
        context.melodixQueueStore.edit { it[key]=root.toString() }
    }
    suspend fun load():SavedPlaybackQueue? {
        val raw=context.melodixQueueStore.data.first()[key] ?: return null
        return runCatching {
            val root=JSONObject(raw); val array=root.getJSONArray("items")
            val items=(0 until array.length()).map { i -> array.getJSONObject(i).let { SavedQueueItem(it.getString("uri"),it.getString("title"),it.optString("artist","Unknown artist"),it.optString("album").takeIf(String::isNotBlank)) } }
            SavedPlaybackQueue(items,root.optInt("index",0).coerceIn(0,items.lastIndex.coerceAtLeast(0)),root.optLong("position",0).coerceAtLeast(0))
        }.getOrNull()
    }
    fun toMediaItems(queue:SavedPlaybackQueue):List<MediaItem> = queue.items.map { item ->
        MediaItem.Builder().setUri(item.uri).setMediaMetadata(MediaMetadata.Builder().setTitle(item.title).setArtist(item.artist).setAlbumTitle(item.album).build()).build()
    }
}