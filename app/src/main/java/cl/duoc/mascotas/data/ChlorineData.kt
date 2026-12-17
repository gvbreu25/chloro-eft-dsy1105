package cl.duoc.mascotas.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

@Entity(tableName = "measurements")
data class Measurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farm: String,
    val shed: String,
    val point: String,
    val chlorine: Double,
    val measuredAt: String,
    val status: String,
    val limits: String,
    val photoUri: String? = null,
    val source: String = "Control manual",
)

@Entity(
    tableName = "actions",
    foreignKeys =
        [
            ForeignKey(
                entity = Measurement::class,
                parentColumns = ["id"],
                childColumns = ["measurementId"],
                onDelete = ForeignKey.CASCADE,
            )
        ],
    indices = [Index("measurementId")],
)
data class CorrectiveAction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val measurementId: Long,
    val description: String,
    val createdAt: String,
    val resolved: Boolean,
)

@Dao
interface ChlorineDao {
    @Query("SELECT * FROM measurements ORDER BY measuredAt DESC, id DESC")
    fun observe(): Flow<List<Measurement>>

    @Query("SELECT * FROM actions ORDER BY id DESC") fun actions(): Flow<List<CorrectiveAction>>

    @Upsert suspend fun put(value: Measurement)

    @Query("DELETE FROM measurements WHERE id < 0") suspend fun clearRemote()

    @Transaction
    suspend fun replaceRemote(rows: List<Measurement>, actions: List<CorrectiveAction>) {
        clearRemote()
        rows.forEach { put(it) }
        actions.forEach { addAction(it) }
    }

    @Insert suspend fun addAction(value: CorrectiveAction)

    @Query("DELETE FROM measurements WHERE id=:id") suspend fun delete(id: Long)
}

@Database(
    entities = [Measurement::class, CorrectiveAction::class],
    version = 1,
    exportSchema = true,
)
abstract class ChlorineDatabase : RoomDatabase() {
    abstract fun dao(): ChlorineDao
}

data class MonitoringPoint(val farm: String, val shed: String, val name: String)

interface MonitoringApi {
    suspend fun points(): List<MonitoringPoint>
}

/** Doble de API en memoria: datos ficticios, sin HTTP ni conexión empresarial. */
class SimulatedMonitoringApi : MonitoringApi {
    override suspend fun points() =
        listOf(
            MonitoringPoint("Granja Norte (demo)", "Galpón A", "Entrada de agua"),
            MonitoringPoint("Granja Norte (demo)", "Galpón B", "Bebederos"),
            MonitoringPoint("Granja Sur (demo)", "Galpón 1", "Estanque"),
        )
}

// Los id negativos distinguen la réplica del servidor de los controles locales históricos.
class ChlorineRepository(private val dao: ChlorineDao, private val api: MonitorApi) {
    val measurements = dao.observe()
    val actions = dao.actions()

    suspend fun points() = api.points()

    suspend fun ranges() = api.ranges()

    suspend fun configure(token: String, ranges: cl.duoc.mascotas.model.ChlorineRanges) =
        api.ranges(token, ranges)

    suspend fun refresh(token: String) {
        val photos = measurements.first().associate { it.id to it.photoUri }
        val rows = api.list(token).map { it.copy(id = -it.id, photoUri = photos[-it.id]) }
        val ids = rows.map { it.id }.toSet()
        val notes =
            api.actions(token)
                .filter { -it.measurementId in ids }
                .map { it.copy(id = -it.id, measurementId = -it.measurementId) }
        dao.replaceRemote(rows, notes)
    }

    suspend fun save(token: String, value: Measurement, key: String): Measurement {
        val form =
            Control(
                value.farm,
                value.shed,
                value.point,
                value.chlorine,
                value.measuredAt,
                key,
                value.source,
            )
        val saved =
            if (value.id < 0) api.update(token, -value.id, form) else api.create(token, form)
        val local = saved.copy(id = -saved.id, photoUri = value.photoUri)
        dao.put(local)
        return local
    }

    suspend fun addAction(token: String, id: Long, text: String, resolved: Boolean, key: String) {
        api.action(token, ActionForm(-id, text, resolved, key))
        refresh(token)
    }

    suspend fun delete(token: String, id: Long) {
        api.delete(token, -id)
        dao.delete(id)
    }
}
