package com.crossdrivemissions.crossdrive.features.profile

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.MemberProfile
import com.crossdrivemissions.crossdrive.models.MemberProfileError
import com.crossdrivemissions.crossdrive.models.MemberProfileField
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val HTTP_UNAUTHORIZED = 401

@Immutable
data class EditProfileUiState(
    val loadState: LoadState<MemberProfile> = LoadState.Loading,
    val draft: MemberProfile = MemberProfile.Empty,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val hasTriedSaving: Boolean = false,
    val savedSuccessfully: Boolean = false,
) {
    val hasChanges: Boolean
        get() = loadState.valueOrNull?.let { it.normalized != draft.normalized } ?: false

    val errors: Map<MemberProfileField, MemberProfileError>
        get() = if (hasTriedSaving) draft.errors else emptyMap()

    val firstErrorField: MemberProfileField?
        get() = MemberProfileField.entries.firstOrNull { it in errors }
}

/**
 * ViewModel for Edit profile (S26 / iOS EditProfileViewModel.swift).
 */
class EditProfileViewModel(
    private val fetch: suspend () -> MemberProfile,
    private val update: suspend (MemberProfile) -> Unit,
    private val onSaved: (MemberProfile) -> Unit,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    private var loadToken = 0

    fun load() {
        loadToken += 1
        val token = loadToken
        _uiState.update { it.copy(loadState = LoadState.Loading) }
        viewModelScope.launch(dispatchers.main) {
            try {
                val profile = fetch()
                if (token != loadToken) return@launch
                _uiState.update {
                    it.copy(
                        loadState = LoadState.Loaded(profile),
                        draft = profile,
                        saveFailed = false,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: NetworkError.Offline) {
                if (token != loadToken) return@launch
                _uiState.update { it.copy(loadState = LoadState.Offline) }
            } catch (error: NetworkError) {
                if (token != loadToken) return@launch
                _uiState.update { it.copy(loadState = LoadState.Failed(error.message ?: "load_failed")) }
            } catch (
                @Suppress("TooGenericExceptionCaught")
                error: Throwable,
            ) {
                if (token != loadToken) return@launch
                _uiState.update { it.copy(loadState = LoadState.Failed(error.message ?: "load_failed")) }
            }
        }
    }

    fun updateDraft(transform: (MemberProfile) -> MemberProfile) {
        _uiState.update { current ->
            current.copy(
                draft = transform(current.draft),
                saveFailed = false,
            )
        }
    }

    fun save() {
        val snapshot = _uiState.value
        if (snapshot.isSaving || !snapshot.hasChanges) return
        if (snapshot.draft.errors.isNotEmpty()) {
            _uiState.update { it.copy(hasTriedSaving = true) }
            return
        }
        val sent = snapshot.draft
        _uiState.update {
            it.copy(
                hasTriedSaving = true,
                isSaving = true,
                saveFailed = false,
            )
        }
        viewModelScope.launch(dispatchers.main) {
            try {
                update(sent)
                onSaved(sent)
                _uiState.update {
                    it.copy(
                        loadState = LoadState.Loaded(sent),
                        isSaving = false,
                        savedSuccessfully = true,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: NetworkError.Http) {
                val failed = error.statusCode != HTTP_UNAUTHORIZED
                _uiState.update { it.copy(isSaving = false, saveFailed = failed) }
            } catch (
                @Suppress("TooGenericExceptionCaught")
                _: Throwable,
            ) {
                _uiState.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    companion object {
        fun factory(
            fetch: suspend () -> MemberProfile,
            update: suspend (MemberProfile) -> Unit,
            onSaved: (MemberProfile) -> Unit,
            dispatchers: DispatcherProvider,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    EditProfileViewModel(
                        fetch = fetch,
                        update = update,
                        onSaved = onSaved,
                        dispatchers = dispatchers,
                    ) as T
            }
    }
}
