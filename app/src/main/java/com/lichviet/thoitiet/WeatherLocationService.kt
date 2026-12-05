package com.lichviet.thoitiet

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import androidx.compose.ui.graphics.Color
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class LiveWeatherData(
    val locationName: String,
    val tempC: Int,
    val condition: String,
    val humidity: Int,
    val windKmh: Int,
    val isGps: Boolean,
    val gradientColors: List<Color>,
    val hourly: List<Pair<String, Int>>
)

object WeatherLocationService {

    val PRESET_CITIES = listOf(
        Triple("Vĩnh Long", 10.2537, 105.9722),
        Triple("TP. Hồ Chí Minh", 10.8231, 106.6297),
        Triple("Hà Nội", 21.0285, 105.8542),
        Triple("Đà Nẵng", 16.0544, 108.2022),
        Triple("Cần Thơ", 10.0452, 105.7469),
        Triple("Đà Lạt", 11.9404, 108.4583)
    )

    @SuppressLint("MissingPermission")
    suspend fun getCurrentGpsCoordinates(context: Context): Pair<Double, Double>? {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val tokenSource = CancellationTokenSource()

        val freshLoc: Location? = suspendCancellableCoroutine<Location?> { cont ->
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
                .addOnSuccessListener { loc -> cont.resume(loc) }
                .addOnFailureListener { cont.resume(null) }
        }
        val target: Location? = freshLoc ?: suspendCancellableCoroutine<Location?> { cont ->
            client.lastLocation
                .addOnSuccessListener { loc -> cont.resume(loc) }
                .addOnFailureListener { cont.resume(null) }
        }
        return target?.let { it.latitude to it.longitude }
    }

    suspend fun resolveLocationName(context: Context, lat: Double, lon: Double): String {
        return withContext(Dispatchers.IO) {
            try {
                if (!Geocoder.isPresent()) {
                    return@withContext "GPS (${String.format(Locale.US, "%.2f", lat)}, ${String.format(Locale.US, "%.2f", lon)})"
                }
                val geocoder = Geocoder(context, Locale("vi", "VN"))
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(lat, lon, 1)
                val addr = addresses?.firstOrNull()
                val admin = addr?.adminArea
                val subAdmin = addr?.subAdminArea
                val locality = addr?.locality
                val parts = listOfNotNull(locality, subAdmin, admin)
                    .distinct()
                    .filter { it.isNotBlank() }
                if (parts.isNotEmpty()) parts.joinToString(", ")
                else "GPS (${String.format(Locale.US, "%.2f", lat)}, ${String.format(Locale.US, "%.2f", lon)})"
            } catch (_: Exception) {
                "GPS (${String.format(Locale.US, "%.2f", lat)}, ${String.format(Locale.US, "%.2f", lon)})"
            }
        }
    }

    suspend fun fetchWeather(
        lat: Double,
        lon: Double,
        labelName: String,
        isGps: Boolean
    ): LiveWeatherData {
        return withContext(Dispatchers.IO) {
            val urlStr =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m" +
                    "&hourly=temperature_2m,weather_code&timezone=Asia%2FBangkok&forecast_days=1"

            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 10000
            }

            try {
                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(raw)
                val current = root.getJSONObject("current")
                val temp = current.getDouble("temperature_2m").roundToInt()
                val humidity = current.getInt("relative_humidity_2m")
                val wind = current.getDouble("wind_speed_10m").roundToInt()
                val code = current.getInt("weather_code")

                val hourlyObj = root.getJSONObject("hourly")
                val times = hourlyObj.getJSONArray("time")
                val temps = hourlyObj.getJSONArray("temperature_2m")

                val sampleIndices = listOf(6, 9, 12, 15, 18, 21).filter { it < times.length() }
                val hourlyList = sampleIndices.map { idx ->
                    val timeStr = times.getString(idx).substringAfter("T").take(5)
                    val tVal = temps.getDouble(idx).roundToInt()
                    timeStr to tVal
                }

                LiveWeatherData(
                    locationName = labelName,
                    tempC = temp,
                    condition = weatherCodeToVietnamese(code),
                    humidity = humidity,
                    windKmh = wind,
                    isGps = isGps,
                    gradientColors = weatherGradient(code),
                    hourly = hourlyList
                )
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun weatherCodeToVietnamese(code: Int): String = when (code) {
        0 -> "Trời quang, nắng đẹp"
        1, 2 -> "Ít mây, dễ chịu"
        3 -> "Nhiều mây"
        45, 48 -> "Có sương mù"
        51, 53, 55 -> "Mưa phùn nhẹ"
        61, 63, 65 -> "Có mưa"
        80, 81, 82 -> "Mưa rào"
        95, 96, 99 -> "Giông, có mưa rào"
        else -> "Thời tiết ổn định"
    }

    private fun weatherGradient(code: Int): List<Color> = when (code) {
        0, 1, 2 -> listOf(Color(0xFF0288D1), Color(0xFF26C6DA))
        3, 45, 48 -> listOf(Color(0xFF455A64), Color(0xFF78909C))
        else -> listOf(Color(0xFF283593), Color(0xFF5C6BC0))
    }

    fun saveWidgetSnapshot(
        context: Context,
        locationName: String,
        tempC: Int,
        condition: String,
        solarText: String,
        lunarText: String
    ) {
        context.getSharedPreferences("lich_viet_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("w_loc", locationName)
            .putInt("w_temp", tempC)
            .putString("w_cond", condition)
            .putString("w_solar", solarText)
            .putString("w_lunar", lunarText)
            .apply()
    }
}
