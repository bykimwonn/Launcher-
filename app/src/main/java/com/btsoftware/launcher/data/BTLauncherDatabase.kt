package com.btsoftware.launcher.data

import androidx.room.*

@Entity(tableName = "placements", primaryKeys = ["packageName", "page"])
data class AppPlacement(@ColumnInfo(name = "packageName") val packageName: String, val page: Int = 0, val cellX: Int = 0, val cellY: Int = 0, val customLabel: String? = null, val hidden: Boolean = false)

@Entity(tableName = "folders")
data class StoredFolder(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val packageNames: String = "")

@Dao
interface LauncherDao {
    @Query("SELECT * FROM placements") suspend fun placements(): List<AppPlacement>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun savePlacement(item: AppPlacement)
    @Query("DELETE FROM placements WHERE packageName = :packageName") suspend fun removePlacement(packageName: String)
    @Query("SELECT * FROM folders") suspend fun folders(): List<StoredFolder>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveFolder(folder: StoredFolder): Long
    @Query("DELETE FROM folders WHERE id = :id") suspend fun removeFolder(id: Long)
}

@Database(entities = [AppPlacement::class, StoredFolder::class], version = 1, exportSchema = false)
abstract class BTLauncherDatabase : RoomDatabase() {
    abstract fun launcherDao(): LauncherDao
    companion object {
        @Volatile private var instance: BTLauncherDatabase? = null
        fun get(context: android.content.Context): BTLauncherDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, BTLauncherDatabase::class.java, "bt_launcher.db").build().also { instance = it }
        }
    }
}
