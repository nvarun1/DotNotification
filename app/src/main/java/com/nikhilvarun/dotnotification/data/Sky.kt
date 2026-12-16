/*
 * Dot Notification
 * Sky.kt: Sky effects: seasons, live weather and how the sky is chosen.
 *
 * Author:    Nikhil Kumar Varun
 * GitHub:    https://github.com/nvarun1
 * LinkedIn:  https://www.linkedin.com/in/nikhil-kumar-varun/
 * Created:   2026
 *
 * Copyright (c) 2026 Nikhil Kumar Varun. All rights reserved.
 * Made with love in India.
 */

package com.nikhilvarun.dotnotification.data

import com.nikhilvarun.dotnotification.R
import android.Manifest
import androidx.annotation.StringRes
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/** What the background shows. Festivals ([festival]) take over the sky on their days. */
enum class Sky(@StringRes val label: Int, val festival: Boolean = false) {
    Sunny(R.string.sky_sunny),
    Cloudy(R.string.sky_cloudy),
    Rain(R.string.sky_rain),
    Thunder(R.string.sky_thunder),
    Snow(R.string.sky_snow),
    Fog(R.string.sky_fog),
    Spring(R.string.sky_spring),
    Autumn(R.string.sky_autumn),
    Night(R.string.sky_night),
    Aurora(R.string.sky_aurora),
    Monsoon(R.string.sky_monsoon),
    Meteors(R.string.sky_meteors),
    Diwali(R.string.sky_diwali, true),
    Holi(R.string.sky_holi, true),
    Navratri(R.string.sky_navratri, true),
    Eid(R.string.sky_eid, true),
    Christmas(R.string.sky_christmas, true),
}

/** Where the effect comes from. Live weather is opt-in: it is the only thing that uses the internet. */
enum class SkyMode(val id: String, @StringRes val label: Int) {
    Off("off", R.string.skymode_off),
    Seasons("seasons", R.string.skymode_seasons),
    Weather("weather", R.string.skymode_weather),
    Pick("pick", R.string.skymode_pick);

    companion object {
        fun byId(id: String?) = entries.firstOrNull { it.id == id } ?: Seasons
    }
}

/** The season and time of day, worked out on the phone. Needs no internet and no location. */
object Seasons {
    fun now(cal: Calendar = Calendar.getInstance()): Sky {
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        var month = cal.get(Calendar.MONTH) // 0 = January
        if (southernHemisphere()) month = (month + 6) % 12
        val night = hour < 6 || hour >= 19
        // South Asia: the monsoon, June to September, instead of summer and early autumn.
        if (monsoonCountry() && cal.get(Calendar.MONTH) in 5..8) return Sky.Monsoon
        val season = when (month) {
            2, 3, 4 -> Sky.Spring
            5, 6, 7 -> Sky.Sunny
            8, 9, 10 -> Sky.Autumn
            else -> Sky.Snow
        }
        return when {
            // Clear evenings in summer are starry, with shooting stars on meteor shower nights.
            night && season == Sky.Sunny -> if (meteorShower(cal)) Sky.Meteors else Sky.Night
            // Deep winter nights glow with an aurora.
            season == Sky.Snow && (hour >= 20 || hour < 5) -> Sky.Aurora
            night && meteorShower(cal) -> Sky.Meteors
            else -> season
        }
    }

    /**
     * The big yearly meteor showers, when shooting stars are easiest to see: Quadrantids
     * (3–4 January), Perseids (11–13 August) and Geminids (13–14 December).
     */
    fun meteorShower(cal: Calendar = Calendar.getInstance()): Boolean {
        val m = cal.get(Calendar.MONTH)
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return (m == Calendar.JANUARY && d in 3..4) || (m == Calendar.AUGUST && d in 11..13) ||
            (m == Calendar.DECEMBER && d in 13..14)
    }

    /** Countries with a summer monsoon, from the phone's time zone. */
    fun monsoonCountry(): Boolean {
        val id = TimeZone.getDefault().id
        return id in listOf(
            "Asia/Kolkata", "Asia/Calcutta", "Asia/Dhaka", "Asia/Kathmandu", "Asia/Katmandu",
            "Asia/Colombo", "Asia/Thimphu", "Asia/Karachi", "Asia/Yangon", "Asia/Rangoon",
        )
    }

    /** A rough guess from the phone's time zone, so Australia gets snow in July, not December. */
    private fun southernHemisphere(): Boolean {
        val id = TimeZone.getDefault().id
        val south = listOf(
            "Australia/", "Antarctica/", "Pacific/Auckland", "Pacific/Chatham", "Pacific/Fiji",
            "America/Argentina", "America/Santiago", "America/Sao_Paulo", "America/Montevideo",
            "America/Asuncion", "America/La_Paz", "America/Lima", "Africa/Johannesburg",
            "Africa/Maputo", "Africa/Harare", "Africa/Windhoek", "Africa/Gaborone", "Indian/Mauritius",
        )
        return south.any { id.startsWith(it) }
    }
}

/**
 * Live weather, only when the user turns it on. The phone's approximate position is rounded to
 * about 10 km before it is sent to Open-Meteo (open-meteo.com), which returns the current weather
 * code. Nothing else is sent.
 */
object LiveWeather {

    fun hasLocationPermission(ctx: Context) =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** The current sky at the phone's approximate position, or null if anything is missing. */
    suspend fun fetch(ctx: Context): Sky? {
        if (!hasLocationPermission(ctx)) return null
        val loc = approximateLocation(ctx) ?: return null
        // One decimal place is roughly 11 km: enough for weather, too coarse to find a home.
        val lat = (loc.latitude * 10).roundToInt() / 10.0
        val lon = (loc.longitude * 10).roundToInt() / 10.0
        return withContext(Dispatchers.IO) {
            try {
                val url = URL(
                    String.format(
                        Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.1f&longitude=%.1f&current=weather_code,is_day",
                        lat, lon,
                    ),
                )
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", "DotNotification")
                }
                try {
                    if (conn.responseCode != 200) return@withContext null
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val current = JSONObject(body).getJSONObject("current")
                    fromCode(current.getInt("weather_code"), current.optInt("is_day", 1) == 1)
                } finally {
                    conn.disconnect()
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    /** WMO weather codes, as Open-Meteo reports them. */
    fun fromCode(code: Int, isDay: Boolean): Sky = when (code) {
        0, 1 -> if (isDay) Sky.Sunny else if (Seasons.meteorShower()) Sky.Meteors else Sky.Night
        2, 3 -> Sky.Cloudy
        45, 48 -> Sky.Fog
        // Heavy rain in monsoon season is the monsoon.
        63, 65, 81, 82 -> if (Seasons.monsoonCountry() && Calendar.getInstance().get(Calendar.MONTH) in 5..8) Sky.Monsoon else Sky.Rain
        in 51..67, in 80..82 -> Sky.Rain
        in 71..77, 85, 86 -> Sky.Snow
        in 95..99 -> Sky.Thunder
        else -> Sky.Cloudy
    }

    @SuppressLint("MissingPermission") // checked in fetch()
    private suspend fun approximateLocation(ctx: Context): Location? {
        val lm = ctx.getSystemService(LocationManager::class.java) ?: return null
        // A recent position the phone already knows costs nothing.
        val known = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
            .mapNotNull { p -> try { lm.getLastKnownLocation(p) } catch (_: Exception) { null } }
            .maxByOrNull { it.time }
        if (known != null && System.currentTimeMillis() - known.time < 6 * 60 * 60_000L) return known
        // Otherwise ask once for a network position (no GPS), giving up after 15 seconds.
        if (!lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) return known
        return withTimeoutOrNull(15_000) {
            suspendCancellableCoroutine { cont ->
                val cancel = CancellationSignal()
                cont.invokeOnCancellation { cancel.cancel() }
                try {
                    LocationManagerCompat.getCurrentLocation(
                        lm, LocationManager.NETWORK_PROVIDER, cancel, ContextCompat.getMainExecutor(ctx),
                    ) { cont.resume(it) }
                } catch (_: Exception) {
                    cont.resume(null)
                }
            }
        } ?: known
    }
}
