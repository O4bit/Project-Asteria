package space.o4bit.projectasteria.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import space.o4bit.projectasteria.data.api.SpaceLaunchService
import space.o4bit.projectasteria.data.local.LaunchDao
import space.o4bit.projectasteria.data.local.LaunchEntity
import space.o4bit.projectasteria.data.model.launch.Launch
import space.o4bit.projectasteria.data.preferences.ReminderPreferencesRepository
import space.o4bit.projectasteria.data.preferences.SortingPreferencesRepository
import space.o4bit.projectasteria.data.worker.LaunchReminderScheduler
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi

@OptIn(ExperimentalCoroutinesApi::class)
class LaunchRepository(
    private val launchDao: LaunchDao,
    private val sortingPreferences: SortingPreferencesRepository,
    private val launchService: SpaceLaunchService = SpaceLaunchService.create(),
    private val reminderScheduler: LaunchReminderScheduler? = null,
    private val reminderPreferences: ReminderPreferencesRepository? = null,
    private val backgroundPreferences: space.o4bit.projectasteria.data.preferences.BackgroundPreferencesRepository? = null
) {
    private val refreshMutex = Mutex()

    val allLaunches: Flow<List<LaunchEntity>> = launchDao.getAllLaunches()
    val launches: Flow<List<LaunchEntity>> = sortingPreferences.isLaunchesAscending.flatMapLatest { isAscending ->
        if (isAscending) {
            launchDao.getOldestLaunches()
        } else {
            launchDao.getNewestLaunches()
        }
    }

    suspend fun refreshUpcomingLaunches(limit: Int = 15) = withContext(Dispatchers.IO) {
        refreshMutex.withLock {
            val response = launchService.getUpcomingLaunches(limit = limit)
            val entities = response.results.map { it.toEntity() }
            require(entities.all { it.id.isNotBlank() }) {
                "Launch response contains an invalid identifier"
            }
            val pinnedIds = backgroundPreferences?.pinnedLaunchIds?.first() ?: emptySet()
            val remindedIds = reminderPreferences?.remindedLaunchIds?.first() ?: emptySet()
            val preservedIds = (pinnedIds + remindedIds).toList()
            launchDao.replaceAll(entities, preservedIds)
            if (reminderScheduler != null && reminderPreferences != null) {
                reminderScheduler.reconcile(entities, remindedIds)
            }
        }
    }

    suspend fun fetchAndCacheLaunchById(launchId: String): LaunchEntity? = withContext(Dispatchers.IO) {
        val cached = launchDao.getLaunchById(launchId)
        if (cached != null) return@withContext cached
        val entity = runCatching {
            launchService.getLaunchById(launchId).toEntity()
        }.getOrNull() ?: runCatching {
            val prodUrl = "${SpaceLaunchService.PROD_BASE_URL}launch/$launchId/"
            launchService.getLaunchByUrl(prodUrl).toEntity()
        }.getOrNull() ?: return@withContext null
        if (entity.id.isBlank()) return@withContext null
        val isCompletedPastLaunch = isCompletedOrPastLaunch(entity)
        if (!isCompletedPastLaunch) {
            launchDao.insertLaunches(listOf(entity))
        }
        entity
    }

    private fun isCompletedOrPastLaunch(entity: LaunchEntity): Boolean {
        val statusLower = entity.statusName.lowercase()
        val hasTerminalStatus = statusLower.contains("success") ||
            statusLower.contains("failure") ||
            statusLower.contains("partial")
        val pastThresholdMs = System.currentTimeMillis() - 6L * 3600L * 1000L
        return hasTerminalStatus || (entity.netMillis > 0L && entity.netMillis < pastThresholdMs)
    }

    private fun Launch.toEntity(): LaunchEntity {
        val netInstant = parseLaunchInstant(net)
        val netMillis = netInstant?.toEpochMilli() ?: -1L
        return LaunchEntity(
            id = id,
            name = name,
            statusName = status?.name ?: "Unknown",
            statusDescription = status?.description ?: "",
            net = net ?: "",
            providerName = launchServiceProvider?.name,
            padName = pad?.name,
            locationName = pad?.location?.name,
            missionName = mission?.name,
            missionDescription = mission?.description,
            image = image,
            netMillis = netMillis
        )
    }

    companion object {
        fun parseLaunchInstant(raw: String?): Instant? {
            if (raw.isNullOrBlank()) return null
            return runCatching { Instant.parse(raw) }.getOrNull()
                ?: runCatching { java.time.OffsetDateTime.parse(raw).toInstant() }.getOrNull()
                ?: runCatching { java.time.ZonedDateTime.parse(raw).toInstant() }.getOrNull()
        }
    }
}