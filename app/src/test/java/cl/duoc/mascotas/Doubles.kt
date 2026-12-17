package cl.duoc.mascotas

import cl.duoc.mascotas.data.*
import cl.duoc.mascotas.model.*
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow

class MemoryDao : ChlorineDao {
    val rows = MutableStateFlow<List<Measurement>>(emptyList())
    val notes = MutableStateFlow<List<CorrectiveAction>>(emptyList())

    override fun observe() = rows

    override fun actions() = notes

    override suspend fun put(value: Measurement) {
        rows.value = rows.value.filterNot { it.id == value.id } + value
    }

    override suspend fun addAction(value: CorrectiveAction) {
        notes.value += value
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
        notes.value = notes.value.filterNot { it.measurementId == id }
    }

    override suspend fun clearRemote() {
        rows.value.filter { it.id < 0 }.forEach { delete(it.id) }
    }
}

class DemoApi : MonitorApi, AccountsApi, ClimateApi {
    var offline = false
    var invalid = false
    var values = ChlorineRanges(0.1, 0.3, 0.8, 1.2)
    var row: Measurement? = null
    var note: CorrectiveAction? = null
    val user = Session("demo@chloro.test", "Ana", "ADMINISTRADOR", "token")

    override suspend fun points() = SimulatedMonitoringApi().points()

    override suspend fun ranges() = values

    override suspend fun ranges(token: String, ranges: ChlorineRanges) = ranges.also { values = it }

    override suspend fun list(token: String): List<Measurement> {
        if (offline) throw IOException()
        return listOfNotNull(row)
    }

    override suspend fun create(token: String, body: Control) =
        with(body) {
            Measurement(
                    12,
                    farm,
                    shed,
                    point,
                    chlorine,
                    measuredAt,
                    values.status(chlorine),
                    "demo",
                    source = source,
                )
                .also { row = it }
        }

    override suspend fun update(token: String, id: Long, body: Control) =
        create(token, body).also { check(id == 12L) }

    override suspend fun delete(token: String, id: Long) {
        row = null
    }

    override suspend fun actions(token: String) = listOfNotNull(note)

    override suspend fun action(token: String, body: ActionForm) =
        with(body) {
            CorrectiveAction(1, measurementId, description, "2025-09-10 10:15", resolved).also {
                note = it
            }
        }

    override suspend fun login(form: Credentials): Session {
        if (invalid) throw IllegalStateException()
        return user
    }

    override suspend fun register(form: Credentials) = user.copy(name = form.name)

    override suspend fun recover(form: Credentials) = user

    override suspend fun profile(token: String, form: Profile) = user.copy(name = form.name)

    override suspend fun logout(token: String) {
        if (offline) throw IOException()
    }

    override suspend fun weather(): Weather {
        if (offline) throw IOException()
        return Weather(Conditions(17.0, 90))
    }
}
