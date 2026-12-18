package es.lasalle.showstream

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val colores = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFF5DDBC2))
                else lightColorScheme(primary = Color(0xFF00685D))
            MaterialTheme(colorScheme = colores) { ShowStream() }
        }
    }
}

@Composable
fun ShowStream(vm: SeriesViewModel = viewModel()) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val mensajes = remember { SnackbarHostState() }

    LaunchedEffect(estado.aviso) {
        estado.aviso?.let {
            mensajes.showSnackbar(it)
            vm.quitarAviso()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(mensajes) }) { margen ->
        NavHost(nav, startDestination = "inicio", modifier = Modifier.padding(margen)) {
            composable("inicio") {
                Splash()
                LaunchedEffect(Unit) {
                    delay(2000)
                    nav.navigate(if (estado.sesion) "lista" else "login") {
                        popUpTo("inicio") { inclusive = true }
                    }
                }
            }
            composable("login") {
                LaunchedEffect(estado.sesion) {
                    if (estado.sesion) nav.navigate("lista") {
                        popUpTo("login") { inclusive = true }
                    }
                }
                Acceso(false, estado.ocupado, { email, clave -> vm.enviar(email, clave, false) },
                    { nav.navigate("registro") })
            }
            composable("registro") {
                LaunchedEffect(estado.registrado) {
                    if (estado.registrado) {
                        vm.quitarAviso()
                        nav.popBackStack()
                    }
                }
                Acceso(true, estado.ocupado, { email, clave -> vm.enviar(email, clave, true) },
                    { nav.popBackStack() })
            }
            composable("lista") {
                LaunchedEffect(estado.sesion) {
                    if (!estado.sesion) nav.navigate("login") {
                        popUpTo("lista") { inclusive = true }
                    }
                }
                Lista(estado, { id -> if (!estado.ocupado) nav.navigate("detalle/$id") },
                    vm::salir, vm::cargar)
            }
            composable("detalle/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
                val id = it.arguments?.getInt("id")
                val serie = estado.series.find { s -> s.id == id }
                if (serie != null) Detalle(serie) { nav.popBackStack() }
                else Mensaje(estado, vm::cargar)
            }
        }
    }
}
