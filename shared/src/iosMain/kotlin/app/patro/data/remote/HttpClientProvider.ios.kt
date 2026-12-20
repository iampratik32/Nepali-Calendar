package app.patro.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin

actual fun provideKtorClient(): HttpClient = HttpClient(Darwin) { commonConfig() }
