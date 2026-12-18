package es.lasalle.showstream

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun Poster(serie: Serie, grande: Boolean) {
    val defecto = painterResource(R.drawable.logo)
    AsyncImage(
        model = if (grande) serie.poster else serie.foto,
        contentDescription = "Póster de la serie ${serie.nombre}",
        fallback = defecto, error = defecto, placeholder = defecto,
        contentScale = ContentScale.Fit,
        modifier = if (grande) Modifier.fillMaxWidth().height(205.dp) else Modifier.size(72.dp, 100.dp)
    )
}

@Composable
fun Lista(estado: Estado, abrir: (Int) -> Unit, salir: () -> Unit, reintentar: () -> Unit) {
    Column(Modifier.fillMaxSize().testTag("lista").padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Series", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            TextButton(onClick = salir, enabled = !estado.ocupado) { Text("Cerrar sesión") }
        }
        if (estado.series.isEmpty()) {
            Mensaje(estado, reintentar)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(estado.series, key = { _, serie -> serie.id }) { indice, serie ->
                    Card(onClick = { abrir(serie.id) }, modifier = Modifier.fillMaxWidth().testTag("serie$indice")) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Poster(serie, false)
                            Text(serie.nombre, Modifier.padding(start = 16.dp),
                                style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Mensaje(estado: Estado, reintentar: () -> Unit) {
    Column(Modifier.fillMaxSize().semantics { liveRegion = LiveRegionMode.Polite },
        Arrangement.Center, Alignment.CenterHorizontally) {
        if (estado.cargando) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text("Cargando series…")
        } else {
            Text(estado.error ?: "No hay series disponibles")
            Button(onClick = reintentar) { Text("Reintentar") }
        }
    }
}

@Composable
fun Detalle(serie: Serie, volver: () -> Unit) {
    val contexto = LocalContext.current
    Column(Modifier.fillMaxSize().testTag("detalle").verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(onClick = volver) { Text("Volver a la lista") }
        Poster(serie, true)
        Text(serie.nombre, style = MaterialTheme.typography.headlineSmall)
        Text("Géneros: " + serie.generos.ifBlank { "No disponible" })
        Text("Estreno: " + (serie.estreno ?: "No disponible"))
        Text("Puntuación: " + (serie.nota?.toString() ?: "No disponible"))
        Text("Estado: " + (serie.estado ?: "No disponible"))
        Text("Idioma: " + (serie.idioma ?: "No disponible"))
        if (!serie.web.isNullOrBlank()) {
            Button(onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(serie.web))
                try {
                    contexto.startActivity(intent)
                } catch (e: android.content.ActivityNotFoundException) {
                    android.widget.Toast.makeText(contexto, "No hay navegador disponible",
                        android.widget.Toast.LENGTH_SHORT).show()
                }
            }) { Text("Más info (sitio oficial)") }
        }
        Text("Resumen", style = MaterialTheme.typography.titleMedium)
        Text(serie.resumen?.takeIf { it.isNotBlank() } ?: "No disponible")
    }
}
