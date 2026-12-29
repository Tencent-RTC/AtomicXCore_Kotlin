package io.trtc.liveexample.Advanced.PK

import io.trtc.liveexample.Advanced.CoHost.CoHostActivity
import io.trtc.liveexample.Common.Lifecycle.completion
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.live.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** A timed PK starts only after both connected hosts appear in the battle. */
internal class BattleActivity : CoHostActivity() {
    private enum class Phase { IDLE, SENDING, SENT, RECEIVED, STARTING, ACTIVE }

    private lateinit var store: BattleStore
    private lateinit var listener: BattleListener
    private var phase = Phase.IDLE
    private var battleID = ""
    private var operation: Any? = null

    override fun onLiveStarted() {
        super.onLiveStarted()
        store = BattleStore.create(liveID)
        listener = battleListener(liveScope)
        store.addBattleListener(listener)
        val state = store.battleState
        liveScope.launch {
            combine(state.currentBattleInfo, state.battleUsers, ::Pair).collect { (info, users) ->
                val host = remoteHost ?: return@collect
                if (info == null) {
                    if (phase == Phase.ACTIVE) showBattle(Phase.IDLE)
                } else if (phase != Phase.ACTIVE && (battleID.isEmpty() || battleID == info.battleID) &&
                    users.any { it.userID == host.userID } && users.any { it.userID == userID }
                ) {
                    showBattle(Phase.ACTIVE, info.battleID)
                }
            }
        }
    }

    private fun requestBattle(host: SeatUserInfo) {
        if (store.battleState.currentBattleInfo.value != null) return
        val config = BattleConfig(duration = 60, needResponse = true)
        val scope = liveScope
        val request = Any()
        operation = request
        phase = Phase.SENDING
        panel.show(getString(R.string.host_working))
        showMessage(null)
        store.requestBattle(config, listOf(host.userID), 15, object : BattleRequestCallback {
            override fun onSuccess(battleInfo: BattleInfo, resultMap: Map<String, Int>) {
                scope.launch {
                    if (operation !== request || remoteHost?.userID != host.userID) return@launch
                    val code = resultMap[host.userID]
                    when {
                        code != null && code != 0 ->
                            showBattle(Phase.IDLE, error = getString(R.string.battle_failed, code))
                        code == null || battleInfo.battleID.isEmpty() ->
                            showBattle(Phase.IDLE, error = getString(R.string.battle_no_result))
                        else -> showBattle(Phase.SENT, battleInfo.battleID)
                    }
                }
            }

            override fun onError(code: Int, desc: String) {
                scope.launch {
                    if (operation !== request) return@launch
                    showBattle(Phase.IDLE, error = getString(R.string.common_sdk_error, code, desc))
                }
            }
        })
    }

    private fun handleBattleAction(accept: Boolean) {
        val host = remoteHost ?: return
        if (operation != null) return
        when (phase) {
            Phase.IDLE -> if (accept) requestBattle(host) else exitHostConnection()
            Phase.SENT -> store.cancelBattleRequest(battleID, listOf(host.userID), battleResult(Phase.IDLE))
            Phase.RECEIVED -> {
                if (accept) store.acceptBattle(battleID, battleResult(Phase.STARTING))
                else store.rejectBattle(battleID, battleResult(Phase.IDLE))
            }
            Phase.ACTIVE -> if (store.battleState.currentBattleInfo.value?.battleID == battleID) {
                store.exitBattle(battleID, battleResult(null))
            }
            else -> Unit
        }
    }

    private fun battleResult(next: Phase?) = liveScope.run {
        val request = Any()
        operation = request
        panel.show(getString(R.string.host_working))
        showMessage(null)
        completion(
            onFailure = { code, desc ->
                if (operation === request) showBattle(phase, battleID, getString(R.string.common_sdk_error, code, desc))
            },
            onSuccess = { if (operation === request && next != null) showBattle(next, battleID) },
        )
    }

    private fun battleListener(scope: CoroutineScope) = object : BattleListener() {
        override fun onBattleRequestReceived(battleID: String, inviter: SeatUserInfo, invitee: SeatUserInfo) {
            scope.launch {
                val host = remoteHost ?: return@launch
                if (phase != Phase.IDLE || battleID.isEmpty()) return@launch
                if (inviter.userID != host.userID || invitee.userID != userID) return@launch
                if (inviter.liveID.isNotEmpty() && inviter.liveID != host.liveID) return@launch
                if (invitee.liveID.isNotEmpty() && invitee.liveID != liveID) return@launch
                showBattle(Phase.RECEIVED, battleID)
            }
        }

        override fun onBattleRequestAccept(battleID: String, inviter: SeatUserInfo, invitee: SeatUserInfo) {
            scope.launch {
                if (phase == Phase.SENT && this@BattleActivity.battleID == battleID) {
                    showBattle(Phase.STARTING, battleID)
                }
            }
        }

        override fun onBattleRequestReject(battleID: String, inviter: SeatUserInfo, invitee: SeatUserInfo) {
            finishInvitation(battleID, R.string.host_declined)
        }

        override fun onBattleRequestCancelled(battleID: String, inviter: SeatUserInfo, invitee: SeatUserInfo) {
            finishInvitation(battleID, R.string.host_cancelled)
        }

        override fun onBattleRequestTimeout(battleID: String, inviter: SeatUserInfo, invitee: SeatUserInfo) {
            finishInvitation(battleID, R.string.host_timeout)
        }

        private fun finishInvitation(id: String, notice: Int) {
            scope.launch {
                if (id.isEmpty() || id != battleID || phase == Phase.ACTIVE) return@launch
                showBattle(Phase.IDLE)
                screen.showMessage(getString(notice), isError = false)
            }
        }
    }

    override fun onHostDisconnected() {
        operation = null
        phase = Phase.IDLE
        battleID = ""
    }

    override fun onLiveStopping() {
        store.removeBattleListener(listener)
        val host = remoteHost
        if (operation == null) when (phase) {
            Phase.ACTIVE -> store.exitBattle(battleID, null)
            Phase.SENT -> if (host != null) store.cancelBattleRequest(battleID, listOf(host.userID), null)
            Phase.RECEIVED -> store.rejectBattle(battleID, null)
            else -> Unit
        }
        onHostDisconnected()
        super.onLiveStopping()
    }

    private fun showBattle(next: Phase, id: String = "", error: String? = null) {
        operation = null
        phase = next
        battleID = if (next == Phase.IDLE) "" else id
        showMessage(error)
        refreshConnectedControls()
    }

    override fun refreshConnectedControls() {
        val room = remoteHost?.liveID ?: return
        when (phase) {
            Phase.IDLE -> panel.show(
                getString(R.string.co_host_connected, room), R.string.battle_start,
                R.string.co_host_disconnect, ::handleBattleAction,
            )
            Phase.SENDING, Phase.STARTING -> panel.show(getString(R.string.host_working))
            Phase.SENT -> panel.show(
                getString(R.string.host_waiting, room), R.string.battle_cancel, onClick = ::handleBattleAction,
            )
            Phase.RECEIVED -> panel.show(
                getString(R.string.battle_invited, room), R.string.battle_accept,
                R.string.co_host_reject, ::handleBattleAction,
            )
            Phase.ACTIVE -> {
                val info = store.battleState.currentBattleInfo.value ?: return
                val end = info.endTime.takeIf { it > 0 } ?: info.startTime + info.config.duration
                panel.showCountdown(liveScope, end) { handleBattleAction(true) }
            }
        }
    }
}
