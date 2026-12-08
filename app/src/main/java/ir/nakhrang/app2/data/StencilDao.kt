package ir.nakhrang.app2.data

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

internal const val BROKEN_STENCIL = "شکسته"

data class DesignWithActiveCount(
    @Embedded val design: DesignEntity,
    val activeStencilCount: Int
)

@Dao
interface StencilDao {
    @Query("""
        SELECT designs.*, COALESCE(active.count, 0) AS activeStencilCount
        FROM designs
        LEFT JOIN (
            SELECT designId, COUNT(*) AS count
            FROM stencils
            WHERE health != '$BROKEN_STENCIL'
            GROUP BY designId
        ) AS active ON active.designId = designs.id
        ORDER BY designs.id DESC
    """)
    fun observeDesigns(): Flow<List<DesignWithActiveCount>>

    @Query("SELECT * FROM stencils WHERE designId = :designId ORDER BY stencilNumber")
    fun observeStencils(designId: Long): Flow<List<StencilEntity>>

    @Insert
    suspend fun insertDesign(design: DesignEntity): Long

    @Insert
    suspend fun insertStencils(stencils: List<StencilEntity>)

    @Transaction
    suspend fun insertDesignWithStencils(design: DesignEntity, stencils: List<StencilEntity>) {
        val designId = insertDesign(design)
        insertStencils(stencils.map { it.copy(designId = designId) })
    }

    @Query("""
        UPDATE designs SET name = :name, sharedCode = :sharedCode, entryDate = :entryDate
        WHERE id = :designId
    """)
    suspend fun updateDesign(designId: Long, name: String, sharedCode: String, entryDate: String)

    @Query("""
        UPDATE stencils SET health = :health, healthNote = :note
        WHERE id = :stencilId AND health != '$BROKEN_STENCIL'
    """)
    suspend fun updateHealth(stencilId: Long, health: String, note: String)

    @Query("SELECT * FROM designs WHERE name LIKE '%' || :query || '%' ORDER BY id DESC")
    fun searchDesigns(query: String): Flow<List<DesignEntity>>
}
