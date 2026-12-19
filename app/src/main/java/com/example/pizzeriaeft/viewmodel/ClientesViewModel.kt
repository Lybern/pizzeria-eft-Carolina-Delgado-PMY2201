package com.example.pizzeriaeft.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaeft.model.CategoriaCliente
import com.example.pizzeriaeft.model.Cliente
import com.example.pizzeriaeft.model.TipoMasaFavorita
import com.example.pizzeriaeft.repository.ClienteRepository
import com.example.pizzeriaeft.repository.OrdenCliente
import com.example.pizzeriaeft.util.PizzeriaException
import com.example.pizzeriaeft.util.Validaciones
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado del formulario y filtros para el CRUD completo de Clientes.
 */
data class ClientesUiState(
    val consulta: String = "",
    val categoriaFiltro: CategoriaCliente? = null,
    val orden: OrdenCliente = OrdenCliente.RECIENTES,
    val editandoId: String? = null,
    val nombre: String = "",
    val telefono: String = "",
    val correo: String = "",
    val direccion: String = "",
    val preferenciasCompra: String = "",
    val masaFavorita: TipoMasaFavorita = TipoMasaFavorita.MASA_MADRE,
    val categoriaFormulario: CategoriaCliente = CategoriaCliente.NUEVO,
    val formularioExpandido: Boolean = false,
    val cargando: Boolean = false,
    val mensajeCarga: String = "",
    val mensajeEstado: String = "",
    val esError: Boolean = false
) {
    val errorNombre: String? get() = if (nombre.isNotEmpty()) Validaciones.validarNombre(nombre, "El nombre") else null
    val errorTelefono: String? get() = if (telefono.isNotEmpty()) Validaciones.validarTelefono(telefono) else null
    val errorCorreo: String? get() = if (correo.isNotEmpty()) Validaciones.validarCorreo(correo) else null
    val errorDireccion: String? get() = if (direccion.isNotEmpty()) Validaciones.validarDireccion(direccion) else null

    val formularioValido: Boolean
        get() = Validaciones.validarNombre(nombre) == null &&
            Validaciones.validarTelefono(telefono) == null &&
            Validaciones.validarCorreo(correo) == null &&
            Validaciones.validarDireccion(direccion) == null
}

/**
 * ViewModel para gestión CRUD de clientes, categorías, búsqueda y ordenamiento (SRP + DIP).
 */
class ClientesViewModel(
    private val clienteRepository: ClienteRepository,
    private val demoraSimuladaMs: Long = 300L,
    flowDispatcher: CoroutineDispatcher = Dispatchers.Unconfined
) : ViewModel() {

    private val flujoScope = CoroutineScope(SupervisorJob() + flowDispatcher)

    private val _uiState = MutableStateFlow(ClientesUiState())
    val uiState: StateFlow<ClientesUiState> = _uiState.asStateFlow()

    val todosLosClientes: StateFlow<List<Cliente>> = clienteRepository.clientes

    val clientesFiltrados: StateFlow<List<Cliente>> = combine(
        clienteRepository.clientes,
        _uiState
    ) { _, estado ->
        clienteRepository.filtrarYOrdenar(
            consulta = estado.consulta,
            categoria = estado.categoriaFiltro,
            orden = estado.orden
        )
    }.stateIn(flujoScope, SharingStarted.Eagerly, clienteRepository.obtenerTodos())

    fun onConsultaChange(v: String) = _uiState.update { it.copy(consulta = v) }
    fun onCategoriaFiltroChange(c: CategoriaCliente?) = _uiState.update { it.copy(categoriaFiltro = c) }
    fun onOrdenChange(o: OrdenCliente) = _uiState.update { it.copy(orden = o) }

    fun onNombreChange(v: String) = _uiState.update { it.copy(nombre = v) }
    fun onTelefonoChange(v: String) = _uiState.update { it.copy(telefono = v) }
    fun onCorreoChange(v: String) = _uiState.update { it.copy(correo = v) }
    fun onDireccionChange(v: String) = _uiState.update { it.copy(direccion = v) }
    fun onPreferenciasChange(v: String) = _uiState.update { it.copy(preferenciasCompra = v) }
    fun onMasaFavoritaChange(m: TipoMasaFavorita) = _uiState.update { it.copy(masaFavorita = m) }
    fun onCategoriaFormChange(c: CategoriaCliente) = _uiState.update { it.copy(categoriaFormulario = c) }
    fun limpiarMensaje() = _uiState.update { it.copy(mensajeEstado = "", esError = false) }

    fun abrirFormularioNuevo() {
        _uiState.update {
            it.copy(
                editandoId = null,
                nombre = "",
                telefono = "",
                correo = "",
                direccion = "",
                preferenciasCompra = "",
                masaFavorita = TipoMasaFavorita.MASA_MADRE,
                categoriaFormulario = CategoriaCliente.NUEVO,
                formularioExpandido = true,
                mensajeEstado = "",
                esError = false
            )
        }
    }

    fun cargarParaEdicion(cliente: Cliente) {
        _uiState.update {
            it.copy(
                editandoId = cliente.id,
                nombre = cliente.nombre,
                telefono = cliente.telefono,
                correo = cliente.correo,
                direccion = cliente.direccion,
                preferenciasCompra = cliente.preferenciasCompra,
                masaFavorita = cliente.masaFavorita,
                categoriaFormulario = cliente.categoria,
                formularioExpandido = true,
                mensajeEstado = "",
                esError = false
            )
        }
    }

    fun cerrarFormulario() = _uiState.update { it.copy(formularioExpandido = false, editandoId = null) }

    fun guardarCliente() {
        viewModelScope.launch { ejecutarGuardarCliente() }
    }

    internal suspend fun ejecutarGuardarCliente(): Cliente? {
        val e = _uiState.value
        val esEdicion = e.editandoId != null
        _uiState.update {
            it.copy(
                cargando = true,
                mensajeCarga = if (esEdicion) "Actualizando ficha del cliente..." else "Registrando nuevo cliente...",
                mensajeEstado = "",
                esError = false
            )
        }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            val resultado = if (esEdicion) {
                clienteRepository.actualizar(
                    id = e.editandoId!!,
                    nombre = e.nombre,
                    telefono = e.telefono,
                    correo = e.correo,
                    direccion = e.direccion,
                    preferenciasCompra = e.preferenciasCompra,
                    masaFavorita = e.masaFavorita,
                    categoria = e.categoriaFormulario
                )
            } else {
                clienteRepository.crear(
                    nombre = e.nombre,
                    telefono = e.telefono,
                    correo = e.correo,
                    direccion = e.direccion,
                    preferenciasCompra = e.preferenciasCompra,
                    masaFavorita = e.masaFavorita,
                    categoria = e.categoriaFormulario
                )
            }
            _uiState.update {
                it.copy(
                    editandoId = null,
                    formularioExpandido = false,
                    nombre = "",
                    telefono = "",
                    correo = "",
                    direccion = "",
                    preferenciasCompra = "",
                    mensajeEstado = if (esEdicion) {
                        "Cliente '${resultado.nombre}' actualizado correctamente."
                    } else {
                        "Cliente '${resultado.nombre}' registrado (${resultado.categoria.etiqueta})."
                    },
                    esError = false
                )
            }
            resultado
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            null
        } catch (ex: Exception) {
            _uiState.update { it.copy(mensajeEstado = "Error al guardar cliente: ${ex.message}", esError = true) }
            null
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    fun eliminarCliente(id: String) {
        viewModelScope.launch { ejecutarEliminarCliente(id) }
    }

    internal suspend fun ejecutarEliminarCliente(id: String): Boolean {
        _uiState.update { it.copy(cargando = true, mensajeCarga = "Eliminando registro de cliente...", mensajeEstado = "", esError = false) }
        return try {
            if (demoraSimuladaMs > 0) delay(demoraSimuladaMs)
            clienteRepository.eliminar(id)
            _uiState.update {
                it.copy(
                    editandoId = if (it.editandoId == id) null else it.editandoId,
                    mensajeEstado = "Cliente eliminado del padrón de la pizzería.",
                    esError = false
                )
            }
            true
        } catch (ex: PizzeriaException) {
            _uiState.update { it.copy(mensajeEstado = ex.mensajeUsuario, esError = true) }
            false
        } finally {
            _uiState.update { it.copy(cargando = false, mensajeCarga = "") }
        }
    }

    override fun onCleared() {
        super.onCleared()
        flujoScope.cancel()
    }
}
