package com.example.pizzeriaeft.repository

import com.example.pizzeriaeft.model.CategoriaCliente
import com.example.pizzeriaeft.model.Cliente
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.util.PizzeriaException
import com.example.pizzeriaeft.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Criterios de ordenamiento para la gestión de clientes.
 */
enum class OrdenCliente(val etiqueta: String) {
    NOMBRE_ASC("Nombre A–Z"),
    RECIENTES("Más recientes"),
    MAS_PEDIDOS("Mayor historial")
}

/**
 * Contrato de acceso a datos para la entidad [Cliente] (DIP / ISP).
 * Implementa CRUD completo, búsqueda, filtrado por categoría y ordenamiento.
 */
interface ClienteRepository {
    val clientes: StateFlow<List<Cliente>>

    fun obtenerTodos(): List<Cliente>
    fun buscarPorId(id: String): Cliente?
    fun buscarPorCorreo(correo: String): Cliente?

    fun crear(
        nombre: String,
        telefono: String,
        correo: String,
        direccion: String,
        preferenciasCompra: String = "Sin preferencias especiales",
        masaFavorita: TipoMasaFavorita = TipoMasaFavorita.MASA_MADRE,
        categoria: CategoriaCliente = CategoriaCliente.NUEVO
    ): Cliente

    fun actualizar(
        id: String,
        nombre: String,
        telefono: String,
        correo: String,
        direccion: String,
        preferenciasCompra: String,
        masaFavorita: TipoMasaFavorita,
        categoria: CategoriaCliente
    ): Cliente

    fun eliminar(id: String): Boolean

    fun incrementarHistorialPedidos(clienteId: String): Cliente?

    fun filtrarYOrdenar(
        consulta: String = "",
        categoria: CategoriaCliente? = null,
        orden: OrdenCliente = OrdenCliente.RECIENTES
    ): List<Cliente>

    fun reiniciarDatosBase()
}

/**
 * Implementación reactiva local de [ClienteRepository] respaldada por `StateFlow`.
 */
object ClienteRepositoryLocal : ClienteRepository {

    private val _clientes = MutableStateFlow(crearSemillaClientes())
    override val clientes: StateFlow<List<Cliente>> = _clientes.asStateFlow()

    override fun obtenerTodos(): List<Cliente> = _clientes.value

    override fun buscarPorId(id: String): Cliente? =
        _clientes.value.find { it.id == id }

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
        Validaciones.validarNombre(nombre, "El nombre del cliente")?.let {
            throw PizzeriaException.ValidacionException("nombre", it)
        }
        Validaciones.validarCorreo(correo)?.let {
            throw PizzeriaException.ValidacionException("correo", it)
        }
        Validaciones.validarTelefono(telefono)?.let {
            throw PizzeriaException.ValidacionException("telefono", it)
        }
        Validaciones.validarDireccion(direccion)?.let {
            throw PizzeriaException.ValidacionException("direccion", it)
        }

        val telefonoNormalizado = Validaciones.formatearTelefono(telefono) ?: telefono.trim()
        val nuevo = Cliente(
            id = "cli-${UUID.randomUUID().toString().take(8)}",
            nombre = nombre.trim(),
            telefono = telefonoNormalizado,
            correo = correo.trim().lowercase(),
            direccion = direccion.trim(),
            preferenciasCompra = preferenciasCompra.trim().ifBlank { "Sin preferencias especiales" },
            masaFavorita = masaFavorita,
            categoria = categoria
        )

        // Prevención de duplicados aprovechando equals() y hashCode() de Cliente
        val conjuntoExistente = _clientes.value.toSet()
        if (nuevo in conjuntoExistente) {
            throw PizzeriaException.EntidadDuplicadaException(
                entidad = "Cliente",
                mensaje = "Ya existe un cliente registrado con el correo ${nuevo.correo}."
            )
        }

        _clientes.value = _clientes.value + nuevo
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
        val actual = buscarPorId(id) ?: throw PizzeriaException.EntidadNoEncontradaException(
            entidad = "Cliente",
            mensaje = "No se encontró el cliente solicitado para actualizar."
        )

        Validaciones.validarNombre(nombre, "El nombre del cliente")?.let {
            throw PizzeriaException.ValidacionException("nombre", it)
        }
        Validaciones.validarCorreo(correo)?.let {
            throw PizzeriaException.ValidacionException("correo", it)
        }
        Validaciones.validarTelefono(telefono)?.let {
            throw PizzeriaException.ValidacionException("telefono", it)
        }
        Validaciones.validarDireccion(direccion)?.let {
            throw PizzeriaException.ValidacionException("direccion", it)
        }

        val correoLimpio = correo.trim().lowercase()
        val duplicado = _clientes.value.any {
            it.id != id && it.correo.equals(correoLimpio, ignoreCase = true)
        }
        if (duplicado) {
            throw PizzeriaException.EntidadDuplicadaException(
                entidad = "Cliente",
                mensaje = "Otro cliente ya utiliza el correo $correoLimpio."
            )
        }

        val actualizado = actual.copy(
            nombre = nombre.trim(),
            telefono = Validaciones.formatearTelefono(telefono) ?: telefono.trim(),
            correo = correoLimpio,
            direccion = direccion.trim(),
            preferenciasCompra = preferenciasCompra.trim().ifBlank { "Sin preferencias especiales" },
            masaFavorita = masaFavorita,
            categoria = categoria
        )

        _clientes.value = _clientes.value.map { if (it.id == id) actualizado else it }
        return actualizado
    }

    override fun eliminar(id: String): Boolean {
        val existe = _clientes.value.any { it.id == id }
        if (!existe) {
            throw PizzeriaException.EntidadNoEncontradaException(
                entidad = "Cliente",
                mensaje = "No se encontró el cliente que intentas eliminar."
            )
        }
        _clientes.value = _clientes.value.filterNot { it.id == id }
        return true
    }

    override fun incrementarHistorialPedidos(clienteId: String): Cliente? {
        val actual = buscarPorId(clienteId) ?: return null
        val nuevoConteo = actual.pedidosRealizados + 1
        val nuevaCategoria = when {
            nuevoConteo >= 4 -> CategoriaCliente.VIP
            nuevoConteo >= 2 && actual.categoria == CategoriaCliente.NUEVO -> CategoriaCliente.FRECUENTE
            else -> actual.categoria
        }
        val actualizado = actual.copy(
            pedidosRealizados = nuevoConteo,
            categoria = nuevaCategoria
        )
        _clientes.value = _clientes.value.map { if (it.id == clienteId) actualizado else it }
        return actualizado
    }

    override fun filtrarYOrdenar(
        consulta: String,
        categoria: CategoriaCliente?,
        orden: OrdenCliente
    ): List<Cliente> {
        val texto = consulta.trim()
        val filtrados = _clientes.value.filter { c ->
            val coincideCat = categoria == null || c.categoria == categoria
            val coincideTexto = texto.isEmpty() ||
                c.nombre.contains(texto, ignoreCase = true) ||
                c.correo.contains(texto, ignoreCase = true) ||
                c.telefono.contains(texto, ignoreCase = true) ||
                c.direccion.contains(texto, ignoreCase = true) ||
                c.preferenciasCompra.contains(texto, ignoreCase = true)
            coincideCat && coincideTexto
        }

        return when (orden) {
            OrdenCliente.NOMBRE_ASC -> filtrados.sortedBy { it.nombre.lowercase() }
            OrdenCliente.RECIENTES -> filtrados.sortedByDescending { it.fechaRegistroEpochMs }
            OrdenCliente.MAS_PEDIDOS -> filtrados.sortedByDescending { it.pedidosRealizados }
        }
    }

    override fun reiniciarDatosBase() {
        _clientes.value = crearSemillaClientes()
    }

    private fun crearSemillaClientes(): List<Cliente> {
        val ahora = System.currentTimeMillis()
        return listOf(
            Cliente(
                id = "cli-001",
                nombre = "Carolina Delgado",
                telefono = "+56 (9) 8765-4321",
                correo = "carolina@pizzeria.cl",
                direccion = "Av. Providencia 1420, Depto 504",
                preferenciasCompra = "Masa madre crocante, extra albahaca fresca, tocar timbre",
                masaFavorita = TipoMasaFavorita.MASA_MADRE,
                categoria = CategoriaCliente.VIP,
                pedidosRealizados = 5,
                fechaRegistroEpochMs = ahora - 86_400_000L * 12
            ),
            Cliente(
                id = "cli-002",
                nombre = "Valentina Flores",
                telefono = "+56 (9) 9123-4567",
                correo = "valentina@pizzeria.cl",
                direccion = "Calle Via Vesubio 14, Las Condes",
                preferenciasCompra = "Sin cebolla, le encantan las pizzas blancas con trufa",
                masaFavorita = TipoMasaFavorita.BORDE_ALVEOLAR,
                categoria = CategoriaCliente.FRECUENTE,
                pedidosRealizados = 3,
                fechaRegistroEpochMs = ahora - 86_400_000L * 6
            ),
            Cliente(
                id = "cli-003",
                nombre = "Gonzalo Pérez",
                telefono = "+56 (9) 7654-3210",
                correo = "gonzalo@pizzeria.cl",
                direccion = "Calle Los Aromos 45, Ñuñoa",
                preferenciasCompra = "Prefiere retiro en horno, picante moderado",
                masaFavorita = TipoMasaFavorita.INTEGRAL_GRANO,
                categoria = CategoriaCliente.NUEVO,
                pedidosRealizados = 1,
                fechaRegistroEpochMs = ahora - 86_400_000L * 2
            ),
            Cliente(
                id = "cli-004",
                nombre = "Matías Rojas",
                telefono = "+56 (9) 6432-1890",
                correo = "matias.rojas@correo.cl",
                direccion = "Av. Irarrázaval 2850, Ñuñoa",
                preferenciasCompra = "Combos familiares fines de semana, servilletas extra",
                masaFavorita = TipoMasaFavorita.MASA_MADRE,
                categoria = CategoriaCliente.FRECUENTE,
                pedidosRealizados = 2,
                fechaRegistroEpochMs = ahora - 86_400_000L * 1
            )
        )
    }
}
