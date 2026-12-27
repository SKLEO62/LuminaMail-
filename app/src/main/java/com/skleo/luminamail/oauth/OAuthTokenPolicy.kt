package com.skleo.luminamail.oauth

/** Pure expiry policy shared by interactive and background mail access. */
object OAuthTokenPolicy {
    const val DEFAULT_REFRESH_LEEWAY_SECONDS = 120L

    fun shouldRefresh(
        expiresAtEpochSeconds: Long,
        nowEpochSeconds: Long,
        leewaySeconds: Long = DEFAULT_REFRESH_LEEWAY_SECONDS
    ): Boolean {
        require(leewaySeconds >= 0L) { "leewaySeconds cannot be negative" }
        return expiresAtEpochSeconds <= nowEpochSeconds + leewaySeconds
    }

    fun isUsableAfterRefreshFailure(expiresAtEpochSeconds: Long, nowEpochSeconds: Long): Boolean =
        expiresAtEpochSeconds > nowEpochSeconds
}
