package com.example.pizzeriaeft.di

import com.example.pizzeriaeft.repository.AuthRepository
import com.example.pizzeriaeft.repository.AuthRepositoryLocal
import com.example.pizzeriaeft.repository.CatalogoRepository
import com.example.pizzeriaeft.repository.CatalogoRepositoryLocal
import com.example.pizzeriaeft.repository.ClienteRepository
import com.example.pizzeriaeft.repository.ClienteRepositoryLocal
import com.example.pizzeriaeft.repository.NotificacionRepository
import com.example.pizzeriaeft.repository.NotificacionRepositoryLocal
import com.example.pizzeriaeft.repository.PedidoRepository
import com.example.pizzeriaeft.repository.PedidoRepositoryLocal
import com.example.pizzeriaeft.repository.RepartidorRepository
import com.example.pizzeriaeft.repository.RepartidorRepositoryLocal

/**
 * Contenedor central de dependencias de PizzeriaApp (Principio DIP de SOLID).
 *
 * Expone únicamente las interfaces de repositorio para que ninguna Activity, Screen
 * ni ViewModel dependa de implementaciones concretas (`...RepositoryLocal`).
 * Permite inyectar repositorios falsos (`Fake`) en pruebas unitarias sin emulador.
 */
interface AppContainer {
    val authRepository: AuthRepository
    val clienteRepository: ClienteRepository
    val catalogoRepository: CatalogoRepository
    val repartidorRepository: RepartidorRepository
    val pedidoRepository: PedidoRepository
    val notificacionRepository: NotificacionRepository
}

/**
 * Implementación por defecto del contenedor utilizando los repositorios reactivos locales.
 */
class AppContainerLocal(
    override val authRepository: AuthRepository = AuthRepositoryLocal,
    override val clienteRepository: ClienteRepository = ClienteRepositoryLocal,
    override val catalogoRepository: CatalogoRepository = CatalogoRepositoryLocal,
    override val repartidorRepository: RepartidorRepository = RepartidorRepositoryLocal,
    override val pedidoRepository: PedidoRepository = PedidoRepositoryLocal,
    override val notificacionRepository: NotificacionRepository = NotificacionRepositoryLocal
) : AppContainer
