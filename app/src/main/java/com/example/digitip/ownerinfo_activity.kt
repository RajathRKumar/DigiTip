package com.example.digitip

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.journeyapps.barcodescanner.BarcodeEncoder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class OwnerInfoActivity : AppCompatActivity() {
    private lateinit var ownerNameEditText: EditText
    private lateinit var hotelSpinner: Spinner
    private lateinit var upiIdEditText: EditText
    private lateinit var generateQrButton: Button
    private lateinit var saveInfoButton: Button
    private lateinit var qrCodeImageView: ImageView
    private lateinit var downloadIcon: ImageView
    private lateinit var editInfoButton: Button
    private lateinit var workerListButton: Button

    private var currentHotelName: String = ""
    private var isEditing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ownerinfo)

        // Initialize views
        ownerNameEditText = findViewById(R.id.etOwnerName)
        hotelSpinner = findViewById(R.id.spHotel)
        upiIdEditText = findViewById(R.id.etHotelUpi)
        generateQrButton = findViewById(R.id.btnGenerateQr)
        saveInfoButton = findViewById(R.id.btnSave)
        qrCodeImageView = findViewById(R.id.ivQrCode)
        downloadIcon = findViewById(R.id.btnDownloadQr)
        editInfoButton = findViewById(R.id.btnEditInfo)
        workerListButton = findViewById(R.id.btnViewWorkerList)
        billHistoryButton= findViewById(R.id.billHistoryButtons)
        // Load hotel list and saved data
        loadHotelList { hotelNames ->
            setupHotelSpinner(hotelNames)
        }
        loadSavedData()

        // Set listeners
        generateQrButton.setOnClickListener { generateQRCode() }
        saveInfoButton.setOnClickListener { saveInfo() }
        editInfoButton.setOnClickListener { toggleEditInfo() }
        downloadIcon.setOnClickListener { downloadQRCode() }
        workerListButton.setOnClickListener { navigateToWorkerList() }
        billHistoryButton.setOnClickListener {
            navigateToBillHistory()
        }
    }

    private fun loadHotelList(onHotelsLoaded: (List<String>) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        db.collection("hotels").get()
            .addOnSuccessListener { result ->
                val hotelNames = result.mapNotNull { it.getString("hotelName") }
                Log.d("FirebaseHotels", "Fetched hotels: $hotelNames")
                onHotelsLoaded(hotelNames)
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to load hotels: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setupHotelSpinner(hotelNames: List<String>) {
        val hotelListWithPlaceholder = mutableListOf("Select Your Hotel")
        hotelListWithPlaceholder.addAll(hotelNames)

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, hotelListWithPlaceholder)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        hotelSpinner.adapter = adapter
        hotelSpinner.setSelection(0)

        hotelSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View, position: Int, id: Long) {
                currentHotelName = if (position == 0) "" else hotelListWithPlaceholder[position]
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                currentHotelName = ""
            }
        }
    }

    private fun loadSavedData() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val db = FirebaseFirestore.getInstance()
        db.collection("ownerInfo").document(userId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    ownerNameEditText.setText(document.getString("ownerName"))
                    upiIdEditText.setText(document.getString("upiId"))
                    val savedHotel = document.getString("hotelName")
                    val qrCodeBase64 = document.getString("qrCode")

                    loadHotelList { hotelNames ->
                        setupHotelSpinner(hotelNames)
                        val position = hotelNames.indexOf(savedHotel)
                        if (position != -1) {
                            hotelSpinner.setSelection(position + 1) // Adjust for placeholder
                        }
                    }

                    qrCodeBase64?.let {
                        val decodedBytes = Base64.decode(it, Base64.DEFAULT)
                        val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                        qrCodeImageView.setImageBitmap(bitmap)
                        qrCodeImageView.visibility = View.VISIBLE
                        downloadIcon.visibility = View.VISIBLE
                    }

                    disableEditing()
                    editInfoButton.visibility = View.VISIBLE
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to load data: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun generateQRCode() {
        val ownerId = FirebaseAuth.getInstance().currentUser?.uid ?: return showToast("User not authenticated.")

        val upiId = upiIdEditText.text.toString().trim()
        if (currentHotelName.isEmpty() || upiId.isEmpty()) {
            showToast("Please complete all required fields.")
            return
        }

        val paymentUrl = "https://digitip-payment.onrender.com/?hotelName=$currentHotelName"
        Log.d("QRCodeData", "Generated Payment URL: $paymentUrl")

        try {
            val barcodeEncoder = BarcodeEncoder()
            val bitmap = barcodeEncoder.encodeBitmap(paymentUrl, com.google.zxing.BarcodeFormat.QR_CODE, 500, 500)
            qrCodeImageView.setImageBitmap(bitmap)
            qrCodeImageView.visibility = View.VISIBLE
            downloadIcon.visibility = View.VISIBLE

            val byteArrayOutputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, byteArrayOutputStream)
            val qrCodeBase64 = Base64.encodeToString(byteArrayOutputStream.toByteArray(), Base64.DEFAULT)

            saveQRCodeToFirestore(ownerId, qrCodeBase64)
        } catch (e: Exception) {
            showToast("Failed to generate QR code: ${e.message}")
        }
    }

    private fun saveQRCodeToFirestore(ownerId: String, qrCodeBase64: String) {
        val db = FirebaseFirestore.getInstance()
        val dataToSave = hashMapOf(
            "ownerName" to ownerNameEditText.text.toString().trim(),
            "upiId" to upiIdEditText.text.toString().trim(),
            "hotelName" to currentHotelName,
            "qrCode" to qrCodeBase64
        )

        db.collection("ownerInfo").document(ownerId).set(dataToSave)
            .addOnSuccessListener {
                showToast("QR Code and Info Saved Successfully")
            }
            .addOnFailureListener { e ->
                showToast("Failed to save info: ${e.message}")
            }
    }

    private fun saveInfo() {
        val ownerName = ownerNameEditText.text.toString().trim()
        val upiId = upiIdEditText.text.toString().trim()

        if (ownerName.isEmpty() || upiId.isEmpty() || currentHotelName.isEmpty()) {
            showToast("Please complete all required fields before saving.")
            return
        }

        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val db = FirebaseFirestore.getInstance()

        db.collection("ownerInfo").document(userId).get()
            .addOnSuccessListener { document ->
                val qrCodeBase64 = document.getString("qrCode")
                val dataToSave = hashMapOf(
                    "ownerName" to ownerName,
                    "upiId" to upiId,
                    "hotelName" to currentHotelName
                )
                qrCodeBase64?.let { dataToSave["qrCode"] = it }

                db.collection("ownerInfo").document(userId).set(dataToSave)
                    .addOnSuccessListener {
                        showToast("Information saved successfully")
                        disableEditing()
                        editInfoButton.visibility = View.VISIBLE
                    }
                    .addOnFailureListener { e ->
                        showToast("Failed to save information: ${e.message}")
                    }
            }
    }

    private fun disableEditing() {
        ownerNameEditText.isEnabled = false
        upiIdEditText.isEnabled = false
        hotelSpinner.isEnabled = false
        generateQrButton.isEnabled = false
        saveInfoButton.isEnabled = false
    }

    private fun toggleEditInfo() {
        isEditing = !isEditing
        ownerNameEditText.isEnabled = isEditing
        upiIdEditText.isEnabled = isEditing
        hotelSpinner.isEnabled = isEditing
        generateQrButton.isEnabled = isEditing
        saveInfoButton.isEnabled = isEditing

        if (isEditing) {
            editInfoButton.text = "Save Changes"
        } else {
            editInfoButton.text = "Edit Info"
        }
    }

    private fun downloadQRCode() {
        qrCodeImageView.drawable?.let {
            if (it is BitmapDrawable) {
                val bitmap = it.bitmap
                val file = File(getExternalFilesDir(null), "qr_code.png")
                try {
                    FileOutputStream(file).use { outputStream ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                        outputStream.flush()
                    }
                    showToast("QR Code downloaded successfully")
                } catch (e: Exception) {
                    showToast("Failed to download QR code: ${e.message}")
                }
            } else {
                showToast("No QR Code to download")
            }
        } ?: showToast("QR Code not available")
    }

    private fun navigateToWorkerList() {
        val intent = Intent(this, WorkerList::class.java)
        intent.putExtra("hotelName", currentHotelName)
        startActivity(intent)
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    private fun navigateToBillHistory() {
        if (currentHotelName.isEmpty()) {
            showToast("Please select your hotel to view bill history.")
            return
        }

        val intent = Intent(this, BillHistoryActivity::class.java)
        intent.putExtra("hotelName", currentHotelName)
        startActivity(intent)
    }

}
