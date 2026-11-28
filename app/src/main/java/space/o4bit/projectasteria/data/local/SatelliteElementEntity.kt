package space.o4bit.projectasteria.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import space.o4bit.projectasteria.data.model.satellite.CelesTrakGpDto
import space.o4bit.projectasteria.data.model.satellite.SatelliteCategory
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset

@Entity(tableName = "satellite_elements")
data class SatelliteElementEntity(
    @PrimaryKey
    val noradId: Int,
    val name: String,
    val category: String,
    val epoch: String,
    val epochMillis: Long,
    val meanMotion: Double,
    val eccentricity: Double,
    val inclination: Double,
    val raan: Double,
    val argPerigee: Double,
    val meanAnomaly: Double,
    val cachedAtMillis: Long
) {
    companion object {
        fun parseEpochMillis(raw: String?): Long {
            if (raw.isNullOrBlank()) return 0L
            return runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()
                ?: runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
                ?: runCatching { LocalDateTime.parse(raw).toInstant(ZoneOffset.UTC).toEpochMilli() }.getOrNull()
                ?: 0L
        }

        fun fromDto(
            dto: CelesTrakGpDto,
            category: SatelliteCategory,
            cachedAtMillis: Long = System.currentTimeMillis()
        ): SatelliteElementEntity? {
            if (dto.noradCatId <= 0 || dto.meanMotion <= 0.0) return null
            val cleanName = dto.objectName.trim().ifEmpty { "NORAD ${dto.noradCatId}" }
            val epochMillis = parseEpochMillis(dto.epoch)
            if (epochMillis <= 0L) return null
            return SatelliteElementEntity(
                noradId = dto.noradCatId,
                name = cleanName,
                category = category.id,
                epoch = dto.epoch,
                epochMillis = epochMillis,
                meanMotion = dto.meanMotion,
                eccentricity = dto.eccentricity.coerceIn(0.0, 0.95),
                inclination = dto.inclination,
                raan = dto.raOfAscNode,
                argPerigee = dto.argOfPericenter,
                meanAnomaly = dto.meanAnomaly,
                cachedAtMillis = cachedAtMillis
            )
        }
    }
}
