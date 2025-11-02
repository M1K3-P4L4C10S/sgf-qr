package com.example.app_gestionlotefarmaceutico

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.app_gestionlotefarmaceutico.ui.nav.Nav
import com.example.app_gestionlotefarmaceutico.ui.theme.AppGestionLoteFarmaceuticoTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        FirebaseApp.initializeApp(this)
        if (Firebase.auth.currentUser == null) {
            Firebase.auth.signInAnonymously()
                .addOnSuccessListener { Log.d("Auth", "Anon uid=${it.user?.uid}") }
                .addOnFailureListener { e -> Log.e("Auth", "Anon error", e) }
        }

        setContent {
            AppGestionLoteFarmaceuticoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val nav = rememberNavController()
                    Nav(navController = nav)
                }
            }
        }
    }
}
