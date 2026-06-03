package com.example.digitip

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var btnRegister: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()

        etEmail = findViewById(R.id.et_email)
        etPassword = findViewById(R.id.et_password)
        btnLogin = findViewById(R.id.btn_login)
        btnRegister = findViewById(R.id.btn_register)

        btnRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        btnLogin.setOnClickListener {
            loginUser()
        }
    }

    private fun loginUser() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid ?: return@addOnCompleteListener

                    FirebaseFirestore.getInstance().collection("users").document(uid)
                        .get()
                        .addOnSuccessListener { document ->
                            val role = document.getString("role")
                            when (role) {
                                "Worker" -> {
                                    val workerId = document.getString("workerId")
                                    subscribeToTopics(hotelName = null, workerId = workerId) {
                                        startActivity(Intent(this, WorkerInfoActivity::class.java))
                                        finish()
                                    }
                                }
                                "Owner" -> {
                                    val hotelName = document.getString("hotelName")
                                    subscribeToTopics(hotelName = hotelName, workerId = null) {
                                        startActivity(Intent(this, OwnerInfoActivity::class.java))
                                        finish()
                                    }
                                }
                                else -> {
                                    Toast.makeText(this, "Invalid role", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Error fetching user details", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    Toast.makeText(this, "Login Failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun subscribeToTopics(
        hotelName: String?,
        workerId: String?,
        onComplete: () -> Unit
    ) {
        val messaging = FirebaseMessaging.getInstance()

        var ownerSubscriptionCompleted = true
        var workerSubscriptionCompleted = true

        // Subscribe Owner to their hotel's topic
        if (hotelName != null) {
            ownerSubscriptionCompleted = false
            messaging.subscribeToTopic("owner-$hotelName")
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        println("Subscribed to owner-$hotelName")
                    } else {
                        println("Failed to subscribe to owner-$hotelName: ${task.exception?.message}")
                    }
                    ownerSubscriptionCompleted = true
                    checkSubscriptionsCompleted(onComplete, ownerSubscriptionCompleted, workerSubscriptionCompleted)
                }
        }

        // Subscribe Worker to their ID topic
        if (workerId != null) {
            workerSubscriptionCompleted = false
            messaging.subscribeToTopic("worker-$workerId")
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        println("Subscribed to worker-$workerId")
                    } else {
                        println("Failed to subscribe to worker-$workerId: ${task.exception?.message}")
                    }
                    workerSubscriptionCompleted = true
                    checkSubscriptionsCompleted(onComplete, ownerSubscriptionCompleted, workerSubscriptionCompleted)
                }
        }

        // If no subscriptions are required, proceed immediately
        checkSubscriptionsCompleted(onComplete, ownerSubscriptionCompleted, workerSubscriptionCompleted)
    }

    private fun checkSubscriptionsCompleted(
        onComplete: () -> Unit,
        ownerSubscriptionCompleted: Boolean,
        workerSubscriptionCompleted: Boolean
    ) {
        if (ownerSubscriptionCompleted && workerSubscriptionCompleted) {
            onComplete()
        }
    }
}
