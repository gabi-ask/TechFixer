package com.example.techfixer.pages

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.techfixer.AuthViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.core.net.toUri
import com.example.techfixer.LocationTrackingService
import com.example.techfixer.R


@Composable
fun ProfilePage(modifier: Modifier = Modifier,navController: NavController,authViewModel: AuthViewModel) {

    val context = LocalContext.current
    val user = FirebaseAuth.getInstance().currentUser
    val firestore = FirebaseFirestore.getInstance()

    val userData = remember { mutableStateOf<Map<String, Any>?>(null) }


    LaunchedEffect(user) {
        user?.uid?.let { uid ->
            firestore.collection("users").document(uid)
                .get()
                .addOnSuccessListener { document ->
                    userData.value = document.data
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding( 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(100.dp))
        // Profilna slika
        userData.value?.let { data ->
            val imageUri = data["imageUrl"] as? String
            val name = data["name"] as? String ?: ""
            val surname = data["surname"] as? String ?: ""
            val username = data["username"] as? String ?: ""
            val phone = data["phone"] as? String ?: ""

            if (!imageUri.isNullOrEmpty()) {
                val bitmap = remember(imageUri) {
                    try {
                        val uri = imageUri.toUri()
                        val input = context.contentResolver.openInputStream(uri)
                        val originalBitmap = BitmapFactory.decodeStream(input)
                        input?.close()
                        originalBitmap?.let { rotateImageIfRequired(context, it, uri) }
                    } catch (e: Exception) {
                        null
                    }
                }


                bitmap?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "Profilna slika",
                        modifier = Modifier
                            .size(170.dp)
                            .clip(CircleShape)
                            .border(2.dp, colorResource(R.color.gray_light), CircleShape),

                        contentScale = ContentScale.Crop
                    )
                }
            }
            else {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = "Default profilna slika",
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)

                )
            }

            Spacer(modifier = Modifier.height(50.dp))
            Row(modifier = Modifier.fillMaxWidth() .padding(start = 30.dp), horizontalArrangement = Arrangement.Start) {
                Text(text = "Username:", modifier = Modifier.width(90.dp))
                Text(text = username, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth() .padding(start = 77.dp), horizontalArrangement = Arrangement.Start) {
                Text(text = "Ime:", modifier = Modifier.width(43.dp))
                Text(text = name, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
            // Prikaz prezimena
            Row(modifier = Modifier.fillMaxWidth() .padding(start = 43.dp), horizontalArrangement = Arrangement.Start) {
                Text(text = "Prezime:", modifier = Modifier.width(78.dp))
                Text(text = surname, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
            // Prikaz broja telefona
            if (phone.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth() .padding(start = 48.dp), horizontalArrangement = Arrangement.Start) {
                    Text(text = "Telefon:", modifier = Modifier.width(73.dp))
                    Text(text = phone, fontWeight = FontWeight.Bold)
                }
            }


            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    authViewModel.logout()

                    val stopIntent = Intent(context, LocationTrackingService::class.java)
                    context.stopService(stopIntent)
                    navController.navigate("login") {
                        popUpTo("home") { inclusive = true }
                    }
                },
                colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.error)
            ) {
                Text("Logout", color = MaterialTheme.colorScheme.onError)
            }
        }
    }

}
fun rotateImageIfRequired(context: Context, bitmap: Bitmap, uri: Uri): Bitmap {
    val inputStream = context.contentResolver.openInputStream(uri) ?: return bitmap
    val exif = ExifInterface(inputStream)
    val orientation = exif.getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL
    )

    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        else -> return bitmap
    }

    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}