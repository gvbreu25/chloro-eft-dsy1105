package cl.duoc.mascotas.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import androidx.core.view.WindowCompat
import cl.duoc.mascotas.R
import cl.duoc.mascotas.data.Credentials
import cl.duoc.mascotas.model.Mode
import cl.duoc.mascotas.ui.theme.*
import cl.duoc.mascotas.viewmodel.ChlorineViewModel

@Composable
fun Brand(size: Int = 38) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Image(painterResource(R.drawable.ic_chloro), null, Modifier.size(size.dp))
        Text("Chloro", fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
    }
}

@Composable
fun AccessScreen(vm: ChlorineViewModel, busy: Boolean, message: String?) {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { controller?.isAppearanceLightStatusBars = previous ?: true }
    }
    var mode by rememberSaveable { mutableStateOf(Mode.LOGIN) }
    var email by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var password by remember(mode) { mutableStateOf("") }
    var code by remember(mode) { mutableStateOf("") }
    var show by remember(mode) { mutableStateOf(false) }
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Ocean, Color(0xFF006764))))
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 480.dp).verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides Color.White) { Brand(52) }
            Text(
                "Monitoreo de cloro libre",
                color = Aqua,
                style = MaterialTheme.typography.titleMedium,
            )
            Surface(shape = RoundedCornerShape(28.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(22.dp).animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        if (mode == Mode.LOGIN) "Inicia sesión" else mode.label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                    )
                    if (mode == Mode.REGISTER) {
                        Text("Tu cuenta tendrá permisos de operario.")
                        OutlinedTextField(
                            name,
                            { name = it },
                            Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Nombre") },
                        )
                    }
                    OutlinedTextField(
                        email,
                        { email = it },
                        Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Correo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    )
                    if (mode == Mode.RECOVER) {
                        Text("Usa el código que guardaste al crear tu cuenta.")
                        OutlinedTextField(
                            code,
                            { code = it },
                            Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Código de recuperación") },
                        )
                    }
                    OutlinedTextField(
                        password,
                        { password = it },
                        Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(if (mode == Mode.RECOVER) "Nueva clave" else "Contraseña") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation =
                            if (show) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton({ show = !show }) {
                                Icon(
                                    if (show) Icons.Default.VisibilityOff
                                    else Icons.Default.Visibility,
                                    "Mostrar u ocultar",
                                )
                            }
                        },
                    )
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(
                        {
                            vm.authenticate(
                                mode,
                                Credentials(email.trim(), password, name.trim(), code.trim()),
                            )
                        },
                        Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        enabled = !busy,
                    ) {
                        Text(mode.label)
                    }
                    if (mode == Mode.LOGIN) {
                        OutlinedButton(
                            {
                                mode = Mode.REGISTER
                                vm.message.value = null
                            },
                            Modifier.fillMaxWidth(),
                            enabled = !busy,
                        ) {
                            Text("Crear cuenta")
                        }
                        TextButton(
                            {
                                mode = Mode.RECOVER
                                vm.message.value = null
                            },
                            Modifier.fillMaxWidth(),
                            enabled = !busy,
                        ) {
                            Text("Olvidé mi contraseña")
                        }
                    } else
                        TextButton(
                            {
                                mode = Mode.LOGIN
                                vm.message.value = null
                            },
                            enabled = !busy,
                        ) {
                            Text("Volver al inicio de sesión")
                        }
                }
            }
            TextButton(vm::cache, Modifier.align(Alignment.CenterHorizontally), enabled = !busy) {
                Icon(Icons.Default.OfflineBolt, null, tint = Aqua)
                Text("  Consultar copia local de demostración", color = Color.White)
            }
        }
    }
}
