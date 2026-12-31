package com.foodhelp.app.feature.recetas.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.core.network.LocalDateSerializer
import com.foodhelp.app.feature.recetas.domain.RecetaSugerida
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class RecetasRepositorioTest {
    private lateinit var server: MockWebServer
    private lateinit var repositorio: RecetasRepositorio

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        serializersModule = SerializersModule {
            contextual(LocalDate::class, LocalDateSerializer)
        }
    }

    @Before
    fun preparar() {
        server = MockWebServer()
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        repositorio = RecetasRepositorioImpl(
            retrofit.create(RecetasApi::class.java),
            ApiErrorParser(json)
        )
    }

    @After
    fun limpiar() {
        server.shutdown()
    }

    @Test
    fun `obtenerSugerencias consulta el endpoint y mapea los campos`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                [
                  {
                    "id": 716429,
                    "title": "Pasta with Garlic",
                    "image": "https://img.spoonacular.com/recipes/716429-312x231.jpg",
                    "missedIngredientCount": 1
                  },
                  {
                    "id": 123,
                    "title": "Tostadas",
                    "image": null,
                    "missedIngredientCount": 0
                  }
                ]
                """.trimIndent()
            )
        )

        val resultado = repositorio.obtenerSugerencias(revisionInventario = 0)

        val sugerencias = (resultado as ApiResult.Exito).datos
        assertEquals(2, sugerencias.size)
        assertEquals(716429, sugerencias[0].id)
        assertEquals("Pasta with Garlic", sugerencias[0].titulo)
        assertEquals(
            "https://img.spoonacular.com/recipes/716429-312x231.jpg",
            sugerencias[0].imagen
        )
        assertEquals(1, sugerencias[0].faltanIngredientes)
        assertEquals(null, sugerencias[1].imagen)
        assertEquals(0, sugerencias[1].faltanIngredientes)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/recetas/sugerencias", request.path)
    }

    @Test
    fun `sugerencias en cache con la misma revision no vuelven a consultar`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """[{"id":1,"title":"Receta","missedIngredientCount":0}]"""
            )
        )

        val primera = repositorio.obtenerSugerencias(revisionInventario = 0)
        val segunda = repositorio.obtenerSugerencias(revisionInventario = 0)

        assertEquals(primera, segunda)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `sugerencias se vuelven a pedir cuando cambia la revision`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """[{"id":1,"title":"Receta","missedIngredientCount":0}]"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """[{"id":2,"title":"Otra","missedIngredientCount":2}]"""
            )
        )

        repositorio.obtenerSugerencias(revisionInventario = 0)
        val resultado = repositorio.obtenerSugerencias(revisionInventario = 1)

        val sugerencias = (resultado as ApiResult.Exito).datos
        assertEquals(listOf(2), sugerencias.map { it.id })
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `forzar vuelve a pedir aunque la revision sea la misma`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """[{"id":1,"title":"Receta","missedIngredientCount":0}]"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """[{"id":2,"title":"Otra","missedIngredientCount":1}]"""
            )
        )

        repositorio.obtenerSugerencias(revisionInventario = 0)
        val resultado = repositorio.obtenerSugerencias(revisionInventario = 0, forzar = true)

        assertEquals(2, (resultado as ApiResult.Exito).datos.first().id)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `limpiarDatosHogar borra las sugerencias en memoria`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """[{"id":1,"title":"Receta","missedIngredientCount":0}]"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("[]")
        )

        repositorio.obtenerSugerencias(revisionInventario = 0)
        repositorio.limpiarDatosHogar()
        val resultado = repositorio.obtenerSugerencias(revisionInventario = 0)

        assertEquals(ApiResult.Exito(emptyList<RecetaSugerida>()), resultado)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `sugerencias propaga el inventario vacio y no lo guarda en cache`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(400)
                .setBody(
                    """{"error":"El inventario del hogar está vacío","codigo":"INVENTARIO_VACIO"}"""
                )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """[{"id":1,"title":"Receta","missedIngredientCount":0}]"""
            )
        )

        val error = repositorio.obtenerSugerencias(revisionInventario = 0)
        val despues = repositorio.obtenerSugerencias(revisionInventario = 0)

        assertEquals(
            CodigoError.INVENTARIO_VACIO,
            (error as ApiResult.Error).error.codigo
        )
        assertTrue(despues is ApiResult.Exito)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `obtenerReceta consulta el detalle y mapea ingredientes y pasos`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "id": 716429,
                  "title": "Pasta with Garlic",
                  "image": "https://img.spoonacular.com/recipes/716429-312x231.jpg",
                  "readyInMinutes": 25,
                  "servings": 4,
                  "ingredients": [
                    { "name": "pasta", "amount": 200.0, "unit": "g", "original": "200 g de pasta" }
                  ],
                  "steps": [
                    { "number": 1, "step": "Cook the pasta." },
                    { "number": 2, "step": "Serve." }
                  ]
                }
                """.trimIndent()
            )
        )

        val resultado = repositorio.obtenerReceta(716429)

        val receta = (resultado as ApiResult.Exito).datos
        assertEquals(716429, receta.id)
        assertEquals("Pasta with Garlic", receta.titulo)
        assertEquals(25, receta.minutos)
        assertEquals(4, receta.porciones)
        assertEquals(1, receta.ingredientes.size)
        assertEquals("pasta", receta.ingredientes[0].nombre)
        assertEquals(200.0, receta.ingredientes[0].cantidad!!, 0.0)
        assertEquals("g", receta.ingredientes[0].unidad)
        assertEquals("200 g de pasta", receta.ingredientes[0].original)
        assertEquals(listOf(1, 2), receta.pasos.map { it.numero })
        assertEquals("Cook the pasta.", receta.pasos[0].texto)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/recetas/716429", request.path)
    }

    @Test
    fun `obtenerReceta tolera campos opcionales nulos y listas vacias`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"id":1,"title":"Simple","image":null,"readyInMinutes":null,"servings":null}"""
            )
        )

        val resultado = repositorio.obtenerReceta(1)

        val receta = (resultado as ApiResult.Exito).datos
        assertEquals(null, receta.imagen)
        assertEquals(null, receta.minutos)
        assertEquals(null, receta.porciones)
        assertTrue(receta.ingredientes.isEmpty())
        assertTrue(receta.pasos.isEmpty())
    }

    @Test
    fun `obtenerReceta propaga receta no encontrada`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(404)
                .setBody("""{"error":"No existe","codigo":"RECETA_NO_ENCONTRADA"}""")
        )

        val resultado = repositorio.obtenerReceta(99)

        assertEquals(
            CodigoError.RECETA_NO_ENCONTRADA,
            (resultado as ApiResult.Error).error.codigo
        )
    }

    @Test
    fun `obtenerReceta propaga el proveedor no disponible`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(502)
                .setBody(
                    """{"error":"Spoonacular no disponible","codigo":"SERVICIO_EXTERNO_NO_DISPONIBLE"}"""
                )
        )

        val resultado = repositorio.obtenerReceta(99)

        assertEquals(
            CodigoError.SERVICIO_EXTERNO_NO_DISPONIBLE,
            (resultado as ApiResult.Error).error.codigo
        )
    }
}
