package com.ataguvende

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun RegisterScreen(onRegisterSuccess: () -> Unit, onBackToLogin: () -> Unit) {
    // Form alanları için gerekli değişkenler
    var adSoyad by remember { mutableStateOf("") }
    var telefon by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "Yeni Kayıt", fontSize = 28.sp, color = MaterialTheme.colorScheme.primary)

        Spacer(modifier = Modifier.height(24.dp))

        // Ad-Soyad (Hoca zorunlu tutuyor)
        OutlinedTextField(
            value = adSoyad,
            onValueChange = { adSoyad = it },
            label = { Text("Ad Soyad") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Telefon numarası
        OutlinedTextField(
            value = telefon,
            onValueChange = { telefon = it },
            label = { Text("Telefon Numarası") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // E-posta girişi
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("E-posta") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Şifre girişi
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Şifre") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        // Hataları kırmızı renkte gösterir
        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                color = Color.Red,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                if (email.isNotEmpty() && password.isNotEmpty() && adSoyad.isNotEmpty()) {
                    isLoading = true
                    // 1. Firebase Auth'a kayıt ol
                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnSuccessListener { authResult ->
                            val userId = authResult.user?.uid

                            // 2. Kullanıcı bilgilerini ve rolünü Firestore'a kaydet
                            val userMap = hashMapOf(
                                "uid" to userId,
                                "adSoyad" to adSoyad,
                                "telefon" to telefon,
                                "email" to email,
                                "rol" to "user" // Varsayılan rol
                            )

                            if (userId != null) {
                                db.collection("Users").document(userId)
                                    .set(userMap)
                                    .addOnSuccessListener {
                                        isLoading = false
                                        onRegisterSuccess()
                                    }
                                    .addOnFailureListener { e ->
                                        isLoading = false
                                        errorMessage = "Hata: " + e.message
                                    }
                            }
                        }
                        .addOnFailureListener { e ->
                            isLoading = false
                            errorMessage = "Kayıt hatası: " + e.message
                        }
                } else {
                    errorMessage = "Lütfen tüm alanları doldurun!"
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        ) {
            // Butonun içindeki Loading simgesi ve metin
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Kayıt Ol")
            }
        }

        TextButton(onClick = onBackToLogin) {
            Text("Zaten hesabın var mı? Giriş Yap")
        }
    }
}