package org.tasks.caldav

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import org.tasks.data.entity.CaldavAccount
import org.tasks.http.KtorClientFactory
import org.tasks.http.installBasicDigestAuth
import org.tasks.security.Encryption

class CaldavClientProvider(
    private val encryption: Encryption,
    private val httpClientFactory: KtorClientFactory,
) : CaldavClientFactory {

    override suspend fun forUrl(
        url: String?,
        username: String?,
        password: String?,
    ): CaldavClient = CaldavClient(createHttpClient(url, username, password, foreground = true), url?.toCaldavUrl())

    override suspend fun forAccount(account: CaldavAccount, url: String?): CaldavClient {
        val password = encryption.decrypt(account.password) ?: ""
        val client = createHttpClient(account.url, account.username, password)
        return CaldavClient(client, url?.toCaldavUrl())
    }

    private suspend fun createHttpClient(
        url: String?,
        username: String?,
        password: String?,
        foreground: Boolean = false,
    ): HttpClient {
        val user = username?.takeIf { it.isNotBlank() && !password.isNullOrBlank() }
        return httpClientFactory.newClient(foreground = foreground, cookieKey = user) {
            followRedirects = false
            install(HttpTimeout) {
                connectTimeoutMillis = 15_000
                socketTimeoutMillis = 120_000
            }
            if (user != null) {
                installBasicDigestAuth(user, password!!, url)
            }
        }
    }
}
