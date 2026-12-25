package com.huizhi.tongji_canvas.data

data class UserSession(
    val id: String,
    val displayName: String,
    val studentId: String? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val tokenExpiresAt: Long? = null,
    val lastVerifiedAt: Long? = null,
    val credentialStatus: String = CredentialStatus.UNVERIFIED
)

object CredentialStatus {
    const val UNVERIFIED = "unverified"
    const val VALID = "valid"
    const val INVALID = "invalid"
}

data class ScanResult(
    val url: String
)

data class OAuth2Tokens(
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val expiresIn: Long = 3600L,
    val tokenType: String = "Bearer"
)

data class Course(
    val id: String,
    val name: String,
    val memberIds: List<String> = emptyList()
)
