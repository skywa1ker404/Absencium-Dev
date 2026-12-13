package skywa1ker404.absencium.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import skywa1ker404.absencium.logging.DebugLogger
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** A picture for a note: its bytes, file type, and the credit line to show under it. */
class DiagramPicture(val bytes: ByteArray, val mimeType: String, val extension: String, val caption: String)

/**
 * Finds or draws the diagrams an AI answer asked for. Fetching searches Wikimedia Commons (freely licensed pictures, no key,
 * only the search words are sent) and keeps the licence in the caption. Drawing asks the user's own AI provider.
 * Both are optional and only run when the user switched them on.
 */
class DiagramService(private val ai: AiClient, private val offline: () -> Boolean = { false }) {

    /** The best freely licensed picture for [query], or null when nothing fits or the network is unavailable. */
    suspend fun fetch(query: String): DiagramPicture? = withContext(Dispatchers.IO) {
        if (offline()) return@withContext null
        val keywords = significantWords(query)
        for (variant in queryVariants(query)) {
            try {
                val url = "https://commons.wikimedia.org/w/api.php?action=query&format=json&generator=search&gsrnamespace=6&gsrlimit=12" +
                    "&gsrsearch=${URLEncoder.encode(variant, "UTF-8")}" +
                    "&prop=imageinfo&iiprop=url|mime|extmetadata&iiurlwidth=1000"
                val pick = pickBest(get(url).toString(Charsets.UTF_8), keywords) ?: continue
                val bytes = get(pick.imageUrl)
                if (bytes.isEmpty() || bytes.size > MAX_BYTES) continue
                val png = pick.mime != "image/jpeg"
                return@withContext DiagramPicture(bytes, if (png) "image/png" else "image/jpeg", if (png) "png" else "jpg", pick.caption)
            } catch (e: IOException) {
                DebugLogger.e("Diagrams", "Could not fetch a diagram for \"$variant\"", e)
            } catch (e: org.json.JSONException) {
                DebugLogger.e("Diagrams", "Unexpected reply while fetching a diagram", e)
            }
        }
        // Second source: Openverse, a free index of openly licensed pictures from many sites (no key needed).
        for (variant in queryVariants(query)) {
            try {
                val url = "https://api.openverse.org/v1/images/?page_size=10&mature=false&q=${URLEncoder.encode(variant, "UTF-8")}"
                val pick = pickOpenverse(get(url).toString(Charsets.UTF_8), keywords) ?: continue
                val bytes = get(pick.imageUrl)
                if (bytes.isEmpty() || bytes.size > MAX_BYTES) continue
                val jpeg = bytes.size > 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()
                return@withContext DiagramPicture(bytes, if (jpeg) "image/jpeg" else "image/png", if (jpeg) "jpg" else "png", pick.caption)
            } catch (e: IOException) {
                DebugLogger.e("Diagrams", "Openverse failed for \"$variant\"", e)
            } catch (e: org.json.JSONException) {
                DebugLogger.e("Diagrams", "Unexpected Openverse reply", e)
            }
        }
        null
    }

    /** Draws [description] as a clean labelled diagram on a white background. Throws [AiException] with a readable reason. */
    suspend fun draw(connection: AiConnection, description: String): DiagramPicture {
        val bytes = ai.generateImage(
            connection,
            "Draw a clean, flat, textbook-style educational diagram on a plain white background: $description. " +
                "Use clear labels in a legible font, thin dark outlines and a few soft colours. No watermark, no decoration.",
        )
        val png = bytes.size > 8 && bytes[1] == 'P'.code.toByte() && bytes[2] == 'N'.code.toByte()
        return DiagramPicture(bytes, if (png) "image/png" else "image/jpeg", if (png) "png" else "jpg", "Drawn by AI")
    }

    class Pick(val imageUrl: String, val mime: String, val caption: String)

    private fun get(url: String): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("User-Agent", "Absencium/1.0 (offline-first student app; GPL-3.0)")
            if (connection.responseCode !in 200..299) throw IOException("HTTP ${connection.responseCode}")
            return connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val MAX_BYTES = 6_000_000

        private val cutWords = Regex("""\s+(showing|with|including|that shows|which shows|labelled|labeled|depicting|illustrating)\s+""", RegexOption.IGNORE_CASE)
        private val fillers = setOf("a", "an", "the", "of", "and", "detailed", "simple", "labelled", "labeled", "clear", "step", "by", "process", "showing")

        /**
         * A long description rarely matches anything, so it is tried shorter and shorter: the part before "showing / with",
         * its main words with "diagram", then just the first two words. Pure, so it is tested.
         */
        fun queryVariants(description: String): List<String> {
            val cleaned = description.replace(Regex("""[^\p{L}\p{N}\s-]"""), " ").replace(Regex("""\s+"""), " ").trim()
            val head = cutWords.split(cleaned).first().trim()
            val words = head.split(' ').filter { it.isNotBlank() }
            val keywords = words.filter { it.lowercase() !in fillers }
            return listOf(
                words.take(7).joinToString(" "),
                (keywords.take(4) + "diagram").joinToString(" "),
                keywords.take(3).joinToString(" "),
                keywords.take(2).joinToString(" "),
            ).filter { it.isNotBlank() }.distinct()
        }

        private val languageCodes = setOf(
            "sr", "cs", "de", "fr", "es", "it", "pt", "ru", "ja", "zh", "ko", "ar", "nl", "pl", "tr", "hi", "bn", "ta", "te", "mr", "gu", "ur",
            "fa", "he", "el", "sv", "no", "nb", "da", "fi", "hu", "ro", "bg", "uk", "vi", "th", "id", "ms", "ca", "hr", "sk", "sl", "lt", "lv",
            "et", "sq", "mk", "bs", "sh", "ml", "kn", "pa", "ne", "si", "my", "km", "eu", "gl", "af", "sw", "be", "ka", "hy", "az", "kk", "uz",
        )

        /** The words of a description that a good picture's title should contain (plural endings ignored, small words dropped). */
        fun significantWords(description: String): List<String> =
            description.lowercase().split(Regex("""[^\p{L}\p{N}]+"""))
                .filter { it.length >= 3 && it !in fillers && it !in setOf("diagram", "figure", "picture", "image", "labelled", "labeled", "showing", "with", "for", "from") }
                .map { it.removeSuffix("s") }
                .distinct()
                .take(6)

        /**
         * Whether a picture's title looks right: Latin letters only, no language tag such as "-sr" or "_de", and it shares
         * enough words with what was asked for. Better no picture than an unrelated or foreign-language one.
         */
        fun suitable(title: String, keywords: List<String>): Boolean {
            if (title.any { it.isLetter() && it.code > 0x24F }) return false
            val lower = title.lowercase()
            val tokens = lower.split(Regex("""[^\p{L}\p{N}]+""")).filter { it.isNotEmpty() }
            val tagged = Regex("""[-_ (]([a-z]{2,3})\)?$""").find(lower.trim())?.groupValues?.get(1)
            if (tagged != null && tagged in languageCodes) return false
            if (tokens.size > 1 && tokens.last() in languageCodes && Regex("""[-_]""").containsMatchIn(lower)) return false
            if (keywords.isEmpty()) return true
            val matched = keywords.count { k -> tokens.any { it.startsWith(k.take(5)) || k.startsWith(it.take(5)) && it.length >= 3 } }
            val needed = if (keywords.size >= 6) 2 else 1
            return matched >= needed
        }

        /** The first Openverse result that has a thumbnail, with its title, creator and licence as the credit. */
        fun pickOpenverse(json: String, keywords: List<String>): Pick? {
            val results = JSONObject(json).optJSONArray("results") ?: return null
            for (i in 0 until results.length()) {
                val item = results.getJSONObject(i)
                val url = item.optString("thumbnail").ifBlank { item.optString("url") }
                if (url.isBlank() || !suitable(item.optString("title"), keywords)) continue
                val licence = item.optString("license").uppercase() + item.optString("license_version").let { if (it.isBlank()) "" else " $it" }
                val credit = listOf(item.optString("title").take(60), item.optString("creator").take(60), licence.trim())
                    .filter { it.isNotBlank() }.joinToString(", ")
                return Pick(url, "image/jpeg", "Picture: $credit (Openverse)")
            }
            return null
        }

        /** Chooses the first JPEG or PNG in a Commons search reply and builds its credit line. Pure, so it is tested. */
        fun pickBest(json: String, keywords: List<String>): Pick? {
            val pages = JSONObject(json).optJSONObject("query")?.optJSONObject("pages") ?: return null
            val ordered = pages.keys().asSequence().map { pages.getJSONObject(it) }.sortedBy { it.optInt("index", Int.MAX_VALUE) }
            for (page in ordered) {
                val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val mime = info.optString("mime")
                // An SVG is delivered as a PNG thumbnail (its "thumburl"), so it is usable too.
                if (mime != "image/jpeg" && mime != "image/png" && mime != "image/svg+xml") continue
                val url = info.optString("thumburl").ifBlank { info.optString("url") }
                if (url.isBlank()) continue
                val meta = info.optJSONObject("extmetadata")
                val licence = meta?.optJSONObject("LicenseShortName")?.optString("value").orEmpty()
                val artist = meta?.optJSONObject("Artist")?.optString("value").orEmpty().replace(Regex("<[^>]*>"), "").trim().take(60)
                val title = page.optString("title").removePrefix("File:").substringBeforeLast('.')
                if (!suitable(title, keywords)) continue
                val credit = listOf(title, artist, licence).filter { it.isNotBlank() }.joinToString(", ")
                return Pick(url, mime, "Picture: $credit (Wikimedia Commons)")
            }
            return null
        }
    }
}
