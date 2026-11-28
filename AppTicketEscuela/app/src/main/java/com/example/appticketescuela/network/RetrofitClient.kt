package com.example.appticketescuela.network

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface TicketBackendService {
    @GET("api/tickets")
    suspend fun obtenerTickets(): Response<List<TicketBackend>>

    @POST("api/tickets")
    suspend fun enviarTicket(@Body ticket: TicketBackend): Response<TicketBackend>

    @DELETE("api/tickets/{id}")
    suspend fun eliminarTicket(@Path("id") id: Long): Response<Unit>
}

interface FeriadosChileService {
    @GET("api/v3/NextPublicHolidays/CL")
    suspend fun obtenerProximosFeriados(): Response<List<FeriadoChileDto>>
}

object RetrofitClient {
    private const val BASE_URL_BACKEND = "https://mpaz-tickets-api.onrender.com/"
    private const val BASE_URL_FERIADOS = "https://date.nager.at/"

    val backendService: TicketBackendService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_BACKEND)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TicketBackendService::class.java)
    }

    val feriadosService: FeriadosChileService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_FERIADOS)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FeriadosChileService::class.java)
    }
}