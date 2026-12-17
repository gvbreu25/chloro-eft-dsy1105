package cl.duoc.mascotas.data

import cl.duoc.mascotas.model.ChlorineRanges
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

data class Session(
    val email: String,
    val name: String,
    val role: String,
    val token: String,
    val code: String? = null,
) {
    val canRecord
        get() = role in listOf("OPERARIO", "SUPERVISOR", "ADMINISTRADOR")

    val canEdit
        get() = role == "SUPERVISOR" || canDelete

    val canDelete
        get() = role == "ADMINISTRADOR"
}

data class Credentials(
    val email: String,
    val password: String,
    val name: String = "",
    val code: String = "",
)

data class Profile(val name: String)

interface AccountsApi {
    @POST("login") suspend fun login(@Body form: Credentials): Session

    @POST("register") suspend fun register(@Body form: Credentials): Session

    @POST("recover") suspend fun recover(@Body form: Credentials): Session

    @PUT("me")
    suspend fun profile(@Header("Authorization") token: String, @Body form: Profile): Session

    @DELETE("session") suspend fun logout(@Header("Authorization") token: String)
}

data class Control(
    val farm: String,
    val shed: String,
    val point: String,
    val chlorine: Double,
    val measuredAt: String,
    val requestId: String,
    val source: String,
)

data class ActionForm(
    val measurementId: Long,
    val description: String,
    val resolved: Boolean,
    val requestId: String,
)

interface MonitorApi : MonitoringApi {
    @GET("points") override suspend fun points(): List<MonitoringPoint>

    @GET("ranges") suspend fun ranges(): ChlorineRanges

    @PUT("ranges")
    suspend fun ranges(
        @Header("Authorization") token: String,
        @Body ranges: ChlorineRanges,
    ): ChlorineRanges

    @GET("measurements") suspend fun list(@Header("Authorization") token: String): List<Measurement>

    @POST("measurements")
    suspend fun create(@Header("Authorization") token: String, @Body body: Control): Measurement

    @PUT("measurements/{id}")
    suspend fun update(
        @Header("Authorization") token: String,
        @Path("id") id: Long,
        @Body body: Control,
    ): Measurement

    @DELETE("measurements/{id}")
    suspend fun delete(@Header("Authorization") token: String, @Path("id") id: Long)

    @GET("actions")
    suspend fun actions(@Header("Authorization") token: String): List<CorrectiveAction>

    @POST("actions")
    suspend fun action(
        @Header("Authorization") token: String,
        @Body body: ActionForm,
    ): CorrectiveAction
}

data class Weather(val current: Conditions)

data class Conditions(val temperature_2m: Double, val relative_humidity_2m: Int)

interface ClimateApi {
    @GET("v1/forecast?latitude=-33.69&longitude=-71.22&current=temperature_2m,relative_humidity_2m")
    suspend fun weather(): Weather
}

object Services {
    private inline fun <reified T> api(url: String): T =
        Retrofit.Builder()
            .baseUrl(url)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(T::class.java)

    val accounts by lazy { api<AccountsApi>("http://10.0.2.2:8081/api/") }
    val monitor by lazy { api<MonitorApi>("http://10.0.2.2:8080/api/") }
    val climate by lazy { api<ClimateApi>("https://api.open-meteo.com/") }
}
