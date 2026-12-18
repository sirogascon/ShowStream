package es.lasalle.showstream

import android.util.Patterns
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun Splash() {
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Image(painterResource(R.drawable.logo), null)
        Spacer(Modifier.height(12.dp))
        Text("ShowStream", style = MaterialTheme.typography.headlineLarge)
    }
}

@Composable
fun Acceso(registro: Boolean, ocupado: Boolean, enviar: (String, String) -> Unit, cambiar: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var repetir by remember { mutableStateOf("") }
    var validar by remember { mutableStateOf(false) }
    val malCorreo = !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val malClave = clave.isBlank() || (registro && clave.length < 8)
    val distintas = registro && repetir != clave

    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        Arrangement.Center, Alignment.CenterHorizontally) {
        Text(if (registro) "Crear cuenta" else "ShowStream", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth().testTag("email"),
            label = { Text("Email") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = validar && malCorreo,
            supportingText = { if (validar && malCorreo) Text("Introduce un email válido") })
        OutlinedTextField(clave, { clave = it }, Modifier.fillMaxWidth().testTag("clave"),
            label = { Text("Contraseña") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            isError = validar && malClave,
            supportingText = {
                if (validar && malClave) Text(if (registro) "Mínimo 8 caracteres" else "Introduce la contraseña")
            })
        if (registro) {
            OutlinedTextField(repetir, { repetir = it }, Modifier.fillMaxWidth(),
                label = { Text("Repetir contraseña") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                isError = validar && distintas,
                supportingText = { if (validar && distintas) Text("Las contraseñas no coinciden") })
        }
        Button(onClick = {
            validar = true
            if (!malCorreo && !malClave && !distintas) enviar(email, clave)
        }, enabled = !ocupado, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("entrar")) {
            Text(if (ocupado) "Espera…" else if (registro) "Registrarse" else "Iniciar sesión")
        }
        TextButton(onClick = cambiar, enabled = !ocupado) {
            Text(if (registro) "Volver al inicio de sesión" else "Registrarse")
        }
    }
}
