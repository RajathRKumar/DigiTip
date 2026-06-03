package com.example.digitip

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore

class WorkerList : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var workerAdapter: WorkerAdapter
    private lateinit var hotelName: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_worker_list)

        recyclerView = findViewById(R.id.recyclerViewWorkers)
        recyclerView.layoutManager = LinearLayoutManager(this)

        hotelName = intent.getStringExtra("hotelName") ?: ""
        if (hotelName.isEmpty()) {
            Toast.makeText(this, "No hotel selected", Toast.LENGTH_SHORT).show()
            return
        }

        fetchWorkerList()
    }

    private fun fetchWorkerList() {
        val db = FirebaseFirestore.getInstance()
        db.collection("workers").whereEqualTo("hotelName", hotelName).get()
            .addOnSuccessListener { result ->
                val workers = result.mapNotNull { document ->
                    Worker(
                        name = document.getString("name") ?: "N/A",
                        phone = document.getString("phone") ?: "N/A",
                        address = document.getString("address") ?: "N/A",
                        upi = document.getString("upi") ?: "N/A",
                        workerId = document.getLong("workerId")?.toInt() ?: 0
                    )
                }
                workerAdapter = WorkerAdapter(workers)
                recyclerView.adapter = workerAdapter
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to load workers: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    data class Worker(
        val name: String,
        val phone: String,
        val address: String,
        val upi: String,
        val workerId: Int
    )

}
