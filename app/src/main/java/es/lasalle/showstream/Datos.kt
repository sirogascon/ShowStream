package es.lasalle.showstream

import android.content.Context
import androidx.core.text.HtmlCompat
import androidx.room.*
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

data class Imagen(val medium: String?, val original: String?)
data class Puntuacion(val average: Double?)
data class SerieApi(
    val id: Int?, val name: String?, val image: Imagen?, val genres: List<String>?,
    val premiered: String?, val status: String?, val language: String?,
    val rating: Puntuacion?, val summary: String?, val officialSite: String?
)

@Entity(tableName = "series")
data class Serie(
    @PrimaryKey val id: Int, val nombre: String, val foto: String?, val poster: String?,
    val generos: String, val estreno: String?, val estado: String?, val idioma: String?,
    val nota: Double?, val resumen: String?, val web: String?
)

@Dao
interface SerieDao {
    @Query("SELECT * FROM series ORDER BY id")
    suspend fun obtenerTodas(): List<Serie>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(series: List<Serie>)

    @Query("DELETE FROM series")
    suspend fun borrar()
}

@Database(entities = [Serie::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun serieDao(): SerieDao
}

interface TvMazeApi {
    @GET("shows")
    suspend fun series(): List<SerieApi>
}

data class Usuario(val email: String, val password: String)
data class Respuesta(val ok: Boolean, val token: String?)

interface LoginApi {
    @POST("login")
    suspend fun login(@Header("X-Api-Key") clave: String, @Body usuario: Usuario): Respuesta

    @POST("register")
    suspend fun registro(@Header("X-Api-Key") clave: String, @Body usuario: Usuario): Respuesta
}

class Repositorio(context: Context) {
    private val dao = Room.databaseBuilder(context, AppDatabase::class.java, "series.db")
        .build().serieDao()
    private val sesion = context.getSharedPreferences("sesion", Context.MODE_PRIVATE)

    private val tv = Retrofit.Builder()
        .baseUrl("https://api.tvmaze.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build().create(TvMazeApi::class.java)

    private val auth = Retrofit.Builder()
        .baseUrl("https://authfunction-vqjksimkta-ew.a.run.app/")
        .addConverterFactory(GsonConverterFactory.create())
        .build().create(LoginApi::class.java)

    fun haySesion() = sesion.getBoolean("activa", false)

    suspend fun entrar(usuario: Usuario): Boolean {
        val respuesta = auth.login(BuildConfig.AUTH_API_KEY, usuario)
        if (respuesta.ok) sesion.edit().putBoolean("activa", true).apply()
        return respuesta.ok
    }

    suspend fun registrar(usuario: Usuario) = auth.registro(BuildConfig.AUTH_API_KEY, usuario).ok

    suspend fun salir() {
        dao.borrar()
        sesion.edit().clear().apply()
    }

    suspend fun locales() = dao.obtenerTodas()

    suspend fun descargar(): List<Serie> {
        val lista = tv.series().mapNotNull { s ->
            val id = s.id ?: return@mapNotNull null
            val texto = s.summary?.let {
                HtmlCompat.fromHtml(it, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()
            }
            Serie(id, s.name ?: "No disponible", s.image?.medium ?: s.image?.original,
                s.image?.original ?: s.image?.medium, s.genres.orEmpty().joinToString(),
                s.premiered, s.status, s.language, s.rating?.average, texto, s.officialSite)
        }
        if (lista.isNotEmpty()) dao.insertar(lista)
        return lista
    }
}
