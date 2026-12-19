package com.example.pizzeriaeft.repository

import com.example.pizzeriaeft.model.Cliente
import com.example.pizzeriaeft.model.EstadoPedido
import com.example.pizzeriaeft.model.EventoPedido
import com.example.pizzeriaeft.model.ItemPedido
import com.example.pizzeriaeft.model.ModalidadEntrega
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.model.Repartidor
import com.example.pizzeriaeft.model.TamanoPizza
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.model.TipoNotificacion
import com.example.pizzeriaeft.util.PizzeriaException
import com.example.pizzeriaeft.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/**
 * Criterios de ordenamiento avanzado para la vista de pedidos y seguimiento.
 */
enum class OrdenPedido(val etiqueta: String) {
    RECIENTES("Más recientes"),
    MAYOR_TOTAL("Mayor monto"),
    MENOR_TOTAL("Menor monto"),
    ESTADO_ACTIVO("Activos primero")
}

/**
 * Contrato de acceso a datos para gestión de [Pedido]s, seguimiento en tiempo real,
 * historial de eventos, coordinación de repartidores y filtros avanzados.
 */
interface PedidoRepository {
    val pedidos: StateFlow<List<Pedido>>

    fun obtenerTodos(): List<Pedido>
    fun buscarPorId(idOCodigo: String): Pedido?

    fun crearPedido(
        cliente: Cliente,
        items: List<ItemPedido>,
        modalidadEntrega: ModalidadEntrega,
        direccionEntrega: String,
        preferenciasEntrega: String,
        actor: String = "Personal PizzeriaApp"
    ): Pedido

    /** Actualiza dirección, modalidad o preferencias de un pedido aún activo. */
    fun actualizarDetalles(
        pedidoId: String,
        modalidadEntrega: ModalidadEntrega,
        direccionEntrega: String,
        preferenciasEntrega: String,
        actor: String = "Personal PizzeriaApp"
    ): Pedido

    /** Asigna un repartidor específico o automáticamente el más cercano disponible. */
    fun asignarRepartidor(
        pedidoId: String,
        repartidorId: String? = null,
        actor: String = "Coordinación Despacho"
    ): Pedido

    /** Avanza el pedido al siguiente estado válido de la máquina de estados. */
    fun avanzarEstado(pedidoId: String, actor: String = "Operaciones"): Pedido

    /** Cancela un pedido en estado temprano y libera repartidor si tenía asignado. */
    fun cancelarPedido(pedidoId: String, motivo: String = "Cancelado por solicitud", actor: String = "Operaciones"): Pedido

    /** Elimina definitivamente un pedido del sistema (CRUD completo). */
    fun eliminarPedido(pedidoId: String): Boolean

    /** Fusiona dos pedidos activos del mismo cliente usando la sobrecarga del operador `+`. */
    fun fusionarPedidos(pedidoId1: String, pedidoId2: String): Pedido

    /** Filtra y ordena pedidos combinando múltiples criterios simultáneos. */
    fun filtrarYOrdenar(
        consulta: String = "",
        estado: EstadoPedido? = null,
        modalidad: ModalidadEntrega? = null,
        clienteCorreo: String? = null,
        orden: OrdenPedido = OrdenPedido.RECIENTES
    ): List<Pedido>

    fun reiniciarDatosBase()
}

/**
 * Implementación reactiva local de [PedidoRepository].
 *
 * Incluye un callback desacoplado [onPedidosActualizados] que la capa `:app` conecta
 * en `PizzeriaApplication` para sincronizar automáticamente SQLite y `PedidosContentProvider`
 * sin introducir dependencias de Android dentro del módulo puro `:datos`.
 */
object PedidoRepositoryLocal : PedidoRepository {

    private val _pedidos = MutableStateFlow(crearSemillaPedidos())
    override val pedidos: StateFlow<List<Pedido>> = _pedidos.asStateFlow()

    /** Hook reactivo para sincronización con SQLite / ContentProvider en la capa Android. */
    @Volatile
    var onPedidosActualizados: ((List<Pedido>) -> Unit)? = null

    override fun obtenerTodos(): List<Pedido> = _pedidos.value

    override fun buscarPorId(idOCodigo: String): Pedido? {
        val limpio = idOCodigo.trim().removePrefix("#")
        return _pedidos.value.find {
            it.id.equals(limpio, ignoreCase = true) ||
                it.codigoCorto.equals(limpio, ignoreCase = true)
        }
    }

    override fun crearPedido(
        cliente: Cliente,
        items: List<ItemPedido>,
        modalidadEntrega: ModalidadEntrega,
        direccionEntrega: String,
        preferenciasEntrega: String,
        actor: String
    ): Pedido {
        if (items.isEmpty()) {
            throw PizzeriaException.ValidacionException("items", "Agrega al menos una pizza antes de confirmar el pedido.")
        }
        val direccionFinal = if (modalidadEntrega == ModalidadEntrega.RETIRO_HORNO) {
            "Retiro en Horno · Via Vesubio 14"
        } else {
            Validaciones.validarDireccion(direccionEntrega)?.let {
                throw PizzeriaException.ValidacionException("direccion", it)
            }
            direccionEntrega.trim()
        }
        Validaciones.validarObservaciones(preferenciasEntrega)?.let {
            throw PizzeriaException.ValidacionException("preferencias", it)
        }

        // Control de inventario antes de aceptar el pedido
        val ingredientesTotales = items.flatMap { it.ingredientesConsumidos() }
        CatalogoRepositoryLocal.verificarYDescontarStock(ingredientesTotales)

        val ahora = System.currentTimeMillis()
        val eventoInicial = EventoPedido(
            estado = EstadoPedido.EN_PREPARACION,
            descripcion = "Pedido ingresado (${items.sumOf { it.cantidad }} unidad/es · ${modalidadEntrega.etiqueta}).",
            actor = actor,
            timestampEpochMs = ahora
        )

        val nuevo = Pedido(
            cliente = cliente,
            items = items,
            modalidadEntrega = modalidadEntrega,
            direccionEntrega = direccionFinal,
            preferenciasEntrega = preferenciasEntrega.trim(),
            estado = EstadoPedido.EN_PREPARACION,
            repartidor = null,
            fecha = LocalDate.now(),
            creadoEpochMs = ahora,
            actualizadoEpochMs = ahora,
            historialEventos = listOf(eventoInicial)
        )

        actualizarLista(listOf(nuevo) + _pedidos.value)
        ClienteRepositoryLocal.incrementarHistorialPedidos(cliente.id)

        // Notificación automática de confirmación + evaluación de promoción por lealtad
        NotificacionRepositoryLocal.registrar(
            destinatarioCorreo = cliente.correo,
            titulo = "Pedido #${nuevo.codigoCorto} recibido",
            mensaje = "Hola ${cliente.nombre.substringBefore(" ")}, ya estamos horneando tu pedido (${nuevo.modalidadEntrega.etiqueta}).",
            tipo = TipoNotificacion.ESTADO_PEDIDO,
            codigoPedido = nuevo.codigoCorto
        )
        ClienteRepositoryLocal.buscarPorId(cliente.id)?.let { cliAct ->
            if (cliAct.pedidosRealizados % 2 == 0) {
                NotificacionRepositoryLocal.emitirPromocionAutomatica(cliAct)
            }
        }
        return nuevo
    }

    override fun actualizarDetalles(
        pedidoId: String,
        modalidadEntrega: ModalidadEntrega,
        direccionEntrega: String,
        preferenciasEntrega: String,
        actor: String
    ): Pedido {
        val actual = buscarPorId(pedidoId) ?: throw PizzeriaException.EntidadNoEncontradaException(
            entidad = "Pedido",
            mensaje = "No se encontró el pedido seleccionado."
        )
        if (!actual.estado.esActivo) {
            throw PizzeriaException.TransicionEstadoException(
                actual.estado.etiqueta,
                "No es posible modificar un pedido en estado ${actual.estado.etiqueta}."
            )
        }
        val dirFinal = if (modalidadEntrega == ModalidadEntrega.RETIRO_HORNO) {
            "Retiro en Horno · Via Vesubio 14"
        } else {
            Validaciones.validarDireccion(direccionEntrega)?.let {
                throw PizzeriaException.ValidacionException("direccion", it)
            }
            direccionEntrega.trim()
        }
        Validaciones.validarObservaciones(preferenciasEntrega)?.let {
            throw PizzeriaException.ValidacionException("preferencias", it)
        }

        val ahora = System.currentTimeMillis()
        val evento = EventoPedido(
            estado = actual.estado,
            descripcion = "Preferencias/entrega actualizadas (${modalidadEntrega.etiqueta} · $dirFinal).",
            actor = actor,
            timestampEpochMs = ahora
        )
        val actualizado = actual.copy(
            modalidadEntrega = modalidadEntrega,
            direccionEntrega = dirFinal,
            preferenciasEntrega = preferenciasEntrega.trim(),
            actualizadoEpochMs = ahora,
            historialEventos = actual.historialEventos + evento
        )
        reemplazarPedido(actualizado)
        return actualizado
    }

    override fun asignarRepartidor(
        pedidoId: String,
        repartidorId: String?,
        actor: String
    ): Pedido {
        val actual = buscarPorId(pedidoId) ?: throw PizzeriaException.EntidadNoEncontradaException(
            entidad = "Pedido",
            mensaje = "No se encontró el pedido para asignar repartidor."
        )
        if (!actual.estado.esActivo) {
            throw PizzeriaException.TransicionEstadoException(
                actual.estado.etiqueta,
                "Solo se puede asignar repartidor a pedidos activos."
            )
        }

        // Si tenía otro repartidor asignado previamente, lo liberamos sin sumar entrega
        actual.repartidor?.let { previo ->
            if (previo.id != repartidorId) {
                RepartidorRepositoryLocal.liberarRepartidor(previo.id, contarEntrega = false)
            }
        }

        val asignado: Repartidor = if (repartidorId != null) {
            RepartidorRepositoryLocal.asignarPorId(repartidorId)
        } else {
            RepartidorRepositoryLocal.asignarMasCercano()
                ?: throw PizzeriaException.LogisticaException(
                    "No hay repartidores disponibles en este momento. Libera o agrega uno en Logística."
                )
        }

        val ahora = System.currentTimeMillis()
        val evento = EventoPedido(
            estado = actual.estado,
            descripcion = "Repartidor asignado: ${asignado.nombre} (${asignado.vehiculo}, ${asignado.distanciaKm} km).",
            actor = actor,
            timestampEpochMs = ahora
        )
        val actualizado = actual.copy(
            repartidor = asignado,
            actualizadoEpochMs = ahora,
            historialEventos = actual.historialEventos + evento
        )
        reemplazarPedido(actualizado)
        return actualizado
    }

    override fun avanzarEstado(pedidoId: String, actor: String): Pedido {
        val actual = buscarPorId(pedidoId) ?: throw PizzeriaException.EntidadNoEncontradaException(
            entidad = "Pedido",
            mensaje = "No se encontró el pedido para actualizar su estado."
        )
        val siguiente = actual.estado.siguiente()
            ?: throw PizzeriaException.TransicionEstadoException(
                actual.estado.etiqueta,
                "El pedido #${actual.codigoCorto} ya se encuentra en estado final (${actual.estado.etiqueta})."
            )

        var repartidorActual = actual.repartidor
        if (siguiente == EstadoPedido.EN_CAMINO &&
            actual.modalidadEntrega == ModalidadEntrega.EXPRESS &&
            repartidorActual == null
        ) {
            repartidorActual = RepartidorRepositoryLocal.asignarMasCercano()
                ?: throw PizzeriaException.LogisticaException(
                    "No hay repartidores disponibles para despachar el pedido #${actual.codigoCorto}."
                )
        }

        if (siguiente == EstadoPedido.ENTREGADO && repartidorActual != null) {
            repartidorActual = RepartidorRepositoryLocal.liberarRepartidor(repartidorActual.id, contarEntrega = true)
                ?: repartidorActual
        }

        val ahora = System.currentTimeMillis()
        val detalleEvento = when (siguiente) {
            EstadoPedido.LISTO -> "Pizza recién salida del horno, lista para empaque y despacho."
            EstadoPedido.EN_CAMINO -> repartidorActual?.let {
                "En ruta con ${it.nombre} (${it.vehiculo}) hacia ${actual.direccionEntrega}."
            } ?: "Listo para retiro inmediato en mostrador."
            EstadoPedido.ENTREGADO -> "Entrega confirmada satisfactoriamente al cliente."
            else -> siguiente.descripcion
        }

        val actualizado = actual.copy(
            estado = siguiente,
            repartidor = repartidorActual,
            actualizadoEpochMs = ahora,
            historialEventos = actual.historialEventos + EventoPedido(
                estado = siguiente,
                descripcion = detalleEvento,
                actor = actor,
                timestampEpochMs = ahora
            )
        )
        reemplazarPedido(actualizado)

        // Notificación automática al cliente según estado
        val tipoNotif = if (siguiente == EstadoPedido.EN_CAMINO) {
            TipoNotificacion.RECORDATORIO_ENTREGA
        } else {
            TipoNotificacion.ESTADO_PEDIDO
        }
        val tituloNotif = when (siguiente) {
            EstadoPedido.LISTO -> "Pedido #${actualizado.codigoCorto} listo en horno"
            EstadoPedido.EN_CAMINO -> "¡Tu pedido #${actualizado.codigoCorto} va en camino!"
            EstadoPedido.ENTREGADO -> "Pedido #${actualizado.codigoCorto} entregado"
            else -> "Pedido #${actualizado.codigoCorto} actualizado"
        }
        NotificacionRepositoryLocal.registrar(
            destinatarioCorreo = actualizado.cliente.correo,
            titulo = tituloNotif,
            mensaje = detalleEvento,
            tipo = tipoNotif,
            codigoPedido = actualizado.codigoCorto
        )
        return actualizado
    }

    override fun cancelarPedido(pedidoId: String, motivo: String, actor: String): Pedido {
        val actual = buscarPorId(pedidoId) ?: throw PizzeriaException.EntidadNoEncontradaException(
            entidad = "Pedido",
            mensaje = "No se encontró el pedido a cancelar."
        )
        if (!actual.estado.puedeCancelar) {
            throw PizzeriaException.TransicionEstadoException(
                actual.estado.etiqueta,
                "Solo pueden cancelarse pedidos en preparación o listos (estado actual: ${actual.estado.etiqueta})."
            )
        }

        actual.repartidor?.let {
            RepartidorRepositoryLocal.liberarRepartidor(it.id, contarEntrega = false)
        }

        val ahora = System.currentTimeMillis()
        val cancelado = actual.copy(
            estado = EstadoPedido.CANCELADO,
            repartidor = null,
            actualizadoEpochMs = ahora,
            historialEventos = actual.historialEventos + EventoPedido(
                estado = EstadoPedido.CANCELADO,
                descripcion = motivo.ifBlank { "Pedido cancelado." },
                actor = actor,
                timestampEpochMs = ahora
            )
        )
        reemplazarPedido(cancelado)

        NotificacionRepositoryLocal.registrar(
            destinatarioCorreo = cancelado.cliente.correo,
            titulo = "Pedido #${cancelado.codigoCorto} cancelado",
            mensaje = motivo,
            tipo = TipoNotificacion.ESTADO_PEDIDO,
            codigoPedido = cancelado.codigoCorto
        )
        return cancelado
    }

    override fun eliminarPedido(pedidoId: String): Boolean {
        val actual = buscarPorId(pedidoId) ?: throw PizzeriaException.EntidadNoEncontradaException(
            entidad = "Pedido",
            mensaje = "No se encontró el pedido que intentas eliminar."
        )
        actual.repartidor?.let {
            RepartidorRepositoryLocal.liberarRepartidor(it.id, contarEntrega = false)
        }
        actualizarLista(_pedidos.value.filterNot { it.id == actual.id })
        return true
    }

    override fun fusionarPedidos(pedidoId1: String, pedidoId2: String): Pedido {
        val p1 = buscarPorId(pedidoId1) ?: throw PizzeriaException.EntidadNoEncontradaException(
            "Pedido",
            "No se encontró el primer pedido para fusionar."
        )
        val p2 = buscarPorId(pedidoId2) ?: throw PizzeriaException.EntidadNoEncontradaException(
            "Pedido",
            "No se encontró el segundo pedido para fusionar."
        )
        val combinado = try {
            p1 + p2
        } catch (e: IllegalArgumentException) {
            throw PizzeriaException.ValidacionException("fusion", e.message ?: "No se pudieron fusionar los pedidos.")
        }

        val restantes = _pedidos.value.filterNot { it.id == p1.id || it.id == p2.id }
        actualizarLista(listOf(combinado) + restantes)
        return combinado
    }

    override fun filtrarYOrdenar(
        consulta: String,
        estado: EstadoPedido?,
        modalidad: ModalidadEntrega?,
        clienteCorreo: String?,
        orden: OrdenPedido
    ): List<Pedido> {
        val texto = consulta.trim()
        val filtrados = _pedidos.value.filter { p ->
            val okEstado = estado == null || p.estado == estado
            val okMod = modalidad == null || p.modalidadEntrega == modalidad
            val okCorreo = clienteCorreo == null || p.cliente.correo.equals(clienteCorreo, ignoreCase = true)
            val okTexto = texto.isEmpty() ||
                p.codigoCorto.contains(texto, ignoreCase = true) ||
                p.cliente.nombre.contains(texto, ignoreCase = true) ||
                p.direccionEntrega.contains(texto, ignoreCase = true) ||
                (p.repartidor?.nombre?.contains(texto, ignoreCase = true) == true) ||
                p.items.any { it.pizza.nombre.contains(texto, ignoreCase = true) }
            okEstado && okMod && okCorreo && okTexto
        }

        return when (orden) {
            OrdenPedido.RECIENTES -> filtrados.sortedByDescending { it.creadoEpochMs }
            OrdenPedido.MAYOR_TOTAL -> filtrados.sortedByDescending { it.total }
            OrdenPedido.MENOR_TOTAL -> filtrados.sortedBy { it.total }
            OrdenPedido.ESTADO_ACTIVO -> filtrados.sortedWith(
                compareByDescending<Pedido> { it.estado.esActivo }
                    .thenBy { it.estado.etapa }
                    .thenByDescending { it.creadoEpochMs }
            )
        }
    }

    override fun reiniciarDatosBase() {
        actualizarLista(crearSemillaPedidos())
    }

    private fun reemplazarPedido(pedido: Pedido) {
        actualizarLista(_pedidos.value.map { if (it.id == pedido.id) pedido else it })
    }

    private fun actualizarLista(nueva: List<Pedido>) {
        _pedidos.value = nueva
        onPedidosActualizados?.invoke(nueva)
    }

    private fun crearSemillaPedidos(): List<Pedido> {
        val clientes = ClienteRepositoryLocal.obtenerTodos()
        val productos = CatalogoRepositoryLocal.obtenerTodos()
        val repartidores = RepartidorRepositoryLocal.obtenerTodos()
        if (clientes.size < 3 || productos.size < 4 || repartidores.size < 2) return emptyList()

        val ahora = System.currentTimeMillis()
        val cliCarolina = clientes[0]
        val cliValentina = clientes[1]
        val cliGonzalo = clientes[2]
        val repMaria = repartidores[1]
        val repCarlos = repartidores[0]

        val p1 = Pedido(
            id = "PIZ101",
            cliente = cliCarolina,
            items = listOf(
                ItemPedido(
                    pizza = productos[0],
                    tamano = TamanoPizza.MEDIANA,
                    masa = TipoMasaFavorita.MASA_MADRE,
                    ingredientesExtra = listOf("Albahaca Fresca"),
                    cantidad = 1
                ),
                ItemPedido(
                    pizza = productos[2],
                    tamano = TamanoPizza.FAMILIAR,
                    masa = TipoMasaFavorita.MASA_MADRE,
                    cantidad = 1
                )
            ),
            modalidadEntrega = ModalidadEntrega.EXPRESS,
            direccionEntrega = cliCarolina.direccion,
            preferenciasEntrega = "Dejar en conserjería si no contesto el timbre",
            estado = EstadoPedido.EN_PREPARACION,
            fecha = LocalDate.now(),
            creadoEpochMs = ahora - 1_500_000L,
            actualizadoEpochMs = ahora - 1_200_000L,
            historialEventos = listOf(
                EventoPedido(
                    estado = EstadoPedido.EN_PREPARACION,
                    descripcion = "Pedido ingresado en horno a leña 480°.",
                    actor = "Portal Cliente",
                    timestampEpochMs = ahora - 1_500_000L
                )
            )
        )

        val p2 = Pedido(
            id = "PIZ102",
            cliente = cliGonzalo,
            items = listOf(
                ItemPedido(
                    pizza = productos[4],
                    tamano = TamanoPizza.MEDIANA,
                    masa = TipoMasaFavorita.INTEGRAL_GRANO,
                    cantidad = 2
                )
            ),
            modalidadEntrega = ModalidadEntrega.RETIRO_HORNO,
            direccionEntrega = "Retiro en Horno · Via Vesubio 14",
            preferenciasEntrega = "Cortar en 8 porciones",
            estado = EstadoPedido.LISTO,
            fecha = LocalDate.now(),
            creadoEpochMs = ahora - 2_400_000L,
            actualizadoEpochMs = ahora - 900_000L,
            historialEventos = listOf(
                EventoPedido(
                    estado = EstadoPedido.EN_PREPARACION,
                    descripcion = "Pedido ingresado para retiro en sucursal.",
                    actor = "Caja Pizzería",
                    timestampEpochMs = ahora - 2_400_000L
                ),
                EventoPedido(
                    estado = EstadoPedido.LISTO,
                    descripcion = "Recién salido del horno, listo para retiro.",
                    actor = "Marco Rossi · Maestro Pizzero",
                    timestampEpochMs = ahora - 900_000L
                )
            )
        )

        val p3 = Pedido(
            id = "PIZ103",
            cliente = cliValentina,
            items = listOf(
                ItemPedido(
                    pizza = productos[1],
                    tamano = TamanoPizza.FAMILIAR,
                    masa = TipoMasaFavorita.BORDE_ALVEOLAR,
                    ingredientesExtra = listOf("Extra Mozzarella"),
                    cantidad = 1
                )
            ),
            modalidadEntrega = ModalidadEntrega.EXPRESS,
            direccionEntrega = cliValentina.direccion,
            preferenciasEntrega = "Llamar al llegar al portón",
            estado = EstadoPedido.EN_CAMINO,
            repartidor = repMaria,
            fecha = LocalDate.now(),
            creadoEpochMs = ahora - 3_200_000L,
            actualizadoEpochMs = ahora - 600_000L,
            historialEventos = listOf(
                EventoPedido(
                    estado = EstadoPedido.EN_PREPARACION,
                    descripcion = "Pedido ingresado con masa borde alveolar.",
                    actor = "Portal Cliente",
                    timestampEpochMs = ahora - 3_200_000L
                ),
                EventoPedido(
                    estado = EstadoPedido.LISTO,
                    descripcion = "Empacado en caja térmica.",
                    actor = "Marco Rossi · Maestro Pizzero",
                    timestampEpochMs = ahora - 1_600_000L
                ),
                EventoPedido(
                    estado = EstadoPedido.EN_CAMINO,
                    descripcion = "En ruta con María López (Moto eléctrica).",
                    actor = "Coordinación Despacho",
                    timestampEpochMs = ahora - 600_000L
                )
            )
        )

        val p4 = Pedido(
            id = "PIZ100",
            cliente = cliCarolina,
            items = listOf(
                ItemPedido(
                    pizza = productos[5],
                    tamano = TamanoPizza.MEDIANA,
                    masa = TipoMasaFavorita.MASA_MADRE,
                    cantidad = 1
                )
            ),
            modalidadEntrega = ModalidadEntrega.EXPRESS,
            direccionEntrega = cliCarolina.direccion,
            preferenciasEntrega = "Sin picante extra",
            estado = EstadoPedido.ENTREGADO,
            repartidor = repCarlos,
            fecha = LocalDate.now().minusDays(1),
            creadoEpochMs = ahora - 86_400_000L,
            actualizadoEpochMs = ahora - 84_000_000L,
            historialEventos = listOf(
                EventoPedido(
                    estado = EstadoPedido.EN_PREPARACION,
                    descripcion = "Combo familiar ingresado.",
                    actor = "Portal Cliente",
                    timestampEpochMs = ahora - 86_400_000L
                ),
                EventoPedido(
                    estado = EstadoPedido.EN_CAMINO,
                    descripcion = "Despachado con Carlos Silva.",
                    actor = "Coordinación Despacho",
                    timestampEpochMs = ahora - 85_000_000L
                ),
                EventoPedido(
                    estado = EstadoPedido.ENTREGADO,
                    descripcion = "Entregado puntualmente en 22 minutos.",
                    actor = "Carlos Silva",
                    timestampEpochMs = ahora - 84_000_000L
                )
            )
        )

        return listOf(p1, p2, p3, p4)
    }
}
