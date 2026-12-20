package app.patro.data.remote

import app.patro.data.utils.LogConfig
import app.patro.data.utils.info
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging

/** Each platform supplies its own engine: OkHttp on Android, Darwin on iOS. */
expect fun provideKtorClient(): HttpClient

internal fun HttpClientConfig<*>.commonConfig() {
    install(HttpTimeout) {
        requestTimeoutMillis = 10_000
        connectTimeoutMillis = 10_000
        socketTimeoutMillis = 10_000
    }
    install(Logging) {
        logger = object : Logger {
            override fun log(message: String) {
                info(message, "API LOG")
            }
        }
        level = if (LogConfig.enabled) LogLevel.INFO else LogLevel.NONE
    }
}
