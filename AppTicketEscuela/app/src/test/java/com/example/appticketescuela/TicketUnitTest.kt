package com.example.appticketescuela

import com.example.appticketescuela.data.Ticket
import com.example.appticketescuela.network.FeriadoChileDto
import com.example.appticketescuela.network.TicketBackend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TicketUnitTest {

    @Test
    fun validarValoresPorDefectoDeTicket() {
        val ticket = Ticket(
            titulo = "Fuga de agua",
            descripcion = "Llave rota en baño 1er piso",
            prioridad = "Alta"
        )

        assertEquals("Pendiente", ticket.estado)
        assertFalse(ticket.sincronizado)
        assertEquals(null, ticket.rutaFoto)
    }

    @Test
    fun validarCambioDeEstadoYReapertura() {
        val ticketInicial = Ticket(
            titulo = "Luz sala 2",
            descripcion = "Tubo fluorescente quemado",
            prioridad = "Baja"
        )

        val resuelto = ticketInicial.copy(estado = "Resuelto", sincronizado = true)
        assertEquals("Resuelto", resuelto.estado)
        assertTrue(resuelto.sincronizado)

        val reabierto = resuelto.copy(estado = "Pendiente")
        assertEquals("Pendiente", reabierto.estado)
    }

    @Test
    fun validarMapeoDeTicketLocalADtoRemoto() {
        val ticketLocal = Ticket(
            titulo = "Proyector dañado",
            descripcion = "No da imagen HDMI",
            prioridad = "Media",
            estado = "Pendiente"
        )

        val dto = TicketBackend(
            titulo = ticketLocal.titulo,
            descripcion = ticketLocal.descripcion,
            prioridad = ticketLocal.prioridad,
            estado = ticketLocal.estado
        )

        assertEquals("Proyector dañado", dto.titulo)
        assertEquals("Media", dto.prioridad)
        assertEquals("Pendiente", dto.estado)
    }

    @Test
    fun validarModeloApiExternaFeriadosChile() {
        val feriado = FeriadoChileDto(
            fecha = "2026-12-08",
            nombreLocal = "Inmaculada Concepción",
            nombreInternacional = "Immaculate Conception"
        )

        assertEquals("2026-12-08", feriado.fecha)
        assertEquals("Inmaculada Concepción", feriado.nombreLocal)
    }

    @Test
    fun validarFiltradoYKpisDeTickets() {
        val lista = listOf(
            Ticket(id = 1, titulo = "T1", descripcion = "D1", prioridad = "Alta", estado = "Pendiente"),
            Ticket(id = 2, titulo = "T2", descripcion = "D2", prioridad = "Baja", estado = "Resuelto"),
            Ticket(id = 3, titulo = "T3", descripcion = "D3", prioridad = "Alta", estado = "Resuelto")
        )

        val urgentesActivos = lista.count { it.prioridad == "Alta" && it.estado != "Resuelto" }
        val resueltos = lista.count { it.estado == "Resuelto" }

        assertEquals(3, lista.size)
        assertEquals(1, urgentesActivos)
        assertEquals(2, resueltos)
    }
}