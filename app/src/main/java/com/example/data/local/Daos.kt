package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ModDao {
    @Query("SELECT * FROM mods ORDER BY isEnabled DESC, createdAt DESC")
    fun observeMods(): Flow<List<ModEntity>>

    @Query("SELECT COUNT(*) FROM mods")
    suspend fun countMods(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMod(mod: ModEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(mods: List<ModEntity>)

    @Update
    suspend fun updateMod(mod: ModEntity)

    @Query("UPDATE mods SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Int, enabled: Boolean)

    @Query("DELETE FROM mods WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface SkinDao {
    @Query("SELECT * FROM skins ORDER BY isActive DESC, createdAt DESC")
    fun observeSkins(): Flow<List<SkinEntity>>

    @Query("SELECT COUNT(*) FROM skins")
    suspend fun countSkins(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSkin(skin: SkinEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(skins: List<SkinEntity>)

    @Query("UPDATE skins SET isActive = 0")
    suspend fun clearAllActive()

    @Query("UPDATE skins SET isActive = 1 WHERE id = :id")
    suspend fun markActive(id: Int)

    @Transaction
    suspend fun activateSkin(id: Int) {
        clearAllActive()
        markActive(id)
    }

    @Query("DELETE FROM skins WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface ToolboxDao {
    @Query("SELECT * FROM toolbox_config WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<ToolboxConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: ToolboxConfigEntity)
}

@Dao
interface WorldDao {
    @Query("SELECT * FROM worlds ORDER BY createdAt DESC")
    fun observeWorlds(): Flow<List<WorldEntity>>

    @Query("SELECT COUNT(*) FROM worlds")
    suspend fun countWorlds(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorld(world: WorldEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(worlds: List<WorldEntity>)

    @Query("DELETE FROM worlds WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface ServerDao {
    @Query("SELECT * FROM servers ORDER BY isHosting DESC, createdAt DESC")
    fun observeServers(): Flow<List<ServerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServer(server: ServerEntity): Long

    @Update
    suspend fun updateServer(server: ServerEntity)

    @Query("UPDATE servers SET isHosting = :hosting WHERE id = :id")
    suspend fun setHosting(id: Int, hosting: Boolean)

    @Query("DELETE FROM servers WHERE id = :id")
    suspend fun deleteById(id: Int)
}
