package com.crossdrivemissions.crossdrive.networking

import kotlinx.serialization.Serializable

@Serializable
internal data class SignInRequestDto(
    val email: String,
    val password: String,
)

@Serializable
internal data class SocialSignInRequestDto(
    val provider: String,
    val idToken: IdTokenDto,
) {
    @Serializable
    data class IdTokenDto(
        val token: String,
        val nonce: String? = null,
        val accessToken: String? = null,
    )
}

@Serializable
internal data class SignUpRequestDto(
    val name: String,
    val email: String,
    val password: String,
    val hasAgreed: Boolean,
)

@Serializable
internal data class ForgetPasswordRequestDto(
    val email: String,
)

@Serializable
internal data class SendVerificationRequestDto(
    val email: String,
)

@Serializable
internal data class AuthUserDto(
    val id: String? = null,
    val email: String? = null,
    val name: String? = null,
)

@Serializable
internal data class AuthResponseDto(
    val token: String? = null,
    val user: AuthUserDto? = null,
    val requiresVerification: Boolean? = null,
)

@Serializable
internal data class GetSessionResponseDto(
    val user: AuthUserDto? = null,
)
