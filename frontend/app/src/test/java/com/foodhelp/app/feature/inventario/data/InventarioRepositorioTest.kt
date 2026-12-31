package com.foodhelp.app.feature.inventario.data

import com.foodhelp.app.core.network.ApiErrorParser
import com.foodhelp.app.core.network.ApiResult
import com.foodhelp.app.core.network.CodigoError
import com.foodhelp.app.core.network.LocalDateSerializer
import com.foodhelp.app.feature.inventario.domain.CambiosArticulo
import com.foodhelp.app.feature.inventario.domain.Categoria
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class InventarioRepositorioTest {
    private lateinit var server: MockWebServer
    private lateinit var repositorio: InventarioRepositorio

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
        repositorio = InventarioRepositorioImpl(
            retrofit.create(InventarioApi::class.java),
            ApiErrorParser(json)
        )
    }

    @After
    fun limpiar() {
        server.shutdown()
    }

    @Test
    fun `limpiarDatosHogar deja la revision en cero`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                articuloJson(id = "a1", nombre = "Leche")
            )
        )
        repositorio.crearArticulo(
            nombre = "Leche",
            fechaVencimiento = LocalDate.of(2026, 12, 31),
            cantidad = 1,
            categoria = Categoria.LACTEOS,
            nombreIngles = null
        )
        val revisionAntes = repositorio.revision.value
        assertTrue(revisionAntes > 0)

        repositorio.limpiarDatosHogar()

        assertEquals(0, repositorio.revision.value)
    }

    @Test
    fun `pagina hasta recibir una pagina con menos de cien articulos`() = runTest {
        val primeraPagina = (1..100).joinToString(",", "[", "]") { indice ->
            articuloJson(id = "id-$indice", nombre = "Producto $indice")
        }
        val segundaPagina = "[${articuloJson(id = "id-101", nombre = "Producto 101")}]"
        server.enqueue(MockResponse().setResponseCode(200).setBody(primeraPagina))
        server.enqueue(MockResponse().setResponseCode(200).setBody(segundaPagina))

        val resultado = repositorio.obtenerInventario()

        val articulos = (resultado as ApiResult.Exito).datos
        assertEquals(101, articulos.size)
        assertEquals("Producto 101", articulos.last().nombre)
        val primera = server.takeRequest()
        assertEquals("/api/inventario", primera.requestUrl?.encodedPath)
        assertEquals("0", primera.requestUrl?.queryParameter("page"))
        assertEquals("100", primera.requestUrl?.queryParameter("size"))
        val segunda = server.takeRequest()
        assertEquals("1", segunda.requestUrl?.queryParameter("page"))
        assertEquals("100", segunda.requestUrl?.queryParameter("size"))
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `se detiene cuando la primera pagina trae menos de cien articulos`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                "[${articuloJson(id = "id-1", nombre = "Leche")}]"
            )
        )

        val resultado = repositorio.obtenerInventario()

        val articulos = (resultado as ApiResult.Exito).datos
        assertEquals(1, articulos.size)
        assertEquals(Categoria.LACTEOS, articulos.first().categoria)
        assertEquals(LocalDate.of(2026, 12, 20), articulos.first().fechaVencimiento)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `mapea el articulo con sus campos y categoria desconocida a otros`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                [
                  ${articuloJson(id = "a1", nombre = "Leche", categoria = "LACTEOS")},
                  ${articuloJson(id = "a2", nombre = "Raro", categoria = "INVENTADA")}
                ]
                """.trimIndent()
            )
        )

        val articulos = (repositorio.obtenerInventario() as ApiResult.Exito).datos

        assertEquals(Categoria.LACTEOS, articulos[0].categoria)
        assertEquals("milk", articulos[0].nombreIngles)
        assertEquals("h1", articulos[0].hogarId)
        assertEquals(Categoria.OTROS, articulos[1].categoria)
    }

    @Test
    fun `obtenerArticulo consulta el detalle y lo mapea`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                articuloJson(id = "a1", nombre = "Leche", cantidad = 4)
            )
        )

        val resultado = repositorio.obtenerArticulo("a1")

        val articulo = (resultado as ApiResult.Exito).datos
        assertEquals("Leche", articulo.nombre)
        assertEquals(4, articulo.cantidad)
        assertEquals("milk", articulo.nombreIngles)
        assertEquals(0, repositorio.revision.value)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/inventario/a1", request.path)
    }

    @Test
    fun `obtenerArticulo propaga el 404 sin subir la revision`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(404)
                .setBody("""{"error":"No existe","codigo":"ARTICULO_NO_ENCONTRADO"}""")
        )

        val resultado = repositorio.obtenerArticulo("a1")

        assertEquals(
            CodigoError.ARTICULO_NO_ENCONTRADO,
            (resultado as ApiResult.Error).error.codigo
        )
        assertEquals(0, repositorio.revision.value)
    }

    @Test
    fun `crearArticulo envia el cuerpo y sube la revision`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                articuloJson(id = "a1", nombre = "Arroz", cantidad = 3)
            )
        )
        val revisionInicial = repositorio.revision.value

        val resultado = repositorio.crearArticulo(
            nombre = "Arroz",
            fechaVencimiento = LocalDate.of(2026, 12, 20),
            cantidad = 3,
            categoria = Categoria.DESPENSA,
            nombreIngles = "  rice  "
        )

        val articulo = (resultado as ApiResult.Exito).datos
        assertEquals("a1", articulo.id)
        assertEquals(3, articulo.cantidad)
        assertEquals(revisionInicial + 1, repositorio.revision.first())
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/inventario", request.path)
        val cuerpo = json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("Arroz", cuerpo.getValue("nombre").jsonPrimitive.content)
        assertEquals("2026-12-20", cuerpo.getValue("fechaVencimiento").jsonPrimitive.content)
        assertEquals("3", cuerpo.getValue("cantidad").jsonPrimitive.content)
        assertEquals("DESPENSA", cuerpo.getValue("categoria").jsonPrimitive.content)
        assertEquals("rice", cuerpo.getValue("nombreIngles").jsonPrimitive.content)
    }

    @Test
    fun `crearArticulo omite nombreIngles vacio y no sube revision si falla`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(400)
                .setBody("""{"error":"La fecha es pasada","codigo":"FECHA_VENCIMIENTO_PASADA"}""")
        )

        val resultado = repositorio.crearArticulo(
            nombre = "Arroz",
            fechaVencimiento = LocalDate.of(2020, 1, 1),
            cantidad = 1,
            categoria = Categoria.OTROS,
            nombreIngles = "   "
        )

        val error = (resultado as ApiResult.Error).error
        assertEquals(CodigoError.FECHA_VENCIMIENTO_PASADA, error.codigo)
        assertEquals(0, repositorio.revision.value)
        val cuerpo = json.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
        assertFalse(cuerpo.containsKey("nombreIngles"))
    }

    @Test
    fun `actualizarArticulo envia solo los campos modificados y sube la revision`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                articuloJson(id = "a1", nombre = "Leche Entera")
            )
        )

        val resultado = repositorio.actualizarArticulo(
            "a1",
            CambiosArticulo(nombre = "Leche Entera")
        )

        val articulo = (resultado as ApiResult.Exito).datos
        assertEquals("Leche Entera", articulo.nombre)
        assertEquals(1, repositorio.revision.value)
        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/inventario/a1", request.path)
        val cuerpo = json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("Leche Entera", cuerpo.getValue("nombre").jsonPrimitive.content)
        assertFalse(cuerpo.containsKey("fechaVencimiento"))
        assertFalse(cuerpo.containsKey("cantidad"))
        assertFalse(cuerpo.containsKey("categoria"))
        assertFalse(cuerpo.containsKey("nombreIngles"))
    }

    @Test
    fun `actualizarArticulo envia nombreIngles vacio para borrarlo`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                articuloJson(id = "a1", nombre = "Leche")
            )
        )

        repositorio.actualizarArticulo("a1", CambiosArticulo(nombreIngles = ""))

        val cuerpo = json.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
        assertEquals("", cuerpo.getValue("nombreIngles").jsonPrimitive.content)
        assertFalse(cuerpo.containsKey("nombre"))
    }

    @Test
    fun `actualizarArticulo propaga el error sin subir la revision`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(404)
                .setBody("""{"error":"No existe","codigo":"ARTICULO_NO_ENCONTRADO"}""")
        )

        val resultado = repositorio.actualizarArticulo(
            "a1",
            CambiosArticulo(nombre = "X")
        )

        assertEquals(
            CodigoError.ARTICULO_NO_ENCONTRADO,
            (resultado as ApiResult.Error).error.codigo
        )
        assertEquals(0, repositorio.revision.value)
    }

    @Test
    fun `eliminarArticulo llama al endpoint y sube la revision`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        val resultado = repositorio.eliminarArticulo("a1")

        assertEquals(ApiResult.Exito(Unit), resultado)
        assertEquals(1, repositorio.revision.value)
        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/inventario/a1", request.path)
    }

    @Test
    fun `eliminarArticulo propaga el 404 sin subir la revision`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(404)
                .setBody("""{"error":"No existe","codigo":"ARTICULO_NO_ENCONTRADO"}""")
        )

        val resultado = repositorio.eliminarArticulo("a1")

        assertEquals(
            CodigoError.ARTICULO_NO_ENCONTRADO,
            (resultado as ApiResult.Error).error.codigo
        )
        assertEquals(0, repositorio.revision.value)
    }

    @Test
    fun `restarCantidad envia la cantidad y sube la revision`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                articuloJson(id = "a1", nombre = "Leche", cantidad = 0)
            )
        )

        val resultado = repositorio.restarCantidad("a1", 2)

        val articulo = (resultado as ApiResult.Exito).datos
        assertEquals(0, articulo.cantidad)
        assertEquals(1, repositorio.revision.value)
        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/inventario/a1/restar", request.path)
        val cuerpo = json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("2", cuerpo.getValue("cantidad").jsonPrimitive.content)
    }

    @Test
    fun `propaga los errores de restar sin subir la revision`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(400)
                .setBody("""{"error":"No hay cantidad","codigo":"CANTIDAD_INSUFICIENTE"}""")
        )
        server.enqueue(
            MockResponse().setResponseCode(404)
                .setBody("""{"error":"No existe","codigo":"ARTICULO_NO_ENCONTRADO"}""")
        )

        val insuficiente = repositorio.restarCantidad("a1")
        val noEncontrado = repositorio.restarCantidad("a2")

        assertEquals(
            CodigoError.CANTIDAD_INSUFICIENTE,
            (insuficiente as ApiResult.Error).error.codigo
        )
        assertEquals(
            CodigoError.ARTICULO_NO_ENCONTRADO,
            (noEncontrado as ApiResult.Error).error.codigo
        )
        assertEquals(0, repositorio.revision.value)
        val primerRequest = server.takeRequest()
        val cuerpo = json.parseToJsonElement(primerRequest.body.readUtf8()).jsonObject
        assertEquals("1", cuerpo.getValue("cantidad").jsonPrimitive.content)
    }

    @Test
    fun `error de red en pagina intermedia devuelve error y descarta lo acumulado`() = runTest {
        val primeraPagina = (1..100).joinToString(",", "[", "]") { indice ->
            articuloJson(id = "id-$indice", nombre = "Producto $indice")
        }
        server.enqueue(MockResponse().setResponseCode(200).setBody(primeraPagina))
        server.enqueue(
            MockResponse().setResponseCode(500)
                .setBody("""{"error":"Algo salió mal","codigo":"ERROR_INTERNO"}""")
        )

        val resultado = repositorio.obtenerInventario()

        assertEquals(CodigoError.ERROR_INTERNO, (resultado as ApiResult.Error).error.codigo)
        assertEquals(2, server.requestCount)
    }

    private fun articuloJson(
        id: String,
        nombre: String,
        cantidad: Int = 2,
        categoria: String = "LACTEOS",
        fecha: String = "2026-12-20"
    ): String = """
        {
          "id": "$id",
          "nombre": "$nombre",
          "fechaVencimiento": "$fecha",
          "cantidad": $cantidad,
          "categoria": "$categoria",
          "hogarId": "h1",
          "nombreIngles": "milk"
        }
    """.trimIndent()
}
