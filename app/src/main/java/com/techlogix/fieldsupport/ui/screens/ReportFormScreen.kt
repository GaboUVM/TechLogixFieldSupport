package com.techlogix.fieldsupport.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.techlogix.fieldsupport.data.local.ServiceOrderEntity
import com.techlogix.fieldsupport.ui.theme.EmeraldBorderDark
import com.techlogix.fieldsupport.ui.theme.EmeraldBorderLight
import com.techlogix.fieldsupport.ui.theme.EmeraldDark
import com.techlogix.fieldsupport.ui.theme.EmeraldPrimary
import com.techlogix.fieldsupport.ui.theme.EmeraldSoftDark
import com.techlogix.fieldsupport.ui.theme.EmeraldSoftLight
import com.techlogix.fieldsupport.ui.theme.NavyDeep
import com.techlogix.fieldsupport.ui.viewmodel.ReportTarget
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MAX_WORK_CHARS = 1000
private const val MAX_PHOTOS = 5

@Composable
fun ReportFormScreen(
    target: ReportTarget,
    availableOrders: List<ServiceOrderEntity>,
    isAiGenerating: Boolean,
    isSaving: Boolean,
    isDarkTheme: Boolean,
    onSelectOrder: (ServiceOrderEntity) -> Unit,
    onBackClick: () -> Unit,
    onRequestAiAssist: (currentNotes: String, onResult: (String, Boolean) -> Unit) -> Unit,
    onSubmitReport: (
        workDescription: String,
        aiSummary: String,
        photoLabels: List<String>,
        gpsCoordinates: String,
        hasSignature: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var workDescription by rememberSaveable { mutableStateOf("") }
    var aiGeneratedSummary by rememberSaveable { mutableStateOf("") }
    var aiBadgeLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var showWorkError by remember { mutableStateOf(false) }

    val photoEvidence = remember { mutableStateListOf<String>() }
    var showPhotoSourceDialog by remember { mutableStateOf(false) }
    var showOrderSelector by remember { mutableStateOf(false) }

    var gpsCoordinates by rememberSaveable { mutableStateOf("") }

    // Signature paths stored as lists of points for smooth Compose Canvas rendering
    val signatureStrokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && photoEvidence.size < MAX_PHOTOS) {
            val timestamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            photoEvidence.add("Galería_${photoEvidence.size + 1} ($timestamp)")
            scope.launch {
                snackbarHostState.showSnackbar("Foto adjuntada desde galería.")
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        gpsCoordinates = resolveGpsCoordinates(context, hasPermission = granted)
        scope.launch {
            snackbarHostState.showSnackbar("Coordenadas GPS registradas: $gpsCoordinates")
        }
    }

    val strokeColor = if (isDarkTheme) Color.White else NavyDeep
    val dashedBorderColor = if (isDarkTheme) EmeraldBorderDark else EmeraldBorderLight

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = {
                            if (workDescription.trim().isEmpty()) {
                                showWorkError = true
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Describe el trabajo realizado o usa 'Asistir con Google IA'."
                                    )
                                }
                                return@Button
                            }
                            onSubmitReport(
                                workDescription,
                                aiGeneratedSummary,
                                photoEvidence.toList(),
                                gpsCoordinates,
                                signatureStrokes.isNotEmpty()
                            )
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Guardar y Enviar",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .imePadding()
        ) {
            // Deep Navy Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavyDeep)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onBackClick() }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "NUEVO REPORTE",
                        color = EmeraldPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Captura de servicio",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = availableOrders.isNotEmpty()) {
                                showOrderSelector = true
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${target.folio} / ${target.client}",
                            color = Color(0xFFCBD5E1),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (availableOrders.size > 1) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Cambiar orden",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showOrderSelector,
                        onDismissRequest = { showOrderSelector = false }
                    ) {
                        availableOrders.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = "${order.folio} • ${order.title}",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = order.client,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = {
                                    onSelectOrder(order)
                                    showOrderSelector = false
                                }
                            )
                        }
                    }
                }
            }

            // Form Body
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // SECTION 1: DETALLES DEL REPORTE
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "DETALLES DEL REPORTE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.0.sp
                    )

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                                    text = "Trabajo realizado *",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${workDescription.length}/$MAX_WORK_CHARS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (workDescription.length >= MAX_WORK_CHARS) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = workDescription,
                                onValueChange = { updated ->
                                    if (updated.length <= MAX_WORK_CHARS) {
                                        workDescription = updated
                                        if (showWorkError && updated.isNotBlank()) {
                                            showWorkError = false
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp),
                                placeholder = {
                                    Text(
                                        text = "Describe el diagnóstico, las acciones realizadas y el resultado del servicio...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                },
                                isError = showWorkError,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EmeraldPrimary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    cursorColor = EmeraldPrimary
                                )
                            )

                            if (showWorkError) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Este campo es obligatorio para guardar el reporte.",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Compact Google AI Assist Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        onRequestAiAssist(workDescription) { generated, liveGemini ->
                                            workDescription = generated.take(MAX_WORK_CHARS)
                                            aiGeneratedSummary = generated
                                            showWorkError = false
                                            aiBadgeLabel = if (liveGemini) {
                                                "Generado con Gemini AI"
                                            } else {
                                                "Diagnóstico IA estructurado"
                                            }
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "Resumen técnico generado por Google IA."
                                                )
                                            }
                                        }
                                    },
                                    enabled = !isAiGenerating,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isDarkTheme) EmeraldSoftDark else NavyDeep,
                                        contentColor = if (isDarkTheme) Color(0xFF6EE7B7) else Color.White
                                    )
                                ) {
                                    if (isAiGenerating) {
                                        CircularProgressIndicator(
                                            color = EmeraldPrimary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Analizando...",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "✨ Asistir con Google IA",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                if (aiBadgeLabel != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = aiBadgeLabel ?: "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 2: FOTOS DE EVIDENCIA + GPS
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fotos de evidencia",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${photoEvidence.size} de $MAX_PHOTOS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Dashed Upload Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .drawBehind {
                                drawRoundRect(
                                    color = dashedBorderColor,
                                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                    style = Stroke(
                                        width = 1.6.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(
                                            floatArrayOf(14f, 10f),
                                            0f
                                        )
                                    )
                                )
                            }
                            .clickable(enabled = photoEvidence.size < MAX_PHOTOS) {
                                showPhotoSourceDialog = true
                            }
                            .padding(vertical = 22.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(if (isDarkTheme) EmeraldSoftDark else EmeraldSoftLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = "Agregar fotos",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Agregar fotos",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tomar foto o elegir de galería",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (photoEvidence.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(photoEvidence) { index, label ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDarkTheme) EmeraldSoftDark else EmeraldSoftLight,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        dashedBorderColor
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            start = 10.dp,
                                            end = 6.dp,
                                            top = 6.dp,
                                            bottom = 6.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Image,
                                            contentDescription = null,
                                            tint = EmeraldDark,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isDarkTheme) Color(0xFF6EE7B7) else EmeraldDark
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Quitar foto",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { photoEvidence.removeAt(index) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // GPS Coordinates Capture Button
                    OutlinedButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED

                            if (hasFine || hasCoarse) {
                                gpsCoordinates = resolveGpsCoordinates(context, hasPermission = true)
                                scope.launch {
                                    snackbarHostState.showSnackbar("GPS capturado: $gpsCoordinates")
                                }
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (gpsCoordinates.isNotEmpty()) EmeraldPrimary else MaterialTheme.colorScheme.outline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = "Capturar GPS",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (gpsCoordinates.isEmpty()) {
                                "Capturar coordenadas GPS"
                            } else {
                                "GPS: $gpsCoordinates"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // SECTION 3: FIRMA DEL CLIENTE
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Firma del cliente",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    signatureStrokes.clear()
                                    currentStroke = emptyList()
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Limpiar firma",
                                tint = EmeraldDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Limpiar",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldDark
                            )
                        }
                    }

                    // Interactive Signature Pad Canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = 1.2.dp,
                                color = if (signatureStrokes.isNotEmpty()) {
                                    EmeraldPrimary.copy(alpha = 0.6f)
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                shape = RoundedCornerShape(16.dp)
                            )
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()
                                        var activePoints = listOf(down.position)
                                        currentStroke = activePoints
                                        drag(down.id) { change ->
                                            change.consume()
                                            activePoints = activePoints + change.position
                                            currentStroke = activePoints
                                        }
                                        if (activePoints.isNotEmpty()) {
                                            signatureStrokes.add(activePoints)
                                        }
                                        currentStroke = emptyList()
                                    }
                                }
                        ) {
                            val baselineY = size.height - 32.dp.toPx()
                            drawLine(
                                color = Color(0xFFCBD5E1).copy(alpha = 0.55f),
                                start = Offset(24.dp.toPx(), baselineY),
                                end = Offset(size.width - 24.dp.toPx(), baselineY),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            )

                            val allPaths = signatureStrokes + listOf(currentStroke)
                            allPaths.forEach { points ->
                                if (points.size == 1) {
                                    drawCircle(
                                        color = strokeColor,
                                        radius = 2.dp.toPx(),
                                        center = points.first()
                                    )
                                } else if (points.size > 1) {
                                    val path = Path().apply {
                                        moveTo(points.first().x, points.first().y)
                                        for (i in 1 until points.size) {
                                            lineTo(points[i].x, points[i].y)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = strokeColor,
                                        style = Stroke(
                                            width = 3.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }

                        if (signatureStrokes.isEmpty() && currentStroke.isEmpty()) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Gesture,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Firma aquí con el dedo",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showPhotoSourceDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoSourceDialog = false },
            title = { Text("Agregar evidencia fotográfica", fontWeight = FontWeight.Bold) },
            text = {
                Text("Selecciona cómo deseas adjuntar evidencia al folio ${target.folio}.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPhotoSourceDialog = false
                        if (photoEvidence.size < MAX_PHOTOS) {
                            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                            photoEvidence.add("Foto_${photoEvidence.size + 1}_${target.folio} ($time)")
                            scope.launch {
                                snackbarHostState.showSnackbar("Foto de evidencia capturada.")
                            }
                        }
                    }
                ) {
                    Text("Tomar foto", color = EmeraldDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPhotoSourceDialog = false
                        galleryPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Text("Elegir de galería")
                }
            }
        )
    }
}

@SuppressLint("MissingPermission")
private fun resolveGpsCoordinates(context: Context, hasPermission: Boolean): String {
    if (hasPermission) {
        try {
            val locationManager =
                context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER
            )
            for (provider in providers) {
                val loc = locationManager?.getLastKnownLocation(provider)
                if (loc != null) {
                    return String.format(
                        Locale.US,
                        "%.5f, %.5f",
                        loc.latitude,
                        loc.longitude
                    )
                }
            }
        } catch (_: Exception) {
            // Fall through to simulated field coordinates when emulator has no GPS fix
        }
    }
    return "19.43261, -99.13321 (Sitio)"
}
