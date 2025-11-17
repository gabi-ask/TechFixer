package com.example.techfixer.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.techfixer.AuthViewModel
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun LeaderboardPage(modifier: Modifier = Modifier,navController: NavController,authViewModel: AuthViewModel) {
    val firestore = FirebaseFirestore.getInstance()
    val users = remember { mutableStateOf<List<LeaderboardUser>>(emptyList()) }

    DisposableEffect(Unit) {
        val listener = firestore.collection("users")
            .orderBy("points", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {

                    return@addSnapshotListener
                }

                val list = snapshot?.documents?.map { doc ->
                    val data = doc.data ?: emptyMap<String, Any>()
                    LeaderboardUser(
                        uid = doc.id,
                        username = (data["username"] as? String) ?: "",
                        points = (data["points"] as? Number)?.toLong() ?: 0L
                    )
                } ?: emptyList()

                users.value = list
            }

        onDispose {
            listener.remove()
        }
    }

    // UI prikaz
    Column(modifier = Modifier.fillMaxSize().padding(top = 80.dp,start = 16.dp,end = 16.dp)) {
        Text(
            text = "Rang lista",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier
            .padding(bottom = 40.dp)
            .align(Alignment.CenterHorizontally)
        )


        LazyColumn(
            modifier = Modifier.fillMaxSize()
        )  {
            itemsIndexed(users.value) { index, user ->
                val backgroundColor = if (index % 2 == 0) Color.Transparent else Color.LightGray
                val textColor = if (index % 2 == 0) Color.White else Color.Black
                val borderColor = if (index % 2 == 0) Color.LightGray else Color.Gray
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(backgroundColor,RoundedCornerShape(4.dp))
                        .border(
                            width = 1.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .padding(vertical = 12.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${index + 1}. ${user.username} ",
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
                    Text(
                        text = "${user.points} poena",
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
                }

                Spacer(modifier = Modifier.height(7.dp))  // razmak između redova
            }

        }
    }
}
data class LeaderboardUser(
    val uid: String,
    val username: String,
    val points: Long = 0L
)
