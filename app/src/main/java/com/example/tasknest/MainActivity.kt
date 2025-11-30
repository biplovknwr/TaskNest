package com.example.tasknest

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.tasknest.ui.theme.TaskNestTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Firebase
        FirebaseApp.initializeApp(this)
        auth = FirebaseAuth.getInstance()

        // 🔹 Create Firestore instance here
        val firestore = FirebaseFirestore.getInstance()

        setContent {
            TaskNestTheme {
                // 🔹 Pass BOTH auth and firestore down
                TaskNestApp(
                    auth = auth,
                    firestore = firestore
                )
            }
        }
    }
}
