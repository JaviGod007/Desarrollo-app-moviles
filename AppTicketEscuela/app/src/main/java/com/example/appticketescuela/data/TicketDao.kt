package com.example.appticketescuela.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlin.jvm.JvmSuppressWildcards

@Dao
@JvmSuppressWildcards
interface TicketDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTicket(ticket: Ticket): Long

    @Update
    suspend fun actualizarTicket(ticket: Ticket): Int

    @Delete
    suspend fun eliminarTicket(ticket: Ticket): Int

    @Query("SELECT * FROM tickets_table ORDER BY id DESC")
    suspend fun obtenerTodosLosTickets(): List<Ticket>
}