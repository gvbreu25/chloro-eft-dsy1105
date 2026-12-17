package cl.duoc.mascotas.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import cl.duoc.mascotas.data.*
import cl.duoc.mascotas.ui.theme.*

@Composable
fun Status(value: String) {
    val (tone, icon, label) =
        when (value) {
            "NORMAL" -> Triple(Color(0xFF006452), Icons.Default.CheckCircle, "Normal")
            "ADVERTENCIA" -> Triple(Color(0xFF874600), Icons.Default.Warning, "Advertencia")
            else -> Triple(Color(0xFFAC233D), Icons.Default.Error, "Crítico")
        }
    Surface(color = tone.copy(alpha = .10f), shape = RoundedCornerShape(10.dp)) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, Modifier.size(17.dp), tint = tone)
            Text("  $label", color = tone, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun Summary(
    user: Session,
    count: Int,
    alerts: Int,
    online: Boolean,
    weather: String,
    retry: () -> Unit,
    history: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .background(
                Brush.horizontalGradient(listOf(Ocean, Color(0xFF006263))),
                RoundedCornerShape(24.dp),
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "CLORO LIBRE   /   ${user.role}",
            color = Aqua,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
            fontSize = 12.sp,
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("$count", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 36.sp)
                Text("Controles", color = Color.White)
            }
            Column(Modifier.weight(1f).clickable(onClick = history)) {
                Text(
                    "$alerts",
                    color = if (alerts > 0) Color(0xFFFFD49A) else Aqua,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                )
                Text("Alertas abiertas", color = Color.White)
            }
        }
        HorizontalDivider(color = Color.White.copy(.23f))
        if (user.role != "LOCAL")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Melipilla  ·  Open-Meteo", color = Aqua, fontSize = 12.sp)
                    Text(weather, color = Color.White, fontSize = 14.sp)
                }
                IconButton(retry) {
                    Icon(Icons.Default.CloudSync, "Actualizar clima", tint = Color.White)
                }
            }
        Text(
            if (online) "Datos ficticios  ·  Sincronizado" else "Datos ficticios  ·  Copia local",
            color = Color.White,
            fontSize = 12.sp,
        )
    }
}

@Composable
fun PointCard(p: MonitoringPoint, m: Measurement?, open: () -> Unit) {
    Surface(
        onClick = open,
        enabled = m != null,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                p.farm.removeSuffix(" (demo)") + "  /  " + p.shed,
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 13.sp,
            )
            Text(p.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            if (m == null) Text("Aún sin controles", fontSize = 14.sp)
            else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${m.chlorine} mg/L",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Status(m.status)
                }
                Text(m.measuredAt, fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}
