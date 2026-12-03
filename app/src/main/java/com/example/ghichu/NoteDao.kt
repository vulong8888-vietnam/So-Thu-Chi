package com.example.ghichu

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    /** Các trang của một sổ, theo thứ tự trang (ghim lên đầu, rồi theo thứ tự tạo). */
    @Query(
        "SELECT * FROM notes WHERE notebookId = :notebookId AND deletedAt = 0 AND (:label = '' OR label = :label) " +
            "ORDER BY pinned DESC, position ASC, id ASC"
    )
    fun observe(notebookId: Long, label: String): Flow<List<Note>>

    /** Bản nhẹ (không có nét vẽ) của mọi trang, để tìm kiếm trong tất cả các sổ. */
    @Query("SELECT id, notebookId, title, content, label, checklist, pinned, updatedAt, color FROM notes WHERE deletedAt = 0 ORDER BY updatedAt DESC")
    fun briefs(): Flow<List<NoteBrief>>

    @Query("SELECT DISTINCT label FROM notes WHERE notebookId = :notebookId AND deletedAt = 0 AND label != '' ORDER BY label")
    fun labels(notebookId: Long): Flow<List<String>>

    @Query("SELECT * FROM notes WHERE notebookId = :notebookId AND deletedAt = 0 ORDER BY pinned DESC, position ASC, id ASC")
    suspend fun inNotebook(notebookId: Long): List<Note>

    @Query("SELECT COALESCE(MAX(position), 0) FROM notes WHERE notebookId = :notebookId")
    suspend fun maxPosition(notebookId: Long): Long

    @Query("UPDATE notes SET position = :position WHERE id = :id")
    suspend fun setPosition(id: Long, position: Long)

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun get(id: Long): Note?

    @Query("SELECT * FROM notes WHERE deletedAt = 0 ORDER BY updatedAt DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<Note>

    /** Trang này có thuộc sổ đã khóa không (dùng để ẩn nội dung thông báo nhắc nhở). */
    @Query("SELECT COALESCE((SELECT locked FROM notebooks WHERE id = (SELECT notebookId FROM notes WHERE id = :noteId)), 0)")
    suspend fun isLocked(noteId: Long): Boolean

    @Query("SELECT * FROM notes WHERE reminderAt > :now AND deletedAt = 0")
    suspend fun upcoming(now: Long): List<Note>

    @Query("SELECT * FROM notes WHERE notebookId = :notebookId AND reminderAt > 0")
    suspend fun withReminders(notebookId: Long): List<Note>

    @Query("DELETE FROM notes WHERE notebookId = :notebookId")
    suspend fun deleteAllIn(notebookId: Long)

    /** Mọi trang đang dùng (không gồm thùng rác). */
    @Query("SELECT * FROM notes WHERE deletedAt = 0 ORDER BY id")
    suspend fun all(): List<Note>

    /** Cả trang trong thùng rác, dùng để biết ảnh nào còn được tham chiếu. */
    @Query("SELECT * FROM notes ORDER BY id")
    suspend fun allWithTrash(): List<Note>

    // ---- Thùng rác
    /** Các trang bị xóa riêng lẻ (trang bị xóa cùng cả sổ chỉ hiện ở mục sổ). */
    @Query(
        "SELECT * FROM notes WHERE deletedAt > 0 AND notebookId NOT IN (SELECT id FROM notebooks WHERE deletedAt > 0) " +
            "ORDER BY deletedAt DESC"
    )
    fun trashed(): Flow<List<Note>>

    @Query("UPDATE notes SET deletedAt = :ts WHERE id = :id")
    suspend fun trash(id: Long, ts: Long)

    @Query("UPDATE notes SET deletedAt = 0 WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("UPDATE notes SET deletedAt = :ts WHERE notebookId = :notebookId AND deletedAt = 0")
    suspend fun trashAllIn(notebookId: Long, ts: Long)

    @Query("UPDATE notes SET deletedAt = 0 WHERE notebookId = :notebookId AND deletedAt = :ts")
    suspend fun restoreAllIn(notebookId: Long, ts: Long)

    @Query("SELECT * FROM notes WHERE notebookId = :notebookId AND deletedAt = :ts")
    suspend fun trashedIn(notebookId: Long, ts: Long): List<Note>

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun purge(id: Long)

    /** Xóa vĩnh viễn các trang bị xóa riêng lẻ trước mốc [before]. */
    @Query("DELETE FROM notes WHERE deletedAt > 0 AND deletedAt < :before")
    suspend fun purgeBefore(before: Long)

    @Query("DELETE FROM notes WHERE deletedAt > 0 AND notebookId NOT IN (SELECT id FROM notebooks WHERE deletedAt > 0)")
    suspend fun purgeAllTrashedPages()

    @Upsert
    suspend fun upsert(note: Note): Long

    @Delete
    suspend fun delete(note: Note)
}
