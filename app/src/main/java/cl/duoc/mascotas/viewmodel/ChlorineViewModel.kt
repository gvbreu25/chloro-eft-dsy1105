package cl.duoc.mascotas.viewmodel

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mascotas.MainActivity
import cl.duoc.mascotas.R
import cl.duoc.mascotas.data.*
import cl.duoc.mascotas.model.*
import cl.duoc.mascotas.repository.PhotoStorage
import java.io.IOException
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import retrofit2.HttpException

private val Context.chlorinePreferences by preferencesDataStore("chlorine_ranges")

class ChlorineViewModel(
    private val context: Context,
    private val repository: ChlorineRepository,
    private val accounts: AccountsApi = Services.accounts,
    private val climate: ClimateApi = Services.climate,
) : ViewModel() {
    val measurements =
        repository.measurements.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val actions = repository.actions.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val points = MutableStateFlow<List<MonitoringPoint>>(emptyList())
    val ranges =
        context.chlorinePreferences.data
            .map { p ->
                val v = (0..3).map { p[doublePreferencesKey("range_$it")] }
                if (v.all { it != null }) ChlorineRanges(v[0]!!, v[1]!!, v[2]!!, v[3]!!) else null
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val message = MutableStateFlow<String?>(null)
    val busy = MutableStateFlow(false)
    val errors = MutableStateFlow<Map<String, String>>(emptyMap())
    val selected = MutableStateFlow(-1)
    val value = MutableStateFlow("")
    val date =
        MutableStateFlow(
            LocalDateTime.now(java.time.ZoneId.of("America/Santiago")).format(ChlorineRules.format)
        )
    val photo = MutableStateFlow<String?>(null)
    private val storage = PhotoStorage(context)
    private var pendingPhoto: android.net.Uri? = null
    val session = MutableStateFlow<Session?>(null)
    val connected = MutableStateFlow(false)
    val weather = MutableStateFlow("Consultando clima…")
    private var requestId = UUID.randomUUID().toString()
    private var actionKey = UUID.randomUUID().toString()
    private var lastAction: Triple<Long, String, Boolean>? = null
    private var editId = 0L
    private var source = "Control manual"
    private val token
        get() = requireNotNull(session.value).token

    fun authenticate(mode: Mode, form: Credentials) {
        AccountRules.validate(mode, form)?.let {
            feedback(it)
            return
        }
        task {
            session.value =
                when (mode) {
                    Mode.LOGIN -> accounts.login(form)
                    Mode.REGISTER -> accounts.register(form)
                    Mode.RECOVER -> accounts.recover(form)
                }
            sync()
        }
    }

    fun profile(name: String) {
        if (!AccountRules.name(name)) {
            feedback("Usa un nombre de 2 a 60 caracteres.")
            return
        }
        task {
            session.value = accounts.profile(token, Profile(name.trim()))
            feedback("Perfil actualizado.")
        }
    }

    fun logout() = task {
        val current = token
        session.value = null
        connected.value = false
        reset()
        if (current.isNotEmpty())
            try {
                accounts.logout(current)
            } catch (e: IOException) {
                feedback("Sesión cerrada en este dispositivo.")
            }
    }

    fun cache() {
        connected.value = false
        session.value = Session("", "Consulta local", "LOCAL", "")
        points.value = emptyList()
        message.value = "Solo lectura de controles ficticios guardados en el equipo."
    }

    fun refresh() = task { sync() }

    private suspend fun sync() {
        connected.value = false
        loadWeather()
        points.value = repository.points()
        persist(repository.ranges())
        repository.refresh(token)
        connected.value = true
    }

    fun loadWeather() =
        viewModelScope.launch {
            weather.value = "Consultando clima…"
            try {
                val c = climate.weather().current
                weather.value = "${c.temperature_2m} °C   ·   ${c.relative_humidity_2m}% humedad"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                weather.value = "Clima no disponible"
            }
        }

    fun now() {
        date.value =
            LocalDateTime.now(java.time.ZoneId.of("America/Santiago")).format(ChlorineRules.format)
    }

    fun openAlerts(entries: List<Measurement>, actions: List<CorrectiveAction>): List<Measurement> {
        val closed = actions.filter { it.resolved }.map { it.measurementId }.toSet()
        return entries.filter { it.status != "NORMAL" && it.id !in closed }
    }

    fun reset() {
        requestId = UUID.randomUUID().toString()
        editId = 0
        source = "Control manual"
        selected.value = -1
        value.value = ""
        date.value =
            LocalDateTime.now(java.time.ZoneId.of("America/Santiago")).format(ChlorineRules.format)
        photo.value = null
        errors.value = emptyMap()
    }

    fun edit(m: Measurement) {
        reset()
        editId = m.id
        source = m.source
        selected.value = points.value.indexOf(MonitoringPoint(m.farm, m.shed, m.point))
        value.value = m.chlorine.toString()
        date.value = m.measuredAt
        photo.value = m.photoUri
    }

    private suspend fun persist(r: ChlorineRanges) {
        context.chlorinePreferences.edit { p ->
            listOf(r.criticalLow, r.normalLow, r.normalHigh, r.criticalHigh).forEachIndexed { i, n
                ->
                p[doublePreferencesKey("range_$i")] = n
            }
        }
    }

    fun saveRanges(values: List<String>) {
        val numbers = values.map(ChlorineRules::number)
        val r =
            if (numbers.size == 4 && numbers.all { it != null })
                ChlorineRanges(numbers[0]!!, numbers[1]!!, numbers[2]!!, numbers[3]!!)
            else null
        if (r?.valid() != true) {
            message.value =
                "Orden requerido: crítico inferior < normal inferior < normal superior < crítico superior. Sin valores oficiales predefinidos."
            return
        }
        task {
            persist(repository.configure(token, r))
            feedback("Umbrales guardados para los próximos controles.")
        }
    }

    fun save(onSaved: () -> Unit) {
        if (busy.value) return
        errors.value =
            ChlorineRules.validate(
                selected.value,
                points.value.size,
                value.value,
                date.value,
                ranges.value,
            )
        if (errors.value.isNotEmpty()) return
        val p = points.value[selected.value]
        val r = ranges.value!!
        val level = ChlorineRules.number(value.value)!!
        val measurement =
            Measurement(
                id = editId,
                source = source,
                farm = p.farm,
                shed = p.shed,
                point = p.name,
                chlorine = level,
                measuredAt = date.value,
                status = r.status(level),
                limits = "${r.criticalLow} / ${r.normalLow} / ${r.normalHigh} / ${r.criticalHigh}",
                photoUri = photo.value,
            )
        task {
            val saved = repository.save(token, measurement, requestId)
            val notified = notify(saved)
            reset()
            message.value =
                if (saved.status != "NORMAL" && !notified)
                    "Medición guardada; alerta visible en la app. Notificaciones del sistema deshabilitadas."
                else "Medición guardada: ${saved.status}."
            onSaved()
        }
    }

    fun simulate(onSaved: () -> Unit) {
        if (points.value.isEmpty()) return
        if (ranges.value == null) {
            message.value =
                "Configura primero los rangos; el origen de prueba no define límites oficiales."
            return
        }
        reset()
        source = "Simulación"
        selected.value = 0
        value.value = (ranges.value!!.criticalHigh + 0.1).toString()
        date.value =
            LocalDateTime.now(java.time.ZoneId.of("America/Santiago")).format(ChlorineRules.format)
        photo.value = null
        save(onSaved)
    }

    fun addAction(id: Long, description: String, resolved: Boolean) {
        if (description.trim().length !in 5..500) {
            message.value = "La acción debe contener entre 5 y 500 caracteres."
            return
        }
        val input = Triple(id, description.trim(), resolved)
        if (input != lastAction) actionKey = UUID.randomUUID().toString()
        lastAction = input
        task {
            repository.addAction(token, id, description.trim(), resolved, actionKey)
            actionKey = UUID.randomUUID().toString()
            feedback("Acción registrada.")
        }
    }

    fun delete(id: Long, after: () -> Unit) = task {
        repository.delete(token, id)
        after()
    }

    fun captureUri(): android.net.Uri = storage.createCapture().also { pendingPhoto = it }

    fun captured(success: Boolean) {
        val uri = pendingPhoto ?: return
        pendingPhoto = null
        if (!success) {
            storage.discardCapture(uri.toString())
            return
        }
        task { photo.value = storage.validateCapture(uri) }
    }

    fun importPhoto(uri: android.net.Uri) = task { photo.value = storage.importImage(uri) }

    fun feedback(text: String) {
        message.value = text
    }

    private fun task(block: suspend () -> Unit) {
        if (busy.value) return
        busy.value = true
        message.value = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                feedback(
                    when (e.code()) {
                        401 ->
                            if (session.value == null) "Revisa el correo, la clave o el código."
                            else "Sesión vencida. Sal y vuelve a ingresar."
                        403 -> "Tu perfil no permite esta operación."
                        409 -> "Ya hay una cuenta con ese correo."
                        404 -> "Registro no encontrado. Actualiza los controles."
                        else -> "Revisa los datos o reintenta. HTTP ${e.code()}."
                    }
                )
            } catch (e: IOException) {
                connected.value = false
                feedback("Sin conexión al servidor. Conservamos la copia local. Vuelve a intentar.")
            } catch (e: Exception) {
                feedback("No se completó la operación. Revisa los datos e inténtalo otra vez.")
            } finally {
                busy.value = false
            }
        }
    }

    private fun notify(m: Measurement): Boolean {
        if (m.status == "NORMAL") return false
        val manager = NotificationManagerCompat.from(context)
        if (
            !manager.areNotificationsEnabled() ||
                (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED)
        )
            return false
        context
            .getSystemService(NotificationManager::class.java)
            .createNotificationChannel(
                NotificationChannel(
                    "chlorine_alerts",
                    "Desviaciones de cloro",
                    NotificationManager.IMPORTANCE_HIGH,
                )
            )
        val pending =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        return try {
            manager.notify(
                m.id.toInt(),
                NotificationCompat.Builder(context, "chlorine_alerts")
                    .setSmallIcon(R.drawable.ic_water)
                    .setContentTitle("Cloro: ${m.status}")
                    .setContentText("${m.farm} · ${m.point}: ${m.chlorine} mg/L")
                    .setContentIntent(pending)
                    .setAutoCancel(true)
                    .build(),
            )
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
