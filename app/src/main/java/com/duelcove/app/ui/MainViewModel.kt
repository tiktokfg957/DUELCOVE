package com.duelcove.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.duelcove.app.DuelcoveApp
import com.duelcove.app.data.DuelcoveRepository
import com.duelcove.app.domain.MapScore
import com.duelcove.app.domain.ResultRule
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

    // Профиль и авторизация
    fun register(nickname: String, playerId: String, isAdmin: Boolean) {
        viewModelScope.launch { repository.register(nickname, playerId, isAdmin) }
    }

    fun updateProfile(nickname: String, playerId: String, password: String? = null) {
        viewModelScope.launch { repository.updateProfile(nickname, playerId, password) }
    }

    fun submitRegistration(nickname: String, playerId: String, password: String, passwordRepeat: String, remember: Boolean) {
        viewModelScope.launch { repository.submitRegistration(nickname, playerId, password, passwordRepeat, remember) }
    }

    fun login(nickname: String, password: String, remember: Boolean) {
        viewModelScope.launch { repository.loginWithNickname(nickname, password, remember) }
    }

    // Аватар
    fun uploadAvatar(uri: String) {
        viewModelScope.launch { repository.uploadAvatar(uri) }
    }

    fun clearAvatar() {
        viewModelScope.launch { repository.clearAvatar() }
    }

    // Контент-мейкеры и галочки
    fun applyCreatorStatus(platform: String, subscribers: Long) {
        viewModelScope.launch { repository.applyCreatorStatus(platform, subscribers) }
    }

    fun adminSearchUser(query: String) {
        viewModelScope.launch { repository.adminSearchUser(query) }
    }

    fun clearAdminSearch() {
        repository.clearAdminSearch()
    }

    fun adminSetCreatorStatus(userId: String, platform: String, status: String, subscribers: Long) {
        viewModelScope.launch { repository.adminSetCreatorStatus(userId, platform, status, subscribers) }
    }

    fun adminClearCreatorStatus(userId: String) {
        viewModelScope.launch { repository.adminClearCreatorStatus(userId) }
    }

    fun adminSetTeamBadge(userId: String, badge: String) {
        viewModelScope.launch { repository.adminSetTeamBadge(userId, badge) }
    }

    fun adminClearTeamBadge(userId: String) {
        viewModelScope.launch { repository.adminClearTeamBadge(userId) }
    }

    fun adminReviewApplication(appId: Long, approve: Boolean, status: String = "") {
        viewModelScope.launch { repository.adminReviewApplication(appId, approve, status) }
    }

    // Друзья
    fun searchFriend(playerId: String) {
        viewModelScope.launch { repository.searchFriend(playerId) }
    }

    fun sendFriendRequest(playerId: String) {
        viewModelScope.launch { repository.sendFriendRequest(playerId) }
    }

    fun respondFriendRequest(requestId: Long, accept: Boolean) {
        viewModelScope.launch { repository.respondFriendRequest(requestId, accept) }
    }

    fun removeFriend(userId: String) {
        viewModelScope.launch { repository.removeFriend(userId) }
    }

    fun clearFriendsMessage() {
        repository.clearFriendsMessage()
    }

    fun clearFriendSearch() {
        repository.clearFriendSearch()
    }

    fun adminLogin(adminName: String, password: String) {
        viewModelScope.launch { repository.adminLogin(adminName, password) }
    }

    fun openAuthScreen(screen: com.duelcove.app.data.AuthScreen) {
        repository.openAuthScreen(screen)
    }

    fun backToLogin() {
        viewModelScope.launch { repository.backToLogin() }
    }

    fun backToRegister() {
        viewModelScope.launch { repository.backToRegister() }
    }

    fun logout() {
        viewModelScope.launch { repository.logout() }
    }

    fun logoutAdmin() {
        viewModelScope.launch { repository.logoutAdmin() }
    }

    fun clearMessage() {
        repository.clearAuthMessage()
    }

    fun showMessage(text: String) {
        repository.showUserMessage(text)
    }

    fun adminSetPaused(tournamentId: Long, paused: Boolean, reason: String) {
        viewModelScope.launch { repository.adminSetPaused(tournamentId, paused, reason) }
    }

    fun adminBlockUser(userId: String, reason: String, durationDays: Int = 0) {
        viewModelScope.launch { repository.adminBlockUser(userId, reason, durationDays) }
    }

    fun adminCancelTournament(tournamentId: Long) {
        viewModelScope.launch { repository.adminCancelTournament(tournamentId) }
    }

    fun adminChangePassword(currentPassword: String, newPassword: String, repeat: String) {
        viewModelScope.launch { repository.adminChangePassword(currentPassword, newPassword, repeat) }
    }

    // Поддержка
    fun createSupportTicket(subject: String, text: String) {
        viewModelScope.launch { repository.createSupportTicket(subject, text) }
    }

    fun sendTicketMessage(ticketId: Long, text: String) {
        viewModelScope.launch { repository.sendTicketMessage(ticketId, text) }
    }

    fun setTicketStatus(ticketId: Long, status: com.duelcove.app.domain.TicketStatus) {
        viewModelScope.launch { repository.setTicketStatus(ticketId, status) }
    }

    fun markTicketRead(ticketId: Long) {
        viewModelScope.launch { repository.markTicketRead(ticketId) }
    }

    fun adminUnblockUser(userId: String) {
        viewModelScope.launch { repository.adminUnblockUser(userId) }
    }

    fun sendGeneralTicket(text: String) {
        viewModelScope.launch { repository.sendGeneralTicket(text) }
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

    fun deleteTeam(teamId: Long) {
        viewModelScope.launch { repository.deleteTeam(teamId) }
    }

    fun transferCaptain(teamId: Long, newCaptainUserId: String) {
        viewModelScope.launch { repository.transferCaptain(teamId, newCaptainUserId) }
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
        qualificationDays: Int,
        matchFormat: VetoFormat,
        mapPool: List<String>,
        resultRule: ResultRule,
        resultRulesText: String,
        startAt: Long
    ) {
        viewModelScope.launch {
            repository.createTournament(
                title, description, maxTeams, qualifierCount, qualificationDays,
                matchFormat, mapPool, resultRule, resultRulesText, startAt
            )
        }
    }

    fun updateTournamentSettings(
        tournamentId: Long,
        title: String,
        description: String,
        qualificationDays: Int,
        qualifierCount: Int,
        matchFormat: VetoFormat,
        mapPool: List<String>,
        resultRule: ResultRule,
        resultRulesText: String
    ) {
        viewModelScope.launch {
            repository.updateTournamentSettings(
                tournamentId, title, description, qualificationDays, qualifierCount, matchFormat,
                mapPool, resultRule, resultRulesText
            )
        }
    }

    fun startRegistration(tournamentId: Long) {
        viewModelScope.launch { repository.startRegistration(tournamentId) }
    }

    fun registerForTournament(tournamentId: Long, teamId: Long?) {
        viewModelScope.launch { repository.registerForTournament(tournamentId, teamId) }
    }

    fun cancelRegistration(tournamentId: Long, teamId: Long? = null) {
        viewModelScope.launch { repository.cancelRegistration(tournamentId, teamId) }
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

    fun finishQualification(tournamentId: Long) {
        viewModelScope.launch { repository.finishQualification(tournamentId) }
    }

    fun startMain(tournamentId: Long) {
        viewModelScope.launch { repository.startMain(tournamentId) }
    }

    fun finishTournament(tournamentId: Long) {
        viewModelScope.launch { repository.finishTournament(tournamentId) }
    }

    fun excludeTeam(tournamentId: Long, participantId: Long, reason: String) {
        viewModelScope.launch { repository.excludeTeam(tournamentId, participantId, reason) }
    }

    fun processDeadlines() {
        viewModelScope.launch { repository.processDeadlines() }
    }

    fun refreshOnline() {
        viewModelScope.launch { repository.refreshOnline() }
    }

    // Матч-комната
    fun startVeto(matchId: String) {
        viewModelScope.launch { repository.startVeto(matchId) }
    }

    fun vetoChoose(matchId: String, mapId: String) {
        viewModelScope.launch { repository.vetoChoose(matchId, mapId) }
    }

    fun setMatchSchedule(matchId: String, timeMillis: Long) {
        viewModelScope.launch { repository.setMatchSchedule(matchId, timeMillis) }
    }

    fun setReady(matchId: String, teamId: Long, ready: Boolean) {
        viewModelScope.launch { repository.setReady(matchId, teamId, ready) }
    }

    fun markLobbyCreated(matchId: String) {
        viewModelScope.launch { repository.markLobbyCreated(matchId) }
    }

    fun startMatch(matchId: String) {
        viewModelScope.launch { repository.startMatch(matchId) }
    }

    fun endMatch(matchId: String) {
        viewModelScope.launch { repository.endMatch(matchId) }
    }

    fun submitResult(
        matchId: String,
        submittedByTeamId: Long,
        winnerId: Long,
        scoreA: Int,
        scoreB: Int,
        mapScores: List<MapScore>,
        comment: String,
        screenshotUri: String?
    ) {
        viewModelScope.launch {
            repository.submitResult(
                matchId, submittedByTeamId, winnerId, scoreA, scoreB,
                mapScores, comment, screenshotUri
            )
        }
    }

    fun confirmResult(matchId: String, teamId: Long) {
        viewModelScope.launch { repository.confirmResult(matchId, teamId) }
    }

    fun disputeResult(matchId: String, teamId: Long, reason: String) {
        viewModelScope.launch { repository.disputeResult(matchId, teamId, reason) }
    }

    fun adminMatchAction(
        matchId: String,
        action: DuelcoveRepository.AdminMatchAction,
        winnerTeamId: Long = 0,
        reason: String = "",
        scheduledAt: Long = 0
    ) {
        viewModelScope.launch {
            repository.adminMatchAction(matchId, action, winnerTeamId, reason, scheduledAt)
        }
    }

    fun sendMessage(matchId: String, text: String) {
        viewModelScope.launch { repository.sendMessage(matchId, text) }
    }

    fun createTicket(matchId: String, tournamentId: Long, text: String) {
        viewModelScope.launch { repository.createTicket(matchId, tournamentId, text) }
    }

    fun resolveTicket(ticketId: Long, reply: String) {
        viewModelScope.launch { repository.resolveTicket(ticketId, reply) }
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
