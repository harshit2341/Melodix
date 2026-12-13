package com.melodix.data.local

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName="local_audio",indices=[Index(value=["mediaUri"],unique=true)])
data class LocalAudioEntity(
 @PrimaryKey val trackId:String,
 val title:String,
 val mediaUri:String,
 val addedAt:Long,
 val artist:String?=null,
 val album:String?=null,
 val genre:String?=null
)
@Entity(tableName="favourites")
data class FavouriteEntity(@PrimaryKey val trackId:String,val title:String,val artist:String?,val artworkUri:String?,val mediaUri:String)
@Entity(tableName="recently_played")
data class RecentlyPlayedEntity(@PrimaryKey val trackId:String,val title:String,val artist:String?,val artworkUri:String?,val mediaUri:String,val playedAt:Long=System.currentTimeMillis(),val playCount:Int=1)
@Entity(tableName="playlists")
data class PlaylistEntity(@PrimaryKey val id:String,val name:String,val createdAt:Long,val updatedAt:Long,val coverUri:String?=null)
@Entity(tableName="playlist_tracks",primaryKeys=["playlistId","trackId"],indices=[Index("playlistId")])
data class PlaylistTrackEntity(val playlistId:String,val trackId:String,val title:String,val artist:String?,val artworkUri:String?,val mediaUri:String,val position:Int)

@Dao
interface LibraryDao {
 @Query("SELECT * FROM local_audio ORDER BY addedAt DESC") fun localAudio():Flow<List<LocalAudioEntity>>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun saveLocalAudio(items:List<LocalAudioEntity>)
 @Query("DELETE FROM local_audio WHERE trackId=:id") suspend fun removeLocalAudio(id:String)
 @Query("SELECT * FROM favourites ORDER BY title COLLATE NOCASE") fun favourites():Flow<List<FavouriteEntity>>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun addFavourite(item:FavouriteEntity)
 @Query("DELETE FROM favourites WHERE trackId=:id") suspend fun removeFavourite(id:String)
 @Query("SELECT * FROM recently_played ORDER BY playedAt DESC") fun recentlyPlayed():Flow<List<RecentlyPlayedEntity>>
 @Query("SELECT * FROM recently_played WHERE trackId=:id LIMIT 1") suspend fun recentById(id:String):RecentlyPlayedEntity?
 @Query("DELETE FROM recently_played") suspend fun clearHistory()
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun putRecent(item:RecentlyPlayedEntity)
 @Query("DELETE FROM recently_played WHERE trackId NOT IN (SELECT trackId FROM recently_played ORDER BY playedAt DESC LIMIT :maxItems)") suspend fun trimRecentlyPlayed(maxItems:Int)
 @Transaction
 suspend fun recordPlayAndTrim(track:RecentlyPlayedEntity,maxItems:Int) {
   val previous=recentById(track.trackId)
   val nextCount=RecentlyPlayedPolicy.nextPlayCount(previous?.playCount)
   putRecent(track.copy(playedAt=System.currentTimeMillis(),playCount=nextCount))
   trimRecentlyPlayed(maxItems.coerceAtLeast(1))
 }
 @Query("SELECT * FROM playlists ORDER BY updatedAt DESC") fun playlists():Flow<List<PlaylistEntity>>
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun insertPlaylist(item:PlaylistEntity):Long
 @Query("SELECT * FROM playlist_tracks WHERE playlistId=:id ORDER BY position ASC") fun playlistTracks(id:String):Flow<List<PlaylistTrackEntity>>
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun putPlaylistTrack(item:PlaylistTrackEntity):Long
 @Update suspend fun updatePlaylistTrack(item:PlaylistTrackEntity)
 @Query("SELECT COUNT(*) FROM playlist_tracks WHERE playlistId=:playlistId AND trackId=:trackId") suspend fun countPlaylistTrack(playlistId:String,trackId:String):Int
 @Query("DELETE FROM playlist_tracks WHERE playlistId=:playlistId AND trackId=:trackId") suspend fun removePlaylistTrack(playlistId:String,trackId:String):Int
 @Query("UPDATE playlist_tracks SET position=:position WHERE playlistId=:playlistId AND trackId=:trackId") suspend fun setPlaylistTrackPosition(playlistId:String,trackId:String,position:Int)
 @Query("DELETE FROM playlist_tracks WHERE playlistId=:id") suspend fun clearPlaylistTracks(id:String)
 @Query("DELETE FROM playlists WHERE id=:id") suspend fun deletePlaylist(id:String)
 @Query("SELECT COUNT(*) FROM playlists WHERE name = :name COLLATE NOCASE") suspend fun countPlaylistName(name:String):Int
 @Query("SELECT COUNT(*) FROM playlists WHERE name = :name COLLATE NOCASE AND id != :id") suspend fun countOtherPlaylistNames(name:String,id:String):Int
 @Query("UPDATE playlists SET name=:name,updatedAt=:now WHERE id=:id") suspend fun renamePlaylist(id:String,name:String,now:Long):Int
 @Query("UPDATE playlists SET coverUri=:uri,updatedAt=:now WHERE id=:id") suspend fun updateCover(id:String,uri:String,now:Long)
 @Query("UPDATE playlist_tracks SET position=:to WHERE playlistId=:id AND position=:from") suspend fun setTrackPosition(id:String,from:Int,to:Int)
 @Transaction
 suspend fun createPlaylistIfAvailable(item:PlaylistEntity):Boolean {
   if(countPlaylistName(item.name)>0) return false
   return insertPlaylist(item) != -1L
 }
 @Transaction
 suspend fun renamePlaylistIfAvailable(id:String,name:String,now:Long):Boolean {
   if(countOtherPlaylistNames(name,id)>0) return false
   return renamePlaylist(id,name,now)>0
 }
 @Transaction
 suspend fun deletePlaylistAndTracks(id:String) {
   clearPlaylistTracks(id)
   deletePlaylist(id)
 }
 @Query("SELECT * FROM playlist_tracks WHERE playlistId=:id ORDER BY position ASC") suspend fun playlistTracksOnce(id:String):List<PlaylistTrackEntity>
 @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId=:id") suspend fun nextPlaylistPosition(id:String):Int
 @Query("UPDATE playlists SET updatedAt=:now WHERE id=:id") suspend fun touchPlaylist(id:String,now:Long)
 @Transaction
 suspend fun appendPlaylistTrack(track:PlaylistTrackEntity):Boolean {
   if(countPlaylistTrack(track.playlistId,track.trackId)>0) return false
   val inserted=putPlaylistTrack(track.copy(position=nextPlaylistPosition(track.playlistId))) != -1L
   if(inserted) touchPlaylist(track.playlistId,System.currentTimeMillis())
   return inserted
 }
 @Transaction
 suspend fun removePlaylistTrackAndTouch(playlistId:String,trackId:String) {
   val current=playlistTracksOnce(playlistId)
   val removed=removePlaylistTrack(playlistId,trackId)
   if(removed>0) {
     val remainingIds=PlaylistOrderPolicy.remove(current.map { it.trackId },trackId)
     PlaylistOrderPolicy.positions(remainingIds).forEach { (id,position) ->
       setPlaylistTrackPosition(playlistId,id,position)
     }
     touchPlaylist(playlistId,System.currentTimeMillis())
   }
 }
 @Transaction
 suspend fun reorderPlaylistTracks(playlistId:String,from:Int,to:Int) {
   val rows=playlistTracksOnce(playlistId)
   val reorderedIds=PlaylistOrderPolicy.reorder(rows.map { it.trackId },from,to)
   if(reorderedIds == rows.map { it.trackId }) return
   PlaylistOrderPolicy.positions(reorderedIds).forEach { (trackId,position) ->
     setPlaylistTrackPosition(playlistId,trackId,position)
   }
   touchPlaylist(playlistId,System.currentTimeMillis())
 }
}

@Database(entities=[LocalAudioEntity::class,FavouriteEntity::class,RecentlyPlayedEntity::class,PlaylistEntity::class,PlaylistTrackEntity::class],version=2,exportSchema=false)
abstract class LibraryDatabase:RoomDatabase(){
 abstract fun dao():LibraryDao
 companion object {
   val MIGRATION_1_2 = object : Migration(1,2) {
     override fun migrate(db:SupportSQLiteDatabase) {
       db.execSQL("DELETE FROM local_audio WHERE rowid NOT IN (SELECT MIN(rowid) FROM local_audio GROUP BY mediaUri)")
       db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_local_audio_mediaUri ON local_audio(mediaUri)")
     }
   }
 }
}

class LibraryRepository internal constructor(private val dao:LibraryDao) {
 fun playlists()=dao.playlists()
 fun favourites()=dao.favourites()
 fun recentlyPlayed()=dao.recentlyPlayed()
 suspend fun clearHistory()=dao.clearHistory()
 fun localAudio()=dao.localAudio()
 fun playlistTracks(id:String)=dao.playlistTracks(id)
 suspend fun saveLocalAudio(items:List<LocalAudioEntity>)=dao.saveLocalAudio(items)
 suspend fun removeLocalAudio(trackId:String)=dao.removeLocalAudio(trackId)
 suspend fun addFavourite(item:FavouriteEntity)=dao.addFavourite(item)
 suspend fun removeFavourite(trackId:String)=dao.removeFavourite(trackId)
 suspend fun recordPlay(track:RecentlyPlayedEntity)=dao.recordPlayAndTrim(track,RecentlyPlayedPolicy.MAX_HISTORY_ITEMS)
 suspend fun createPlaylist(name:String,id:String):Boolean {
   val normalized=PlaylistNamePolicy.normalize(name) ?: return false
   val now=System.currentTimeMillis()
   return dao.createPlaylistIfAvailable(PlaylistEntity(id,normalized,now,now))
 }
 suspend fun addToPlaylist(track:PlaylistTrackEntity):Boolean = dao.appendPlaylistTrack(track)
 suspend fun removeFromPlaylist(playlistId:String,trackId:String)=dao.removePlaylistTrackAndTouch(playlistId,trackId)
 suspend fun movePlaylistTrack(playlistId:String,from:Int,to:Int)=dao.reorderPlaylistTracks(playlistId,from,to)
 suspend fun renamePlaylist(playlistId:String,newName:String):Boolean {
   val normalized=PlaylistNamePolicy.normalize(newName) ?: return false
   return dao.renamePlaylistIfAvailable(playlistId,normalized,System.currentTimeMillis())
 }
 suspend fun updatePlaylistCover(playlistId:String,uri:String)=dao.updateCover(playlistId,uri,System.currentTimeMillis())
 suspend fun deletePlaylist(id:String)=dao.deletePlaylistAndTracks(id)
}
object LibraryGraph {
 @Volatile private var database:LibraryDatabase?=null
 fun repository(context:Context):LibraryRepository {
   val db=database?: synchronized(this) { database?:Room.databaseBuilder(context.applicationContext,LibraryDatabase::class.java,"melodix_library.db").addMigrations(LibraryDatabase.MIGRATION_1_2).fallbackToDestructiveMigrationOnDowngrade().build().also { database=it } }
   return LibraryRepository(db.dao())
 }
}
