package com.duelcove.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.duelcove.app.DuelcoveApp
import com.duelcove.app.domain.VetoFormat
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as DuelcoveApp).repository

    val uiState: StateFlow<MainUiState> = repository.snapshot
        .map { StateMapper.build(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState())

    init {
        viewModelScope.launch { repository.initialize() }
    }

    // Профиль
    fun register(nickname: String, playerId: String) {
        viewModelScope.launch { repository.register(nickname, playerId) }
    }

    fun updateProfile(nickname: String, playerId: String) {
        viewModelScope.launch { repository.updateProfile(nickname, playerId) }
    }

    // Команды
    fun createTeam(name: String, tag: String, emblem: Int, description: String) {
        viewModelScope.launch { repository.createTeam(name, tag, emblem, description) }
    }

    fun joinTeam(teamId: Long) {
        viewModelScope.launch { repository.joinTeam(teamId) }
    }

    fun leaveTeam(teamId: Long) {
        viewModelScope.launch { repository.leaveTeam(teamId) }
    }

    fun addTeamMember(teamId: Long, name: String, playerId: String) {
        viewModelScope.launch { repository.addTeamMember(teamId, name, playerId) }
    }

    fun removeTeamMember(memberId: Long) {
        viewModelScope.launch { repository.removeTeamMember(memberId) }
    }

    // Турниры
    fun createTournament(
        title: String,
        description: String,
        maxTeams: Int,
        qualifierCount: Int,
        matchFormat: VetoFormat,
        startAt: Long
    ) {
        viewModelScope.launch {
            repository.createTournament(title, description, maxTeams, qualifierCount, matchFormat, startAt)
        }
    }

    fun registerForTournament(tournamentId: Long, teamId: Long?) {
        viewModelScope.launch { repository.registerForTournament(tournamentId, teamId) }
    }

    fun cancelRegistration(tournamentId: Long) {
        viewModelScope.launch { repository.cancelRegistration(tournamentId) }
    }

    fun promoteWildcard(tournamentId: Long, participantId: Long) {
        viewModelScope.launch { repository.promoteWildcard(tournamentId, participantId) }
    }

    fun remindTournament(tournamentId: Long) {
        viewModelScope.launch { repository.remindTournament(tournamentId) }
    }

    fun startTournament(tournamentId: Long) {
        viewModelScope.launch { repository.startTournament(tournamentId) }
    }

    fun playNextRound(tournamentId: Long) {
        viewModelScope.launch { repository.playNextRound(tournamentId) }
    }

    // Veto карт
    fun startVeto(tournamentId: Long, matchId: String) {
        viewModelScope.launch { repository.startVeto(tournamentId, matchId) }
    }

    fun vetoChoose(matchId: String, mapId: String) {
        viewModelScope.launch { repository.vetoChoose(matchId, mapId) }
    }

    // Уведомления
    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead() }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                MainViewModel(app)
            }
        }
    }
}
