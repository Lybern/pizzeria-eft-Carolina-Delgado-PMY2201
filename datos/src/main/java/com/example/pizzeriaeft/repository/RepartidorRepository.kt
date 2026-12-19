package com.example.pizzeriaeft.repository

import com.example.pizzeriaeft.model.EstadoRepartidor
import com.example.pizzeriaeft.model.Repartidor
import com.example.pizzeriaeft.util.PizzeriaException
import com.example.pizzeriaeft.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Contrato de acceso a datos para la gestión y coordinación de [Repartidor]es.
 */
interface RepartidorRepository {
    val repartidores: StateFlow<List<Repartidor>>

    fun obtenerTodos(): List<Repartidor>
    fun buscarPorId(id: String): Repartidor?

    fun crear(
        nombre: String,
        telefono: String,
        zona: String,
        distanciaKm: Double,
        vehiculo: String = "Moto térmica"
    ): Repartidor

    fun actualizar(
        id: String,
        nombre: String,
        telefono: String,
        zona: String,
        distanciaKm: Double,
        vehiculo: String,
        estado: EstadoRepartidor
    ): Repartidor

    fun cambiarEstado(id: String, nuevoEstado: EstadoRepartidor): Repartidor
    fun eliminar(id: String): Boolean

    /** Selecciona el repartidor disponible más cercano (menor `distanciaKm`) y lo marca `EN_RUTA`. */
    fun asignarMasCercano(): Repartidor?

    /** Asigna explícitamente un repartidor específico si se encuentra disponible. */
    fun asignarPorId(id: String): Repartidor

    /** Libera a un repartidor dejándolo nuevamente `DISPONIBLE` y sumando entrega si corresponde. */
    fun liberarRepartidor(id: String, contarEntrega: Boolean = true): Repartidor?

    fun reiniciarDatosBase()
}

/**
 * Implementación reactiva local de [RepartidorRepository].
 */
object RepartidorRepositoryLocal : RepartidorRepository {

    private val _repartidores = MutableStateFlow(crearSemillaRepartidores())
    override val repartidores: StateFlow<List<Repartidor>> = _repartidores.asStateFlow()

    override fun obtenerTodos(): List<Repartidor> = _repartidores.value

    override fun buscarPorId(id: String): Repartidor? =
        _repartidores.value.find { it.id == id }

    override fun crear(
        nombre: String,
        telefono: String,
        zona: String,
        distanciaKm: Double,
        vehiculo: String
    ): Repartidor {
        Validaciones.validarNombre(nombre, "El nombre del repartidor")?.let {
            throw PizzeriaException.ValidacionException("nombre", it)
        }
        Validaciones.validarTelefono(telefono)?.let {
            throw PizzeriaException.ValidacionException("telefono", it)
        }
        if (zona.trim().length < 3) {
            throw PizzeriaException.ValidacionException("zona", "Indica una zona de cobertura válida.")
        }
        if (distanciaKm !in Validaciones.RANGO_DISTANCIA_KM) {
            throw PizzeriaException.ValidacionException("distancia", "La distancia debe estar entre 0.1 y 30.0 km.")
        }

        val nuevo = Repartidor(
            id = "rep-${UUID.randomUUID().toString().take(6)}",
            nombre = nombre.trim(),
            telefono = Validaciones.formatearTelefono(telefono) ?: telefono.trim(),
            zona = zona.trim(),
            distanciaKm = distanciaKm,
            vehiculo = vehiculo.trim().ifBlank { "Moto térmica" },
            estado = EstadoRepartidor.DISPONIBLE
        )
        _repartidores.value = _repartidores.value + nuevo
        return nuevo
    }

    override fun actualizar(
        id: String,
        nombre: String,
        telefono: String,
        zona: String,
        distanciaKm: Double,
        vehiculo: String,
        estado: EstadoRepartidor
    ): Repartidor {
        val actual = buscarPorId(id) ?: throw PizzeriaException.EntidadNoEncontradaException(
            entidad = "Repartidor",
            mensaje = "No se encontró el repartidor indicado."
        )
        Validaciones.validarNombre(nombre, "El nombre del repartidor")?.let {
            throw PizzeriaException.ValidacionException("nombre", it)
        }
        Validaciones.validarTelefono(telefono)?.let {
            throw PizzeriaException.ValidacionException("telefono", it)
        }
        val actualizado = actual.copy(
            nombre = nombre.trim(),
            telefono = Validaciones.formatearTelefono(telefono) ?: telefono.trim(),
            zona = zona.trim().ifBlank { actual.zona },
            distanciaKm = distanciaKm.coerceIn(Validaciones.RANGO_DISTANCIA_KM),
            vehiculo = vehiculo.trim().ifBlank { actual.vehiculo },
            estado = estado
        )
        _repartidores.value = _repartidores.value.map { if (it.id == id) actualizado else it }
        return actualizado
    }

    override fun cambiarEstado(id: String, nuevoEstado: EstadoRepartidor): Repartidor {
        val actual = buscarPorId(id) ?: throw PizzeriaException.EntidadNoEncontradaException(
            entidad = "Repartidor",
            mensaje = "No se encontró el repartidor."
        )
        val actualizado = actual.copy(estado = nuevoEstado)
        _repartidores.value = _repartidores.value.map { if (it.id == id) actualizado else it }
        return actualizado
    }

    override fun eliminar(id: String): Boolean {
        val actual = buscarPorId(id) ?: throw PizzeriaException.EntidadNoEncontradaException(
            entidad = "Repartidor",
            mensaje = "No se encontró el repartidor a eliminar."
        )
        if (actual.estado == EstadoRepartidor.EN_RUTA) {
            throw PizzeriaException.LogisticaException(
                "No puedes eliminar a ${actual.nombre} mientras tiene una entrega en ruta."
            )
        }
        _repartidores.value = _repartidores.value.filterNot { it.id == id }
        return true
    }

    override fun asignarMasCercano(): Repartidor? {
        val candidato = _repartidores.value
            .filter { it.disponible }
            .minByOrNull { it.distanciaKm }
            ?: return null

        val ocupado = candidato.copy(estado = EstadoRepartidor.EN_RUTA)
        _repartidores.value = _repartidores.value.map { if (it.id == ocupado.id) ocupado else it }
        return ocupado
    }

    override fun asignarPorId(id: String): Repartidor {
        val candidato = buscarPorId(id) ?: throw PizzeriaException.EntidadNoEncontradaException(
            entidad = "Repartidor",
            mensaje = "El repartidor seleccionado no existe."
        )
        if (!candidato.disponible) {
            throw PizzeriaException.LogisticaException(
                "${candidato.nombre} no está disponible actualmente (${candidato.estado.etiqueta})."
            )
        }
        val ocupado = candidato.copy(estado = EstadoRepartidor.EN_RUTA)
        _repartidores.value = _repartidores.value.map { if (it.id == id) ocupado else it }
        return ocupado
    }

    override fun liberarRepartidor(id: String, contarEntrega: Boolean): Repartidor? {
        val actual = buscarPorId(id) ?: return null
        val liberado = actual.copy(
            estado = EstadoRepartidor.DISPONIBLE,
            entregasCompletadas = if (contarEntrega) actual.entregasCompletadas + 1 else actual.entregasCompletadas
        )
        _repartidores.value = _repartidores.value.map { if (it.id == id) liberado else it }
        return liberado
    }

    override fun reiniciarDatosBase() {
        _repartidores.value = crearSemillaRepartidores()
    }

    private fun crearSemillaRepartidores(): List<Repartidor> = listOf(
        Repartidor(
            id = "rep-01",
            nombre = "Carlos Silva",
            telefono = "+56 (9) 1122-3344",
            zona = "Providencia / Centro",
            distanciaKm = 1.2,
            vehiculo = "Moto térmica",
            estado = EstadoRepartidor.DISPONIBLE,
            entregasCompletadas = 14
        ),
        Repartidor(
            id = "rep-02",
            nombre = "María López",
            telefono = "+56 (9) 5566-7788",
            zona = "Las Condes / Vitacura",
            distanciaKm = 2.1,
            vehiculo = "Moto eléctrica",
            estado = EstadoRepartidor.EN_RUTA,
            entregasCompletadas = 19
        ),
        Repartidor(
            id = "rep-03",
            nombre = "Pedro Soto",
            telefono = "+56 (9) 9988-7766",
            zona = "Ñuñoa / Macul",
            distanciaKm = 1.8,
            vehiculo = "Bicicleta térmica",
            estado = EstadoRepartidor.DISPONIBLE,
            entregasCompletadas = 9
        ),
        Repartidor(
            id = "rep-04",
            nombre = "Andrea Castro",
            telefono = "+56 (9) 4433-2211",
            zona = "La Reina / Peñalolén",
            distanciaKm = 3.1,
            vehiculo = "Auto compacto",
            estado = EstadoRepartidor.DESCANSO,
            entregasCompletadas = 11
        )
    )
}
