package com.example.digitip

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.UUID

class WorkerInfoActivity : AppCompatActivity() {

    private lateinit var etName: EditText
    private lateinit var etPhone: EditText
    private lateinit var etAddress: EditText
    private lateinit var etUpi: EditText
    private lateinit var spHotel: Spinner
    private lateinit var tvWorkerId: TextView
    private lateinit var btnSave: Button
    private lateinit var btnEditInfo: Button

    private lateinit var db: FirebaseFirestore
    private var workerId: Int = 0
    private var selectedHotel: String? = null
    private var userId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_workerinfo)

        // Initialize Firebase
        db = FirebaseFirestore.getInstance()
        userId = FirebaseAuth.getInstance().currentUser?.uid

        // Initialize views
        etName = findViewById(R.id.etName)
        etPhone = findViewById(R.id.etPhone)
        etAddress = findViewById(R.id.etAddress)
        etUpi = findViewById(R.id.etUpi)
        spHotel = findViewById(R.id.spHotel)
        tvWorkerId = findViewById(R.id.tvWorkerId)
        btnSave = findViewById(R.id.btnSave)
        btnEditInfo = findViewById(R.id.btnEditInfo)

        btnEditInfo.visibility = View.GONE // Initially hide the Edit Info button

        // Load spinner with hotel names
        loadHotelNames()

        // Save button click listener
        btnSave.setOnClickListener {
            saveWorkerInfo()
        }

        // Edit Info button click listener
        btnEditInfo.setOnClickListener {
            enableEditing()
        }

        // Check if info already exists
        fetchWorkerInfo()
    }

    private fun loadHotelNames() {
        Log.d("WorkerInfoActivity", "Fetching hotels from Firestore collection 'hotels'")
        db.collection("hotels").get()
            .addOnSuccessListener { result ->
                if (!result.isEmpty) {
                    val hotelNames = result.mapNotNull { it.getString("hotelName") }
                    if (hotelNames.isNotEmpty()) {
                        Log.d("WorkerInfoActivity", "Hotels fetched: $hotelNames")
                        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, hotelNames)
                        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        spHotel.adapter = adapter

                        spHotel.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                                selectedHotel = hotelNames[position]
                                Log.d("WorkerInfoActivity", "Selected hotel: $selectedHotel")
                                generateWorkerId()
                            }

                            override fun onNothingSelected(parent: AdapterView<*>?) {
                                selectedHotel = null
                            }
                        }
                    } else {
                        Log.w("WorkerInfoActivity", "No hotels found")
                        Toast.makeText(this, "No hotels found", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Log.w("WorkerInfoActivity", "Hotels collection is empty")
                    Toast.makeText(this, "Hotels collection is empty", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { exception ->
                Log.e("WorkerInfoActivity", "Failed to load hotels", exception)
                Toast.makeText(this, "Failed to load hotels", Toast.LENGTH_SHORT).show()
            }
    }

    private fun generateWorkerId() {
        selectedHotel?.let { hotel ->
            db.collection("hotels")
                .whereEqualTo("hotelName", hotel)
                .get()
                .addOnSuccessListener { result ->
                    if (!result.isEmpty) {
                        val hotelDoc = result.documents[0]
                        val workerIds = hotelDoc.get("workerIds") as? ArrayList<Long> ?: arrayListOf()

                        // Calculate the next worker ID
                        workerId = if (workerIds.isEmpty()) 1 else (workerIds.maxOrNull()?.toInt() ?: 0) + 1
                        tvWorkerId.text = "Worker ID: $workerId"
                    } else {
                        Toast.makeText(this, "Hotel not found in database", Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Failed to fetch hotel data", Toast.LENGTH_SHORT).show()
                }
        }
    }


    private fun saveWorkerInfo() {
        val name = etName.text.toString()
        val phone = etPhone.text.toString()
        val address = etAddress.text.toString()
        val upi = etUpi.text.toString()

        if (name.isEmpty() || phone.isEmpty() || address.isEmpty() || upi.isEmpty() || selectedHotel == null) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        val workerData = mapOf(
            "name" to name,
            "phone" to phone,
            "address" to address,
            "hotelName" to selectedHotel,
            "upi" to upi,
            "workerId" to workerId,
            "userId" to userId
        )

        db.collection("workers").document(userId ?: UUID.randomUUID().toString())
            .set(workerData)
            .addOnSuccessListener {
                updateHotelWorkerInfo(selectedHotel!!)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to save worker info", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateHotelWorkerInfo(hotel: String) {
        db.collection("hotels")
            .whereEqualTo("hotelName", hotel)
            .get()
            .addOnSuccessListener { result ->
                if (!result.isEmpty) {
                    val hotelDoc = result.documents[0]
                    val hotelId = hotelDoc.id

                    val newWorkerCount = (hotelDoc.getLong("workerCount")?.toInt() ?: 0) + 1
                    val workerIds = hotelDoc.get("workerIds") as? ArrayList<Long> ?: arrayListOf()
                    workerIds.add(workerId.toLong())

                    val updates = mapOf(
                        "workerCount" to newWorkerCount,
                        "workerIds" to workerIds
                    )

                    db.collection("hotels").document(hotelId)
                        .update(updates)
                        .addOnSuccessListener {
                            Toast.makeText(this, "Worker info saved and hotel updated", Toast.LENGTH_SHORT).show()
                            disableEditing()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Failed to update hotel info", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to fetch hotel data", Toast.LENGTH_SHORT).show()
            }
    }

    private fun fetchWorkerInfo() {
        userId?.let { uid ->
            db.collection("workers").document(uid).get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        etName.setText(document.getString("name"))
                        etPhone.setText(document.getString("phone"))
                        etAddress.setText(document.getString("address"))
                        etUpi.setText(document.getString("upi"))
                        tvWorkerId.text = "Worker ID: ${document.getLong("workerId")?.toInt() ?: 0}"
                        selectedHotel = document.getString("hotelName")

                        // Set the selected hotel in the spinner
                        val hotelName = selectedHotel
                        if (!hotelName.isNullOrEmpty()) {
                            val adapter = spHotel.adapter as? ArrayAdapter<String>
                            val position = adapter?.getPosition(hotelName)
                            if (position != null && position >= 0) {
                                spHotel.setSelection(position)
                            }
                        }

                        disableEditing()
                    } else {
                        enableEditing()
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Failed to fetch worker info", Toast.LENGTH_SHORT).show()
                    enableEditing()
                }
        }
    }


    private fun disableEditing() {
        etName.isEnabled = false
        etPhone.isEnabled = false
        etAddress.isEnabled = false
        etUpi.isEnabled = false
        spHotel.isEnabled = false
        btnSave.visibility = View.GONE
        btnEditInfo.visibility = View.VISIBLE
    }

    private fun enableEditing() {
        etName.isEnabled = true
        etPhone.isEnabled = true
        etAddress.isEnabled = true
        etUpi.isEnabled = true
        spHotel.isEnabled = true
        btnSave.visibility = View.VISIBLE
        btnEditInfo.visibility = View.GONE
    }
}
