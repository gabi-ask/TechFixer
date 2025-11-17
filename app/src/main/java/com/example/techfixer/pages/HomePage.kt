package com.example.techfixer.pages

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.location.Location
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.example.techfixer.AuthViewModel
import com.example.techfixer.R
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import androidx.core.graphics.scale
import com.example.techfixer.LocationTrackingService
import com.google.android.gms.location.Priority
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerState
import kotlinx.coroutines.launch
import kotlin.Boolean


@RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
@Composable
fun HomePage(modifier: Modifier = Modifier,navController: NavController,authViewModel: AuthViewModel,
             centerLat: Double? = null,
             centerLon: Double? = null,
             lat: Double? = null,
             lon: Double? = null) {
    val context = LocalContext.current
    val permission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    )

    if (permission == PackageManager.PERMISSION_GRANTED) {
        val serviceIntent = Intent(context, LocationTrackingService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
        MapScreen(centerLat,centerLon,lat,lon)
    } else {
        MapScreen(centerLat,centerLon,lat,lon)
    }



}
@SuppressLint("LocalContextResourcesRead")
@RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])

@Composable
fun MapScreen(    centerLat: Double? = null,
                  centerLon: Double? = null,
                  lat: Double? = null,
                  lon: Double? = null
) {
    val context = LocalContext.current
    val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    var searchQuery by remember { mutableStateOf("") }

    val filterPhones = remember { mutableStateOf(true) }
    val filterTablets = remember { mutableStateOf(true) }
    val filterTVs = remember { mutableStateOf(true) }
    val filterPCs = remember { mutableStateOf(true) }
    val filterLaptops = remember { mutableStateOf(true) }

    var radiusMeters by remember { mutableFloatStateOf(5000f) }  // pocetna vrednost, npr 500m

    val userLocation = remember { mutableStateOf<LatLng?>(null) }
    val cameraState = rememberCameraPositionState()
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
    val otherUsers = remember { mutableStateOf<Map<String, LatLng>>(emptyMap()) }
    val firestore = FirebaseFirestore.getInstance()
    val usersCol = firestore.collection("users")
    val services = remember { mutableStateOf<List<ServiceData>>(emptyList()) }
    val showDialog = remember { mutableStateOf(false) }

    val myMarkerBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.zelena)
    val myMarkerBitmapScaled = myMarkerBitmap.scale(122, 155, false)
    val otherMarkerBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.zuta)
    val otherMarkerBitmapScaled = otherMarkerBitmap.scale(122, 155, false)

    val selectedService = remember { mutableStateOf<ServiceData?>(null) }
    val coroutineScope = rememberCoroutineScope()



    val filteredByName: List<ServiceData> = remember(services.value, searchQuery,userLocation.value) {
        if (searchQuery.isBlank()) services.value
        else services.value.filter { service ->
            service.name.contains(searchQuery, ignoreCase = true)
        }
    }
    val filteredServices:List<ServiceData> = remember(
        services.value,
        filteredByName,
        filterPhones.value,
        filterTablets.value,
        filterTVs.value,
        filterPCs.value,
        filterLaptops.value,
        radiusMeters,
        userLocation.value
    ) {
        filteredByName.filter { service ->
            val matchType =
                (filterPhones.value && service.repairsPhones == true) ||
                        (filterTablets.value && service.repairsTablets == true) ||
                        (filterTVs.value && service.repairsTVs == true) ||
                        (filterPCs.value && service.repairsPCs == true) ||
                        (filterLaptops.value && service.repairsLaptops == true)


            val withinRadius = if (userLocation.value != null) {
                val results = FloatArray(1)
                val ul = userLocation.value!!
                Location.distanceBetween(
                    ul.latitude,
                    ul.longitude,
                    service.latitude,
                    service.longitude,
                    results
                )
                results[0] <= radiusMeters
            } else {
                false
            }

            matchType && withinRadius
        }
    }


    if (centerLat != null && centerLon != null) {
        LaunchedEffect(centerLat, centerLon) {
            cameraState.animate(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(centerLat, centerLon),
                    18f
                ),
                1000
            )

        }
    }
    if (lat != null && lon != null && lat != 0.0 && lon != 0.0) {
        LaunchedEffect(lat, lon) {
            cameraState.animate(
                CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), 18f),
                1
            )
        }
    }

    val originalBitmap = BitmapFactory.decodeResource(context.resources,R.drawable.user)
    val scaledBitmap = originalBitmap.scale(85, 98, false)

    val locationRequest = LocationRequest.Builder(2000L)
        .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
        .build()

    val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { loc ->
                val latlng = LatLng(loc.latitude, loc.longitude)
                userLocation.value = latlng
                // update in Firestore

            }
        }
    }
    LaunchedEffect(Unit) {
        fusedClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            context.mainLooper
        )
    }


    var initialCameraSet by remember { mutableStateOf(false) }

        LaunchedEffect(userLocation.value,lat, lon) {
            val loc = userLocation.value
            if (loc != null && !initialCameraSet && lat == 0.0 && lon == 0.0)  {
                userLocation.value?.let {
                    cameraState.animate(
                        CameraUpdateFactory.newLatLngZoom(it, 16f),
                        1
                    )
                }
                initialCameraSet = true
            }
        }
    val thresholdSeconds = 5 * 60L
    DisposableEffect(Unit) {
        val now = Timestamp.now()
        val cutoff = Timestamp(now.seconds - thresholdSeconds, now.nanoseconds)
        val listener = usersCol
            .whereGreaterThan("lastLocationUpdate", cutoff)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // handle error
                    return@addSnapshotListener
                }
                val mapLoc = mutableMapOf<String, LatLng>()
                snapshot?.documents?.forEach { doc ->
                    val lat = doc.getDouble("latitude")
                    val lon = doc.getDouble("longitude")

                    val id = doc.get("uid")
                    if (lat != null && lon != null && uid != id) {
                        mapLoc[doc.id] = LatLng(lat, lon)
                    }
                }
                otherUsers.value = mapLoc
            }
        onDispose {
            listener.remove()
        }
    }
    DisposableEffect(Unit) {
        val listener = firestore.collection("services")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val list = snapshot?.documents?.mapNotNull { doc ->
                    val data = doc.data
                    data?.let {
                        ServiceData(
                            id = doc.id,
                            name = it["name"] as? String ?: "",
                            latitude = it["latitude"] as? Double ?: 0.0,
                            longitude = it["longitude"] as? Double ?: 0.0,
                            addedBy = it["addedBy"] as? String,
                             repairsPhones = it["repairsPhones"] as? Boolean,
                             repairsTablets= it["repairsTablets"] as? Boolean,
                             repairsTVs= it["repairsTVs"] as? Boolean,
                             repairsPCs= it["repairsPCs"] as? Boolean,
                             repairsLaptops= it["repairsLaptops"] as? Boolean,
                        )
                    }
                } ?: emptyList()
                services.value = list
            }
        onDispose { listener.remove() }
    }
    val focusManager = LocalFocusManager.current
    Box(
        modifier = Modifier.fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    focusManager.clearFocus()
                })
            }
    )

    {

        GoogleMap(
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures(onTap = {
                    focusManager.clearFocus()
                })
            },
            cameraPositionState = cameraState,
            properties = MapProperties(isMyLocationEnabled = true),
            uiSettings = MapUiSettings
                (zoomControlsEnabled = false,
                myLocationButtonEnabled = false,
                compassEnabled = false
                )
        ) {

            userLocation.value?.let {

            }
            otherUsers.value.forEach { (uid, latlng) ->
                Marker(
                    state = MarkerState(position = latlng),
                    icon = BitmapDescriptorFactory.fromBitmap(scaledBitmap)
                )
            }
            filteredServices.forEach { service ->
                val position = LatLng(service.latitude, service.longitude);


                Marker(
                    state = MarkerState(position = position),
                    title = service.name,
                    onClick = {
                        coroutineScope.launch {
                            cameraState.animate(CameraUpdateFactory.newLatLngZoom(position, 18f), 1000)
                        }
                        selectedService.value = service
                        true
                    },
                    icon = if (service.addedBy == uid)
                        BitmapDescriptorFactory.fromBitmap(myMarkerBitmapScaled)
                    else
                        BitmapDescriptorFactory.fromBitmap(otherMarkerBitmapScaled)
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { new -> searchQuery = new },
                placeholder = { Text("Pretraži servise...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                }),

                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(60.dp)
                    .background(colorResource(R.color.white), shape = RoundedCornerShape(30.dp)) ,  // bela pozadina + zaobljene ivice

                textStyle = LocalTextStyle.current.copy(colorResource(R.color.black)),

                shape = RoundedCornerShape(30.dp),

                )



            Spacer(modifier = Modifier.height(13.dp))

            // Filter dugmići
            val scrollState = rememberScrollState()
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 8.dp),
            ) {
                FilterToggleButton("Telefoni", filterPhones)
                FilterToggleButton("Tableti", filterTablets)
                FilterToggleButton("TV", filterTVs)
                FilterToggleButton("PC", filterPCs)
                FilterToggleButton("Laptopovi", filterLaptops)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Slider za radijus
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "Radijus: ${radiusMeters.toInt()} m",color = colorResource(R.color.black))
                Spacer(modifier = Modifier.height(2.dp))
                Slider(
                    value = radiusMeters,
                    onValueChange = { new ->
                        radiusMeters = new
                    },
                    valueRange = 100f..5000f

                )
            }
        }


        IconButton(
            onClick = { showDialog.value = true },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(30.dp, top = 230.dp,10.dp)
                .background(colorResource(R.color.white), CircleShape)
                .width(100.dp)
                .height(75.dp)
                .border(width = 1.dp,color = colorResource(R.color.black),shape = CircleShape)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Service",
                    tint = colorResource(R.color.black),
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Dodaj servis",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorResource(R.color.black)
                )
            }
        }
        if (showDialog.value) {
            AddServiceDialog(
                onDismiss = { showDialog.value = false },
                onConfirm = { name, options, rating ->
                    val loc = userLocation.value ?: return@AddServiceDialog
                    val serviceRef = firestore.collection("services").document()


                    val serviceData = mutableMapOf<String, Any?>(
                        "name" to name,
                        "latitude" to loc.latitude,
                        "longitude" to loc.longitude,
                        "addedBy" to uid,
                        "repairsPhones" to options["phones"],
                        "repairsTablets" to options["tablets"],
                        "repairsTVs" to options["tvs"],
                        "repairsPCs" to options["pcs"],
                        "repairsLaptops" to options["laptops"]
                    )


                    if (rating > 0f) {
                        serviceData["ratingAvg"] = rating.toDouble()
                        serviceData["ratingCount"] = 1L
                    }

                    serviceRef.set(serviceData)
                        .addOnSuccessListener {
                            if (rating > 0f) {
                                val userId = FirebaseAuth.getInstance().currentUser?.uid
                                if (userId != null) {
                                    serviceRef.collection("reviews")
                                        .document(userId)
                                        .set(mapOf(
                                            "userId" to userId,
                                            "rating" to rating.toDouble()
                                        ))
                                }
                            }

                            // Dodelj poene korisniku za kreiranje servisa
                            val userId2 = FirebaseAuth.getInstance().currentUser?.uid
                            if (userId2 != null) {
                                val basePoints = 50L
                                val extraIfRating = if (rating > 0f) 20L else 0L
                                val totalPoints = basePoints + extraIfRating
                                firestore.collection("users")
                                    .document(userId2)
                                    .update("points", FieldValue.increment(totalPoints))
                            }

                            showDialog.value = false
                        }
                        .addOnFailureListener { e ->
                            // obradi grešku ako želiš
                            showDialog.value = false
                        }
                }
            )
        }

        selectedService.value?.let { service ->
            ServiceDetailDialog(
                service = service,
                onDismiss = {
                    selectedService.value = null
                },
                onSubmitRating = { ratingValue ->
                    val serviceRef = firestore.collection("services").document(service.id)
                    val userId = uid
                    if (userId.isEmpty()) {
                        selectedService.value = null
                        return@ServiceDetailDialog
                    }

                    if (ratingValue <= 0f) {
                        selectedService.value = null
                        return@ServiceDetailDialog
                    }

                    val reviewsRef = serviceRef.collection("reviews").document(userId)


                    firestore.runTransaction { tr ->
                        val snap = tr.get(serviceRef)
                        val oldAvg = snap.getDouble("ratingAvg") ?: 0.0
                        val oldCount = (snap.getLong("ratingCount") ?: 0L).toDouble()

                        val userSnap = tr.get(reviewsRef)
                        val isFirstTime = !userSnap.exists()

                        val newCount: Double
                        val newAvg: Double

                        if (userSnap.exists()) {
                            val oldUserRating = userSnap.getDouble("rating") ?: 0.0
                            newCount = oldCount
                            newAvg = if (newCount > 0.0)
                                (oldAvg * newCount - oldUserRating + ratingValue) / newCount
                            else
                                ratingValue.toDouble()
                        } else {
                            newCount = oldCount + 1.0
                            newAvg = (oldAvg * oldCount + ratingValue) / newCount
                        }

                        tr.set(
                            reviewsRef,
                            mapOf(
                                "rating" to ratingValue.toDouble(),
                                "userId" to userId
                            )
                        )
                        tr.update(
                            serviceRef,
                            mapOf(
                                "ratingAvg" to newAvg,
                                "ratingCount" to newCount.toLong()
                            )
                        )


                        isFirstTime
                    }.addOnSuccessListener { isFirstTimeAny ->
                        val isFirstTime = isFirstTimeAny ?: false

                        if (isFirstTime) {

                            firestore.collection("users")
                                .document(userId)
                                .update("points", com.google.firebase.firestore.FieldValue.increment(20))
                        }

                        selectedService.value = null
                    }.addOnFailureListener { e ->
                        // Greška prilikom transakcije
                        selectedService.value = null
                    }
                }
            )
        }
    }
}






@Composable
fun FilterToggleButton(label: String, toggled: MutableState<Boolean>) {
    Button(
        onClick = { toggled.value = !toggled.value },
        colors = ButtonDefaults.buttonColors(
            containerColor = if (toggled.value) colorResource(R.color.green) else colorResource(R.color.gray_light)
        ),
        modifier = Modifier
            .height(32.dp)
            .wrapContentWidth()
    ) {
        Text(text = label, fontSize = 12.sp)
    }
}

@Composable
fun AddServiceDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Map<String, Boolean>, Float) -> Unit
) {
    val name = remember { mutableStateOf("") }
    val repairsPhones = remember { mutableStateOf(false) }
    val repairsTablets = remember { mutableStateOf(false) }
    val repairsTVs = remember { mutableStateOf(false) }
    val repairsPCs = remember { mutableStateOf(false) }
    val repairsLaptops = remember { mutableStateOf(false) }
    val errorMessage = remember { mutableStateOf<String?>(null) }
    val rating = remember { mutableStateOf(0f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dodaj servis") },
        text = {
            Column {
                OutlinedTextField(
                    value = name.value,
                    onValueChange = {
                        name.value = it
                        errorMessage.value = null
                    },
                    label = { Text("Ime servisa") },
                    isError = errorMessage.value != null && name.value.isBlank()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Popravlja:")
                CheckboxRow("Mobilne telefone", repairsPhones)
                CheckboxRow("Tablete", repairsTablets)
                CheckboxRow("Televizore", repairsTVs)
                CheckboxRow("PC računare", repairsPCs)
                CheckboxRow("Laptopove", repairsLaptops)

                Spacer(modifier = Modifier.height(12.dp))
                Text("Ocena servisa:")
                Row(modifier = Modifier.padding(vertical = 8.dp)) {
                    for (i in 1..5) {
                        IconButton(onClick = { rating.value = i.toFloat() }) {
                            Icon(
                                imageVector = if (i <= rating.value) Icons.Filled.Star else Icons.Outlined.Star,
                                contentDescription = "Zvezdica $i",
                                tint = if (i <= rating.value) colorResource(R.color.yellow) else colorResource(R.color.gray)
                            )
                        }
                    }
                }

                errorMessage.value?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = err,
                        color = colorResource(R.color.red),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            val options = mapOf(
                "phones" to repairsPhones.value,
                "tablets" to repairsTablets.value,
                "tvs" to repairsTVs.value,
                "pcs" to repairsPCs.value,
                "laptops" to repairsLaptops.value
            )
            TextButton(onClick = {
                val hasAtLeastOneChecked = options.values.any { it }
                if (name.value.isBlank() && !hasAtLeastOneChecked) {
                    errorMessage.value = "Unesite ime servisa i odaberite bar jednu opciju."
                } else if (name.value.isBlank()) {
                    errorMessage.value = "Unesite ime servisa."
                } else if (!hasAtLeastOneChecked) {
                    errorMessage.value = "Odaberite bar jednu vrstu popravke."
                } else {
                    errorMessage.value = null
                    onConfirm(name.value, options, rating.value)
                }
            }) {
                Text("Dodaj")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Otkaži") }
        }
    )
}
@Composable
fun ServiceDetailDialog(
    service: ServiceData,
    onDismiss: () -> Unit,
    onSubmitRating: (Float) -> Unit
) {
    val firestore = FirebaseFirestore.getInstance()
    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    var ratingState by remember { mutableStateOf(0f) }
    var ratingAvg by remember { mutableStateOf<Double?>(null) }
    var ratingCount by remember { mutableStateOf<Int?>(null) }
    var loaded by remember { mutableStateOf(false) }


    LaunchedEffect(service.id, userId) {
        if (userId.isNotBlank()) {
            val docRef = firestore.collection("services").document(service.id)
            docRef.get().addOnSuccessListener { snap ->
                val avg = snap.getDouble("ratingAvg")
                val count = snap.getDouble("ratingCount")?.toInt()
                ratingAvg = avg
                ratingCount = count
            }.addOnFailureListener {
                ratingAvg = null
            }

            val docRef2 = firestore.collection("services")
                .document(service.id)
                .collection("reviews")
                .document(userId)
            docRef2.get().addOnSuccessListener { snap ->
                if (snap.exists()) {
                    val r = (snap.getDouble("rating") ?: 0.0).toFloat()
                    ratingState = r
                }
                loaded = true
            }.addOnFailureListener {
                loaded = true
            }
        } else {
            loaded = true
        }
    }

    if (!loaded) {
        AlertDialog(
            onDismissRequest = onDismiss,
            text = { Text("Učitavanje…") },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("Ok") }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(text = service.name) },
            text = {
                Column {
                    Text("Servis popravlja:")
                    service.repairsPhones?.let { if (it) Text("• Mobilne telefone") }
                    service.repairsTablets?.let { if (it) Text("• Tablete") }
                    service.repairsTVs?.let {     if (it) Text("• Televizore") }
                    service.repairsPCs?.let {     if (it) Text("• PC računare") }
                    service.repairsLaptops?.let { if (it) Text("• Laptopove") }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Broj ocena: ${ratingCount ?: "nije dostupan"}")
                    Spacer(modifier = Modifier.height(5.dp))
                    Text("Prosečna ocena: ${ratingAvg?.let { "%.1f".format(it) } ?: "nije dostupna"}")
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Vaša ocena:")
                    Row {
                        for (i in 1..5) {
                            IconButton(onClick = { ratingState = i.toFloat() }) {
                                Icon(
                                    imageVector = if (i <= ratingState) Icons.Filled.Star else Icons.Outlined.Star,
                                    contentDescription = "Zvezdica $i",
                                    tint = if (i <= ratingState) colorResource(R.color.yellow) else colorResource(R.color.gray)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSubmitRating(ratingState)
                }) {
                    Text("Potvrdi ocenu")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Odustani")
                }
            }
        )
    }
}
@Composable
fun CheckboxRow(label: String, state: MutableState<Boolean>) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = state.value, onCheckedChange = { state.value = it })
        Text(label)
    }
}






data class ServiceData(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val addedBy: String?,
    val repairsPhones: Boolean?,
    val repairsTablets: Boolean?,
    val repairsTVs: Boolean?,
    val repairsPCs: Boolean?,
    val repairsLaptops: Boolean?,

)


