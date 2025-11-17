package com.example.techfixer.pages

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import com.example.techfixer.AuthViewModel
import com.example.techfixer.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@Composable
fun SignupPage(modifier: Modifier = Modifier,navController: NavController,authViewModel: AuthViewModel) {
    val scrollState = rememberScrollState()
    var email by remember { mutableStateOf("") }
    var password by remember{ mutableStateOf("") }
    var emailError by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    val icon = if(passwordVisible)
                painterResource(id = R.drawable.design_ic_visibility)
                else
                painterResource(id = R.drawable.design_ic_visibility_off)

    var name by remember{ mutableStateOf("") }
    var surname by remember{ mutableStateOf("") }
    var phone by remember{ mutableStateOf("") }
    var isEnabled by remember{ mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var showImageDialog by remember { mutableStateOf(false) }

    val authState = authViewModel.authState.observeAsState()
    val context = LocalContext.current
    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                imageUri = it
            }
        }
    )

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            if (success) {
                // Slika je sačuvana u imageUri
            }
        }
    )

    Column (
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .imePadding(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally


    ){
        Text(text = "Registruj se", fontSize = 32.sp)

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
            },
            label = {
                Text(text = "Ime")
            },
            singleLine = true,
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = surname,
            onValueChange = {
                surname = it
            },
            label = {
                Text(text = "Prezime")
            },
            singleLine = true,
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                emailError = !Patterns.EMAIL_ADDRESS.matcher(it).matches()
            },
            label = { Text(text = "Korisničko ime (email)") },
            isError = emailError,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            supportingText = {Text(text = "*Obavezno polje")}


        )
        if(emailError){
            Text(text = "*Email nije validan",color = colorResource(R.color.red),
            fontSize = 12.sp)
        }
        if(email.isBlank())
            emailError = false


        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                passwordError = !isValidPassword(it)
            },
            label = { Text(text = "Lozinka") },
            singleLine = true,
            isError = passwordError,
            visualTransformation = if(passwordVisible)
                                        VisualTransformation.None
                                    else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            supportingText = {Text(text = "*Obavezno polje")},
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(painter = icon, "Visibility Icon")
                }

            }

        )
        if (passwordError) {
            Text(
                text = "*Lozinka mora početi velikim slovom, imati najmanje 8 karaktera " +
                        "i najmanje jedan specijalni znak",
                color = colorResource(R.color.red), fontSize = 12.sp,
                modifier = Modifier.padding(start = 60.dp, top = 8.dp,end = 27.dp)
            )
        }
        if(password.isBlank())
            passwordError = false

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = phone,
            onValueChange = {
                phone = it
            },
            label = {
                Text(text = "Telefon")
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )
        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = { showImageDialog = true }) {
            Text(text = "Dodaj profilnu sliku")
        }
        if (showImageDialog) {
            AlertDialog(
                onDismissRequest = {
                    showImageDialog = false
                },
                title = {
                    Text(text = "Izaberite opciju")
                },
                text = {
                    Column {
                        Text(
                            text = "Iz galerije",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showImageDialog = false
                                    pickImage.launch(arrayOf("image/*"))
                                }
                                .padding(16.dp)
                        )
                        Text(
                            text = "Slikaj kamerom",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showImageDialog = false
                                    val photoFile = context.createImageFile()
                                    val photoUri = context.getImageUriForFile(photoFile)
                                    imageUri = photoUri
                                    takePictureLauncher.launch(photoUri)
                                }
                                .padding(16.dp)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showImageDialog = false }) {
                        Text("Otkaži")
                    }
                }
            )
        }

        imageUri?.let { uri ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Izabrana slika: $uri",
            modifier = Modifier.padding(start = 60.dp, top = 8.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))

        Button(onClick = { authViewModel.signup(email,password,name,surname,phone,imageUri)
                         },
            enabled = isEnabled )
        { Text(text = "Registracija") }

        when (authState.value) {
            is AuthViewModel.AuthState.Authenticated -> {

                navController.navigate("home") {
                    popUpTo("signup") { inclusive = true }

                }
            }

            is AuthViewModel.AuthState.ErrorSignup -> {

                val errMsg = (authState.value as AuthViewModel.AuthState.ErrorSignup).message
                Text(
                    text = errMsg,
                    color = colorResource(R.color.red),
                    modifier = Modifier.padding(top = 8.dp),
                    fontSize = 14.sp
                )
            }

            else -> {
                // Loading / Unauthenticated — ne radi nista
            }
        }
        isEnabled = (!emailError && !passwordError && email.isNotBlank() && password.isNotBlank())

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = {
            navController.navigate("login")
        }){
            Text(text = "Već imaš nalog ?, Prijavi se")
        }

    }

}
fun isValidPassword(password: String): Boolean {

    val regex = Regex("^(?=.*[A-Za-z])(?=.*\\d)(?=.*[@\$!%*#?&])[A-Za-z\\d@\$!%*#?&]{8,}\$")
    return regex.matches(password)
}
fun Context.createImageFile(): File {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val storageDir: File? = this.getExternalFilesDir("Pictures")
    return File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir)
}

fun Context.getImageUriForFile(file: File): Uri {
    return FileProvider.getUriForFile(
        this,
        "${this.packageName}.provider",
        file
    )
}