package io.trtc.liveexample.App

import android.app.Application
import androidx.core.content.edit
import io.trtc.liveexample.Debug.GenerateTestUserSig
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.CompletionHandler
import io.trtc.tuikit.atomicxcore.api.login.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

enum class Page { LOGIN, PROFILE, HOME }

data class Problem(val message: Int, val code: Int? = null, val detail: String = "")
data class AccountState(val page: Page = Page.LOGIN, val busy: Boolean = false, val error: Problem? = null)

class AccountSession(private val app: Application) {
    private val prefs = app.getSharedPreferences("LiveAPI", 0)
    private val lastUserIdKey = "LiveAPI.Login.LastUserID"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val store = LoginStore.shared
    private val account = MutableStateFlow(AccountState())
    val state = account.asStateFlow()
    var userId = prefs.getString(lastUserIdKey, "").orEmpty().trim()
        private set
    var nickname = ""
    var avatar = ""
    // An SDK request may finish after the account is invalidated. Keep it serialized until then.
    private var sessionId = 0L
    private var pending: CompletionHandler? = null
    private var profileWait: Job? = null
    private var logoutBeforeRetry = false

    // AtomicXCore keeps weak references to listeners. The session owns this one.
    private val loginListener = object : LoginListener() {
        override fun onKickedOffline() = invalidateSession(R.string.login_kicked_offline)
        override fun onLoginExpired() = invalidateSession(R.string.login_expired)
    }

    init {
        store.addLoginListener(loginListener)
        if (userId.isNotEmpty()) login()
    }

    fun rememberUserId(value: String) {
        if (account.value.busy || account.value.page != Page.LOGIN) return
        userId = value.trim()
        prefs.edit { putString(lastUserIdKey, userId.ifEmpty { null }) }
    }

    fun login() {
        if (account.value.busy || account.value.page != Page.LOGIN) return
        if (userId.isEmpty() || userId.any { it.isWhitespace() || it.isISOControl() }) {
            return showAccountError(Problem(R.string.login_invalid_user_id))
        }
        if (!GenerateTestUserSig.isConfigured) {
            return showAccountError(Problem(R.string.login_configuration_required))
        }
        sessionId++
        if (logoutBeforeRetry) {
            store.logout(accountCompletion(R.string.login_log_out_failed) {
                logoutBeforeRetry = false
                startLogin()
            })
        } else {
            startLogin()
        }
    }

    private fun startLogin() {
        val signature = runCatching { GenerateTestUserSig.genTestUserSig(userId) }.getOrElse {
            return showAccountError(Problem(R.string.login_signature_failed))
        }
        store.login(app, GenerateTestUserSig.SDKAPPID, userId, signature, accountCompletion(R.string.login_failed) {
            awaitLoginState()
        })
    }

    // Only state propagation after success has a deadline. SDK requests remain serialized.
    private fun awaitLoginState() {
        val sdk = store.loginState
        profileWait = scope.launch {
            val profile = withTimeoutOrNull(20_000) {
                combine(sdk.loginStatus, sdk.loginUserInfo) { status, user ->
                    user?.takeIf { status == LoginStatus.LOGINED && user.userID == userId }
                }.filterNotNull().first()
            }
            profileWait = null
            if (profile == null) {
                logoutBeforeRetry = true
                showAccountError(Problem(R.string.login_profile_unavailable))
                return@launch
            }
            nickname = profile.nickname.orEmpty().trim()
            avatar = profile.avatarURL.orEmpty().trim()
            if (nickname.isEmpty() || avatar.isEmpty()) {
                if (avatar.isEmpty()) avatar = avatars.first()
                if (nickname.isEmpty()) nickname = randomNickname()
                account.value = AccountState(Page.PROFILE)
            } else {
                account.value = AccountState(Page.HOME)
            }
        }
    }

    fun randomNickname() = app.getString(R.string.profile_nickname_format, (1000..9999).random().toString())

    fun setSelfInfo() {
        if (account.value.busy || account.value.page != Page.PROFILE) return
        nickname = nickname.trim()
        if (nickname.isEmpty() || nickname.any { it.isISOControl() || it in "\u2028\u2029" }) {
            return showAccountError(Problem(R.string.profile_invalid_nickname))
        }
        val profile = UserProfile(userID = userId, nickname = nickname, avatarURL = avatar)
        store.setSelfInfo(profile, accountCompletion(R.string.profile_save_failed) {
            account.value = AccountState(Page.HOME)
        })
    }

    fun logout() {
        if (account.value.busy || account.value.page != Page.HOME) return
        store.logout(accountCompletion(R.string.login_log_out_failed) {
            sessionId++
            nickname = ""
            avatar = ""
            account.value = AccountState()
        })
    }

    private fun invalidateSession(reason: Int) {
        scope.launch {
            sessionId++
            profileWait?.cancel()
            profileWait = null
            nickname = ""
            avatar = ""
            logoutBeforeRetry = true
            account.value = AccountState(busy = pending != null, error = Problem(reason))
        }
    }

    private fun showAccountError(problem: Problem) {
        account.value = account.value.copy(busy = false, error = problem)
    }

    private fun accountCompletion(error: Int, success: () -> Unit): CompletionHandler {
        check(pending == null)
        val requestSession = sessionId
        account.value = account.value.copy(busy = true, error = null)
        return object : CompletionHandler {
            override fun onSuccess() = finishRequest(null)
            override fun onFailure(code: Int, desc: String) = finishRequest(Problem(error, code, desc))

            private fun finishRequest(problem: Problem?) {
                val request = this
                scope.launch {
                    if (pending !== request) return@launch
                    pending = null
                    when {
                        requestSession != sessionId -> account.value = account.value.copy(busy = false)
                        problem != null -> showAccountError(problem)
                        else -> success()
                    }
                }
            }
        }.also { pending = it }
    }

    companion object {
        val avatars = (1..20).map { "https://im.sdk.qcloud.com/download/tuikit-resource/avatar/avatar_$it.png" }
    }
}
