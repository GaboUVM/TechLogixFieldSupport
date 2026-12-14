package com.techlogix.fieldsupport.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techlogix.fieldsupport.data.local.ServiceOrderEntity
import com.techlogix.fieldsupport.ui.components.BottomNavTab
import com.techlogix.fieldsupport.ui.components.TechLogixBottomBar
import com.techlogix.fieldsupport.ui.theme.DangerRed
import com.techlogix.fieldsupport.ui.theme.EmeraldBorderDark
import com.techlogix.fieldsupport.ui.theme.EmeraldBorderLight
import com.techlogix.fieldsupport.ui.theme.EmeraldDark
import com.techlogix.fieldsupport.ui.theme.EmeraldPrimary
import com.techlogix.fieldsupport.ui.theme.EmeraldSoftDark
import com.techlogix.fieldsupport.ui.theme.EmeraldSoftLight
import com.techlogix.fieldsupport.ui.theme.NavyDeep
import com.techlogix.fieldsupport.ui.theme.PendingAmberBgDark
import com.techlogix.fieldsupport.ui.theme.PendingAmberBgLight
import com.techlogix.fieldsupport.ui.theme.PendingAmberTextDark
import com.techlogix.fieldsupport.ui.theme.PendingAmberTextLight

@Composable
fun HistoryScreen(
    completedOrders: List<ServiceOrderEntity>,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    statusMessage: String?,
    isDarkTheme: Boolean,
    onSyncNowClick: () -> Unit,
    onDeletePendingReport: (Long) -> Unit,
    onDismissStatusMessage: () -> Unit,
    onBottomNavClick: (BottomNavTab) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedReportDetail by remember { mutableStateOf<ServiceOrderEntity?>(null) }
    var pendingDeleteReport by remember { mutableStateOf<ServiceOrderEntity?>(null) }

    LaunchedEffect(statusMessage) {
        if (!statusMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusMessage)
            onDismissStatusMessage()
        }
    }

    val allSynced = pendingSyncCount == 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            TechLogixBottomBar(
                currentRoute = BottomNavTab.HISTORY.route,
                isDarkTheme = isDarkTheme,
                pendingSyncCount = pendingSyncCount,
                onNavigate = onBottomNavClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Deep Navy Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavyDeep)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Text(
                    text = "TU ACTIVIDAD",
                    color = EmeraldPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Historial de servicios",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tus reportes, siempre al día.",
                    color = Color(0xFFCBD5E1),
                    fontSize = 14.sp
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Status Card + Sync Button
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val cardBg = when {
                            allSynced && isDarkTheme -> EmeraldSoftDark
                            allSynced -> EmeraldSoftLight
                            isDarkTheme -> PendingAmberBgDark
                            else -> PendingAmberBgLight
                        }
                        val cardBorder = when {
                            allSynced && isDarkTheme -> EmeraldBorderDark
                            allSynced -> EmeraldBorderLight
                            else -> Color(0xFFF59E0B).copy(alpha = 0.45f)
                        }
                        val titleColor = when {
                            allSynced && isDarkTheme -> Color(0xFF6EE7B7)
                            allSynced -> EmeraldDark
                            isDarkTheme -> PendingAmberTextDark
                            else -> PendingAmberTextLight
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (allSynced) EmeraldPrimary.copy(alpha = 0.16f)
                                            else Color(0xFFF59E0B).copy(alpha = 0.18f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (allSynced) {
                                            Icons.Rounded.CheckCircle
                                        } else {
                                            Icons.Outlined.CloudOff
                                        },
                                        contentDescription = null,
                                        tint = if (allSynced) EmeraldPrimary else titleColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (allSynced) {
                                            "Todo está sincronizado"
                                        } else {
                                            "$pendingSyncCount pendiente(s) Offline"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (allSynced) {
                                            "${completedOrders.size} servicios respaldados en la nube"
                                        } else {
                                            "Almacenados localmente en Room SQLite. Presiona sincronizar."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = titleColor.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onSyncNowClick,
                            enabled = !isSyncing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.4.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Sincronizando con Firestore...",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Sincronizar Ahora",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Section Header
                item {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Servicios completados",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${completedOrders.size} registros",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Completed Service Cards
                items(completedOrders, key = { it.id }) { report ->
                    CompletedOrderCard(
                        report = report,
                        isDarkTheme = isDarkTheme,
                        onClick = { selectedReportDetail = report },
                        onDeleteClick = { pendingDeleteReport = report }
                    )
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }

    // Detail Dialog
    selectedReportDetail?.let { detail ->
        AlertDialog(
            onDismissRequest = { selectedReportDetail = null },
            title = {
                Text(
                    text = "${detail.folio} • ${detail.title}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Cliente: ${detail.client}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Fecha: ${detail.completedDateLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (detail.gpsCoordinates.isNotBlank()) {
                        Text(
                            text = "GPS: ${detail.gpsCoordinates}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldDark
                        )
                    }
                    Text(
                        text = "Evidencias: ${detail.photoCount} foto(s) • Firma: ${if (detail.hasSignature) "Capturada" else "Sin firma"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = detail.workDescription.ifBlank { "Servicio completado satisfactoriamente." },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedReportDetail = null }) {
                    Text("Cerrar", color = EmeraldDark, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    // Delete Confirmation Dialog (Local Pending Report)
    pendingDeleteReport?.let { toDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteReport = null },
            title = { Text("Eliminar reporte local", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "¿Deseas eliminar el reporte pendiente ${toDelete.folio} (${toDelete.title}) de la base local Room?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePendingReport(toDelete.id)
                        pendingDeleteReport = null
                    }
                ) {
                    Text("Eliminar", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteReport = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun CompletedOrderCard(
    report: ServiceOrderEntity,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val badgeBg = when {
        report.isSynced && isDarkTheme -> EmeraldSoftDark
        report.isSynced -> EmeraldSoftLight
        isDarkTheme -> PendingAmberBgDark
        else -> PendingAmberBgLight
    }
    val badgeText = when {
        report.isSynced && isDarkTheme -> Color(0xFF6EE7B7)
        report.isSynced -> EmeraldDark
        isDarkTheme -> PendingAmberTextDark
        else -> PendingAmberTextLight
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${report.folio} • ${report.completedDateLabel}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (report.isSynced) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Outlined.CloudOff
                            },
                            contentDescription = null,
                            tint = if (report.isSynced) EmeraldPrimary else badgeText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (report.isSynced) "Sincronizado" else "Pendiente",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = report.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Business,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = report.client,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Allow deleting pending offline local reports (CRUD Delete)
                if (!report.isSynced) {
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Eliminar reporte local pendiente",
                            tint = DangerRed
                        )
                    }
                }
            }
        }
    }
}
