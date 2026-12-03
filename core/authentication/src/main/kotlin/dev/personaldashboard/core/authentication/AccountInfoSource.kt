package dev.personaldashboard.core.authentication

import dev.personaldashboard.core.network.RetrofitFactory
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import retrofit2.http.GET
import retrofit2.http.Header
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Resolves the stable account identity that Play Services does not expose. */
interface AccountInfoSource {
    suspend fun fetchAccount(accessToken: String): GoogleAccount
}

class AccountIdentityException(
    val failure: AccountIdentityFailure,
    cause: Throwable? = null,
) : Exception(cause)

enum class AccountIdentityFailure {
    MISSING_SUBJECT,
    REQUEST_FAILED,
    MALFORMED_RESPONSE,
}

@Singleton
class GoogleUserInfoSource internal constructor(
    retrofitFactory: RetrofitFactory,
    baseUrl: String,
) : AccountInfoSource {

    @Inject
    constructor(retrofitFactory: RetrofitFactory) : this(retrofitFactory, GOOGLE_API_BASE_URL)

    private val service = retrofitFactory.create(baseUrl, UserInfoService::class.java)

    override suspend fun fetchAccount(accessToken: String): GoogleAccount {
        val response = fetch(accessToken)
        val subject = response.sub?.takeIf(String::isNotBlank)
            ?: throw AccountIdentityException(AccountIdentityFailure.MISSING_SUBJECT)
        return GoogleAccount(
            subject = subject,
            email = response.email,
            displayName = response.name,
        )
    }

    private suspend fun fetch(accessToken: String): UserInfoResponse =
        try {
            service.userInfo(BEARER_PREFIX + accessToken)
        } catch (exception: HttpException) {
            throw AccountIdentityException(AccountIdentityFailure.REQUEST_FAILED, exception)
        } catch (exception: IOException) {
            throw AccountIdentityException(AccountIdentityFailure.REQUEST_FAILED, exception)
        } catch (exception: SerializationException) {
            throw AccountIdentityException(AccountIdentityFailure.MALFORMED_RESPONSE, exception)
        }

    private companion object {
        const val GOOGLE_API_BASE_URL = "https://www.googleapis.com/"
        const val BEARER_PREFIX = "Bearer "
    }
}

@Serializable
internal data class UserInfoResponse(
    val sub: String? = null,
    val email: String? = null,
    val name: String? = null,
)

internal interface UserInfoService {
    @GET("oauth2/v3/userinfo")
    suspend fun userInfo(@Header("Authorization") authorization: String): UserInfoResponse
}
