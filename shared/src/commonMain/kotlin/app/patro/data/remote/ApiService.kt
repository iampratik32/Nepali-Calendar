package app.patro.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

class ApiException(message: String) : Exception(message)

open class ApiService(private val client: HttpClient) {

    companion object {
        /**
         * Where Sync downloads holiday/calendar data from (must end with "/"). HEAD = the repo's
         * default branch. raw.githubusercontent.com only serves public repos.
         */
        private const val BASE_URL = "https://raw.githubusercontent.com/iampratik32/Nepali-Calendar/HEAD/data/"

        /** 1 MiB is far more than any data file needs. */
        private const val MAX_CHARS = 1 shl 20
    }

    /** Downloads [path] as text. Throws [ApiException], or the engine's own error when offline. */
    protected suspend fun getText(path: String): String = withContext(Dispatchers.IO) {
        val name = path.substringAfterLast('/')
        val response = client.get(BASE_URL + path) {
            header(HttpHeaders.CacheControl, "no-cache")
            header(HttpHeaders.Accept, "application/json, text/plain")
        }
        if (response.status == HttpStatusCode.NotFound) {
            throw ApiException("$name not found. The data repo must be public")
        }
        if (response.status != HttpStatusCode.OK) throw ApiException("HTTP ${response.status.value} for $name")
        response.bodyAsText().also { if (it.length > MAX_CHARS) throw ApiException("$name is too large") }
    }
}
