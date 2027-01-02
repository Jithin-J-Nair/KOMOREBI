package com.komorebi.japan.model

data class Destination(
    val id: String, val name: String, val jp: String, val pref: String,
    val region: String, val cat: String, val lat: Double, val lon: Double,
    val tags: List<String>, val season: String, val desc: String, val culture: String,
    val published: Boolean = true, val custom: Boolean = false,
    val duration: String = "", val station: String = "", val photoTip: String = "",
    val hidden: Boolean = false, val difficulty: String = "", val elevation: String = "",
    val access: String = "Check the official site for step-free access details."
)

data class TripStop(val destId: String, val note: String = "")
data class TripDay(val label: String, val stops: List<TripStop> = emptyList())
data class Trip(
    val id: String, val name: String, val startDate: String = "",
    val days: List<TripDay> = listOf(TripDay("Day 1")), val notes: String = "", val budgetJpy: Int = 0
)
data class PlaceCollection(val name: String, val items: List<String> = emptyList())
data class Prefs(
    val onboarded: Boolean = false, val name: String = "Traveller", val lang: String = "English",
    val interests: List<String> = listOf("culture", "nature"), val pace: String = "Balanced",
    val budget: String = "Moderate", val dark: Boolean = false, val guest: Boolean = true,
    val reducedMotion: Boolean = false, val largeText: Boolean = false,
    val notif: Boolean = true, val googleKey: String = ""
)

/** Travel Wallet entry — user-entered reservation/hotel/note, stored only on-device. */
data class WalletItem(val id: String, val kind: String, val title: String,
    val ref: String = "", val detail: String = "", val date: String = "")
