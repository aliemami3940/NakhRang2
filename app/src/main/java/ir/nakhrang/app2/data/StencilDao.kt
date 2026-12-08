package ir.nakhrang.app2.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class DesignWithStencils(
    val design: DesignEntity,
    val stencils: List<StencilEntity>
)

@Dao
interface StencilDao {
    @Query("SELECT * FROM designs ORDER BY id DESC")
    fun observeDesigns(): Flow<List<DesignEntity>>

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

    @Query("UPDATE stencils SET health = :health, healthNote = :note WHERE id = :stencilId")
    suspend fun updateHealth(stencilId: Long, health: String, note: String)

    @Query("SELECT * FROM designs WHERE name LIKE '%' || :query || '%' ORDER BY id DESC")
    fun searchDesigns(query: String): Flow<List<DesignEntity>>
}
