package com.example.pizzeriaeft

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaeft.model.CategoriaPizza
import com.example.pizzeriaeft.model.Cliente
import com.example.pizzeriaeft.model.EstadoPedido
import com.example.pizzeriaeft.model.ItemPedido
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.model.PizzaProducto
import com.example.pizzeriaeft.repository.AuthRepositoryLocal
import com.example.pizzeriaeft.view.AuthScreen
import com.example.pizzeriaeft.view.components.PedidoExpandibleCard
import com.example.pizzeriaeft.view.theme.PizzeriaEftTheme
import com.example.pizzeriaeft.viewmodel.AuthViewModel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas instrumentadas de interfaz Jetpack Compose utilizando [createComposeRule].
 * Verifica validación de formularios en tiempo real, accesos rápidos y expansión interactiva
 * de tarjetas en listas.
 */
@RunWith(AndroidJUnit4::class)
class InterfazComposeInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun authScreen_validaCorreoEnTiempoRealYHabilitaBotonConAccesoRapido() {
        AuthRepositoryLocal.reiniciarDatosBase()
        val authVm = AuthViewModel(authRepository = AuthRepositoryLocal, demoraSimuladaMs = 0L)

        composeRule.setContent {
            PizzeriaEftTheme {
                AuthScreen(viewModel = authVm, onOtpEmitido = { _, _ -> })
            }
        }

        // Estado inicial: botón Ingresar deshabilitado
        composeRule.onNodeWithText("Napoli Brava").assertIsDisplayed()
        composeRule.onNodeWithText("Ingresar").assertIsNotEnabled()

        // Escribir un correo inválido muestra error en tiempo real
        composeRule.onNodeWithText("Correo electrónico").performTextInput("correo-sin-arroba")
        composeRule.onNodeWithText("Ingresar").assertIsNotEnabled()

        // Usar botón rápido Personal rellena credenciales válidas y habilita Ingresar
        composeRule.onNodeWithText("Personal").performClick()
        composeRule.onNodeWithText("Ingresar").assertIsEnabled()
    }

    @Test
    fun pedidoExpandibleCard_despliegaDetalleYEjecutaAvanceDeEstado() {
        val cliente = Cliente(
            id = "cli-ui-1",
            nombre = "Carolina Delgado",
            telefono = "+56 9 8123 4567",
            correo = "carolina@pizzeria.cl",
            direccion = "Av. Providencia 1420"
        )
        val pizza = PizzaProducto(
            id = 99,
            nombre = "Margherita di Bufala",
            subtitulo = "Clásica",
            descripcion = "Horno a leña",
            precioBase = 12990,
            ingredientes = listOf("Masa Madre", "Mozzarella"),
            categoria = CategoriaPizza.ROJAS
        )
        val pedido = Pedido(
            id = "PIZ901",
            cliente = cliente,
            items = listOf(ItemPedido(pizza = pizza, cantidad = 1)),
            estado = EstadoPedido.EN_PREPARACION
        )

        var avanzo = false
        composeRule.setContent {
            PizzeriaEftTheme {
                PedidoExpandibleCard(
                    pedido = pedido,
                    modoPersonal = true,
                    destacado = false,
                    onAvanzarEstado = { avanzo = true },
                    onCompartir = {},
                    onLlamar = {}
                )
            }
        }

        composeRule.onNodeWithText("Pedido #PIZ901").assertIsDisplayed()
        composeRule.onNodeWithText("Detalle ▼").assertIsDisplayed()

        // Tocar la tarjeta despliega el detalle con AnimatedVisibility y muestra botón de avance
        composeRule.onNodeWithText("Pedido #PIZ901").performClick()
        composeRule.onNodeWithText("DETALLE DEL PEDIDO (1 u.)").assertIsDisplayed()
        composeRule.onNodeWithText("Avanzar a Listo →").assertIsDisplayed().performClick()

        assertTrue("El callback onAvanzarEstado debe ejecutarse al pulsar el botón", avanzo)
    }
}
