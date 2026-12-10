package cl.duocuc.pagoflex.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duocuc.pagoflex.app.R
import cl.duocuc.pagoflex.app.model.*
import cl.duocuc.pagoflex.app.ui.components.*
import cl.duocuc.pagoflex.app.ui.theme.*
import cl.duocuc.pagoflex.app.viewmodel.ResumenCobranza
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaInicioAdministrador(
    admin: Usuario,
    foto: ImageBitmap?,
    menu: @Composable () -> Unit,
    pestana: Int,
    tituloPestana: String,
    reportes: List<Reporte>,
    compromisos: List<Compromiso>,
    resumen: ResumenCobranza,
    pagosRecientes: List<Pago>,
    pagosNuevos: Set<Long>,
    avisoPago: Pago?,
    sePuedeAnular: (Compromiso) -> Boolean,
    onAnular: suspend (Compromiso, motivo: String?, comentario: String) -> String?,
    onVerReporte: (Long) -> Unit,
    onRegistrar: () -> Unit,
    onCambiarPestana: (Int) -> Unit,
    onCerrarAviso: () -> Unit,
    onActualizar: suspend () -> Unit,
    error: String?,
    onReintentar: () -> Unit
) {
    val saludo = "Hola, ${admin.nombre.substringBefore(' ')} · Administrador"
    var actualizando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Scaffold(
        topBar = { BarraSuperior(admin.nombre, saludo, tituloPestana, foto, menu) },
        bottomBar = { BarraAdministrador(pestana, reportes.count { it.estado == EstadoReporte.ABIERTO }, onCambiarPestana) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            AvisoSinConexion(error, onReintentar)
            AvisoPagoNuevo(avisoPago, onVer = { onCerrarAviso(); onCambiarPestana(2) }, onCerrar = onCerrarAviso)
            PullToRefreshBox(
                isRefreshing = actualizando,
                onRefresh = {
                    scope.launch {
                        actualizando = true
                        onActualizar()
                        actualizando = false
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                Crossfade(targetState = pestana, label = "seccionAdministrador") { seccion ->
                    when (seccion) {
                        0 -> ListaReportes(reportes, onVerReporte)
                        1 -> ListaCompromisos(compromisos, sePuedeAnular, onAnular, onRegistrar)
                        else -> PanelResumen(resumen, pagosRecientes, pagosNuevos)
                    }
                }
            }
        }
    }
}

@Composable
private fun BarraAdministrador(pestana: Int, abiertos: Int, onElegir: (Int) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        NavigationBarItem(
            selected = pestana == 0, onClick = { onElegir(0) },
            icon = {
                BadgedBox(badge = { if (abiertos > 0) Badge { Text(abiertos.toString()) } }) { Icono(R.drawable.ic_reportes) }
            },
            label = { Text("Reportes") }
        )
        NavigationBarItem(
            selected = pestana == 1, onClick = { onElegir(1) },
            icon = { Icono(R.drawable.ic_compromisos) }, label = { Text("Compromisos") }
        )
        NavigationBarItem(
            selected = pestana == 2, onClick = { onElegir(2) },
            icon = { Icono(R.drawable.ic_resumen) }, label = { Text("Cobranza") }
        )
    }
}

@Composable
private fun AvisoPagoNuevo(pago: Pago?, onVer: () -> Unit, onCerrar: () -> Unit) {
    var ultimo by remember { mutableStateOf<Pago?>(null) }
    LaunchedEffect(pago) {
        if (pago != null) {
            ultimo = pago
            delay(8000)
            onCerrar()
        }
    }
    AnimatedVisibility(visible = pago != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        ultimo?.let { p ->
            Row(
                Modifier.padding(horizontal = Medidas.espacioMedio, vertical = 6.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp)).background(Pagado).clickable(onClick = onVer)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icono(R.drawable.ic_check, tint = Color.White)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("¡Nuevo pago recibido!", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${p.pagador} pagó ${ReglasDeNegocio.monto(p.total)} a ${p.empresa}",
                        color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.bodySmall
                    )
                }
                Box(Modifier.clip(CircleShape).clickable(onClick = onCerrar).padding(4.dp)) {
                    Icono(R.drawable.ic_cerrar, "Cerrar aviso", tamano = 20.dp, tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun colorDe(estado: EstadoCompromiso): Color = when (estado) {
    EstadoCompromiso.PAGADO -> Pagado
    EstadoCompromiso.PENDIENTE -> MaterialTheme.colorScheme.primary
    EstadoCompromiso.VENCIDO -> Vencido
    EstadoCompromiso.EN_REVISION -> Gris
    EstadoCompromiso.ANULADO -> LineaSuave
}

@Composable
private fun colorDe(reporte: Reporte): Color = when {
    reporte.atrasado -> Vencido
    reporte.estado == EstadoReporte.ABIERTO -> MaterialTheme.colorScheme.primary
    reporte.estado == EstadoReporte.EN_GESTION -> Gris
    else -> Pagado
}

@Composable
private fun RowScope.Kpi(titulo: String, valor: Int, color: Color) {
    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(valor.toString(), fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = color)
        Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun ListaReportes(reportes: List<Reporte>, onVerReporte: (Long) -> Unit) {
    var filtro by rememberSaveable { mutableStateOf<String?>(null) }
    val lista = remember(reportes, filtro) { reportes.filter { filtro == null || it.estado.name == filtro }.sortedByDescending { it.atrasado } }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.padding(horizontal = Medidas.espacioMedio, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Kpi("Abiertos", reportes.count { it.estado == EstadoReporte.ABIERTO }, MaterialTheme.colorScheme.primary)
                Kpi("En gestión", reportes.count { it.estado == EstadoReporte.EN_GESTION }, Gris)
                Kpi("Atrasados", reportes.count { it.atrasado }, MaterialTheme.colorScheme.error)
            }
            FiltroChips("Todos", EstadoReporte.entries.map { it.name to it.texto }, filtro) { filtro = it }
            TextoAyuda("\"Atrasado\" = más de 2 días hábiles en estado Abierto.")
        }
        if (lista.isEmpty()) item { ListaVacia("No hay reportes con este filtro.") }
        itemsIndexed(lista, key = { _, r -> r.id }) { i, r ->
            FilaTarjeta(
                "${r.numero} · ${r.nombreUsuario}",
                listOf("${r.empresa} · ${r.folio}", "${r.motivo} · ${ReglasDeNegocio.fechaHora(r.fecha)}", "Responsable: ${r.nombreAdmin ?: "sin asignar"}"),
                primera = i == 0, ultima = i == lista.lastIndex, onClick = { onVerReporte(r.id) }, colorLateral = colorDe(r)
            ) {
                EtiquetaReporte(r.estado)
                if (r.atrasado) Etiqueta("Atrasado ${ReglasDeNegocio.diasHabilesDesde(r.fecha)} días", MaterialTheme.colorScheme.error)
            }
        }
        item { Spacer(Modifier.height(Medidas.espacioMedio)) }
    }
}

private fun coincide(c: Compromiso, buscado: String): Boolean {
    val q = buscado.trim()
    val rut = ReglasDeNegocio.limpiarRut(q)
    return q.isEmpty() || c.nombreUsuario.contains(q, ignoreCase = true) || c.folio.contains(q, ignoreCase = true) ||
        (rut.any { it.isDigit() } && ReglasDeNegocio.limpiarRut(c.rutUsuario).contains(rut))
}

@Composable
private fun ListaCompromisos(
    compromisos: List<Compromiso>,
    sePuedeAnular: (Compromiso) -> Boolean,
    onAnular: suspend (Compromiso, String?, String) -> String?,
    onRegistrar: () -> Unit
) {
    var filtro by rememberSaveable { mutableStateOf<String?>(null) }
    var buscado by rememberSaveable { mutableStateOf("") }
    var porAnular by remember { mutableStateOf<Compromiso?>(null) }
    var anulado by remember { mutableStateOf<String?>(null) }
    val lista = remember(compromisos, filtro, buscado) { compromisos.filter { (filtro == null || it.estado.name == filtro) && coincide(it, buscado) } }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            CampoBusqueda(buscado, { buscado = it }, "Buscar por RUT, nombre o folio")
            FiltroChips("Todos", EstadoCompromiso.entries.map { it.name to it.texto }, filtro) { filtro = it }
            Row(Modifier.fillMaxWidth().padding(start = Medidas.espacioMedio, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (buscado.isBlank()) "${lista.size} compromisos" else "${lista.size} resultado${if (lista.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onRegistrar) { Text("+ Registrar compromiso", fontWeight = FontWeight.SemiBold) }
            }
        }
        if (lista.isEmpty()) {
            item {
                ListaVacia(if (buscado.isBlank()) "No hay compromisos con este filtro." else "Sin resultados para \"${buscado.trim()}\". Revisa el RUT, nombre o folio.")
            }
        }
        itemsIndexed(lista, key = { _, c -> c.id }) { i, c ->
            FilaTarjeta(
                c.nombreUsuario,
                listOf("RUT ${ReglasDeNegocio.formatearRut(c.rutUsuario)} · ${c.folio}",
                    "${c.empresa} · ${c.concepto}" + (c.cuota?.let { " · cuota $it" } ?: ""), "Vence ${ReglasDeNegocio.fecha(c.vencimiento)}"),
                ReglasDeNegocio.iniciales(c.nombreUsuario), ReglasDeNegocio.monto(c.total), buscado, primera = i == 0, ultima = i == lista.lastIndex,
                colorLateral = colorDe(c.estado)
            ) {
                TextoEstado(c.estado)
                if (sePuedeAnular(c)) {
                    Text(
                        "Anular", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f))
                            .clickable { porAnular = c }.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
        item { Spacer(Modifier.height(Medidas.espacioMedio)) }
    }

    porAnular?.let { c ->
        DialogoMotivo(
            "¿Seguro que quieres anular ${c.folio}?", MOTIVOS_ANULACION, "Sí, anular", { motivo, comentario -> onAnular(c, motivo, comentario) },
            onExito = { porAnular = null; anulado = c.folio }, onCancelar = { porAnular = null }, peligro = true
        ) {
            Text("${c.nombreUsuario} · ${c.empresa} · ${ReglasDeNegocio.monto(c.total)}")
            Text("Esta acción no se puede deshacer. Elige el motivo:", style = MaterialTheme.typography.bodySmall)
        }
    }
    anulado?.let { DialogoAviso("Compromiso anulado", "El compromiso $it quedó anulado. La persona lo verá como \"Anulado\".") { anulado = null } }
}

@Composable
private fun PanelResumen(r: ResumenCobranza, recientes: List<Pago>, nuevos: Set<Long>) {
    val tasa by animateFloatAsState(((r.tasa ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f), label = "tasa")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TarjetaDestacada(Modifier.padding(start = Medidas.espacioMedio, end = Medidas.espacioMedio, top = Medidas.espacioChico)) {
            Text("Tasa de cobranza del mes", color = Color.White.copy(alpha = 0.9f))
            Text(r.tasa?.let { ReglasDeNegocio.porcentaje(it) } ?: "—", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
            LinearProgressIndicator(
                progress = { tasa },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.3f)
            )
            Text("Recaudado (con recargos): ${ReglasDeNegocio.monto(r.recaudado)}", color = Color.White, fontWeight = FontWeight.SemiBold)
        }
        Tarjeta(Modifier.padding(horizontal = Medidas.espacioMedio)) {
            Text("Compromisos del mes por estado", fontWeight = FontWeight.SemiBold)
            val maximo = maxOf(1, r.pagados, r.pendientes, r.vencidos, r.enRevision, r.anulados)
            BarraEstado("Pagados", r.pagados, maximo, Pagado)
            BarraEstado("Pendientes", r.pendientes, maximo, MaterialTheme.colorScheme.primary)
            BarraEstado("Vencidos", r.vencidos, maximo, Vencido)
            BarraEstado("En revisión", r.enRevision, maximo, Gris)
            BarraEstado("Anulados", r.anulados, maximo, Gris.copy(alpha = 0.45f))
            TextoAyuda("Tasa = pagados ÷ compromisos que vencen este mes (sin anulados) × 100.", Modifier.padding(top = 10.dp))
        }
        Row(Modifier.padding(horizontal = Medidas.espacioMedio).padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Pagos recibidos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            PuntoEnVivo()
        }
        Column {
            if (recientes.isEmpty()) ListaVacia("Aún no hay pagos.")
            recientes.forEachIndexed { i, p ->
                FilaTarjeta(
                    p.pagador,
                    listOf("${p.empresa} · ${p.concepto}", "${ReglasDeNegocio.fechaHora(p.fechaHora)} · ${p.canal}"),
                    ReglasDeNegocio.iniciales(p.pagador), ReglasDeNegocio.monto(p.total),
                    primera = i == 0, ultima = i == recientes.lastIndex, colorLateral = if (p.id in nuevos) Pagado else null
                ) {
                    if (p.id in nuevos) Etiqueta("Nuevo", Pagado)
                }
            }
        }
        Spacer(Modifier.height(Medidas.espacioMedio))
    }
}

@Composable
private fun BarraEstado(nombre: String, cantidad: Int, maximo: Int, color: Color) {
    val fraccion by animateFloatAsState(cantidad.toFloat() / maximo, label = "barra$nombre")
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(nombre, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(92.dp))
        Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(LineaSuave)) {
            if (cantidad > 0) {
                Box(Modifier.fillMaxWidth(fraccion).fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(color))
            }
        }
        Text(cantidad.toString(), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.width(36.dp))
    }
}

@Composable
private fun PuntoEnVivo() {
    val transicion = rememberInfiniteTransition(label = "enVivo")
    val alfa by transicion.animateFloat(1f, 0.3f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "alfa")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(Pagado.copy(alpha = alfa)))
        Text("En vivo", style = MaterialTheme.typography.labelMedium, color = Pagado, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
fun PantallaRegistrarCompromiso(
    empresas: List<Empresa>,
    onRegistrar: suspend (rut: String, idEmpresa: Long?, concepto: String, monto: String, fecha: String,
                          cuota: String, total: String, nombre: String, correo: String, telefono: String) -> Map<String, String>,
    onRegistrado: () -> Unit,
    onVolver: () -> Unit
) {
    var rut by rememberSaveable { mutableStateOf("") }
    var empresa by remember { mutableStateOf<Empresa?>(null) }
    var abrirEmpresas by remember { mutableStateOf(false) }
    var concepto by rememberSaveable { mutableStateOf("") }
    var monto by rememberSaveable { mutableStateOf("") }
    var fecha by rememberSaveable { mutableStateOf("") }
    var cuota by rememberSaveable { mutableStateOf("") }
    var total by rememberSaveable { mutableStateOf("") }
    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var personaNueva by rememberSaveable { mutableStateOf(false) }
    var errores by remember { mutableStateOf(mapOf<String, String>()) }
    var registrado by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (registrado) DialogoAviso("Compromiso registrado con éxito", "Quedó como Pendiente y la persona ya lo ve en su app.", "Aceptar", onRegistrado)

    Scaffold(topBar = { BarraTitulo("Registrar compromiso", onVolver) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(Medidas.espacioMedio)) {
            CampoRut(rut, { rut = it; personaNueva = false }, "RUT de la persona", errores["rut"])
            if (personaNueva) {
                Tarjeta(Modifier.padding(bottom = Medidas.espacioChico)) {
                    Text("Persona nueva: completa sus datos", fontWeight = FontWeight.SemiBold)
                    TextoError(errores["persona"])
                    CampoTexto(nombre, { nombre = it.filterNot { c -> c.isDigit() } }, "Nombre completo", error = errores["nombre"], icono = R.drawable.ic_perfil)
                    CampoTexto(correo, { correo = it }, "Correo", error = errores["correo"], tipoTeclado = KeyboardType.Email, icono = R.drawable.ic_correo)
                    CampoTexto(telefono, { telefono = it }, "Teléfono", error = errores["telefono"], tipoTeclado = KeyboardType.Phone, icono = R.drawable.ic_telefono)
                }
            }
            Box(Modifier.padding(bottom = Medidas.espacioChico)) {
                OutlinedButton(onClick = { abrirEmpresas = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(Medidas.alturaBoton)) {
                    Text(empresa?.let { "${it.nombre} (recargo ${ReglasDeNegocio.monto(it.recargo)})" } ?: "Elegir empresa")
                }
                DropdownMenu(expanded = abrirEmpresas, onDismissRequest = { abrirEmpresas = false }) {
                    empresas.forEach { e -> DropdownMenuItem(text = { Text(e.nombre) }, onClick = { empresa = e; abrirEmpresas = false }) }
                }
            }
            TextoError(errores["empresa"])
            CampoTexto(concepto, { concepto = it }, "Concepto", error = errores["concepto"], icono = R.drawable.ic_compromisos)
            CampoTexto(monto, { monto = it }, "Monto en pesos", error = errores["monto"], tipoTeclado = KeyboardType.Number, icono = R.drawable.ic_pagar)
            CampoTexto(fecha, { fecha = it }, "Vencimiento (DD-MM-AAAA)", error = errores["fecha"], icono = R.drawable.ic_calendario)
            Row(horizontalArrangement = Arrangement.spacedBy(Medidas.espacioChico)) {
                CampoTexto(cuota, { cuota = it }, "N° cuota", Modifier.weight(1f), errores["cuota"], KeyboardType.Number, icono = R.drawable.ic_numero)
                CampoTexto(total, { total = it }, "Total cuotas", Modifier.weight(1f), tipoTeclado = KeyboardType.Number, icono = R.drawable.ic_numero)
            }
            TextoAyuda("Las cuotas son opcionales. El compromiso se crea como Pendiente.", Modifier)
            TextoError(errores["general"])
            Spacer(Modifier.height(Medidas.espacioMedio))
            BotonPrincipal("Registrar") {
                scope.launch {
                    errores = onRegistrar(rut, empresa?.id, concepto, monto, fecha, cuota, total, nombre, correo, telefono)
                    if (errores.isEmpty()) registrado = true
                    if (listOf("persona", "nombre", "correo", "telefono").any { it in errores }) personaNueva = true
                }
            }
        }
    }
}

@Composable
fun PantallaGestionarReporte(
    idAdmin: Long,
    r: Reporte,
    compromiso: Compromiso?,
    onTomar: suspend () -> Boolean,
    onResolver: suspend (respuesta: String, anular: Boolean, motivo: String?) -> String?,
    onVolver: () -> Unit
) {
    var respuesta by rememberSaveable { mutableStateOf("") }
    var anular by rememberSaveable { mutableStateOf(false) }
    var motivo by remember { mutableStateOf<String?>(null) }
    var comentarioAnulacion by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmarResolver by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<Pair<String, String>?>(null) }
    val scope = rememberCoroutineScope()
    val yaAnulado = compromiso?.estado == EstadoCompromiso.ANULADO
    val efecto = when {
        yaAnulado -> "El compromiso ya fue anulado por la empresa."
        anular -> "El compromiso quedará Anulado."
        else -> "El compromiso vuelve a quedar por pagar (Pendiente o Vencido según su fecha)."
    }

    if (confirmarResolver) {
        DialogoConfirmar("¿Resolver el reporte?", "La persona verá tu respuesta. $efecto", "Sí, resolver", onSi = {
            confirmarResolver = false
            scope.launch {
                val motivoFinal = if (motivo == "Otro") "Otro: ${comentarioAnulacion.trim()}" else motivo
                error = onResolver(respuesta, anular, motivoFinal)
                if (error == null) aviso = "Reporte resuelto" to "La persona ya puede ver tu respuesta en \"Mis reportes\"."
            }
        }, onNo = { confirmarResolver = false })
    }
    aviso?.let { (titulo, mensaje) -> DialogoAviso(titulo, mensaje) { aviso = null } }

    Scaffold(topBar = { BarraTitulo("Reporte ${r.numero}", onVolver) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = Medidas.espacioMedio),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Tarjeta {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(r.nombreUsuario, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    EtiquetaReporte(r.estado)
                }
                FilaDato("Fecha", ReglasDeNegocio.fechaHora(r.fecha))
                FilaDato("Motivo", r.motivo)
                r.comentario?.let { Text("“$it”", modifier = Modifier.padding(top = 4.dp)) }
            }
            compromiso?.let { c ->
                Tarjeta {
                    Text("Compromiso", fontWeight = FontWeight.SemiBold)
                    FilaDato("Folio", c.folio)
                    FilaDato("Empresa", c.empresa)
                    FilaDato("Concepto", c.concepto + (c.cuota?.let { " · $it" } ?: ""))
                    FilaDato("Vencimiento", ReglasDeNegocio.fecha(c.vencimiento))
                    FilaDato("Monto", ReglasDeNegocio.monto(c.monto))
                    FilaDato("Estado", c.estado.texto)
                }
            }
            when (r.estado) {
                EstadoReporte.ABIERTO -> BotonPrincipal("Tomar reporte") {
                    scope.launch {
                        aviso = if (onTomar()) "Reporte tomado" to "Quedaste como responsable. Ahora escribe la respuesta para la persona."
                                else "No se pudo tomar" to "Otro administrador ya tomó este reporte."
                    }
                }
                EstadoReporte.EN_GESTION -> if (r.idAdmin != idAdmin) Tarjeta {
                    Text("Responsable: ${r.nombreAdmin ?: "—"}", fontWeight = FontWeight.SemiBold)
                    TextoAyuda("Este reporte lo está gestionando otro administrador. Solo esa persona puede responderlo y resolverlo.", Modifier)
                } else Tarjeta {
                    Text("Responsable: ${r.nombreAdmin ?: "—"}", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 4.dp))
                    CampoTexto(respuesta, { respuesta = it; error = null }, "Respuesta para la persona", unaLinea = false, icono = R.drawable.ic_reportes)
                    if (!yaAnulado) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = anular, onCheckedChange = { anular = it })
                            Text("Anular el compromiso (coordinado con la empresa)")
                        }
                        if (anular) OpcionesRadio(MOTIVOS_ANULACION, motivo) { motivo = it }
                        if (anular && motivo == "Otro") {
                            CampoTexto(comentarioAnulacion, { comentarioAnulacion = it; error = null }, "Comentario de la anulación (obligatorio)", unaLinea = false, icono = R.drawable.ic_reportes)
                        }
                    }
                    TextoAyuda(efecto, Modifier)
                    TextoError(error)
                    Spacer(Modifier.height(Medidas.espacioChico))
                    BotonPrincipal("Resolver") {
                        error = when {
                            respuesta.isBlank() -> "Escribe una respuesta para la persona"
                            anular && motivo == null -> "Elige el motivo de la anulación"
                            anular && motivo == "Otro" && comentarioAnulacion.isBlank() -> "El comentario es obligatorio si eliges \"Otro\""
                            else -> null
                        }
                        if (error == null) confirmarResolver = true
                    }
                }
                EstadoReporte.RESUELTO -> Tarjeta {
                    FilaDato("Resuelto por", r.nombreAdmin ?: "—")
                    r.fechaResolucion?.let { FilaDato("Fecha de resolución", ReglasDeNegocio.fechaHora(it)) }
                    HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Respuesta", fontWeight = FontWeight.SemiBold)
                    Text(r.respuesta ?: "—")
                }
            }
            Spacer(Modifier.height(Medidas.espacioMedio))
        }
    }
}
