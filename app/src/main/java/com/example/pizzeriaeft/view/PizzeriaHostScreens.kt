package com.example.pizzeriaeft.view

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.pizzeriaeft.model.CuentaUsuario
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.receiver.MonitorSistema
import com.example.pizzeriaeft.view.components.BarraSuperiorConMenu
import com.example.pizzeriaeft.view.components.OpcionMenuSuperior
import com.example.pizzeriaeft.view.navigation.RutasAdmin
import com.example.pizzeriaeft.view.navigation.RutasCliente
import com.example.pizzeriaeft.view.theme.EmberPrimary
import com.example.pizzeriaeft.view.theme.ObsidianCanvas
import com.example.pizzeriaeft.view.theme.SurfaceHigh
import com.example.pizzeriaeft.view.theme.SurfaceLow
import com.example.pizzeriaeft.view.theme.WarmFlour
import com.example.pizzeriaeft.viewmodel.CatalogoLogisticaViewModel
import com.example.pizzeriaeft.viewmodel.ClientesViewModel
import com.example.pizzeriaeft.viewmodel.DashboardViewModel
import com.example.pizzeriaeft.viewmodel.PedidosViewModel
import com.example.pizzeriaeft.viewmodel.SubseccionCatalogo

/**
 * Contenedor principal con Navigation Compose (`Fade In / Fade Out`), `TopAppBar` + `DropdownMenu`
 * y `NavigationBar` para el perfil **Personal Autorizado**.
 */
@Composable
fun AdminMainScreen(
    cuenta: CuentaUsuario,
    viewModelFactory: ViewModelProvider.Factory,
    onAbrirNuevoPedido: (clienteId: String?, pizzaId: Int) -> Unit,
    onAbrirSeguimiento: () -> Unit,
    onSincronizarSistema: () -> Unit,
    onNotificarPedido: (Pedido) -> Unit,
    onNotificarPromocion: (titulo: String, mensaje: String) -> Unit,
    onCompartirPedido: (Pedido) -> Unit,
    onLlamarTelefono: (String) -> Unit,
    onCerrarSesion: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val rutaActual = backStack?.destination?.route ?: RutasAdmin.INICIO

    val dashboardVm: DashboardViewModel = viewModel(factory = viewModelFactory)
    val clientesVm: ClientesViewModel = viewModel(factory = viewModelFactory)
    val catalogoVm: CatalogoLogisticaViewModel = viewModel(factory = viewModelFactory)
    val pedidosVm: PedidosViewModel = viewModel(factory = viewModelFactory)
    val estadoSistema by MonitorSistema.estado.collectAsState()

    LaunchedEffect(Unit) { pedidosVm.fijarFiltroCliente(null) }

    val opciones = listOf(
        OpcionMenuSuperior(RutasAdmin.INICIO, "Inicio", Icons.Default.Home),
        OpcionMenuSuperior(RutasAdmin.PEDIDOS, "Pedidos", Icons.AutoMirrored.Filled.List),
        OpcionMenuSuperior(RutasAdmin.CLIENTES, "Clientes", Icons.Default.Person),
        OpcionMenuSuperior(RutasAdmin.CATALOGO, "Menú & Flota", Icons.Default.ShoppingCart)
    )

    val navegarA: (String) -> Unit = { destino ->
        navController.navigate(destino) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = ObsidianCanvas,
        topBar = {
            BarraSuperiorConMenu(
                titulo = "PizzeriaApp · Artisan Leña",
                subtitulo = "Personal: ${cuenta.nombre}",
                rutaActual = rutaActual,
                opciones = opciones,
                onSeleccionarRuta = navegarA,
                onActualizar = {
                    dashboardVm.generarResumenActualizado()
                    onSincronizarSistema()
                },
                onCerrarSesion = onCerrarSesion
            )
        },
        bottomBar = {
            NavigationBar(containerColor = SurfaceLow) {
                opciones.forEach { op ->
                    NavigationBarItem(
                        selected = rutaActual == op.ruta,
                        onClick = { navegarA(op.ruta) },
                        icon = { Icon(op.icono, contentDescription = op.titulo) },
                        label = { Text(op.titulo) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmberPrimary,
                            selectedTextColor = EmberPrimary,
                            indicatorColor = SurfaceHigh,
                            unselectedIconColor = WarmFlour.copy(alpha = 0.7f),
                            unselectedTextColor = WarmFlour.copy(alpha = 0.7f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = RutasAdmin.INICIO,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            enterTransition = { fadeIn(tween(260)) },
            exitTransition = { fadeOut(tween(210)) }
        ) {
            composable(RutasAdmin.INICIO) {
                AdminDashboardScreen(
                    nombreOperador = cuenta.nombre,
                    dashboardViewModel = dashboardVm,
                    estadoSistema = estadoSistema,
                    onAbrirNuevoPedido = { onAbrirNuevoPedido(null, 0) },
                    onAbrirSeguimiento = onAbrirSeguimiento,
                    onSincronizarSistema = onSincronizarSistema,
                    onEmitirPromocionService = onNotificarPromocion,
                    onIrInventario = {
                        catalogoVm.cambiarSubseccion(SubseccionCatalogo.INVENTARIO)
                        navegarA(RutasAdmin.CATALOGO)
                    }
                )
            }
            composable(RutasAdmin.PEDIDOS) {
                PedidosGestionScreen(
                    viewModel = pedidosVm,
                    onNuevoPedido = { onAbrirNuevoPedido(null, 0) },
                    onPedidoNotificable = onNotificarPedido,
                    onCompartirPedido = onCompartirPedido,
                    onLlamarTelefono = onLlamarTelefono
                )
            }
            composable(RutasAdmin.CLIENTES) {
                ClientesScreen(
                    viewModel = clientesVm,
                    onLlamarCliente = onLlamarTelefono,
                    onCrearPedidoParaCliente = { cliId -> onAbrirNuevoPedido(cliId, 0) }
                )
            }
            composable(RutasAdmin.CATALOGO) {
                CatalogoLogisticaScreen(
                    viewModel = catalogoVm,
                    onLlamarRepartidor = onLlamarTelefono
                )
            }
        }
    }
}

/**
 * Contenedor principal con Navigation Compose (`Fade In / Fade Out`) para el **Portal Cliente**.
 */
@Composable
fun ClienteMainScreen(
    cuenta: CuentaUsuario,
    viewModelFactory: ViewModelProvider.Factory,
    onPersonalizarPizza: (clienteId: String?, pizzaId: Int) -> Unit,
    onNotificarPedido: (Pedido) -> Unit,
    onCompartirPedido: (Pedido) -> Unit,
    onLlamarTelefono: (String) -> Unit,
    onCerrarSesion: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val rutaActual = backStack?.destination?.route ?: RutasCliente.MENU

    val dashboardVm: DashboardViewModel = viewModel(factory = viewModelFactory)
    val clientesVm: ClientesViewModel = viewModel(factory = viewModelFactory)
    val catalogoVm: CatalogoLogisticaViewModel = viewModel(factory = viewModelFactory)
    val pedidosVm: PedidosViewModel = viewModel(factory = viewModelFactory)

    val opciones = listOf(
        OpcionMenuSuperior(RutasCliente.MENU, "Menú", Icons.Default.ShoppingCart),
        OpcionMenuSuperior(RutasCliente.MIS_PEDIDOS, "Mis Pedidos", Icons.AutoMirrored.Filled.List),
        OpcionMenuSuperior(RutasCliente.ALERTAS, "Alertas", Icons.Default.Notifications),
        OpcionMenuSuperior(RutasCliente.PERFIL, "Perfil", Icons.Default.Person)
    )

    val navegarA: (String) -> Unit = { destino ->
        navController.navigate(destino) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = ObsidianCanvas,
        topBar = {
            BarraSuperiorConMenu(
                titulo = "Artisan Leña · Clientes",
                subtitulo = "Hola, ${cuenta.nombre}",
                rutaActual = rutaActual,
                opciones = opciones,
                onSeleccionarRuta = navegarA,
                onActualizar = { dashboardVm.generarResumenActualizado() },
                onCerrarSesion = onCerrarSesion
            )
        },
        bottomBar = {
            NavigationBar(containerColor = SurfaceLow) {
                opciones.forEach { op ->
                    NavigationBarItem(
                        selected = rutaActual == op.ruta,
                        onClick = { navegarA(op.ruta) },
                        icon = { Icon(op.icono, contentDescription = op.titulo) },
                        label = { Text(op.titulo) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmberPrimary,
                            selectedTextColor = EmberPrimary,
                            indicatorColor = SurfaceHigh,
                            unselectedIconColor = WarmFlour.copy(alpha = 0.7f),
                            unselectedTextColor = WarmFlour.copy(alpha = 0.7f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = RutasCliente.MENU,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            enterTransition = { fadeIn(tween(260)) },
            exitTransition = { fadeOut(tween(210)) }
        ) {
            composable(RutasCliente.MENU) {
                ClienteMenuScreen(
                    cuenta = cuenta,
                    catalogoViewModel = catalogoVm,
                    pedidosViewModel = pedidosVm,
                    onPersonalizarPizza = onPersonalizarPizza,
                    onPedidoConfirmado = { ped ->
                        onNotificarPedido(ped)
                        navegarA(RutasCliente.MIS_PEDIDOS)
                    }
                )
            }
            composable(RutasCliente.MIS_PEDIDOS) {
                ClienteMisPedidosScreen(
                    cuenta = cuenta,
                    pedidosViewModel = pedidosVm,
                    onCompartirPedido = onCompartirPedido,
                    onLlamarRepartidor = onLlamarTelefono
                )
            }
            composable(RutasCliente.ALERTAS) {
                ClienteAlertasScreen(cuenta = cuenta, dashboardViewModel = dashboardVm)
            }
            composable(RutasCliente.PERFIL) {
                ClientePerfilScreen(
                    cuenta = cuenta,
                    clientesViewModel = clientesVm,
                    onCerrarSesion = onCerrarSesion
                )
            }
        }
    }
}
