package com.example.appticketescuela

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import com.example.appticketescuela.ui.LoginScreen
import com.example.appticketescuela.ui.TicketScreen
import com.example.appticketescuela.ui.theme.AppTicketEscuelaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTicketEscuelaTheme {
                var sesionIniciada by remember { mutableStateOf(false) }
                var esAdmin by remember { mutableStateOf(false) }

                if (sesionIniciada) {
                    TicketScreen(
                        esAdmin = esAdmin,
                        onCerrarSesion = {
                            sesionIniciada = false
                            esAdmin = false
                        }
                    )
                } else {
                    LoginScreen(
                        onLoginSuccess = { rolAdmin ->
                            esAdmin = rolAdmin
                            sesionIniciada = true
                        }
                    )
                }
            }
        }
    }
}