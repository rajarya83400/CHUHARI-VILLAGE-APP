package com.chuhari.village.data

/**
 * Constants for Chuhari Village app.
 * Super Admin email is fetched dynamically from Firebase Realtime Database (`/config/superAdminEmail`).
 * All village records are stored live in Firebase Realtime Database — NO demo data is hardcoded in app code.
 */
object VillageSampleData {
    const val RTDB_URL = "https://chuhari-village-default-rtdb.firebaseio.com"

    // Real contact constants for RK Furniture & Steel, Chuhari showroom header
    const val rkFurniturePhone = "+919931591205"
    const val rkFurnitureEmail = "rkfurniturechuhari@gmail.com"
}
