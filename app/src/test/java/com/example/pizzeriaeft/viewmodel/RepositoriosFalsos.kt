package com.example.pizzeriaeft.viewmodel

import com.example.pizzeriaeft.di.AppContainer
import com.example.pizzeriaeft.model.CategoriaCliente
import com.example.pizzeriaeft.model.CategoriaPizza
import com.example.pizzeriaeft.model.Cliente
import com.example.pizzeriaeft.model.CuentaUsuario
import com.example.pizzeriaeft.model.EstadoPedido
import com.example.pizzeriaeft.model.EstadoRepartidor
import com.example.pizzeriaeft.model.EventoPedido
import com.example.pizzeriaeft.model.ImagenPizzaKey
import com.example.pizzeriaeft.model.InsumoInventario
import com.example.pizzeriaeft.model.ItemPedido
import com.example.pizzeriaeft.model.ModalidadEntrega
import com.example.pizzeriaeft.model.NotificacionApp
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.model.PizzaProducto
import com.example.pizzeriaeft.model.PizzaPromocional
import com.example.pizzeriaeft.model.Repartidor
import com.example.pizzeriaeft.model.RolUsuario
import com.example.pizzeriaeft.model.SesionActiva
import com.example.pizzeriaeft.model.SolicitudRecuperacion
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.model.TipoNotificacion
import com.example.pizzeriaeft.model.esPromocionable
import com.example.pizzeriaeft.repository.AuthRepository
import com.example.pizzeriaeft.repository.CatalogoRepository
import com.example.pizzeriaeft.repository.ClienteRepository
import com.example.pizzeriaeft.repository.NotificacionRepository
import com.example.pizzeriaeft.repository.OrdenCatalogo
import com.example.pizzeriaeft.repository.OrdenCliente
import com.example.pizzeriaeft.repository.OrdenPedido
import com.example.pizzeriaeft.repository.PedidoRepository
import com.example.pizzeriaeft.repository.RepartidorRepository
import com.example.pizzeriaeft.util.PizzeriaException
import com.example.pizzeriaeft.util.Seguridad
import com.example.pizzeriaeft.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.util.UUID

/**
 * Repositorio falso de [ClienteRepository] aislado en memoria para pruebas unitarias (DIP).
 */
class FakeClienteRepository(iniciales: List<Cliente> = clientesSemilla()) : ClienteRepository {
    private val _clientes = MutableStateFlow(iniciales)
    override val clientes: StateFlow<List<Cliente>> = _clientes.asStateFlow()

    override fun obtenerTodos(): List<Cliente> = _clientes.value
    override fun buscarPorId(id: String): Cliente? = _clientes.value.find { it.id == id }
    override fun buscarPorCorreo(correo: String): Cliente? =
        _clientes.value.find { it.correo.equals(correo.trim(), ignoreCase = true) }

    override fun crear(
        nombre: String,
        telefono: String,
        correo: String,
        direccion: String,
        preferenciasCompra: String,
        masaFavorita: TipoMasaFavorita,
        categoria: CategoriaCliente
    ): Cliente {
        Validaciones.validarNombre(nombre)?.let { throw PizzeriaException.ValidacionException("nombre", it) }
        Validaciones.validarTelefono(telefono)?.let { throw PizzeriaException.ValidacionException("telefono", it) }
        Validaciones.validarCorreo(correo)?.let { throw PizzeriaException.ValidacionException("correo", it) }
        Validaciones.validarDireccion(direccion)?.let { throw PizzeriaException.ValidacionException("direccion", it) }
        if (buscarPorCorreo(correo) != null) {
            throw PizzeriaException.EntidadDuplicadaException("Cliente", "Ya existe un cliente con el correo $correo.")
        }
        val nuevo = Cliente(
            id = "cli-${UUID.randomUUID().toString().take(6)}",
            nombre = nombre.trim(),
            telefono = telefono.trim(),
            correo = correo.trim().lowercase(),
            direccion = direccion.trim(),
            preferenciasCompra = preferenciasCompra.ifBlank { "Sin preferencias especiales" },
            masaFavorita = masaFavorita,
            categoria = categoria
        )
        _clientes.value = listOf(nuevo) + _clientes.value
        return nuevo
    }

    override fun actualizar(
        id: String,
        nombre: String,
        telefono: String,
        correo: String,
        direccion: String,
        preferenciasCompra: String,
        masaFavorita: TipoMasaFavorita,
        categoria: CategoriaCliente
    ): Cliente {
        val existente = buscarPorId(id)
            ?: throw PizzeriaException.EntidadNoEncontradaException("Cliente", "Cliente no encontrado.")
        val actualizado = existente.copy(
            nombre = nombre.trim(),
            telefono = telefono.trim(),
            correo = correo.trim().lowercase(),
            direccion = direccion.trim(),
            preferenciasCompra = preferenciasCompra.trim(),
            masaFavorita = masaFavorita,
            categoria = categoria
        )
        _clientes.value = _clientes.value.map { if (it.id == id) actualizado else it }
        return actualizado
    }

    override fun eliminar(id: String): Boolean {
        val existe = buscarPorId(id) != null
        if (!existe) throw PizzeriaException.EntidadNoEncontradaException("Cliente", "No existe el cliente.")
        _clientes.value = _clientes.value.filterNot { it.id == id }
        return true
    }

    override fun incrementarHistorialPedidos(clienteId: String): Cliente? {
        val cli = buscarPorId(clienteId) ?: return null
        val act = cli.copy(pedidosRealizados = cli.pedidosRealizados + 1)
        _clientes.value = _clientes.value.map { if (it.id == clienteId) act else it }
        return act
    }

    override fun filtrarYOrdenar(consulta: String, categoria: CategoriaCliente?, orden: OrdenCliente): List<Cliente> {
        val q = consulta.trim().lowercase()
        val filtrados = _clientes.value.filter { cli ->
            (categoria == null || cli.categoria == categoria) &&
                (q.isEmpty() || cli.nombre.lowercase().contains(q) || cli.correo.lowercase().contains(q))
        }
        return when (orden) {
            OrdenCliente.NOMBRE_ASC -> filtrados.sortedBy { it.nombre.lowercase() }
            OrdenCliente.RECIENTES -> filtrados.sortedByDescending { it.fechaRegistroEpochMs }
            OrdenCliente.MAS_PEDIDOS -> filtrados.sortedByDescending { it.pedidosRealizados }
        }
    }

    override fun reiniciarDatosBase() {
        _clientes.value = clientesSemilla()
    }

    companion object {
        fun clientesSemilla(): List<Cliente> = listOf(
            Cliente(
                id = "cli-1",
                nombre = "Carolina Delgado",
                telefono = "+56 9 8123 4567",
                correo = "carolina@pizzeria.cl",
                direccion = "Av. Providencia 1240, Depto 402",
                categoria = CategoriaCliente.VIP,
                pedidosRealizados = 8,
                fechaRegistroEpochMs = 2_000L
            ),
            Cliente(
                id = "cli-2",
                nombre = "Gonzalo Méndez",
                telefono = "+56 9 7234 5678",
                correo = "gonzalo@pizzeria.cl",
                direccion = "Av. Irarrázaval 2890",
                categoria = CategoriaCliente.FRECUENTE,
                pedidosRealizados = 3,
                fechaRegistroEpochMs = 1_000L
            )
        )
    }
}

/**
 * Repositorio falso de [CatalogoRepository] aislado en memoria para pruebas unitarias.
 */
class FakeCatalogoRepository : CatalogoRepository {
    private var nextId = 10
    private val _productos = MutableStateFlow<List<PizzaProducto>>(
        listOf(
            PizzaPromocional(
                id = 1,
                nombre = "Margherita Verace",
                subtitulo = "Clásica napolitana",
                descripcion = "San Marzano y Fior di Latte",
                precioBase = 11990,
                ingredientes = listOf("Masa Madre", "Mozzarella", "Albahaca Fresca"),
                categoria = CategoriaPizza.ROJAS,
                imagenKey = ImagenPizzaKey.MARGHERITA
            ),
            PizzaProducto(
                id = 2,
                nombre = "Quattro Formaggi",
                subtitulo = "Selección blanca",
                descripcion = "Cuatro quesos artesanales",
                precioBase = 13990,
                ingredientes = listOf("Masa Madre", "Mozzarella"),
                categoria = CategoriaPizza.BIANCHE,
                imagenKey = ImagenPizzaKey.QUATTRO_FORMAGGI
            )
        )
    )
    override val productos: StateFlow<List<PizzaProducto>> = _productos.asStateFlow()

    private val _inventario = MutableStateFlow(
        listOf(
            InsumoInventario("Masa Madre", cantidad = 20, minimoAlerta = 5),
            InsumoInventario("Mozzarella", cantidad = 4, minimoAlerta = 6),
            InsumoInventario("Albahaca Fresca", cantidad = 15, minimoAlerta = 4),
            InsumoInventario("Pepperoni", cantidad = 12, minimoAlerta = 4)
        )
    )
    override val inventario: StateFlow<List<InsumoInventario>> = _inventario.asStateFlow()

    override fun obtenerTodos(): List<PizzaProducto> = _productos.value
    override fun buscarPorId(id: Int): PizzaProducto? = _productos.value.find { it.id == id }

    override fun crearProducto(
        nombre: String,
        subtitulo: String,
        descripcion: String,
        precioBase: Int,
        ingredientes: List<String>,
        categoria: CategoriaPizza,
        imagenKey: ImagenPizzaKey,
        insignia: String,
        descuentoEspecialPorcentaje: Int
    ): PizzaProducto {
        Validaciones.validarNombre(nombre)?.let { throw PizzeriaException.ValidacionException("nombre", it) }
        val nuevoId = nextId++
        val prod = PizzaProducto(
            id = nuevoId,
            nombre = nombre.trim(),
            subtitulo = subtitulo.trim(),
            descripcion = descripcion.trim(),
            precioBase = precioBase,
            ingredientes = ingredientes,
            categoria = categoria,
            imagenKey = imagenKey,
            insignia = insignia,
            descuentoEspecialPorcentaje = descuentoEspecialPorcentaje
        )
        _productos.value = listOf(prod) + _productos.value
        return prod
    }

    override fun actualizarProducto(
        id: Int,
        nombre: String,
        subtitulo: String,
        descripcion: String,
        precioBase: Int,
        ingredientes: List<String>,
        categoria: CategoriaPizza,
        imagenKey: ImagenPizzaKey,
        insignia: String,
        disponible: Boolean,
        descuentoEspecialPorcentaje: Int
    ): PizzaProducto {
        if (buscarPorId(id) == null) throw PizzeriaException.EntidadNoEncontradaException("Pizza", "No encontrada.")
        val act = PizzaProducto(
            id = id,
            nombre = nombre.trim(),
            subtitulo = subtitulo.trim(),
            descripcion = descripcion.trim(),
            precioBase = precioBase,
            ingredientes = ingredientes,
            categoria = categoria,
            imagenKey = imagenKey,
            insignia = insignia,
            disponible = disponible,
            descuentoEspecialPorcentaje = descuentoEspecialPorcentaje
        )
        _productos.value = _productos.value.map { if (it.id == id) act else it }
        return act
    }

    override fun eliminarProducto(id: Int): Boolean {
        if (buscarPorId(id) == null) throw PizzeriaException.EntidadNoEncontradaException("Pizza", "No encontrada.")
        _productos.value = _productos.value.filterNot { it.id == id }
        return true
    }

    override fun filtrarYOrdenar(
        consulta: String,
        categoria: CategoriaPizza?,
        soloPromocionables: Boolean,
        orden: OrdenCatalogo
    ): List<PizzaProducto> {
        val q = consulta.trim().lowercase()
        val filtrados = _productos.value.filter { p ->
            (categoria == null || p.categoria == categoria) &&
                (!soloPromocionables || p.esPromocionable()) &&
                (q.isEmpty() || p.nombre.lowercase().contains(q))
        }
        return when (orden) {
            OrdenCatalogo.DESTACADAS -> filtrados
            OrdenCatalogo.PRECIO_ASC -> filtrados.sortedBy { it.precioBase }
            OrdenCatalogo.PRECIO_DESC -> filtrados.sortedByDescending { it.precioBase }
            OrdenCatalogo.NOMBRE_ASC -> filtrados.sortedBy { it.nombre.lowercase() }
        }
    }

    override fun verificarYDescontarStock(ingredientesRequeridos: List<String>) {
        val mapa = _inventario.value.associateBy { it.nombre.lowercase() }.toMutableMap()
        val conteo = ingredientesRequeridos.groupingBy { it.lowercase() }.eachCount()
        conteo.forEach { (clave, req) ->
            val insumo = mapa[clave]
            if (insumo != null) {
                if (insumo.cantidad < req) {
                    throw PizzeriaException.StockInsuficienteException(
                        mapOf(insumo.nombre to (req - insumo.cantidad)),
                        "Stock insuficiente de ${insumo.nombre}."
                    )
                }
                mapa[clave] = insumo.copy(cantidad = insumo.cantidad - req)
            }
        }
        _inventario.value = _inventario.value.map { mapa[it.nombre.lowercase()] ?: it }
    }

    override fun reponerInsumo(nombreInsumo: String, cantidad: Int): InsumoInventario {
        if (cantidad <= 0) throw PizzeriaException.ValidacionException("cantidad", "La cantidad debe ser positiva.")
        val actual = _inventario.value.find { it.nombre.equals(nombreInsumo, ignoreCase = true) }
        val actualizado = if (actual != null) {
            actual.copy(cantidad = actual.cantidad + cantidad)
        } else {
            InsumoInventario(nombreInsumo, cantidad = cantidad, minimoAlerta = 5)
        }
        _inventario.value = if (actual != null) {
            _inventario.value.map { if (it.nombre.equals(nombreInsumo, ignoreCase = true)) actualizado else it }
        } else {
            _inventario.value + actualizado
        }
        return actualizado
    }

    override fun reiniciarDatosBase() = Unit
}

/**
 * Repositorio falso de [RepartidorRepository] aislado en memoria para pruebas unitarias.
 */
class FakeRepartidorRepository : RepartidorRepository {
    private val _repartidores = MutableStateFlow(
        listOf(
            Repartidor("rep-1", "Diego Rojas", "+56 9 5555 1111", "Providencia", 1.2, "Moto eléctrica", EstadoRepartidor.DISPONIBLE, 14),
            Repartidor("rep-2", "Sofía Castro", "+56 9 5555 2222", "Ñuñoa", 3.4, "Bicicleta", EstadoRepartidor.DISPONIBLE, 9)
        )
    )
    override val repartidores: StateFlow<List<Repartidor>> = _repartidores.asStateFlow()

    override fun obtenerTodos(): List<Repartidor> = _repartidores.value
    override fun buscarPorId(id: String): Repartidor? = _repartidores.value.find { it.id == id }

    override fun crear(nombre: String, telefono: String, zona: String, distanciaKm: Double, vehiculo: String): Repartidor {
        Validaciones.validarNombre(nombre)?.let { throw PizzeriaException.ValidacionException("nombre", it) }
        val nuevo = Repartidor("rep-${UUID.randomUUID().toString().take(5)}", nombre.trim(), telefono.trim(), zona.trim(), distanciaKm, vehiculo.trim())
        _repartidores.value = listOf(nuevo) + _repartidores.value
        return nuevo
    }

    override fun actualizar(id: String, nombre: String, telefono: String, zona: String, distanciaKm: Double, vehiculo: String, estado: EstadoRepartidor): Repartidor {
        val base = buscarPorId(id) ?: throw PizzeriaException.EntidadNoEncontradaException("Repartidor", "No encontrado.")
        val act = base.copy(nombre = nombre, telefono = telefono, zona = zona, distanciaKm = distanciaKm, vehiculo = vehiculo, estado = estado)
        _repartidores.value = _repartidores.value.map { if (it.id == id) act else it }
        return act
    }

    override fun cambiarEstado(id: String, nuevoEstado: EstadoRepartidor): Repartidor {
        val base = buscarPorId(id) ?: throw PizzeriaException.EntidadNoEncontradaException("Repartidor", "No encontrado.")
        val act = base.copy(estado = nuevoEstado)
        _repartidores.value = _repartidores.value.map { if (it.id == id) act else it }
        return act
    }

    override fun eliminar(id: String): Boolean {
        if (buscarPorId(id) == null) throw PizzeriaException.EntidadNoEncontradaException("Repartidor", "No encontrado.")
        _repartidores.value = _repartidores.value.filterNot { it.id == id }
        return true
    }

    override fun asignarMasCercano(): Repartidor? {
        val masCercano = _repartidores.value.filter { it.disponible }.minByOrNull { it.distanciaKm } ?: return null
        return cambiarEstado(masCercano.id, EstadoRepartidor.EN_RUTA)
    }

    override fun asignarPorId(id: String): Repartidor = cambiarEstado(id, EstadoRepartidor.EN_RUTA)

    override fun liberarRepartidor(id: String, contarEntrega: Boolean): Repartidor? {
        val base = buscarPorId(id) ?: return null
        val act = base.copy(
            estado = EstadoRepartidor.DISPONIBLE,
            entregasCompletadas = base.entregasCompletadas + if (contarEntrega) 1 else 0
        )
        _repartidores.value = _repartidores.value.map { if (it.id == id) act else it }
        return act
    }

    override fun reiniciarDatosBase() = Unit
}

/**
 * Repositorio falso de [NotificacionRepository] aislado en memoria para pruebas unitarias.
 */
class FakeNotificacionRepository(private val emitirPromo: Boolean = true) : NotificacionRepository {
    private val _notificaciones = MutableStateFlow<List<NotificacionApp>>(emptyList())
    override val notificaciones: StateFlow<List<NotificacionApp>> = _notificaciones.asStateFlow()

    override fun registrar(destinatarioCorreo: String?, titulo: String, mensaje: String, tipo: TipoNotificacion, codigoPedido: String?): NotificacionApp {
        val n = NotificacionApp(destinatarioCorreo = destinatarioCorreo, titulo = titulo, mensaje = mensaje, tipo = tipo, codigoPedido = codigoPedido)
        _notificaciones.value = listOf(n) + _notificaciones.value
        return n
    }

    override fun marcarLeida(id: String) {
        _notificaciones.value = _notificaciones.value.map { if (it.id == id) it.copy(leida = true) else it }
    }

    override fun marcarTodasLeidas(correo: String?) {
        _notificaciones.value = _notificaciones.value.map { it.copy(leida = true) }
    }

    override fun eliminar(id: String) {
        _notificaciones.value = _notificaciones.value.filterNot { it.id == id }
    }

    override fun emitirPromocionAutomatica(cliente: Cliente?, fecha: LocalDate): NotificacionApp? {
        if (!emitirPromo) return null
        return registrar(
            destinatarioCorreo = cliente?.correo,
            titulo = "Promoción Napoli Brava 15% DCTO",
            mensaje = "Descuento automático de temporada en todas las pizzas a la leña.",
            tipo = TipoNotificacion.PROMOCION
        )
    }

    override fun obtenerParaUsuario(correo: String?, esPersonal: Boolean): List<NotificacionApp> = _notificaciones.value
    override fun reiniciarDatosBase() { _notificaciones.value = emptyList() }
}

/**
 * Repositorio falso de [AuthRepository] aislado en memoria para pruebas unitarias.
 */
class FakeAuthRepository : AuthRepository {
    private val _cuentas = MutableStateFlow(
        listOf(
            CuentaUsuario(
                id = "usr-admin",
                nombre = "Carolina Admin",
                correo = "admin@pizzeria.cl",
                telefono = "+56 9 1111 2222",
                hashContrasenia = Seguridad.hashContrasenia("Admin1234"),
                rol = RolUsuario.PERSONAL
            )
        )
    )
    override val cuentas: StateFlow<List<CuentaUsuario>> = _cuentas.asStateFlow()

    private val _sesionActiva = MutableStateFlow<SesionActiva?>(null)
    override val sesionActiva: StateFlow<SesionActiva?> = _sesionActiva.asStateFlow()

    private val otps = mutableMapOf<String, SolicitudRecuperacion>()

    override fun iniciarSesion(correo: String, contrasenia: String): CuentaUsuario {
        Validaciones.validarCorreo(correo)?.let { throw PizzeriaException.ValidacionException("correo", it) }
        val cuenta = _cuentas.value.find { it.correo.equals(correo.trim(), ignoreCase = true) }
            ?: throw PizzeriaException.AutenticacionException("Credenciales inválidas.")
        if (cuenta.estaBloqueada()) {
            throw PizzeriaException.AutenticacionException("Cuenta bloqueada temporalmente.")
        }
        if (!Seguridad.verificarContrasenia(contrasenia, cuenta.hashContrasenia)) {
            val intentos = cuenta.intentosFallidos + 1
            val bloqueo = if (intentos >= 3) System.currentTimeMillis() + 60_000L else 0L
            _cuentas.value = _cuentas.value.map {
                if (it.id == cuenta.id) it.copy(intentosFallidos = intentos, bloqueadaHastaEpochMs = bloqueo) else it
            }
            if (bloqueo > 0L) throw PizzeriaException.AutenticacionException("Cuenta bloqueada tras 3 intentos fallidos.")
            throw PizzeriaException.AutenticacionException("Contraseña incorrecta (intento $intentos).")
        }
        val limpia = cuenta.copy(intentosFallidos = 0, bloqueadaHastaEpochMs = 0L)
        _cuentas.value = _cuentas.value.map { if (it.id == limpia.id) limpia else it }
        _sesionActiva.value = SesionActiva(limpia)
        return limpia
    }

    override fun registrarCliente(
        nombre: String,
        correo: String,
        telefono: String,
        direccion: String,
        contrasenia: String,
        confirmacionContrasenia: String,
        masaFavorita: TipoMasaFavorita,
        preferenciasCompra: String
    ): CuentaUsuario {
        Validaciones.validarNombre(nombre)?.let { throw PizzeriaException.ValidacionException("nombre", it) }
        Validaciones.validarCorreo(correo)?.let { throw PizzeriaException.ValidacionException("correo", it) }
        Validaciones.validarTelefono(telefono)?.let { throw PizzeriaException.ValidacionException("telefono", it) }
        Validaciones.validarDireccion(direccion)?.let { throw PizzeriaException.ValidacionException("direccion", it) }
        Validaciones.validarContrasenia(contrasenia)?.let { throw PizzeriaException.ValidacionException("contrasenia", it) }
        Validaciones.validarConfirmacionContrasenia(contrasenia, confirmacionContrasenia)?.let {
            throw PizzeriaException.ValidacionException("confirmacion", it)
        }
        val nueva = CuentaUsuario(
            id = "usr-${UUID.randomUUID().toString().take(6)}",
            nombre = nombre.trim(),
            correo = correo.trim().lowercase(),
            telefono = telefono.trim(),
            hashContrasenia = Seguridad.hashContrasenia(contrasenia),
            rol = RolUsuario.CLIENTE,
            clienteId = "cli-nuevo"
        )
        _cuentas.value = listOf(nueva) + _cuentas.value
        _sesionActiva.value = SesionActiva(nueva)
        return nueva
    }

    override fun solicitarRecuperacionContrasenia(correo: String): SolicitudRecuperacion {
        val cuenta = _cuentas.value.find { it.correo.equals(correo.trim(), ignoreCase = true) }
            ?: throw PizzeriaException.EntidadNoEncontradaException("Cuenta", "Correo no registrado.")
        val sol = SolicitudRecuperacion(
            correo = cuenta.correo,
            codigoOtp = "654321",
            expiraEpochMs = System.currentTimeMillis() + 600_000L
        )
        otps[cuenta.correo] = sol
        return sol
    }

    override fun verificarCodigoRecuperacion(correo: String, codigoOtp: String): Boolean {
        val clave = correo.trim().lowercase()
        val sol = otps[clave] ?: throw PizzeriaException.AutenticacionException("No existe código activo.")
        if (sol.codigoOtp != codigoOtp.trim()) throw PizzeriaException.AutenticacionException("Código OTP inválido.")
        otps[clave] = sol.copy(verificada = true)
        return true
    }

    override fun restablecerContrasenia(correo: String, codigoOtp: String, nuevaContrasenia: String, confirmacion: String) {
        Validaciones.validarContrasenia(nuevaContrasenia)?.let { throw PizzeriaException.ValidacionException("contrasenia", it) }
        Validaciones.validarConfirmacionContrasenia(nuevaContrasenia, confirmacion)?.let {
            throw PizzeriaException.ValidacionException("confirmacion", it)
        }
        val clave = correo.trim().lowercase()
        val sol = otps[clave]
        if (sol == null || sol.codigoOtp != codigoOtp.trim()) {
            throw PizzeriaException.AutenticacionException("Código OTP inválido o expirado.")
        }
        _cuentas.value = _cuentas.value.map {
            if (it.correo == clave) it.copy(hashContrasenia = Seguridad.hashContrasenia(nuevaContrasenia), intentosFallidos = 0, bloqueadaHastaEpochMs = 0L) else it
        }
        otps.remove(clave)
    }

    override fun cerrarSesion() { _sesionActiva.value = null }
    override fun reiniciarDatosBase() = Unit
}

/**
 * Repositorio falso de [PedidoRepository] conectado con Fakes de catálogo y repartidores (DIP).
 */
class FakePedidoRepository(
    private val catalogo: CatalogoRepository,
    private val repartidores: RepartidorRepository
) : PedidoRepository {
    private val _pedidos = MutableStateFlow<List<Pedido>>(emptyList())
    override val pedidos: StateFlow<List<Pedido>> = _pedidos.asStateFlow()

    override fun obtenerTodos(): List<Pedido> = _pedidos.value
    override fun buscarPorId(idOCodigo: String): Pedido? =
        _pedidos.value.find { it.id == idOCodigo || it.codigoCorto.equals(idOCodigo, ignoreCase = true) }

    override fun crearPedido(
        cliente: Cliente,
        items: List<ItemPedido>,
        modalidadEntrega: ModalidadEntrega,
        direccionEntrega: String,
        preferenciasEntrega: String,
        actor: String
    ): Pedido {
        if (modalidadEntrega == ModalidadEntrega.EXPRESS) {
            Validaciones.validarDireccion(direccionEntrega)?.let { throw PizzeriaException.ValidacionException("direccion", it) }
        }
        catalogo.verificarYDescontarStock(items.flatMap { it.ingredientesConsumidos() })
        val nuevo = Pedido(
            cliente = cliente,
            items = items,
            modalidadEntrega = modalidadEntrega,
            direccionEntrega = if (modalidadEntrega == ModalidadEntrega.RETIRO_HORNO) "Retiro en Horno" else direccionEntrega.trim(),
            preferenciasEntrega = preferenciasEntrega.trim(),
            historialEventos = listOf(EventoPedido(estado = EstadoPedido.EN_PREPARACION, descripcion = "Pedido creado", actor = actor))
        )
        _pedidos.value = listOf(nuevo) + _pedidos.value
        return nuevo
    }

    override fun actualizarDetalles(pedidoId: String, modalidadEntrega: ModalidadEntrega, direccionEntrega: String, preferenciasEntrega: String, actor: String): Pedido {
        val base = buscarPorId(pedidoId) ?: throw PizzeriaException.EntidadNoEncontradaException("Pedido", "No encontrado.")
        val act = base.copy(modalidadEntrega = modalidadEntrega, direccionEntrega = direccionEntrega, preferenciasEntrega = preferenciasEntrega)
        _pedidos.value = _pedidos.value.map { if (it.id == base.id) act else it }
        return act
    }

    override fun asignarRepartidor(pedidoId: String, repartidorId: String?, actor: String): Pedido {
        val base = buscarPorId(pedidoId) ?: throw PizzeriaException.EntidadNoEncontradaException("Pedido", "No encontrado.")
        val rep = if (repartidorId != null) repartidores.asignarPorId(repartidorId)
        else repartidores.asignarMasCercano()
            ?: throw PizzeriaException.LogisticaException("No hay repartidores disponibles.")
        val act = base.copy(repartidor = rep)
        _pedidos.value = _pedidos.value.map { if (it.id == base.id) act else it }
        return act
    }

    override fun avanzarEstado(pedidoId: String, actor: String): Pedido {
        val base = buscarPorId(pedidoId) ?: throw PizzeriaException.EntidadNoEncontradaException("Pedido", "No encontrado.")
        val sig = base.estado.siguiente()
            ?: throw PizzeriaException.TransicionEstadoException(base.estado.etiqueta, "El pedido ya está en estado final.")
        val rep = if (sig == EstadoPedido.EN_CAMINO && base.repartidor == null) {
            repartidores.asignarMasCercano()
        } else base.repartidor
        if (sig == EstadoPedido.ENTREGADO && rep != null) {
            repartidores.liberarRepartidor(rep.id, contarEntrega = true)
        }
        val act = base.copy(
            estado = sig,
            repartidor = rep,
            historialEventos = base.historialEventos + EventoPedido(estado = sig, descripcion = "Avance a ${sig.etiqueta}", actor = actor)
        )
        _pedidos.value = _pedidos.value.map { if (it.id == base.id) act else it }
        return act
    }

    override fun cancelarPedido(pedidoId: String, motivo: String, actor: String): Pedido {
        val base = buscarPorId(pedidoId) ?: throw PizzeriaException.EntidadNoEncontradaException("Pedido", "No encontrado.")
        val act = base.copy(estado = EstadoPedido.CANCELADO)
        _pedidos.value = _pedidos.value.map { if (it.id == base.id) act else it }
        return act
    }

    override fun eliminarPedido(pedidoId: String): Boolean {
        val base = buscarPorId(pedidoId) ?: throw PizzeriaException.EntidadNoEncontradaException("Pedido", "No encontrado.")
        _pedidos.value = _pedidos.value.filterNot { it.id == base.id }
        return true
    }

    override fun fusionarPedidos(pedidoId1: String, pedidoId2: String): Pedido {
        val p1 = buscarPorId(pedidoId1) ?: throw PizzeriaException.EntidadNoEncontradaException("Pedido", "No encontrado.")
        val p2 = buscarPorId(pedidoId2) ?: throw PizzeriaException.EntidadNoEncontradaException("Pedido", "No encontrado.")
        val fusion = p1 + p2
        _pedidos.value = listOf(fusion) + _pedidos.value.filterNot { it.id == p1.id || it.id == p2.id }
        return fusion
    }

    override fun filtrarYOrdenar(
        consulta: String,
        estado: EstadoPedido?,
        modalidad: ModalidadEntrega?,
        clienteCorreo: String?,
        orden: OrdenPedido
    ): List<Pedido> {
        val q = consulta.trim().lowercase()
        val filtrados = _pedidos.value.filter { p ->
            (estado == null || p.estado == estado) &&
                (modalidad == null || p.modalidadEntrega == modalidad) &&
                (clienteCorreo == null || p.cliente.correo.equals(clienteCorreo, ignoreCase = true)) &&
                (q.isEmpty() || p.codigoCorto.lowercase().contains(q) || p.cliente.nombre.lowercase().contains(q))
        }
        return when (orden) {
            OrdenPedido.RECIENTES -> filtrados.sortedByDescending { it.creadoEpochMs }
            OrdenPedido.MAYOR_TOTAL -> filtrados.sortedByDescending { it.total }
            OrdenPedido.MENOR_TOTAL -> filtrados.sortedBy { it.total }
            OrdenPedido.ESTADO_ACTIVO -> filtrados.sortedByDescending { it.estado.esActivo }
        }
    }

    override fun reiniciarDatosBase() { _pedidos.value = emptyList() }
}

/**
 * Contenedor falso completo implementando [AppContainer] para inyectar en `PizzeriaViewModelFactory`.
 */
class FakeAppContainer(emitirPromo: Boolean = true) : AppContainer {
    override val authRepository: FakeAuthRepository = FakeAuthRepository()
    override val clienteRepository: FakeClienteRepository = FakeClienteRepository()
    override val catalogoRepository: FakeCatalogoRepository = FakeCatalogoRepository()
    override val repartidorRepository: FakeRepartidorRepository = FakeRepartidorRepository()
    override val notificacionRepository: FakeNotificacionRepository = FakeNotificacionRepository(emitirPromo)
    override val pedidoRepository: FakePedidoRepository = FakePedidoRepository(catalogoRepository, repartidorRepository)
}
