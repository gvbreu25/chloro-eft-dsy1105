package cl.duoc.mascotas.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import cl.duoc.mascotas.data.CorrectiveAction
import cl.duoc.mascotas.data.Measurement
import cl.duoc.mascotas.data.MonitoringPoint
import cl.duoc.mascotas.ui.components.PetPhoto
import cl.duoc.mascotas.viewmodel.ChlorineViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChlorineScreens(vm: ChlorineViewModel) {
    val account by vm.session.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val user = account
    if (user == null) {
        AccessScreen(vm, busy, message)
        return
    }
    val online by vm.connected.collectAsStateWithLifecycle()
    val weather by vm.weather.collectAsStateWithLifecycle()
    val local = user.role == "LOCAL"
    user.code?.let { code ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Guarda tu código") },
            text = {
                Column {
                    Text(
                        "Es la única forma de restablecer tu clave. Cópialo y guárdalo en privado."
                    )
                    SelectionContainer {
                        Text(code, Modifier.padding(vertical = 16.dp), fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton({ vm.session.value = user.copy(code = null) }) { Text("Ya lo guardé") }
            },
        )
    }
    val nav = rememberNavController()
    val currentEntry by nav.currentBackStackEntryAsState()
    val nameOnly = currentEntry?.destination?.route == "nombre"
    val entries by vm.measurements.collectAsStateWithLifecycle()
    val actions by vm.actions.collectAsStateWithLifecycle()
    val points by vm.points.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val value by vm.value.collectAsStateWithLifecycle()
    val date by vm.date.collectAsStateWithLifecycle()
    val errors by vm.errors.collectAsStateWithLifecycle()
    val photo by vm.photo.collectAsStateWithLifecycle()
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            vm.feedback(
                if (it) "Notificaciones autorizadas."
                else "Sin permiso: alertas disponibles dentro de la app."
            )
        }
    val camera =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture(), vm::captured)
    val gallery =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
            it?.let(vm::importPhoto)
        }
    val route = currentEntry?.destination?.route
    val openAlerts = vm.openAlerts(entries, actions)
    var onlyAlerts by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(route) { scroll.scrollTo(0) }
    fun go(dest: String) {
        nav.navigate(dest) {
            popUpTo("home")
            launchSingleTop = true
        }
    }
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            snack.showSnackbar(it)
            vm.message.value = null
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            if (!nameOnly)
                TopAppBar(
                    title = { Brand() },
                    navigationIcon = {
                        if (route != null && route != "home")
                            IconButton({ nav.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                            }
                    },
                    actions = {
                        if (!local && route != "form")
                            IconButton(vm::refresh, enabled = !busy) {
                                Icon(Icons.Default.Refresh, "Actualizar controles")
                            }
                        IconButton({ go("profile") }) {
                            Icon(Icons.Default.AccountCircle, "Mi perfil")
                        }
                    },
                )
        },
        bottomBar = {
            if (!nameOnly)
                NavigationBar {
                    listOf(
                            Triple("home", "Inicio", Icons.Default.Dashboard),
                            Triple("history", "Historial", Icons.Default.History),
                            Triple("settings", "Rangos", Icons.Default.Tune),
                        )
                        .forEach { (dest, label, icon) ->
                            NavigationBarItem(
                                route == dest,
                                {
                                    onlyAlerts = false
                                    go(dest)
                                },
                                icon = { Icon(icon, null) },
                                label = { Text(label) },
                            )
                        }
                }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp)
                    .fillMaxSize()
                    .then(
                        if (nameOnly) Modifier
                        else Modifier.imePadding().verticalScroll(scroll).padding(16.dp)
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimatedVisibility(busy) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                if (!online && !local && !busy && !nameOnly)
                    OutlinedButton(vm::refresh) { Text("Copia local · Reintentar conexión") }
                NavHost(
                    nav,
                    startDestination = "home",
                    modifier =
                        if (nameOnly) Modifier.fillMaxSize()
                        else Modifier.fillMaxWidth().heightIn(min = 380.dp),
                ) {
                    composable("home") {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Summary(
                                user,
                                entries.size,
                                openAlerts.size,
                                online,
                                weather,
                                { vm.loadWeather() },
                            ) {
                                onlyAlerts = true
                                go("history")
                            }
                            if (user.canRecord)
                                Button(
                                    {
                                        vm.reset()
                                        nav.navigate("form")
                                    },
                                    Modifier.fillMaxWidth().height(52.dp),
                                    enabled = !busy && online,
                                ) {
                                    Icon(Icons.Default.Add, null)
                                    Text("  Registrar medición")
                                }
                            Text(
                                "Puntos de control",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            val catalog =
                                points.ifEmpty {
                                    entries
                                        .map { MonitoringPoint(it.farm, it.shed, it.point) }
                                        .distinct()
                                }
                            if (catalog.isEmpty()) Text("No hay mediciones en este dispositivo.")
                            catalog.forEach { p ->
                                val m =
                                    entries.firstOrNull {
                                        it.farm == p.farm && it.shed == p.shed && it.point == p.name
                                    }
                                PointCard(p, m) { m?.let { nav.navigate("detail/${it.id}") } }
                            }
                            if (user.canRecord)
                                OutlinedButton(
                                    { vm.simulate { go("history") } },
                                    enabled = !busy && online,
                                ) {
                                    Text("Simular lectura crítica")
                                }
                        }
                    }
                    composable("profile") {
                        var name by rememberSaveable(user.name) { mutableStateOf(user.name) }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Mi perfil", style = MaterialTheme.typography.headlineMedium)
                            Text(user.role + " · " + user.email)
                            if (!local) {
                                Input("Nombre", name, null, !busy) { name = it }
                                Button({ vm.profile(name) }, enabled = !busy) {
                                    Text("Guardar cambios")
                                }
                            }
                            OutlinedButton({ nav.navigate("nombre") }) {
                                Text("Autor del proyecto")
                            }
                            TextButton(vm::logout, enabled = !busy) {
                                Text(if (local) "Volver al acceso" else "Cerrar sesión")
                            }
                        }
                    }
                    composable("nombre") {
                        Box(
                            Modifier.fillMaxSize().background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "Gabriel Abreu",
                                color = Color.Black,
                                style = MaterialTheme.typography.headlineMedium,
                            )
                        }
                    }
                    composable("form") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "Control de cloro",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "Elige el punto de medición",
                                style = MaterialTheme.typography.titleMedium,
                            )

                            points.forEachIndexed { i, p ->
                                Surface(
                                    onClick = { vm.selected.value = i },
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color =
                                        if (selected == i)
                                            MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surface,
                                ) {
                                    Row(
                                        Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(selected == i, null)
                                        Column(Modifier.padding(start = 12.dp)) {
                                            Text(p.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                p.farm.removeSuffix(" (demo)") + " · " + p.shed,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            }
                            errors["point"]?.let { ErrorText(it) }
                            Input("Cloro libre (mg/L)", value, errors["value"], !busy, true) {
                                vm.value.value = it
                            }
                            Input("Fecha y hora · AAAA-MM-DD HH:mm", date, errors["date"], !busy) {
                                vm.date.value = it
                            }
                            TextButton(vm::now, enabled = !busy) {
                                Icon(Icons.Default.Schedule, null)
                                Text("  Usar hora actual de Chile")
                            }
                            errors["ranges"]?.let { ErrorText(it) }
                            photo?.let {
                                PetPhoto(
                                    it,
                                    "punto de medición",
                                    Modifier.fillMaxWidth().height(150.dp),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    {
                                        runCatching { camera.launch(vm.captureUri()) }
                                            .onFailure {
                                                vm.captured(false)
                                                vm.feedback("No se pudo abrir cámara.")
                                            }
                                    },
                                    enabled = !busy,
                                ) {
                                    Text("Cámara")
                                }
                                OutlinedButton(
                                    {
                                        runCatching {
                                                gallery.launch(
                                                    PickVisualMediaRequest(
                                                        ActivityResultContracts.PickVisualMedia
                                                            .ImageOnly
                                                    )
                                                )
                                            }
                                            .onFailure {
                                                vm.feedback("No se pudo abrir la galería.")
                                            }
                                    },
                                    enabled = !busy,
                                ) {
                                    Text("Galería")
                                }
                            }
                            Text("Evidencia opcional. La foto queda en este dispositivo.")
                            Button(
                                {
                                    vm.save {
                                        onlyAlerts = false
                                        go("history")
                                    }
                                },
                                Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                enabled = !busy,
                            ) {
                                Text("Guardar medición")
                            }
                        }
                    }
                    composable("history") {
                        History(
                            entries,
                            actions,
                            openAlerts,
                            onlyAlerts,
                            { onlyAlerts = !onlyAlerts },
                        ) {
                            nav.navigate("detail/$it")
                        }
                    }
                    composable("detail/{id}") { back ->
                        val m =
                            entries.find {
                                it.id == back.arguments?.getString("id")?.toLongOrNull()
                            }
                        var action by rememberSaveable { mutableStateOf("") }
                        var resolved by rememberSaveable { mutableStateOf(false) }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (m == null) Text("Registro no disponible.")
                            else {
                                Status(m.status)
                                Text(
                                    "${m.chlorine} mg/L",
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                                Text("${m.farm}\n${m.shed} · ${m.point}\n${m.measuredAt}")
                                Text(
                                    "Umbrales · ${m.limits} mg/L",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                if (!local)
                                    m.photoUri?.let {
                                        PetPhoto(
                                            it,
                                            "punto de medición",
                                            Modifier.fillMaxWidth().height(180.dp),
                                        )
                                    }
                                Text(if (m.id < 0) m.source else "Archivo local anterior")
                                if (user.canEdit && m.id < 0)
                                    OutlinedButton(
                                        {
                                            vm.edit(m)
                                            nav.navigate("form")
                                        },
                                        enabled = online && !busy,
                                    ) {
                                        Text("Editar medición")
                                    }
                                if (user.canDelete && m.id < 0) {
                                    var confirm by remember { mutableStateOf(false) }
                                    TextButton({ confirm = true }, enabled = online && !busy) {
                                        Text(
                                            "Eliminar medición",
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                    if (confirm)
                                        AlertDialog(
                                            onDismissRequest = { confirm = false },
                                            title = { Text("¿Eliminar control y acciones?") },
                                            confirmButton = {
                                                TextButton({
                                                    confirm = false
                                                    vm.delete(m.id) { nav.popBackStack() }
                                                }) {
                                                    Text("Eliminar")
                                                }
                                            },
                                            dismissButton = {
                                                TextButton({ confirm = false }) { Text("Cancelar") }
                                            },
                                        )
                                }
                                if (m in openAlerts && user.canRecord && m.id < 0) {
                                    Text(
                                        "Seguimiento",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Input(
                                        "Acción correctiva (5 a 500 caracteres)",
                                        action,
                                        null,
                                        !busy,
                                    ) {
                                        action = it
                                    }
                                    if (user.canEdit)
                                        Row(
                                            Modifier.fillMaxWidth()
                                                .toggleable(resolved) { resolved = it }
                                                .padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Checkbox(resolved, null)
                                            Text("  Marcar desviación atendida")
                                        }
                                    Button(
                                        { vm.addAction(m.id, action, resolved) },
                                        enabled = !busy,
                                    ) {
                                        Text("Registrar acción")
                                    }
                                }
                                actions
                                    .filter { it.measurementId == m.id }
                                    .forEach {
                                        Text(
                                            "${it.createdAt}: ${it.description}" +
                                                if (it.resolved) " · Atendida" else " · Seguimiento"
                                        )
                                    }
                            }
                        }
                    }
                    composable("settings") {
                        RangeScreen(vm, user.canEdit, busy, online) {
                            permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Row {
        Icon(Icons.Default.Error, null, tint = MaterialTheme.colorScheme.error)
        Text(text, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun Input(
    label: String,
    value: String,
    error: String?,
    enabled: Boolean,
    decimal: Boolean = false,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value,
        onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        enabled = enabled,
        isError = error != null,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions =
            KeyboardOptions(
                keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Text
            ),
        supportingText =
            if (error != null) {
                { ErrorText(error) }
            } else null,
    )
}

@Composable
private fun History(
    entries: List<Measurement>,
    actions: List<CorrectiveAction>,
    openAlerts: List<Measurement>,
    onlyAlerts: Boolean,
    toggle: () -> Unit,
    open: (Long) -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Historial",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Input("Filtrar granja o punto", filter, null, true) { filter = it }
        FilterChip(
            onlyAlerts,
            { toggle() },
            label = { Text("Alertas abiertas · ${openAlerts.size}") },
        )
        val visible =
            (if (onlyAlerts) openAlerts else entries).filter {
                "${it.farm} ${it.shed} ${it.point}".contains(filter, true)
            }
        if (visible.isEmpty()) Text("Sin controles para esta selección.")
        visible.forEach { m ->
            Card(onClick = { open(m.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Status(m.status)
                    Text("${m.chlorine} mg/L", style = MaterialTheme.typography.titleMedium)
                    Text(m.farm.removeSuffix(" (demo)") + " · " + m.shed + " · " + m.point)
                    Text(m.measuredAt, style = MaterialTheme.typography.bodySmall)
                    if (m.status != "NORMAL")
                        Text(
                            if (actions.any { it.measurementId == m.id && it.resolved })
                                "Desviación atendida"
                            else "Desviación abierta"
                        )
                }
            }
        }
    }
}

@Composable
private fun RangeScreen(
    vm: ChlorineViewModel,
    canEdit: Boolean,
    busy: Boolean,
    online: Boolean,
    requestPermission: () -> Unit,
) {
    val ranges by vm.ranges.collectAsStateWithLifecycle()
    var a by rememberSaveable { mutableStateOf("") }
    var b by rememberSaveable { mutableStateOf("") }
    var c by rememberSaveable { mutableStateOf("") }
    var d by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(ranges) {
        ranges?.let {
            a = it.criticalLow.toString()
            b = it.normalLow.toString()
            c = it.normalHigh.toString()
            d = it.criticalHigh.toString()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Rangos configurables", style = MaterialTheme.typography.headlineSmall)
        Text("Umbrales ficticios en mg/L. No representan límites sanitarios oficiales.")
        if (canEdit) {
            Input("Crítico por debajo de", a, null, !busy, true) { a = it }
            Input("Normal desde", b, null, !busy, true) { b = it }
            Input("Normal hasta", c, null, !busy, true) { c = it }
            Input("Crítico por encima de", d, null, !busy, true) { d = it }
            Text(
                "Usa cuatro valores crecientes. Las zonas entre normal y crítico se muestran como advertencia."
            )
            Button({ vm.saveRanges(listOf(a, b, c, d)) }, enabled = !busy && online) {
                Text("Guardar rangos")
            }
        } else
            Text(
                if (ranges == null) "Sin rangos guardados"
                else
                    "Normal entre $b y $c mg/L. Crítico bajo $a o sobre $d mg/L. El resto es advertencia."
            )
        Button({
            if (Build.VERSION.SDK_INT >= 33) requestPermission()
            else vm.feedback("Revisa las notificaciones en ajustes del sistema.")
        }) {
            Text("Habilitar notificaciones")
        }
    }
}
