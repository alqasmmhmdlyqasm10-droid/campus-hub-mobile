package edu.campus.hub

import androidx.room.*

@Entity(tableName="weekly")
data class Weekly(@PrimaryKey val owner:String,val slots:String,val savedAt:Long)

@Dao
interface TimetableDao {
    @Query("SELECT * FROM weekly WHERE owner=:owner")
    suspend fun read(owner:String):Weekly?
    @Insert(onConflict=OnConflictStrategy.REPLACE)
    suspend fun save(snapshot:Weekly)
}

@Database(entities=[Weekly::class],version=1,exportSchema=false)
abstract class TimetableDatabase:RoomDatabase(){abstract fun timetable():TimetableDao}
