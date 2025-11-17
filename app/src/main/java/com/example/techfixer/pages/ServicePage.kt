package com.example.techfixer.pages
import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.techfixer.AuthViewModel
import com.example.techfixer.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@SuppressLint("DefaultLocale")
@Composable
fun ServicesPage(modifier: Modifier = Modifier,navController: NavController,authViewModel: AuthViewModel) {
    val firestore = FirebaseFirestore.getInstance()
    val servicesState = remember { mutableStateOf<List<ServiceDataWithRating>>(emptyList()) }
    var sortByDistance by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val userLatLon = remember { mutableStateOf<Pair<Double, Double>?>(null) }
    val userId = FirebaseAuth.getInstance().currentUser?.uid
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val interactionSource = remember { MutableInteractionSource() }
    val listToShow = remember(
        servicesState.value,
        sortByDistance,
        userLatLon.value
    ) {
        if (!sortByDistance) {

            servicesState.value.sortedByDescending { it.ratingAvg ?: 0.0 }
        } else {
            if (userId != null) {
                firestore.collection("users")
                    .document(userId)
                    .get()
                    .addOnSuccessListener { doc ->
                        val lat = doc.getDouble("latitude")
                        val lon = doc.getDouble("longitude")
                        if (lat != null && lon != null) {
                            userLatLon.value = Pair(lat, lon)
                        } else {
                            userLatLon.value = null
                        }
                    }
            }

            userLatLon.value?.let { (ulat, ulon) ->
                servicesState.value
                    .sortedBy { service ->
                        val results = FloatArray(1)
                        android.location.Location.distanceBetween(
                            ulat,
                            ulon,
                            service.latitude,
                            service.longitude,
                            results
                        )
                        results[0]
                    }
            } ?: run {

                servicesState.value.sortedByDescending { it.ratingAvg ?: 0.0 }
            }
        }
    }
    val filteredByName: List<ServiceDataWithRating> = remember(listToShow, searchQuery,userLatLon.value) {
        if (searchQuery.isBlank()) listToShow
        else listToShow.filter { service ->
            service.name.contains(searchQuery, ignoreCase = true)
        }
    }

    DisposableEffect(Unit) {
        val listener = firestore.collection("services")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                servicesState.value = snapshot?.documents?.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    ServiceDataWithRating(
                        id = doc.id,
                        name = data["name"] as? String ?: "",
                        latitude = data["latitude"] as? Double ?: 0.0,
                        longitude = data["longitude"] as? Double ?: 0.0,
                        ratingAvg = data["ratingAvg"] as? Double,
                        ratingCount = (data["ratingCount"] as? Long)?.toInt() ?: 0,
                        repairsPhones = data["repairsPhones"] as? Boolean,
                        repairsTablets = data["repairsTablets"] as? Boolean,
                        repairsTVs = data["repairsTVs"] as? Boolean,
                        repairsPCs = data["repairsPCs"] as? Boolean,
                        repairsLaptops = data["repairsLaptops"] as? Boolean,
                        addedBy = data["addedBy"] as? String
                    )
                }?.sortedByDescending { it.ratingAvg ?: 0.0 } ?: emptyList()
            }
        onDispose { listener.remove() }
    }
    Box(modifier = Modifier
        .clickable(
            interactionSource = interactionSource,
            indication = null    
        )
        {
            keyboardController?.hide()
            focusManager.clearFocus(true)
        }
    )
    {

        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { new -> searchQuery = new },
                placeholder = { Text("Pretraži servise...",color = Color.Gray) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                }),

                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(start = 20.dp, end = 20.dp)
                    .background(
                        Color.LightGray,
                        shape = RoundedCornerShape(30.dp)
                    ),

                textStyle = LocalTextStyle.current.copy(colorResource(R.color.black)),

                shape = RoundedCornerShape(30.dp),

                )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                androidx.compose.material3.Button(
                    onClick = {

                        sortByDistance = !sortByDistance
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.LightGray,
                        contentColor = Color.Black
                    )
                )

                {
                    Text(
                        text = if (sortByDistance) "Sortiraj po oceni" else "Sortiraj po udaljenosti"
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(65.dp)
            ) {
                Text(
                    text = "Servisi:",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(16.dp)
                )
                Text(
                    text = "Prosečne ocene:",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(16.dp)
                )

            }

            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {

                items(filteredByName) { service ->
                    ListItem(
                        modifier = Modifier.clickable {
                            navController.navigate("home?centerLat=${service.latitude}&centerLon=${service.longitude}")
                        },
                        headlineContent = {
                            Text(
                                text = service.name,
                                style = MaterialTheme.typography.headlineMedium
                            )
                        },
                        overlineContent = {
                            Text(
                                text = "Broj ocena: ${service.ratingCount}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        supportingContent = {
                            val what = buildString {
                                if (service.repairsPhones == true) append("Telefone ")
                                if (service.repairsTablets == true) append("Tablete ")
                                if (service.repairsTVs == true) append("Televizore ")
                                if (service.repairsPCs == true) append("PC ")
                                if (service.repairsLaptops == true) append("Laptopove ")
                            }
                            Text(text = what.trim(), style = MaterialTheme.typography.bodySmall)
                        },
                        leadingContent = {
                            val isMine =
                                service.addedBy == FirebaseAuth.getInstance().currentUser?.uid
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = if (isMine) Color.Green else Color.Yellow,
                                modifier = Modifier
                                    .padding(top = 19.dp)

                            )
                        },
                        trailingContent = {
                            Text(text = service.ratingAvg?.let { String.format("%.1f", it) }
                                ?: "N/A", fontSize = 18.sp,
                                modifier = Modifier
                                    .padding(top = 20.dp)
                            )
                        }
                    )
                }
            }
        }
    }
}
data class ServiceDataWithRating(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val ratingAvg: Double?,
    val ratingCount: Int?,
    val repairsPhones: Boolean?,
    val repairsTablets: Boolean?,
    val repairsTVs: Boolean?,
    val repairsPCs: Boolean?,
    val repairsLaptops: Boolean?,
    val addedBy: String?
)