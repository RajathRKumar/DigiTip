# 🚀 “DigiTip- A Tap for Every Tip”

## 📌 Overview

Digitip is an Android-based digital tipping and bill payment system designed for hotels and restaurants.
It allows customers to scan a QR code, pay the bill amount to the hotel, and send tips directly to workers.

The system uses Firebase for authentication, database management, and real-time notifications.

---

## 🎯 Problem Statement

In restaurants:

* Workers depend on cash tips.
* Tip distribution lacks transparency.
* Digital payments do not easily split tips.

Digitip solves this by enabling:
✔ Direct tip transfers to workers
✔ Bill payments to hotel
✔ QR-based payment flow
✔ Role-based dashboards

---

## 🏗 Architecture

### 🔐 Authentication

* Firebase Authentication
* Role-based login (Owner / Worker)

### 🗂 Database (Firestore Collections)

* `users`
* `hotels`
* `workers`
* `ownerInfo`
* `payments`

### 🔔 Notifications

* Firebase Cloud Messaging (Topic-based)

  * owner-hotelName
  * worker-workerId

---

## 👷 Worker Features

* Profile creation
* Auto-generated Worker ID
* Hotel selection
* Tip history tracking
* Receives tip notifications

---

## 🏨 Owner Features

* Save hotel details
* Generate dynamic QR code
* View worker list
* View bill history
* Download QR
* Receive bill notifications

---

## 🌐 Payment Flow

1. Customer scans QR code
2. Opens payment webpage
3. Enters:

   * Bill Amount
   * Tip Amount
   * Worker ID
4. Payment is processed
5. Bill → Hotel UPI
   Tip → Worker UPI
6. Payment success page displayed

---

## 📱 App Screenshots

### 🔐 Login Screen

<p align="center">
  <img src="screenshots/login.png" width="300" height="450">
</p>

### 📝 Register Screen

<p align="center">
  <img src="screenshots/register.png" width="300" height="450">
</p>

### 👷 Worker Profile

<p align="center">
  <img src="screenshots/worker_profile.png" width="300" height="450">
</p>

### 🏨 Owner Dashboard

<p align="center">
  <img src="screenshots/owner_dashboard.png" width="300" height="450">
</p>

### 👥 Worker List

<p align="center">
  <img src="screenshots/worker_list.png" width="300" height="450">
</p>

### 💳 Payment Page

<p align="center">
  <img src="screenshots/payment_page.png" width="300" height="450">
</p>

### ✅ Payment Success

<p align="center">
  <img src="screenshots/payment_success.png" width="300" height="450">
</p>

### 💰 Tip History

<p align="center">
  <img src="screenshots/tip_history.png" width="300" height="450">
</p>

---

## 🛠 Tech Stack

* Kotlin
* Android Studio
* Firebase Authentication
* Firebase Firestore
* Firebase Cloud Messaging
* ZXing (QR Code generation)
* HTML/CSS/JavaScript (Payment page)

---

## 🔥 Key Technical Highlights

* Role-based navigation system
* Firestore relational modeling
* Dynamic worker ID generation
* QR code generation with embedded parameters
* Topic-based push notification system
* Cross-collection data synchronization

---

## 🚀 Future Improvements

* Secure payment gateway integration (Razorpay)
* Firestore transactions for worker ID safety
* Real-time snapshot listeners
* Advanced UI animations
* Admin dashboard

---



