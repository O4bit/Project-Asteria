package space.o4bit.projectasteria.data.model.satellite

import com.squareup.moshi.Json

enum class SatelliteCategory(val id: String, val label: String) {
    STATIONS_AND_TELESCOPES("stations_telescopes", "Stations & Telescopes"),
    SCIENCE_AND_WEATHER("science_weather", "Science & Weather");

    companion object {
        fun fromId(id: String?): SatelliteCategory =
            entries.firstOrNull { it.id == id } ?: STATIONS_AND_TELESCOPES
    }
}

data class CelesTrakGpDto(
    @param:Json(name = "OBJECT_NAME") val objectName: String = "",
    @param:Json(name = "OBJECT_ID") val objectId: String = "",
    @param:Json(name = "EPOCH") val epoch: String = "",
    @param:Json(name = "MEAN_MOTION") val meanMotion: Double = 0.0,
    @param:Json(name = "ECCENTRICITY") val eccentricity: Double = 0.0,
    @param:Json(name = "INCLINATION") val inclination: Double = 0.0,
    @param:Json(name = "RA_OF_ASC_NODE") val raOfAscNode: Double = 0.0,
    @param:Json(name = "ARG_OF_PERICENTER") val argOfPericenter: Double = 0.0,
    @param:Json(name = "MEAN_ANOMALY") val meanAnomaly: Double = 0.0,
    @param:Json(name = "NORAD_CAT_ID") val noradCatId: Int = 0,
    @param:Json(name = "BSTAR") val bstar: Double = 0.0
)

data class SatelliteMetadata(
    val noradId: Int,
    val displayName: String,
    val category: SatelliteCategory,
    val agency: String,
    val launchYear: String,
    val description: String,
    val imageUrl: String?,
    val infoUrl: String? = null
)

data class SatelliteLiveState(
    val noradId: Int,
    val name: String,
    val category: SatelliteCategory,
    val agency: String,
    val launchYear: String,
    val description: String,
    val imageUrl: String?,
    val infoUrl: String? = null,
    val orbitRegime: String,
    val latitude: Double,
    val longitude: Double,
    val altitudeKm: Double,
    val velocityKms: Double,
    val periodMinutes: Double,
    val inclinationDeg: Double,
    val isSunlit: Boolean,
    val glX: Float,
    val glY: Float,
    val glZ: Float,
    val orbitPoints: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SatelliteLiveState) return false
        return noradId == other.noradId &&
            name == other.name &&
            category == other.category &&
            imageUrl == other.imageUrl &&
            infoUrl == other.infoUrl &&
            latitude == other.latitude &&
            longitude == other.longitude &&
            altitudeKm == other.altitudeKm &&
            velocityKms == other.velocityKms &&
            isSunlit == other.isSunlit &&
            glX == other.glX &&
            glY == other.glY &&
            glZ == other.glZ &&
            orbitPoints.contentEquals(other.orbitPoints)
    }

    override fun hashCode(): Int {
        var result = noradId
        result = 31 * result + name.hashCode()
        result = 31 * result + category.hashCode()
        result = 31 * result + (imageUrl?.hashCode() ?: 0)
        result = 31 * result + (infoUrl?.hashCode() ?: 0)
        result = 31 * result + latitude.hashCode()
        result = 31 * result + longitude.hashCode()
        result = 31 * result + altitudeKm.hashCode()
        result = 31 * result + velocityKms.hashCode()
        result = 31 * result + isSunlit.hashCode()
        result = 31 * result + glX.hashCode()
        result = 31 * result + glY.hashCode()
        result = 31 * result + glZ.hashCode()
        result = 31 * result + orbitPoints.contentHashCode()
        return result
    }
}
