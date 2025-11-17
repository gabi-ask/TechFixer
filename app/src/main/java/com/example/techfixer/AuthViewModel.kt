package com.example.techfixer

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import androidx.core.net.toUri
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference


class AuthViewModel : ViewModel() {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    private val _authState = MutableLiveData<AuthState>()
    val authState: LiveData<AuthState> = _authState

    init {
        _authState.value = AuthState.Unauthenticated
    }



    fun login(email: String, password: String) {

        if (email.isEmpty() || password.isEmpty()) {
            _authState.value = AuthState.ErrorLogin("Email ili lozinka ne mogu biti prazni")
            return
        }
        _authState.value = AuthState.Loading
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    _authState.value = AuthState.Authenticated
                } else {
                    _authState.value =
                        AuthState.ErrorLogin("Neispravan email ili lozinka")
                }
            }
    }

    fun signup(email: String, password: String,name :String, surname: String,phone: String, imageUri: Uri?) {

        if (email.isEmpty() || password.isEmpty()) {
            _authState.value = AuthState.ErrorSignup("Email ili lozinka ne mogu biti prazni")
            return
        }
        _authState.value = AuthState.Loading
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = FirebaseAuth.getInstance().currentUser
                    val uid = user?.uid ?: return@addOnCompleteListener


                    val fullName = "$name $surname"

                    val profileBuilder = UserProfileChangeRequest.Builder()
                        .setDisplayName(fullName)


                    imageUri?.let { uri ->
                        profileBuilder.setPhotoUri(uri)
                    }

                    val profileUpdates = profileBuilder.build()

                    user.updateProfile(profileUpdates)
                        .addOnCompleteListener { profileTask ->
                            if (profileTask.isSuccessful) {
                                // Sada sačuvaj dodatne podatke u Firestore
                                val imageUrlString = imageUri?.toString()
                                val userData = hashMapOf<String, Any?>(
                                    "name" to name,
                                    "surname" to surname,
                                    "username" to email,
                                    "phone" to phone,
                                    "imageUrl" to imageUrlString,
                                    "uid" to uid,
                                    "points" to 0L
                                )

                                val db = FirebaseFirestore.getInstance()
                                db.collection("users")
                                    .document(uid)
                                    .set(userData)
                                    .addOnSuccessListener {
                                        _authState.value = AuthState.Authenticated
                                    }
                                    .addOnFailureListener { e ->
                                        _authState.value = AuthState.ErrorSignup("Greška pri čuvanju podataka: ${e.message}")
                                    }
                            }
                            else{
                                _authState.value = AuthState.ErrorSignup("Greška pri ažuriranju profila: ${profileTask.exception?.message}")
                            }
                        }
                } else {
                    _authState.value = AuthState.ErrorSignup("Korisnik sa tim korisničkim imenom već postoji")
                }
            }
    }
    fun logout() {
        auth.signOut()
        _authState.value = AuthState.Unauthenticated
    }

    sealed class AuthState {
        object Authenticated : AuthState()
        object Unauthenticated : AuthState()
        object Loading : AuthState()
        data class ErrorLogin(val message: String) : AuthState()
        data class ErrorSignup(val message: String) : AuthState()
    }
}