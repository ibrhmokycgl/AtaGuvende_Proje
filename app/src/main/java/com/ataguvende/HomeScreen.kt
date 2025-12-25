package com.ataguvende

import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings

@SuppressLint("MissingPermission")
@Composable
fun HomeScreen(onLogout: () -> Unit) {
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    var selectedItem by remember { mutableIntStateOf(0) }
    val items = listOf("Harita", "Olay Bildir", "Bildirimler", "Profil")
    val icons = listOf(Icons.Filled.Home, Icons.Filled.Warning, Icons.Filled.Notifications, Icons.Filled.Person)

    val context = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val db = FirebaseFirestore.getInstance()

    var userRole by remember { mutableStateOf("user") }
    var userFullname by remember { mutableStateOf("") }
    val currentUser = FirebaseAuth.getInstance().currentUser

    // Harita Başlangıç Konumu: Erzurum
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(39.9045, 41.2452), 15f)
    }

    LaunchedEffect(currentUser) {
        currentUser?.uid?.let { uid ->
            db.collection("Users").document(uid).get().addOnSuccessListener { doc ->
                userRole = doc.getString("rol") ?: "user"
                userFullname = doc.getString("adSoyad") ?: "Kullanıcı"
            }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                items.forEachIndexed { index, item ->
                    NavigationBarItem(
                        icon = { Icon(icons[index], contentDescription = item) },
                        label = { Text(item) },
                        selected = selectedItem == index,
                        onClick = { selectedItem = index }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ata_kapi),
                contentDescription = "Atatürk Üniversitesi",
                modifier = Modifier.fillMaxWidth().height(180.dp),
                contentScale = ContentScale.Crop
            )

            Text(text = "AtaGuvende Sistemi", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedItem) {
                    // --- 0. SEKME: HARİTA ---
                    0 -> {
                        val olayListesi = remember { mutableStateListOf<Map<String, Any>>() }
                        LaunchedEffect(Unit) {
                            db.collection("Bildirimler").addSnapshotListener { value, _ ->
                                if (value != null) {
                                    olayListesi.clear()
                                    value.documents.forEach { d -> d.data?.let { olayListesi.add(it) } }
                                }
                            }
                        }

                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = cameraState,
                            // GÜNCELLEME: Konum İkonunu ve Butonunu Açıyoruz
                            properties = MapProperties(isMyLocationEnabled = true),
                            uiSettings = MapUiSettings(myLocationButtonEnabled = true)
                        ) {
                            olayListesi.forEach { olay ->
                                val lat = (olay["enlem"] as? Number)?.toDouble() ?: 0.0
                                val lng = (olay["boylam"] as? Number)?.toDouble() ?: 0.0
                                val tur = olay["tur"] as? String ?: "Genel"

                                val markerColor = when(tur) {
                                    "Sağlık" -> BitmapDescriptorFactory.HUE_RED
                                    "Güvenlik" -> BitmapDescriptorFactory.HUE_BLUE
                                    "Teknik Arıza" -> BitmapDescriptorFactory.HUE_YELLOW
                                    "Kayıp-Buluntu" -> BitmapDescriptorFactory.HUE_ORANGE
                                    else -> BitmapDescriptorFactory.HUE_GREEN
                                }

                                if (lat != 0.0 && lng != 0.0) {
                                    Marker(
                                        state = MarkerState(position = LatLng(lat, lng)),
                                        title = olay["baslik"].toString().ifEmpty { tur },
                                        snippet = "Durum: ${olay["durum"]}",
                                        icon = BitmapDescriptorFactory.defaultMarker(markerColor)
                                    )
                                }
                            }
                        }
                    }

                    // --- 1. SEKME: OLAY BİLDİR ---
                    1 -> {
                        var baslik by remember { mutableStateOf("") }
                        var aciklama by remember { mutableStateOf("") }
                        var secilenTur by remember { mutableStateOf("Sağlık") }
                        var expanded by remember { mutableStateOf(false) }
                        val turler = listOf("Sağlık", "Güvenlik", "Teknik Arıza", "Kayıp-Buluntu")

                        Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                            Text("Yeni Olay Bildir", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Tür Seçin: $secilenTur")
                                }
                                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                    turler.forEach { t ->
                                        DropdownMenuItem(text = { Text(t) }, onClick = { secilenTur = t; expanded = false })
                                    }
                                }
                            }
                            OutlinedTextField(value = baslik, onValueChange = { baslik = it }, label = { Text("Başlık") }, modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(value = aciklama, onValueChange = { aciklama = it }, label = { Text("Açıklama") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                                        val data = hashMapOf(
                                            "baslik" to baslik,
                                            "aciklama" to aciklama,
                                            "tur" to secilenTur,
                                            "durum" to "Açık",
                                            "enlem" to (loc?.latitude ?: 39.9045),
                                            "boylam" to (loc?.longitude ?: 41.2452),
                                            "tarih" to Timestamp.now(),
                                            "olusturan" to (currentUser?.email ?: "Anonim")
                                        )
                                        db.collection("Bildirimler").add(data)
                                        baslik = ""; aciklama = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Bildirimi Gönder") }
                        }
                    }

                    // --- 2. SEKME: BİLDİRİMLER LİSTESİ ---
                    2 -> {
                        val bildirimler = remember { mutableStateListOf<Map<String, Any>>() }
                        LaunchedEffect(Unit) {
                            db.collection("Bildirimler").orderBy("tarih", com.google.firebase.firestore.Query.Direction.DESCENDING)
                                .addSnapshotListener { v, _ ->
                                    if (v != null) {
                                        bildirimler.clear()
                                        v.documents.forEach { d ->
                                            val m = d.data?.toMutableMap() ?: mutableMapOf()
                                            m["id"] = d.id
                                            bildirimler.add(m)
                                        }
                                    }
                                }
                        }
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                            items(bildirimler) { b ->
                                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(b["tur"].toString(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.weight(1f))
                                            Surface(
                                                color = when(b["durum"]) {
                                                    "Açık" -> Color.Red
                                                    "İnceleniyor" -> Color(0xFFFFA500)
                                                    "Çözüldü" -> Color.Green
                                                    else -> Color.Gray
                                                },
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(b["durum"].toString(), modifier = Modifier.padding(4.dp), fontSize = 10.sp, color = Color.White)
                                            }
                                        }
                                        Text(b["baslik"].toString(), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                        Text(b["aciklama"].toString(), fontSize = 12.sp, color = Color.Gray)

                                        // GÜNCELLEME: Konum Bilgisi Eklendi
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val enlem = (b["enlem"] as? Number)?.toDouble() ?: 0.0
                                        val boylam = (b["boylam"] as? Number)?.toDouble() ?: 0.0
                                        Text("📍 Konum: ${String.format("%.4f", enlem)}, ${String.format("%.4f", boylam)}", fontSize = 12.sp, color = Color.Blue)

                                        if (userRole == "admin") {
                                            Divider(modifier = Modifier.padding(vertical = 8.dp))
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                                TextButton(onClick = { db.collection("Bildirimler").document(b["id"].toString()).update("durum", "İnceleniyor") }) {
                                                    Text("İncele", fontSize = 11.sp)
                                                }
                                                TextButton(onClick = { db.collection("Bildirimler").document(b["id"].toString()).update("durum", "Çözüldü") }) {
                                                    Text("Çözüldü", fontSize = 11.sp, color = Color.Green)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // --- 3. SEKME: PROFİL ---
                    3 -> {
                        Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(100.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(text = userFullname, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Text(text = currentUser?.email ?: "", fontSize = 16.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(24.dp))
                            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Rol: ${userRole.uppercase()}", fontWeight = FontWeight.Bold)
                                    Text("Birim: Mühendislik Fakültesi", fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
            OutlinedButton(onClick = { onLogout() }, modifier = Modifier.padding(8.dp)) { Text("Güvenli Çıkış Yap") }
        }
    }
}