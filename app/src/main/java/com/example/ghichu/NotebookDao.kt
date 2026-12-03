package com.example.ghichu

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NotebookDao {
    @Query(
        "SELECT n.*, (SELECT COUNT(*) FROM notes WHERE notebookId = n.id AND deletedAt = 0) AS pageCount " +
            "FROM notebooks n WHERE n.deletedAt = 0 ORDER BY n.createdAt, n.id"
    )
    fun observeAll(): Flow<List<NotebookInfo>>

    @Query("SELECT * FROM notebooks WHERE id = :id")
    suspend fun get(id: Long): Notebook?

    @Query("SELECT * FROM notebooks WHERE deletedAt = 0 ORDER BY createdAt, id")
    suspend fun all(): List<Notebook>

    // ---- Thùng rác
    @Query(
        "SELECT n.*, (SELECT COUNT(*) FROM notes WHERE notebookId = n.id AND deletedAt = n.deletedAt) AS pageCount " +
            "FROM notebooks n WHERE n.deletedAt > 0 ORDER BY n.deletedAt DESC"
    )
    fun trashed(): Flow<List<NotebookInfo>>

    @Query("UPDATE notebooks SET deletedAt = :ts WHERE id = :id")
    suspend fun trash(id: Long, ts: Long)

    @Query("UPDATE notebooks SET deletedAt = 0 WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("SELECT * FROM notebooks WHERE deletedAt > 0 AND deletedAt < :before")
    suspend fun expired(before: Long): List<Notebook>

    @Query("SELECT * FROM notebooks WHERE deletedAt > 0")
    suspend fun allTrashed(): List<Notebook>

    @Upsert
    suspend fun upsert(notebook: Notebook): Long

    @Delete
    suspend fun delete(notebook: Notebook)
}
