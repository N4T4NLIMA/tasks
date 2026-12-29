package org.tasks.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class OAuthTokenRefreshErrorsTest {
    @Test
    fun aRefusedRefreshBecomesAPlainIoFailure() {
        val thrown = runCatching {
            OAuthTokenRefresh.refreshOrThrowIO {
                throw IllegalStateException("Refresh failed: invalid_grant")
            }
        }.exceptionOrNull()

        assertTrue(thrown is IOException)
        assertEquals("Refresh failed: invalid_grant", thrown?.message)
        assertTrue(thrown?.cause is IllegalStateException)
    }
}
