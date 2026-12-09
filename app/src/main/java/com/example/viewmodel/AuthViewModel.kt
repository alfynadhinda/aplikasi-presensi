package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthRepository
import com.example.data.PreferencesRepository
import com.example.data.friendlyFirestoreMessage
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(val uid: String) : AuthSessionState
}

sealed interface ProfileLoadState {
    data object Loading : ProfileLoadState
    data class Ready(val profile: UserProfile) : ProfileLoadState
    data object InactiveAccount : ProfileLoadState
    data object MissingProfile : ProfileLoadState
    data class Error(val message: String) : ProfileLoadState
}

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeMode.SYSTEM)

    val sessionState: StateFlow<AuthSessionState> = authRepository.authStateFlow()
        .map { user ->
            if (user == null) AuthSessionState.Unauthenticated
            else AuthSessionState.Authenticated(user.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AuthSessionState.Loading)

    private val profileReloadTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val profileState: StateFlow<ProfileLoadState> = combine(
        sessionState,
        authRepository.bootstrapInProgress,
        profileReloadTrigger
    ) { session, bootstrapping, _ -> session to bootstrapping }
        .flatMapLatest { (session, bootstrapping) ->
            when {
                bootstrapping -> flowOf<ProfileLoadState>(ProfileLoadState.Loading)
                session is AuthSessionState.Loading -> flowOf<ProfileLoadState>(ProfileLoadState.Loading)
                // Keep Loading while unauthenticated so transitioning to Authenticated never flashes MissingProfile
                session is AuthSessionState.Unauthenticated -> flowOf<ProfileLoadState>(ProfileLoadState.Loading)
                session is AuthSessionState.Authenticated -> {
                    authRepository.observeUserProfile(session.uid)
                        .map<UserProfile?, ProfileLoadState> { profile ->
                            when {
                                profile == null -> ProfileLoadState.MissingProfile
                                !profile.active -> ProfileLoadState.InactiveAccount
                                else -> ProfileLoadState.Ready(profile)
                            }
                        }
                        .onStart { emit(ProfileLoadState.Loading) }
                        .catch { error ->
                            val fsError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (fsError == null && error is CancellationException) throw error
                            Log.w("AuthVM", "Error observing user profile", fsError ?: error)
                            emit(ProfileLoadState.Error(friendlyFirestoreMessage(error, "Gagal memuat profil akun.")))
                        }
                }
                else -> flowOf<ProfileLoadState>(ProfileLoadState.Loading)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ProfileLoadState.Loading)

    private val _isBootstrapped = MutableStateFlow<Boolean?>(null)
    val isBootstrapped: StateFlow<Boolean?> = _isBootstrapped.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _passwordChangeMessage = MutableStateFlow<String?>(null)
    val passwordChangeMessage: StateFlow<String?> = _passwordChangeMessage.asStateFlow()

    private val _resetRequestSuccess = MutableStateFlow<String?>(null)
    val resetRequestSuccess: StateFlow<String?> = _resetRequestSuccess.asStateFlow()

    init {
        refreshBootstrapStatus()
    }

    fun refreshBootstrapStatus() {
        viewModelScope.launch {
            authRepository.isSystemBootstrapped()
                .onSuccess { initialized -> _isBootstrapped.value = initialized }
                .onFailure { _isBootstrapped.value = true }
        }
    }

    fun retryProfileLoad() {
        profileReloadTrigger.value += 1
        refreshBootstrapStatus()
    }

    fun signIn(username: String, password: String) {
        if (_authBusy.value) return
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            _resetRequestSuccess.value = null
            authRepository.signInWithUsername(username, password)
                .onFailure { err -> _authError.value = err.message ?: "Login gagal." }
            _authBusy.value = false
        }
    }

    fun submitPasswordResetRequest(
        username: String,
        requesterName: String,
        contactOrNote: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_authBusy.value) return
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            _resetRequestSuccess.value = null
            authRepository.submitPasswordResetRequest(username, requesterName, contactOrNote)
                .onSuccess {
                    val cleanUser = AuthRepository.normalizeUsername(username)
                    _resetRequestSuccess.value =
                        "Permintaan reset password untuk @$cleanUser terkirim ke Super Admin. Hubungi Super Admin untuk menerima password sementara baru."
                    onSuccess()
                }
                .onFailure { err ->
                    _authError.value = err.message ?: "Gagal mengirim permintaan reset password."
                }
            _authBusy.value = false
        }
    }

    fun bootstrapSuperAdmin(username: String, fullName: String, password: String) {
        if (_authBusy.value) return
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            authRepository.bootstrapFirstSuperAdmin(username, fullName, password)
                .onSuccess { _isBootstrapped.value = true }
                .onFailure { err -> _authError.value = err.message ?: "Gagal membuat Super Admin." }
            _authBusy.value = false
        }
    }

    fun completeBootstrapForCurrentUser(fullName: String) {
        if (_authBusy.value) return
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            authRepository.completeBootstrapForCurrentUser("", fullName)
                .onSuccess { _isBootstrapped.value = true }
                .onFailure { err -> _authError.value = err.message ?: "Gagal menyelesaikan setup Super Admin." }
            _authBusy.value = false
        }
    }

    fun changeOwnPassword(newPassword: String, onSuccess: () -> Unit = {}) {
        if (_authBusy.value) return
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            authRepository.changeOwnPassword(newPassword)
                .onSuccess {
                    _passwordChangeMessage.value = "Password berhasil diperbarui."
                    onSuccess()
                }
                .onFailure { err ->
                    _authError.value = err.message ?: "Gagal memperbarui password."
                }
            _authBusy.value = false
        }
    }

    fun updateOwnName(newName: String, onSuccess: () -> Unit = {}) {
        if (_authBusy.value) return
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            authRepository.updateOwnName(newName)
                .onSuccess {
                    _passwordChangeMessage.value = "Nama profil berhasil diperbarui."
                    onSuccess()
                }
                .onFailure { err -> _authError.value = err.message ?: "Gagal memperbarui nama." }
            _authBusy.value = false
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun clearMessages() {
        _authError.value = null
        _passwordChangeMessage.value = null
        _resetRequestSuccess.value = null
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            refreshBootstrapStatus()
        }
    }
}
