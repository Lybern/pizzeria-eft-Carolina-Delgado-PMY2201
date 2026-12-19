package com.example.pizzeriaeft.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.pizzeriaeft.viewmodel.AuthViewModel
import com.example.pizzeriaeft.viewmodel.CatalogoLogisticaViewModel
import com.example.pizzeriaeft.viewmodel.ClientesViewModel
import com.example.pizzeriaeft.viewmodel.DashboardViewModel
import com.example.pizzeriaeft.viewmodel.PedidosViewModel

/**
 * Factory única para instanciar todos los ViewModels inyectando únicamente interfaces
 * desde [AppContainer] (Principio de Inversión de Dependencias — DIP).
 */
class PizzeriaViewModelFactory(
    private val container: AppContainer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(AuthViewModel::class.java) -> AuthViewModel(
            authRepository = container.authRepository
        ) as T

        modelClass.isAssignableFrom(DashboardViewModel::class.java) -> DashboardViewModel(
            clienteRepository = container.clienteRepository,
            pedidoRepository = container.pedidoRepository,
            repartidorRepository = container.repartidorRepository,
            catalogoRepository = container.catalogoRepository,
            notificacionRepository = container.notificacionRepository
        ) as T

        modelClass.isAssignableFrom(ClientesViewModel::class.java) -> ClientesViewModel(
            clienteRepository = container.clienteRepository
        ) as T

        modelClass.isAssignableFrom(CatalogoLogisticaViewModel::class.java) -> CatalogoLogisticaViewModel(
            catalogoRepository = container.catalogoRepository,
            repartidorRepository = container.repartidorRepository
        ) as T

        modelClass.isAssignableFrom(PedidosViewModel::class.java) -> PedidosViewModel(
            pedidoRepository = container.pedidoRepository,
            clienteRepository = container.clienteRepository,
            catalogoRepository = container.catalogoRepository,
            repartidorRepository = container.repartidorRepository
        ) as T

        else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}
