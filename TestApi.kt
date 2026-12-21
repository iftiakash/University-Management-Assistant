import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

fun main() {
    val types = listOf("staff", "officers", "executive", "faculty")
    for (type in types) {
        val url = URL("https://api.diu.ac/public/$type")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        
        try {
            val response = conn.inputStream.bufferedReader().use { it.readText() }
            val trimmed = response.trim()
            println("Type: $type - Response starts with: ${trimmed.take(30)}")
            var itemsCount = 0
            if (trimmed.startsWith("[")) {
                itemsCount = JSONArray(trimmed).length()
            } else if (trimmed.startsWith("{")) {
                itemsCount = JSONObject(trimmed).length()
            }
            println("Type: $type - Parsed Root Length: $itemsCount")
        } catch (e: Exception) {
            println("Error fetching $type: ${e.message}")
        }
    }
}
