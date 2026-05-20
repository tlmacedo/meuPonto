package br.com.tlmacedo.meuponto.util.google

import android.accounts.Account
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes

private const val GOOGLE_ACCOUNT_TYPE = "com.google"

fun googleDriveScopes(): List<Scope> = listOf(Scope(DriveScopes.DRIVE_FILE))

fun googleDriveAuthorizationRequest(accountEmail: String? = null): AuthorizationRequest {
    val builder = AuthorizationRequest.builder()
        .setRequestedScopes(googleDriveScopes())

    accountEmail
        ?.takeIf { it.contains("@") }
        ?.let { builder.setAccount(Account(it, GOOGLE_ACCOUNT_TYPE)) }

    return builder.build()
}
