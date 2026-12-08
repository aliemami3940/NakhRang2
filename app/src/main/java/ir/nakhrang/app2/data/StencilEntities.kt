package ir.nakhrang.app2.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "designs")
data class DesignEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sharedCode: String,
    val entryDate: String,
    val stencilCount: Int
)

@Entity(tableName = "stencils")
data class StencilEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val designId: Long,
    val stencilNumber: Int,
    val buildNumber: String,
    val color: String,
    val health: String = "سالم",
    val healthNote: String = ""
)
