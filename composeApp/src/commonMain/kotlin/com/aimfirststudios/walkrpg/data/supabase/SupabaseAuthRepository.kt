package com.aimfirststudios.walkrpg.data.supabase

import com.aimfirststudios.walkrpg.domain.repository.AuthRepository
import com.aimfirststudios.walkrpg.domain.repository.AuthSessionState
import com.aimfirststudios.walkrpg.domain.repository.SignUpOutcome
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SupabaseAuthRepository(
    private val supabase: SupabaseClient,
    scope: CoroutineScope,
) : AuthRepository {

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Initializing)
    override val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    init {
        scope.launch {
            supabase.auth.sessionStatus.collect { status ->
                _sessionState.value = when (status) {
                    is SessionStatus.Initializing -> AuthSessionState.Initializing
                    is SessionStatus.Authenticated -> {
                        val user = status.session.user ?: supabase.auth.currentUserOrNull()
                        if (user != null) {
                            AuthSessionState.Authenticated(
                                userId = user.id,
                                email = user.email,
                            )
                        } else {
                            AuthSessionState.Unauthenticated
                        }
                    }
                    is SessionStatus.NotAuthenticated,
                    is SessionStatus.RefreshFailure -> AuthSessionState.Unauthenticated
                }
            }
        }
    }

    override suspend fun signInWithEmail(email: String, password: String) {
        supabase.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    override suspend fun signUpWithEmail(email: String, password: String): SignUpOutcome {
        supabase.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        val activeUser = supabase.auth.currentUserOrNull()
        val activeSession = supabase.auth.currentSessionOrNull()
        return if (activeUser != null && activeSession != null) {
            SignUpOutcome.AuthenticatedImmediately(activeUser.id)
        } else {
            SignUpOutcome.EmailConfirmationRequired
        }
    }

    override suspend fun signOut() {
        supabase.auth.signOut()
    }
}
