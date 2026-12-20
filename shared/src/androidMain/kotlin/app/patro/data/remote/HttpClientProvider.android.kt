package app.patro.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

actual fun provideKtorClient(): HttpClient = HttpClient(OkHttp) { commonConfig() }
