package com.ataguvende

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.ataguvende.ui.theme.AtaGuvendeTheme
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val auth = FirebaseAuth.getInstance()
        setContent {
            AtaGuvendeTheme {
                // Uygulamanın hangi ekranda olduğunu tutan State
                var currentScreen by remember { mutableStateOf("login") }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (currentScreen) {
                        // 1. GİRİŞ EKRANI
                        "login" -> LoginScreen(
                            onNavigateToRegister = { currentScreen = "register" },
                            onLoginSuccess = { currentScreen = "home" }
                        )

                        // 2. KAYIT EKRANI (Hata alınan yer burasıydı, düzeltildi)
                        "register" -> RegisterScreen(
                            onRegisterSuccess = {
                                // Kayıt başarılı olunca direkt ana sayfaya yönlendirir
                                currentScreen = "home"
                            },
                            onBackToLogin = {
                                // Geri dönmek isteyince login ekranına atar
                                currentScreen = "login"
                            }
                        )

                        // 3. ANA SAYFA (Harita, SOS ve Bildirimlerin olduğu yer)
                        "home" -> HomeScreen(
                            onLogout = {
                                auth.signOut() // Firebase oturumunu kapatır [cite: 89, 90]
                                currentScreen = "login"
                            }
                        )
                    }
                }
            }
        }
    }
}