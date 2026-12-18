package es.lasalle.showstream

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import retrofit2.HttpException

data class Estado(
    val sesion: Boolean,
    val ocupado: Boolean = false,
    val aviso: String? = null,
    val series: List<Serie> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null,
    val registrado: Boolean = false
)

class SeriesViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repositorio(app)
    private val _estado = MutableStateFlow(Estado(repo.haySesion()))
    val estado = _estado.asStateFlow()
    private var descarga: Job? = null

    init {
        if (repo.haySesion()) cargar()
    }

    fun quitarAviso() {
        _estado.update { it.copy(aviso = null, registrado = false) }
    }

    fun enviar(email: String, clave: String, registro: Boolean) {
        if (_estado.value.ocupado) return
        viewModelScope.launch {
            _estado.update { it.copy(ocupado = true, aviso = null) }
            try {
                val usuario = Usuario(email.trim(), clave)
                if (registro) {
                    if (repo.registrar(usuario)) {
                        _estado.update { it.copy(registrado = true) }
                    } else _estado.update { it.copy(aviso = "No se pudo crear la cuenta") }
                } else if (repo.entrar(usuario)) {
                    _estado.value = Estado(true)
                    cargar()
                } else _estado.update { it.copy(aviso = "Correo o contraseña incorrectos") }
            } catch (e: HttpException) {
                val texto = when (e.code()) {
                    401 -> "Correo o contraseña incorrectos"
                    409 -> "Este correo ya está registrado"
                    else -> "No se pudo completar la solicitud. Inténtalo de nuevo"
                }
                _estado.update { it.copy(aviso = texto) }
            } catch (e: java.io.IOException) {
                _estado.update { it.copy(aviso = "No se pudo conectar. Comprueba tu conexión") }
            } finally {
                _estado.update { it.copy(ocupado = false) }
            }
        }
    }

    fun cargar() {
        if (descarga?.isActive == true) return
        descarga = viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val guardadas = repo.locales()
                if (guardadas.isNotEmpty()) {
                    _estado.update { it.copy(series = guardadas, cargando = false) }
                }
                val lista = repo.descargar()
                if (lista.isNotEmpty()) _estado.update { it.copy(series = lista) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_estado.value.series.isEmpty()) {
                    _estado.update { it.copy(error = "Error al cargar las series. Verifica tu conexión") }
                }
            }
            _estado.update { it.copy(cargando = false) }
        }
    }

    fun salir() {
        viewModelScope.launch {
            _estado.update { it.copy(ocupado = true) }
            descarga?.cancelAndJoin()
            repo.salir()
            _estado.value = Estado(false)
        }
    }
}
