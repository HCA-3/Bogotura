package com.example.bogoruta.core.network

import com.example.bogoruta.core.security.InputSanitizer
import com.example.bogoruta.domain.model.GeoPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

actual object BogotaStreetServices {

    private const val USER_AGENT = "BogoRuta/3.0 (Android; Bogota Smart Routing; UCatolica)"
    private const val TIMEOUT_MS = 5500

    actual suspend fun fetchStreetGeometry(waypoints: List<GeoPoint>): List<GeoPoint>? =
        withContext(Dispatchers.IO) {
            if (waypoints.size < 2) return@withContext null
            runCatching {
                // OSRM acepta lon,lat separados por ';'
                val coordsParam = waypoints.joinToString(";") { "${it.lon},${it.lat}" }
                val urlStr = "https://router.project-osrm.org/route/v1/driving/$coordsParam?overview=full&geometries=geojson"
                val body = httpGetHttps(urlStr) ?: return@runCatching null
                val root = JSONObject(body)
                if (root.optString("code") != "Ok") return@runCatching null
                val routes = root.optJSONArray("routes") ?: return@runCatching null
                if (routes.length() == 0) return@runCatching null
                val coords = routes.getJSONObject(0)
                    .getJSONObject("geometry")
                    .getJSONArray("coordinates")
                val points = ArrayList<GeoPoint>(coords.length())
                for (i in 0 until coords.length()) {
                    val pair = coords.getJSONArray(i)
                    val gp = GeoPoint(lat = pair.getDouble(1), lon = pair.getDouble(0))
                    if (InputSanitizer.isWithinBogotaGeofence(gp)) {
                        points.add(gp)
                    }
                }
                if (points.size >= 2) points else null
            }.getOrNull()
        }

    actual suspend fun searchBogotaAddresses(query: String): List<GeocodedPlace> =
        withContext(Dispatchers.IO) {
            val clean = InputSanitizer.sanitizeSearchQuery(query).trim()
            if (clean.length < 3) return@withContext emptyList()
            runCatching {
                val encoded = URLEncoder.encode("$clean, Bogotá, Colombia", "UTF-8")
                // Bounded strictly to Bogotá WGS84 geofence
                val urlStr = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=6&bounded=1&viewbox=-74.35,4.95,-73.90,4.30&accept-language=es"
                val body = httpGetHttps(urlStr) ?: return@runCatching emptyList()
                val arr = JSONArray(body)
                val results = mutableListOf<GeocodedPlace>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                    val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                    val gp = GeoPoint(lat, lon)
                    if (!InputSanitizer.isWithinBogotaGeofence(gp)) continue
                    val display = obj.optString("display_name").ifBlank { clean }
                    val short = display.split(",").take(2).joinToString(", ").trim()
                    results += GeocodedPlace(
                        displayName = display,
                        shortName = short.ifBlank { clean },
                        location = gp,
                    )
                }
                results
            }.getOrDefault(emptyList())
        }

    private fun httpGetHttps(urlStr: String): String? {
        if (!urlStr.startsWith("https://")) return null
        val conn = (URL(urlStr).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }
}
