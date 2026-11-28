package com.example.appticketescuela.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.appticketescuela.data.AppDatabase
import com.example.appticketescuela.data.Ticket
import com.example.appticketescuela.network.FeriadoChileDto
import com.example.appticketescuela.network.RetrofitClient
import com.example.appticketescuela.network.TicketBackend
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

// Paleta de colores principal de la pantalla
private val AzulOscuro = Color(0xFF0F172A)
private val AzulPrimario = Color(0xFF1D4ED8)
private val AzulClaro = Color(0xFF3B82F6)
private val FondoGris = Color(0xFFF8FAFC)
private val VerdeExito = Color(0xFF10B981)
private val AmarilloAlerta = Color(0xFFF59E0B)
private val RojoUrgente = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketScreen(
    esAdmin: Boolean = false,
    onCerrarSesion: () -> Unit = {}
) {
    // Herramientas base: contexto de Android, corrutinas y acceso a la base de datos local (Room)
    val contexto = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val dao = remember { AppDatabase.obtenerBaseDatos(contexto).ticketDao() }

    // Estados principales: lista de tickets guardados y datos del próximo feriado
    var listaTickets by remember { mutableStateOf<List<Ticket>>(emptyList()) }
    var proximoFeriado by remember { mutableStateOf<FeriadoChileDto?>(null) }
    var estadoFeriado by remember { mutableStateOf("Consultando feriados...") }

    // Función para refrescar la lista de tickets desde Room
    suspend fun recargarTickets() {
        listaTickets = dao.obtenerTodosLosTickets()
    }

    // Se ejecuta una sola vez al abrir la pantalla: carga los tickets y consulta la API de feriados
    LaunchedEffect(Unit) {
        recargarTickets()
        try {
            val resp = RetrofitClient.feriadosService.obtenerProximosFeriados()
            if (resp.isSuccessful && !resp.body().isNullOrEmpty()) {
                proximoFeriado = resp.body()!!.first()
            } else {
                estadoFeriado = "Sin feriados próximos disponibles"
            }
        } catch (e: Exception) {
            estadoFeriado = "Sin conexión a API de feriados"
        }
    }

    // Estados para filtros, ventana de detalle y formulario de nuevo ticket
    var filtroSeleccionado by remember { mutableStateOf("Todos") }
    var ticketPrevisualizado by remember { mutableStateOf<Ticket?>(null) }

    var mostrarModal by remember { mutableStateOf(false) }
    var titulo by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var prioridad by remember { mutableStateOf("Baja") }
    var rutaFoto by remember { mutableStateOf<String?>(null) }
    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }

    // Recibe el resultado cuando el usuario toma una foto con la cámara
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { exito ->
        if (exito && tempPhotoUri != null) {
            rutaFoto = tempPhotoUri.toString()
        }
    }

    // Crea un archivo temporal seguro y abre la cámara del teléfono
    fun abrirCamaraSegura() {
        try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val file = File(contexto.cacheDir, "IMG_$timeStamp.jpg")
            val uri = FileProvider.getUriForFile(
                contexto,
                "${contexto.packageName}.fileprovider",
                file
            )
            tempPhotoUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(contexto, "Error cámara: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // Pide permiso para usar la cámara si aún no está concedido
    val permisoCamaraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            abrirCamaraSegura()
        } else {
            Toast.makeText(contexto, "Debes aceptar el permiso de cámara", Toast.LENGTH_SHORT).show()
        }
    }

    // Contadores superiores (KPIs)
    val totalTickets = listaTickets.size
    val urgentesCount = listaTickets.count { it.prioridad == "Alta" && it.estado != "Resuelto" }
    val resueltosCount = listaTickets.count { it.estado == "Resuelto" }

    // Filtra los tickets según el chip seleccionado (Todos, Pendientes, Urgentes o Resueltos)
    val ticketsFiltrados = remember(listaTickets, filtroSeleccionado) {
        when (filtroSeleccionado) {
            "Pendientes" -> listaTickets.filter { it.estado != "Resuelto" }
            "Urgentes" -> listaTickets.filter { it.prioridad == "Alta" }
            "Resueltos" -> listaTickets.filter { it.estado == "Resuelto" }
            else -> listaTickets
        }
    }

    // Estructura general de la pantalla con botón flotante para reportar fallas
    Scaffold(
        containerColor = FondoGris,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { mostrarModal = true },
                containerColor = AzulPrimario,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.AddCircleOutline, contentDescription = null) },
                text = { Text("Reportar Falla", fontWeight = FontWeight.Bold) }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Encabezado azul superior con rol del usuario, botones de red, feriado y contadores
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(AzulOscuro, AzulPrimario)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "PANEL DE CONTROL",
                                    color = Color(0xFF93C5FD),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                // Etiqueta que muestra si entró como ADMIN o DOCENTE
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (esAdmin) VerdeExito.copy(alpha = 0.25f)
                                    else Color.White.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = if (esAdmin) "ADMIN" else "DOCENTE",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        color = if (esAdmin) Color(0xFF6EE7B7) else Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Mantenimiento Escolar",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Botones superiores derechos: descargar tickets (y sus fotos) de la nube y cerrar sesión
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalIconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        try {
                                            val resp = RetrofitClient.backendService.obtenerTickets()
                                            if (resp.isSuccessful && resp.body() != null) {
                                                val remotos = resp.body()!!
                                                val titulosLocales = listaTickets.map { it.titulo }.toSet()
                                                var nuevos = 0
                                                remotos.forEach { r ->
                                                    if (r.titulo !in titulosLocales) {
                                                        dao.insertarTicket(
                                                            Ticket(
                                                                titulo = r.titulo,
                                                                descripcion = r.descripcion,
                                                                prioridad = r.prioridad,
                                                                estado = r.estado,
                                                                rutaFoto = r.fotoUrl,
                                                                sincronizado = true
                                                            )
                                                        )
                                                        nuevos++
                                                    }
                                                }
                                                recargarTickets()
                                                Toast.makeText(
                                                    contexto,
                                                    "Sincronizado: ${remotos.size} en la nube ($nuevos nuevos)",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } else {
                                                Toast.makeText(contexto, "Error del servidor: ${resp.code()}", Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            Toast.makeText(contexto, "Sin conexión con servidor", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.18f),
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = "Descargar desde la nube")
                            }

                            FilledTonalButton(
                                onClick = onCerrarSesion,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = RojoUrgente.copy(alpha = 0.85f),
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "Cerrar sesión",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Salir", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Banner informativo con el próximo feriado nacional en Chile
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EventAvailable,
                                contentDescription = null,
                                tint = Color(0xFFFDE047),
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PRÓXIMO DÍA SIN CLASES (FERIADO CHILE)",
                                    color = Color(0xFFBFDBFE),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = proximoFeriado?.let { "${it.nombreLocal} • ${it.fecha}" } ?: estadoFeriado,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Fila de 3 tarjetas con los totales de tickets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TarjetaKPI(
                            titulo = "Total",
                            valor = totalTickets.toString(),
                            icono = Icons.Default.Assignment,
                            colorIcono = Color(0xFF93C5FD),
                            modifier = Modifier.weight(1f)
                        )
                        TarjetaKPI(
                            titulo = "Urgentes",
                            valor = urgentesCount.toString(),
                            icono = Icons.Default.WarningAmber,
                            colorIcono = RojoUrgente,
                            modifier = Modifier.weight(1f)
                        )
                        TarjetaKPI(
                            titulo = "Resueltos",
                            valor = resueltosCount.toString(),
                            icono = Icons.Default.CheckCircleOutline,
                            colorIcono = VerdeExito,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Barra horizontal de filtros rápidos
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Todos", "Pendientes", "Urgentes", "Resueltos").forEach { categoria ->
                    val seleccionado = filtroSeleccionado == categoria
                    FilterChip(
                        selected = seleccionado,
                        onClick = { filtroSeleccionado = categoria },
                        label = {
                            Text(
                                text = categoria,
                                fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AzulOscuro,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White,
                            labelColor = AzulOscuro
                        )
                    )
                }
            }

            // Si no hay tickets en la categoría actual muestra mensaje vacío; si hay, dibuja la lista
            if (ticketsFiltrados.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE2E8F0)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inbox,
                                contentDescription = null,
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Sin tickets en esta vista",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = AzulOscuro
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Presiona 'Reportar Falla' para registrar una nueva incidencia de mantenimiento.",
                            fontSize = 13.sp,
                            color = Color(0xFF64748B),
                            lineHeight = 18.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(ticketsFiltrados, key = { it.id }) { ticket ->
                        ItemTicketCard(
                            ticket = ticket,
                            esAdmin = esAdmin,
                            onPrevisualizar = { ticketPrevisualizado = ticket },
                            // Marca el ticket como resuelto en la base local
                            onMarcarResuelto = {
                                coroutineScope.launch {
                                    dao.actualizarTicket(ticket.copy(estado = "Resuelto"))
                                    recargarTickets()
                                }
                            },
                            // Devuelve un ticket resuelto a pendiente
                            onReabrirTicket = {
                                coroutineScope.launch {
                                    dao.actualizarTicket(ticket.copy(estado = "Pendiente"))
                                    recargarTickets()
                                    Toast.makeText(contexto, "Ticket devuelto a Pendientes", Toast.LENGTH_SHORT).show()
                                }
                            },
                            // Endereza la foto, la convierte a Base64 y envía el ticket completo al servidor (Render)
                            onSincronizarApi = {
                                coroutineScope.launch {
                                    try {
                                        val fotoBase64 = uriABase64(contexto, ticket.rutaFoto)
                                        val request = TicketBackend(
                                            titulo = ticket.titulo,
                                            descripcion = ticket.descripcion,
                                            prioridad = ticket.prioridad,
                                            estado = ticket.estado,
                                            fotoUrl = fotoBase64
                                        )
                                        val response = RetrofitClient.backendService.enviarTicket(request)
                                        if (response.isSuccessful) {
                                            dao.actualizarTicket(ticket.copy(sincronizado = true))
                                            recargarTickets()
                                            Toast.makeText(
                                                contexto,
                                                "Ticket respaldado en la nube",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            Toast.makeText(
                                                contexto,
                                                "Error servidor: ${response.code()}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            contexto,
                                            "Sin conexión con el servidor",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            // Elimina el ticket tanto en el servidor (si existe) como en la app
                            onEliminar = {
                                coroutineScope.launch {
                                    var borradoEnApi = false
                                    try {
                                        val respLista = RetrofitClient.backendService.obtenerTickets()
                                        val remoto = respLista.body()?.find { it.titulo == ticket.titulo }
                                        if (remoto?.id != null) {
                                            val respDel = RetrofitClient.backendService.eliminarTicket(remoto.id)
                                            borradoEnApi = respDel.isSuccessful
                                        }
                                    } catch (_: Exception) {
                                    }
                                    dao.eliminarTicket(ticket)
                                    recargarTickets()
                                    val msg = if (borradoEnApi) {
                                        "Eliminado en la app y en la nube"
                                    } else {
                                        "Eliminado en la app"
                                    }
                                    Toast.makeText(contexto, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
        }

        // Ventana emergente (Dialog) para ver el detalle completo y la foto de un ticket
        ticketPrevisualizado?.let { ticket ->
            AlertDialog(
                onDismissRequest = { ticketPrevisualizado = null },
                shape = RoundedCornerShape(24.dp),
                containerColor = Color.White,
                title = {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ticket #${ticket.id}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AzulPrimario
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (ticket.estado == "Resuelto") VerdeExito.copy(alpha = 0.15f)
                                else AmarilloAlerta.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = ticket.estado,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ticket.estado == "Resuelto") VerdeExito else AmarilloAlerta
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = ticket.titulo,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AzulOscuro
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Prioridad: ${ticket.prioridad}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when (ticket.prioridad) {
                                "Alta" -> RojoUrgente
                                "Media" -> AmarilloAlerta
                                else -> AzulClaro
                            }
                        )
                        Text(
                            text = "Descripción del problema:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF475569)
                        )
                        Text(
                            text = ticket.descripcion.ifBlank { "Sin descripción detallada." },
                            fontSize = 14.sp,
                            color = AzulOscuro,
                            lineHeight = 20.sp
                        )
                        if (!ticket.rutaFoto.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Evidencia fotográfica adjunta:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF475569)
                            )
                            AsyncImage(
                                model = obtenerModeloImagen(ticket.rutaFoto),
                                contentDescription = "Evidencia del ticket",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { ticketPrevisualizado = null },
                        colors = ButtonDefaults.buttonColors(containerColor = AzulPrimario)
                    ) {
                        Text("Cerrar Vista")
                    }
                }
            )
        }

        // Panel inferior deslizable (BottomSheet) para crear un nuevo reporte de falla
        if (mostrarModal) {
            ModalBottomSheet(
                onDismissRequest = { mostrarModal = false },
                containerColor = Color.White,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Nuevo Reporte de Falla",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AzulOscuro
                    )

                    OutlinedTextField(
                        value = titulo,
                        onValueChange = { titulo = it },
                        label = { Text("Título de la falla (Ej: Fuga de agua baño 2° piso)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = descripcion,
                        onValueChange = { descripcion = it },
                        label = { Text("Descripción detallada y sala/ubicación") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Nivel de Prioridad:", fontWeight = FontWeight.SemiBold, color = AzulOscuro)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Baja", "Media", "Alta").forEach { nivel ->
                            FilterChip(
                                selected = prioridad == nivel,
                                onClick = { prioridad = nivel },
                                label = { Text(nivel) }
                            )
                        }
                    }

                    // Botón para pedir permiso y abrir la cámara
                    OutlinedButton(
                        onClick = {
                            val tienePermiso = ContextCompat.checkSelfPermission(
                                contexto,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED

                            if (tienePermiso) {
                                abrirCamaraSegura()
                            } else {
                                permisoCamaraLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (rutaFoto == null) "Adjuntar Evidencia Fotográfica" else "Foto Capturada ✓")
                    }

                    // Vista previa de la foto tomada con opción para quitarla
                    if (!rutaFoto.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            AsyncImage(
                                model = obtenerModeloImagen(rutaFoto!!),
                                contentDescription = "Vista previa de la foto",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            FilledTonalIconButton(
                                onClick = { rutaFoto = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(32.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = Color.Black.copy(alpha = 0.6f),
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Quitar foto",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Botón final para guardar el ticket en la base de datos local
                    Button(
                        onClick = {
                            if (titulo.isNotBlank()) {
                                coroutineScope.launch {
                                    dao.insertarTicket(
                                        Ticket(
                                            titulo = titulo.trim(),
                                            descripcion = descripcion.trim(),
                                            prioridad = prioridad,
                                            estado = "Pendiente",
                                            rutaFoto = rutaFoto
                                        )
                                    )
                                    recargarTickets()
                                    titulo = ""
                                    descripcion = ""
                                    prioridad = "Baja"
                                    rutaFoto = null
                                    mostrarModal = false
                                }
                            } else {
                                Toast.makeText(contexto, "Ingresa un título para el ticket", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AzulPrimario)
                    ) {
                        Text("Guardar Ticket", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

// Componente reutilizable para cada cuadrito de contador superior (Total, Urgentes, Resueltos)
@Composable
private fun TarjetaKPI(
    titulo: String,
    valor: String,
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    colorIcono: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.12f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = titulo, color = Color(0xFFCBD5E1), fontSize = 12.sp)
                Icon(icono, contentDescription = null, tint = colorIcono, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = valor, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

// Tarjeta individual de cada ticket en la lista
@Composable
private fun ItemTicketCard(
    ticket: Ticket,
    esAdmin: Boolean,
    onPrevisualizar: () -> Unit,
    onMarcarResuelto: () -> Unit,
    onReabrirTicket: () -> Unit,
    onSincronizarApi: () -> Unit,
    onEliminar: () -> Unit
) {
    val colorPrioridad = when (ticket.prioridad) {
        "Alta" -> RojoUrgente
        "Media" -> AmarilloAlerta
        else -> AzulClaro
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPrevisualizar() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Fila superior: etiqueta de prioridad, estado resuelto y botones Ver / Eliminar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colorPrioridad.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Prioridad ${ticket.prioridad}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = colorPrioridad,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (ticket.estado == "Resuelto") {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = VerdeExito.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Resuelto ✓",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = VerdeExito,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onPrevisualizar,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ver", fontSize = 12.sp)
                    }
                    // El ícono de eliminar solo aparece si el usuario es Administrador
                    if (esAdmin) {
                        IconButton(onClick = onEliminar, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar", tint = Color(0xFF94A3B8))
                        }
                    }
                }
            }

            // Título y descripción breve del ticket
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = ticket.titulo,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = AzulOscuro
            )
            if (ticket.descripcion.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = ticket.descripcion,
                    fontSize = 13.sp,
                    color = Color(0xFF64748B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Miniatura de la foto si el ticket tiene imagen adjunta (local o descargada en Base64)
            if (!ticket.rutaFoto.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                AsyncImage(
                    model = obtenerModeloImagen(ticket.rutaFoto),
                    contentDescription = "Evidencia adjunta",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            // Fila inferior de acciones: Resolver/Reabrir (solo Admin) y Enviar a la Nube
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (esAdmin) {
                    if (ticket.estado != "Resuelto") {
                        OutlinedButton(
                            onClick = onMarcarResuelto,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Resolver", fontSize = 12.sp)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onReabrirTicket,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AmarilloAlerta)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reabrir", fontSize = 12.sp)
                        }
                    }
                }

                // Botón principal de respaldo en la nube (cambia texto e ícono si ya fue enviado)
                Button(
                    onClick = onSincronizarApi,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (ticket.sincronizado) VerdeExito else AzulPrimario
                    )
                ) {
                    Icon(
                        imageVector = if (ticket.sincronizado) Icons.Default.CloudDone else Icons.Default.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (ticket.sincronizado) "Respaldado ✓" else "Enviar a la Nube",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// Comprime una foto local, corrige su rotación (EXIF) y la convierte en texto Base64 para enviarla a la nube
private fun uriABase64(contexto: Context, ruta: String?): String? {
    if (ruta.isNullOrBlank()) return null
    if (ruta.startsWith("data:image")) return ruta
    return try {
        val uri = Uri.parse(ruta)

        // 1. Lee los grados de rotación guardados por la cámara del teléfono
        val grados = contexto.contentResolver.openInputStream(uri)?.use { exifStream ->
            val exif = ExifInterface(exifStream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f

        // 2. Decodifica la imagen original
        val inputStream = contexto.contentResolver.openInputStream(uri) ?: return null
        val bitmapOriginal = BitmapFactory.decodeStream(inputStream)
        inputStream.close()

        // 3. Si venía acostada, la gira a su orientación vertical correcta
        val bitmapEnderezado = if (grados != 0f) {
            val matrix = Matrix().apply { postRotate(grados) }
            Bitmap.createBitmap(bitmapOriginal, 0, 0, bitmapOriginal.width, bitmapOriginal.height, matrix, true)
        } else {
            bitmapOriginal
        }

        // 4. Redimensiona a máximo 500px de ancho manteniendo la proporción
        val anchoMax = 500
        val altoProporcional = (bitmapEnderezado.height * anchoMax) / bitmapEnderezado.width
        val bitmapChico = Bitmap.createScaledBitmap(bitmapEnderezado, anchoMax, altoProporcional, true)

        // 5. Comprime a JPEG y transforma a Base64
        val outputStream = ByteArrayOutputStream()
        bitmapChico.compress(Bitmap.CompressFormat.JPEG, 60, outputStream)
        val bytes = outputStream.toByteArray()
        "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    } catch (e: Exception) {
        null
    }
}

// Permite mostrar tanto rutas locales del teléfono como imágenes Base64 descargadas de Render
private fun obtenerModeloImagen(ruta: String): Any {
    return if (ruta.startsWith("data:image")) {
        val base64Puro = ruta.substringAfter("base64,")
        Base64.decode(base64Puro, Base64.DEFAULT)
    } else {
        Uri.parse(ruta)
    }
}