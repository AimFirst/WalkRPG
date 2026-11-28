package com.aimfirststudios.walkrpg.domain.repository

import kotlinx.coroutines.flow.StateFlow

sealed interface AuthSessionState {
    data object Initializing : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(
        val userId: String,
        val email: String?,
    ) : AuthSessionState
}

sealed interface SignUpOutcome {
    data class AuthenticatedImmediately(val userId: String) : SignUpOutcome
    data object EmailConfirmationRequired : SignUpOutcome
}

interface AuthRepository {
    val sessionState: StateFlow<AuthSessionState>

    suspend fun signInWithEmail(email: String, password: String)

    suspend fun signUpWithEmail(email: String, password: String): SignUpOutcome

    suspend fun signOut()
}
