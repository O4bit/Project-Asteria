package space.o4bit.projectasteria.data.model.launch
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
@JsonClass(generateAdapter = true)
data class LaunchResponse(
    val count: Int,
    val results: List<Launch>
)
@JsonClass(generateAdapter = true)
data class Launch(
    val id: String,
    val name: String,
    val status: LaunchStatus? = null,
    val net: String? = null,
    @Json(name = "launch_service_provider") val launchServiceProvider: LaunchServiceProvider? = null,
    val pad: Pad? = null,
    val mission: Mission? = null,
    val image: String? = null
)
@JsonClass(generateAdapter = true)
data class LaunchStatus(
    val id: Int,
    val name: String,
    val abbrev: String? = null,
    val description: String? = null
)
@JsonClass(generateAdapter = true)
data class LaunchServiceProvider(
    val id: Int,
    val name: String,
    val type: String? = null
)
@JsonClass(generateAdapter = true)
data class Pad(
    val id: Int,
    val name: String? = null,
    val location: Location? = null
)
@JsonClass(generateAdapter = true)
data class Location(
    val id: Int,
    val name: String? = null
)
@JsonClass(generateAdapter = true)
data class Mission(
    val id: Int,
    val name: String? = null,
    val description: String? = null,
    val type: String? = null
)