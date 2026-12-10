package cl.duocuc.pagoflex.app.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface CompromisoApi {

    @GET("api/empresas")
    suspend fun listarEmpresas(): List<EmpresaResponse>

    @GET("api/compromisos")
    suspend fun listarCompromisos(): List<CompromisoResponse>

    @GET("api/compromisos/usuario/{idUsuario}")
    suspend fun compromisosDeUsuario(@Path("idUsuario") idUsuario: Long): List<CompromisoResponse>

    @POST("api/compromisos")
    suspend fun registrarCompromiso(@Body datos: NuevoCompromisoRequest): CompromisoResponse

    @PUT("api/compromisos/{id}/anular")
    suspend fun anularCompromiso(@Path("id") id: Long, @Body datos: AnularRequest): CompromisoResponse

    @PUT("api/compromisos/usuario/{idUsuario}/datos")
    suspend fun actualizarDatosUsuario(@Path("idUsuario") idUsuario: Long, @Body datos: DatosUsuarioRequest)

    @GET("api/pagos")
    suspend fun listarPagos(): List<PagoResponse>

    @GET("api/pagos/usuario/{idUsuario}")
    suspend fun pagosDeUsuario(@Path("idUsuario") idUsuario: Long): List<PagoResponse>

    @POST("api/pagos")
    suspend fun pagar(@Body datos: NuevoPagoRequest): PagoResponse

    @GET("api/reportes")
    suspend fun listarReportes(): List<ReporteResponse>

    @GET("api/reportes/usuario/{idUsuario}")
    suspend fun reportesDeUsuario(@Path("idUsuario") idUsuario: Long): List<ReporteResponse>

    @POST("api/reportes")
    suspend fun crearReporte(@Body datos: NuevoReporteRequest): ReporteResponse

    @PUT("api/reportes/{id}/tomar")
    suspend fun tomarReporte(@Path("id") id: Long, @Body datos: TomarReporteRequest): ReporteResponse

    @PUT("api/reportes/{id}/resolver")
    suspend fun resolverReporte(@Path("id") id: Long, @Body datos: ResolverReporteRequest): ReporteResponse

    @GET("api/logros/usuario/{idUsuario}")
    suspend fun logrosDeUsuario(@Path("idUsuario") idUsuario: Long): List<LogroDatos>

    @POST("api/logros")
    suspend fun otorgarLogro(@Body datos: LogroDatos)
}
