package com.example.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.codec.EditStateJsonCodec
import com.example.data.model.CustomLutPreset
import com.example.data.model.ExportRecord
import com.example.data.model.VideoMetadataInfo
import com.example.data.model.VideoProject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceUri: String,
    val thumbnailPath: String?,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val bitrateBps: Long,
    val rotationDegrees: Int,
    val mimeType: String,
    val fileSizeBytes: Long,
    val editStateJson: String,
    val analysisJson: String,
    val chatJson: String,
    val updatedAtMs: Long,
    val createdAtMs: Long,
)

@Entity(tableName = "exports")
data class ExportEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val title: String,
    val outputPath: String,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val lutCode: String,
    val codecLabel: String = "H.264",
    val createdAtMs: Long,
)

@Entity(tableName = "custom_luts")
data class CustomLutEntity(
    @PrimaryKey val id: String,
    val name: String,
    val gradeJson: String,
    val createdAtMs: Long,
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ExportDao {
    @Query("SELECT * FROM exports ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<ExportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ExportEntity)

    @Query("DELETE FROM exports WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CustomLutDao {
    @Query("SELECT * FROM custom_luts ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<CustomLutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomLutEntity)

    @Query("DELETE FROM custom_luts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [ProjectEntity::class, ExportEntity::class, CustomLutEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class CutmindDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun exportDao(): ExportDao
    abstract fun customLutDao(): CustomLutDao

    companion object {
        @Volatile
        private var INSTANCE: CutmindDatabase? = null

        fun getInstance(context: Context): CutmindDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CutmindDatabase::class.java,
                    "cutmind_studio.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class CutmindRepository(
    private val projectDao: ProjectDao,
    private val exportDao: ExportDao,
    private val customLutDao: CustomLutDao,
) {
    val projects: Flow<List<VideoProject>> = projectDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val exports: Flow<List<ExportRecord>> = exportDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val customLuts: Flow<List<CustomLutPreset>> = customLutDao.observeAll().map { list ->
        list.map {
            CustomLutPreset(
                id = it.id,
                name = it.name,
                grade = EditStateJsonCodec.decodeColorGrade(it.gradeJson),
                createdAtMs = it.createdAtMs,
            )
        }
    }

    suspend fun saveProject(project: VideoProject) {
        projectDao.upsert(project.toEntity())
    }

    suspend fun deleteProject(id: String) {
        projectDao.deleteById(id)
    }

    suspend fun saveExport(record: ExportRecord) {
        exportDao.upsert(record.toEntity())
    }

    suspend fun deleteExport(id: String) {
        exportDao.deleteById(id)
    }

    suspend fun saveCustomLut(preset: CustomLutPreset) {
        customLutDao.upsert(
            CustomLutEntity(
                id = preset.id,
                name = preset.name,
                gradeJson = EditStateJsonCodec.encodeColorGrade(preset.grade),
                createdAtMs = preset.createdAtMs,
            )
        )
    }

    suspend fun deleteCustomLut(id: String) {
        customLutDao.deleteById(id)
    }

    private fun ProjectEntity.toDomain() = VideoProject(
        id = id,
        title = title,
        sourceUri = sourceUri,
        thumbnailPath = thumbnailPath,
        metadata = VideoMetadataInfo(
            durationMs = durationMs,
            width = width,
            height = height,
            bitrateBps = bitrateBps,
            rotationDegrees = rotationDegrees,
            mimeType = mimeType,
            fileSizeBytes = fileSizeBytes,
        ),
        editState = EditStateJsonCodec.decodeEditState(editStateJson),
        analysis = EditStateJsonCodec.decodeAnalysis(analysisJson),
        chatHistory = EditStateJsonCodec.decodeChat(chatJson),
        updatedAtMs = updatedAtMs,
        createdAtMs = createdAtMs,
    )

    private fun VideoProject.toEntity() = ProjectEntity(
        id = id,
        title = title,
        sourceUri = sourceUri,
        thumbnailPath = thumbnailPath,
        durationMs = metadata.durationMs,
        width = metadata.width,
        height = metadata.height,
        bitrateBps = metadata.bitrateBps,
        rotationDegrees = metadata.rotationDegrees,
        mimeType = metadata.mimeType,
        fileSizeBytes = metadata.fileSizeBytes,
        editStateJson = EditStateJsonCodec.encodeEditState(editState),
        analysisJson = EditStateJsonCodec.encodeAnalysis(analysis),
        chatJson = EditStateJsonCodec.encodeChat(chatHistory),
        updatedAtMs = updatedAtMs,
        createdAtMs = createdAtMs,
    )

    private fun ExportEntity.toDomain() = ExportRecord(
        id = id,
        projectId = projectId,
        title = title,
        outputPath = outputPath,
        width = width,
        height = height,
        fileSizeBytes = fileSizeBytes,
        durationMs = durationMs,
        lutCode = lutCode,
        codecLabel = codecLabel,
        createdAtMs = createdAtMs,
    )

    private fun ExportRecord.toEntity() = ExportEntity(
        id = id,
        projectId = projectId,
        title = title,
        outputPath = outputPath,
        width = width,
        height = height,
        fileSizeBytes = fileSizeBytes,
        durationMs = durationMs,
        lutCode = lutCode,
        codecLabel = codecLabel,
        createdAtMs = createdAtMs,
    )
}
