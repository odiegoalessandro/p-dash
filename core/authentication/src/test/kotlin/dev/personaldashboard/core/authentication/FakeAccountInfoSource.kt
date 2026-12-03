package dev.personaldashboard.core.authentication

internal class FakeAccountInfoSource : AccountInfoSource {

    var account: GoogleAccount = GoogleAccount(subject = TEST_SUBJECT, email = TEST_EMAIL, displayName = "Person")
    var failure: AccountIdentityException? = null

    val requestedTokens = mutableListOf<String>()

    override suspend fun fetchAccount(accessToken: String): GoogleAccount {
        requestedTokens += accessToken
        failure?.let { throw it }
        return account
    }
}
