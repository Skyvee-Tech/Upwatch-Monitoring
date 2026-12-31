package com.upwatch.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.upwatch.app.data.local.entity.GroupEntity
import kotlinx.coroutines.flow.Flow

/** Query tabel grup: CRUD + Flow supaya Home/Grup ikut update. */
@Dao
interface GroupDao {

    @Query("SELECT * FROM groups ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<GroupEntity>

    @Query("SELECT * FROM groups WHERE id = :id")
    suspend fun getById(id: Long): GroupEntity?

    @Insert
    suspend fun insert(entity: GroupEntity): Long

    @Update
    suspend fun update(entity: GroupEntity)

    @Query("DELETE FROM groups WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM groups")
    suspend fun count(): Int
}
