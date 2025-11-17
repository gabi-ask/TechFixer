package com.example.techfixer

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import com.example.techfixer.pages.ServiceData
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class LocationTrackingService : Service() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private val firestore = FirebaseFirestore.getInstance()
    private val uid = FirebaseAuth.getInstance().currentUser?.uid
    private val notifiedIds = mutableSetOf<String>()
    private var otherUsersMap: Map<String, LatLng> = emptyMap()
    private var servicesList: List<ServiceData> = emptyList()
    private val notifiedUserIds = mutableSetOf<String>()

    override fun onBind(intent: Intent?): IBinder? {
        TODO("Ne treba")
    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    override fun onCreate() {
        super.onCreate()
        startForegroundServiceNotification()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        startLocationUpdates()
        startOtherUsersListener()
        startServicesListener()
    }

    private fun startForegroundServiceNotification() {
        val channelId = "location_tracking_channel"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Praćenje lokacije",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }

        val intent = Intent(this, com.example.techfixer.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        else
            PendingIntent.FLAG_UPDATE_CURRENT

        val pendingIntent = PendingIntent.getActivity(this, 0, intent, flags)

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Praćenje lokacije aktivno")
            .setContentText("Aplikacija prati tvoju lokaciju u pozadini")
            .setSmallIcon(R.mipmap.ic_launcher_round) // prilagodi
            .setContentIntent(pendingIntent)
            .setAutoCancel(false)
            .build()

        startForeground(1001, notification)
    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(5000L)
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { loc ->
                    handleNewLocation(loc)
                }
            }
        }
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
    }

    private fun handleNewLocation(location: Location) {
        uid?.let { u ->
            val data = mapOf(
                "latitude" to location.latitude,
                "longitude" to location.longitude,
                "lastLocationUpdate" to FieldValue.serverTimestamp()
            )
            firestore.collection("users").document(u)
                .set(data, com.google.firebase.firestore.SetOptions.merge())
        }
        // provjera blizine
        checkNearbyAndNotify(location.latitude, location.longitude, otherUsersMap, this)
        checkNearbyServices(location.latitude, location.longitude, servicesList, this)
    }

    private fun startOtherUsersListener() {
        val thresholdSeconds = 5 * 60L
        val now = com.google.firebase.Timestamp.now()
        val cutoff = com.google.firebase.Timestamp(now.seconds - thresholdSeconds, now.nanoseconds)
        firestore.collection("users")
            .whereGreaterThan("lastLocationUpdate", cutoff)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val mapLoc = mutableMapOf<String, LatLng>()
                snapshot?.documents?.forEach { doc ->
                    val lat = doc.getDouble("latitude")
                    val lon = doc.getDouble("longitude")
                    val id = doc.get("uid")
                    if (lat != null && lon != null && id != uid) {
                        mapLoc[doc.id] = LatLng(lat, lon)
                    }
                }
                otherUsersMap = mapLoc
            }
    }

    private fun startServicesListener() {
        firestore.collection("services")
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
                servicesList = list
            }
    }

    override fun onDestroy() {
        super.onDestroy()
        fusedLocationClient.removeLocationUpdates(locationCallback)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    private fun checkNearbyAndNotify(
        myLat: Double,
        myLon: Double,
        otherUsers: Map<String, LatLng>,
        context: Context
    ) {

        val thresholdMeters = 100f
        otherUsers.forEach { (otherUid, latlng) ->
            val currentUid = uid
            if (otherUid == currentUid) return@forEach
            val results = FloatArray(1)
            Location.distanceBetween(myLat, myLon, latlng.latitude, latlng.longitude, results)
            val dist = results[0]
            if (dist <= thresholdMeters) {
                if (!notifiedUserIds.contains(otherUid)) {
                    notifiedUserIds.add(otherUid)
                    sendServiceNotification(context, otherUid, "Korisnik je blizu", "Korisnik je blizu (~${"%.1f".format(dist)} m).",latlng.latitude,latlng.longitude,otherUid.hashCode())

                }
            }
        }
    }

    private fun checkNearbyServices(
        myLat: Double,
        myLon: Double,
        services: List<ServiceData>,
        context: Context
    ) {
        val myUid = uid
        val thresholdMeters = 100f

        services.forEach { service ->
            if (service.addedBy == myUid) return@forEach
            val results = FloatArray(1)
            Location.distanceBetween(myLat, myLon, service.latitude, service.longitude, results)
            val dist = results[0]
            if (dist <= thresholdMeters && !notifiedIds.contains(service.id)) {
                notifiedIds.add(service.id)
                sendServiceNotification(context, service.id.hashCode().toString(), "Servis blizu", "Servis ${service.name} je blizu (~${"%.1f".format(dist)} m).",service.latitude,service.longitude,service.id.hashCode())
            }
        }
    }

    private fun sendNotification(
        context: Context,
        otherUid: String,
        title: String,
        message: String
    ) {
        val channelId = "nearby_alerts"
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Upozorenja o korisnicima / servisima blizu", NotificationManager.IMPORTANCE_DEFAULT)
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, com.example.techfixer.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        else
            PendingIntent.FLAG_UPDATE_CURRENT

        val pendingIntent = PendingIntent.getActivity(context, 0, intent, flags)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round) // prilagodi
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notificationManager.notify(otherUid.hashCode(), notification)
    }
    private fun sendServiceNotification(
        context: Context,
        otherUid: String,
        title: String,
        message: String,
        lat: Double,
        lon: Double,
        hash: Int
    ) {
        val channelId = "nearby_alerts"
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Upozorenja o korisnicima / servisima blizu", NotificationManager.IMPORTANCE_DEFAULT)
            notificationManager.createNotificationChannel(channel)

        }

        val intent = Intent(context, com.example.techfixer.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("centerLat", lat)
            putExtra("centerLon", lon)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        else
            PendingIntent.FLAG_UPDATE_CURRENT

        val pendingIntent = PendingIntent.getActivity(context, hash, intent, flags)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round) // prilagodi
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notificationManager.notify(otherUid.hashCode(), notification)
    }
}