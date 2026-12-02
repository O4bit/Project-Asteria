package space.o4bit.projectasteria.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import space.o4bit.projectasteria.data.api.SatelliteOrbitService
import space.o4bit.projectasteria.data.local.SatelliteElementDao
import space.o4bit.projectasteria.data.local.SatelliteElementEntity
import space.o4bit.projectasteria.data.model.satellite.SatelliteCatalog
import space.o4bit.projectasteria.data.model.satellite.SatelliteCategory

class SatelliteRepository(
    private val dao: SatelliteElementDao,
    private val service: SatelliteOrbitService = SatelliteOrbitService.create()
) {
    val elements: Flow<List<SatelliteElementEntity>> = dao.getAll()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getAllOnce().isEmpty()) {
            dao.upsertAll(SatelliteCatalog.fallbackElements())
        }
    }

    suspend fun refreshIfStale(force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        ensureSeeded()
        val lastCached = dao.getLastCachedTime() ?: 0L
        val now = System.currentTimeMillis()
        if (!force && now - lastCached < CACHE_TTL_MS && dao.getAllOnce().size >= 15) {
            return@withContext false
        }

        val collected = LinkedHashMap<Int, SatelliteElementEntity>()
        val groupMappings = listOf(
            "stations" to SatelliteCategory.STATIONS_AND_TELESCOPES,
            "science" to SatelliteCategory.SCIENCE_AND_WEATHER,
            "weather" to SatelliteCategory.SCIENCE_AND_WEATHER
        )

        var anySuccess = false
        for ((group, defaultCategory) in groupMappings) {
            val dtos = runCatching { service.getGroup(group = group) }.getOrNull() ?: continue
            anySuccess = true
            val mapped = dtos.mapNotNull { dto ->
                val cat = SatelliteCatalog.categoryOverride(dto.noradCatId) ?: defaultCategory
                SatelliteElementEntity.fromDto(dto, cat, now)
            }
            val curatedMatches = mapped.filter { SatelliteCatalog.curatedNoradIds.contains(it.noradId) }
            val prioritized = if (curatedMatches.isNotEmpty()) {
                curatedMatches
            } else {
                mapped.take(MAX_PER_GROUP)
            }
            prioritized.forEach { entity ->
                val existing = collected[entity.noradId]
                if (existing == null || entity.category == SatelliteCategory.STATIONS_AND_TELESCOPES.id) {
                    collected[entity.noradId] = entity
                }
            }
        }

        if (collected.isNotEmpty()) {
            val capped = collected.values
                .sortedBy { if (SatelliteCatalog.curatedNoradIds.contains(it.noradId)) 0 else 1 }
                .take(MAX_TOTAL_SATELLITES)
            dao.clearAll()
            dao.upsertAll(capped)
            return@withContext true
        }
        anySuccess
    }

    companion object {
        private const val CACHE_TTL_MS = 2L * 60L * 60L * 1000L
        private const val MAX_PER_GROUP = 16
        private const val MAX_TOTAL_SATELLITES = 42
    }
}
