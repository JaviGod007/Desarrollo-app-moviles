package com.example.appticketescuela.network

import com.google.gson.annotations.SerializedName

// Modelo para recibir los feriados de Chile desde la API externa (Nager.Date)
data class FeriadoChileDto(
    @SerializedName("date") val fecha: String,
    @SerializedName("localName") val nombreLocal: String,
    @SerializedName("name") val nombreIngles: String
)

// Modelo para enviar y recibir tickets hacia tu backend Spring Boot en Render
data class TicketBackend(
    val id: Long? = null,
    val titulo: String,
    val descripcion: String,
    val prioridad: String,
    val estado: String,
    val fotoUrl: String? = null // Viaja la imagen comprimida en Base64
)