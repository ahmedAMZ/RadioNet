package com.radionet.app.data.discovery

import com.radionet.app.data.GenreTags
import com.radionet.app.data.PopularityTiers
import com.radionet.app.data.local.StationEntity
import com.radionet.app.data.local.TagType
import com.radionet.app.data.local.StationDao
import com.radionet.app.data.settings.SettingsRepository

/** Identity keys used to recognise "the same station" across searches. */
object StationKeys {
    /** Scheme-, case- and trailing-slash-insensitive, so http/https twins match. */
    fun url(streamUrl: String): String =
        "url:" + streamUrl.trim().lowercase().removePrefix("https://").removePrefix("http://").trimEnd('/')

    fun uuid(radioBrowserUuid: String): String = "uuid:" + radioBrowserUuid.trim().lowercase()
}

/**
 * Deletes a station and remembers it in a blocklist, so auto-add / discovery
 * never brings a station the user deliberately removed back again.
 */
object StationDeleter {
    suspend fun deleteAndBlock(stationDao: StationDao, settings: SettingsRepository, stationId: String) {
        stationDao.getStationOnce(stationId)?.let { entity ->
            // Keep a copy (genres included) for the Deleted stations list.
            val genres = stationDao.getAllStationsWithTagsOnce()
                .firstOrNull { it.station.id == stationId }
                ?.tags.orEmpty().filter { it.type == TagType.GENRE }.map { it.name }
            settings.addDeletedStation(
                entity.copy(genreOverride = genres.joinToString(", ").ifBlank { entity.genreOverride })
            )
            settings.addToDeletedBlocklist(
                listOfNotNull(
                    StationKeys.url(entity.streamUrl),
                    entity.radioBrowserUuid?.takeIf { it.isNotBlank() }?.let { StationKeys.uuid(it) }
                )
            )
        }
        stationDao.deleteStation(stationId)
        PopularityTiers.recompute(stationDao)
    }

    suspend fun restore(stationDao: StationDao, settings: SettingsRepository, station: StationEntity) {
        // Skip the insert if the same stream was added again in the meantime.
        val alreadyThere = stationDao.getAllStationsOnce()
            .any { StationKeys.url(it.streamUrl) == StationKeys.url(station.streamUrl) }
        if (!alreadyThere) {
            stationDao.insertStation(station)
            val genres = station.genreOverride?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
            if (genres.isNotEmpty()) GenreTags.replaceStationGenres(stationDao, station.id, genres)
            PopularityTiers.recompute(stationDao)
        }
        settings.forgetDeletedStation(station)
    }
}
