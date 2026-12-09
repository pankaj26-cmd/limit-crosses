package com.limitcrosses.app.data.local

import android.content.Context
import android.content.SharedPreferences
import com.limitcrosses.app.core.model.*
import com.limitcrosses.app.core.security.SecurityManager
import com.limitcrosses.app.data.remote.RemoteUsageTelemetry
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LocalDataStorage(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "limit_crosses_secure_prefs"
        private const val KEY_CURRENT_USER_ID = "current_user_id"
        private const val KEY_USERS_JSON = "users_json"
        private const val KEY_PASSWORDS_JSON = "passwords_json"
        private const val KEY_INVITES_JSON = "invites_json"
        private const val KEY_LIMITS_JSON = "limits_json"
        private const val KEY_EXTENSIONS_JSON = "extensions_json"
        private const val KEY_DELETION_REQUESTS_JSON = "deletion_requests_json"
        private const val KEY_AUDIT_LOGS_JSON = "audit_logs_json"
        private const val KEY_USAGE_HISTORY_JSON = "usage_history_json"
        private const val KEY_PUZZLE_ELIGIBLE = "puzzle_eligible_"
        private const val KEY_CLOUD_SYNC_ENABLED = "cloud_sync_enabled"
        private const val KEY_CLOUD_ENDPOINT = "cloud_endpoint"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_APP_THEME = "app_theme_mode" // "SYSTEM", "DARK", "LIGHT"
        private const val KEY_APP_UI_STYLE = "app_ui_style" // "BENTO", "SPATIAL", "ZEN", "COCKPIT", "SWISS", "NOTHING_OS"
        private const val KEY_SHOW_UI_PICKER_ON_LAUNCH = "show_ui_picker_on_launch"
        private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"
        private const val KEY_USER_USAGE_TELEMETRY_JSON = "user_usage_telemetry_json"
        private const val KEY_OPTED_IN_OPTIONAL_APPS = "opted_in_optional_apps"
        private const val KEY_FOCUS_SCHEDULE_JSON = "focus_schedule_json"
        private const val KEY_USER_FREEZE_STATES_JSON = "user_freeze_states_json"
        private const val KEY_DAILY_USAGE_SNAPSHOTS_JSON = "daily_usage_snapshots_json"
        private const val KEY_SOS_PASS_JSON = "sos_pass_json"
        private const val KEY_SUB_CAP_FLEX_JSON = "sub_cap_flex_json"
        private const val KEY_UNFREEZE_REQUESTS_JSON = "unfreeze_requests_json"
        private const val KEY_PIN_LOCK_HASH = "pin_lock_hash"
        private const val KEY_PIN_LOCK_ENABLED = "pin_lock_enabled"
        private const val KEY_BIOMETRIC_UNLOCK_ENABLED = "biometric_unlock_enabled"
    }

    init {
        // Seed default initial NASA & ESA cosmos topics if not already seeded
        ensureInitialCosmosSeed()
    }

    // --- Session ---
    fun getCurrentUserId(): String? = prefs.getString(KEY_CURRENT_USER_ID, null)

    fun setCurrentUserId(userId: String?) {
        prefs.edit().putString(KEY_CURRENT_USER_ID, userId).apply()
    }

    // --- Users ---
    fun saveUser(user: UserAccount, passwordPlain: String? = null) {
        val users = getAllUsers().toMutableMap()
        users[user.id] = user
        saveAllUsers(users)

        if (passwordPlain != null) {
            val passwords = getAllPasswords().toMutableMap()
            passwords[user.email.lowercase()] = SecurityManager.hashPassword(passwordPlain)
            saveAllPasswords(passwords)
        }
        notifyDataChanged()
    }

    fun getUserById(id: String): UserAccount? = getAllUsers()[id]

    fun getUserByEmail(email: String): UserAccount? {
        val found = getAllUsers().values.find { it.email.equals(email.trim(), ignoreCase = true) } ?: return null
        return getUserById(found.id)
    }

    fun verifyCredentials(email: String, passwordPlain: String): UserAccount? {
        val user = getUserByEmail(email) ?: return null
        val storedHash = getAllPasswords()[email.trim().lowercase()] ?: return null
        return if (SecurityManager.verifyPassword(passwordPlain, storedHash)) user else null
    }

    fun getAllUsers(): Map<String, UserAccount> {
        val jsonStr = prefs.getString(KEY_USERS_JSON, null) ?: return emptyMap()
        val result = mutableMapOf<String, UserAccount>()
        try {
            val root = JSONObject(jsonStr)
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.getJSONObject(key)
                val handlesObj = obj.optJSONObject("socialHandles")
                result[key] = UserAccount(
                    id = obj.getString("id"),
                    email = obj.getString("email"),
                    fullName = obj.getString("fullName"),
                    role = UserRole.valueOf(obj.getString("role")),
                    status = UserStatus.valueOf(obj.getString("status")),
                    socialHandles = SocialHandles(
                        facebook = handlesObj?.optString("facebook")?.takeIf { it.isNotEmpty() },
                        instagram = handlesObj?.optString("instagram")?.takeIf { it.isNotEmpty() },
                        snapchat = handlesObj?.optString("snapchat")?.takeIf { it.isNotEmpty() }
                    ),
                    registeredViaInviteCode = obj.optString("registeredViaInviteCode").takeIf { it.isNotEmpty() },
                    createdAtEpochMs = obj.getLong("createdAtEpochMs"),
                    lastActiveEpochMs = obj.optLong("lastActiveEpochMs", obj.getLong("createdAtEpochMs"))
                )
            }
        } catch (_: Exception) {}
        return result
    }

    private fun saveAllUsers(users: Map<String, UserAccount>) {
        val root = JSONObject()
        users.forEach { (id, user) ->
            val obj = JSONObject()
            obj.put("id", user.id)
            obj.put("email", user.email)
            obj.put("fullName", user.fullName)
            obj.put("role", user.role.name)
            obj.put("status", user.status.name)
            obj.put("registeredViaInviteCode", user.registeredViaInviteCode ?: "")
            obj.put("createdAtEpochMs", user.createdAtEpochMs)
            obj.put("lastActiveEpochMs", user.lastActiveEpochMs)
            val handles = JSONObject()
            handles.put("facebook", user.socialHandles.facebook ?: "")
            handles.put("instagram", user.socialHandles.instagram ?: "")
            handles.put("snapchat", user.socialHandles.snapchat ?: "")
            obj.put("socialHandles", handles)
            root.put(id, obj)
        }
        prefs.edit().putString(KEY_USERS_JSON, root.toString()).apply()
    }

    private fun getAllPasswords(): Map<String, String> {
        val jsonStr = prefs.getString(KEY_PASSWORDS_JSON, null) ?: return emptyMap()
        val result = mutableMapOf<String, String>()
        try {
            val root = JSONObject(jsonStr)
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = root.getString(key)
            }
        } catch (_: Exception) {}
        return result
    }

    private fun saveAllPasswords(passwords: Map<String, String>) {
        val root = JSONObject()
        passwords.forEach { (email, hash) -> root.put(email, hash) }
        prefs.edit().putString(KEY_PASSWORDS_JSON, root.toString()).apply()
    }

    // --- Invites ---
    fun saveInvite(invite: InviteCode) {
        val invites = getAllInvites().toMutableMap()
        invites[invite.code] = invite
        saveAllInvites(invites)
        notifyDataChanged()
    }

    fun getInviteByCode(code: String): InviteCode? = getAllInvites()[code.trim().uppercase()]

    fun getAllInvites(): Map<String, InviteCode> {
        val jsonStr = prefs.getString(KEY_INVITES_JSON, null) ?: return emptyMap()
        val result = mutableMapOf<String, InviteCode>()
        try {
            val root = JSONObject(jsonStr)
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.getJSONObject(key)
                result[key] = InviteCode(
                    code = obj.getString("code"),
                    createdByAdminId = obj.getString("createdByAdminId"),
                    assignedDefaultLimitMinutes = obj.getInt("assignedDefaultLimitMinutes"),
                    createdAtEpochMs = obj.getLong("createdAtEpochMs"),
                    expiresAtEpochMs = obj.getLong("expiresAtEpochMs"),
                    isRedeemed = obj.getBoolean("isRedeemed"),
                    redeemedByUserId = obj.optString("redeemedByUserId").takeIf { it.isNotEmpty() },
                    redeemedByUserName = obj.optString("redeemedByUserName").takeIf { it.isNotEmpty() },
                    redeemedByUserEmail = obj.optString("redeemedByUserEmail").takeIf { it.isNotEmpty() },
                    redeemedAtEpochMs = obj.optLong("redeemedAtEpochMs").takeIf { it > 0 },
                    notes = obj.optString("notes", "")
                )
            }
        } catch (_: Exception) {}
        return result
    }

    private fun saveAllInvites(invites: Map<String, InviteCode>) {
        val root = JSONObject()
        invites.forEach { (code, invite) ->
            val obj = JSONObject()
            obj.put("code", invite.code)
            obj.put("createdByAdminId", invite.createdByAdminId)
            obj.put("assignedDefaultLimitMinutes", invite.assignedDefaultLimitMinutes)
            obj.put("createdAtEpochMs", invite.createdAtEpochMs)
            obj.put("expiresAtEpochMs", invite.expiresAtEpochMs)
            obj.put("isRedeemed", invite.isRedeemed)
            obj.put("redeemedByUserId", invite.redeemedByUserId ?: "")
            obj.put("redeemedByUserName", invite.redeemedByUserName ?: "")
            obj.put("redeemedByUserEmail", invite.redeemedByUserEmail ?: "")
            obj.put("redeemedAtEpochMs", invite.redeemedAtEpochMs ?: 0L)
            obj.put("notes", invite.notes)
            root.put(code, obj)
        }
        prefs.edit().putString(KEY_INVITES_JSON, root.toString()).apply()
    }

    // --- Daily Limit Config ---
    fun saveLimitConfig(config: DailyLimitConfig) {
        val limits = getAllLimitConfigs().toMutableMap()
        limits[config.userId] = config
        saveAllLimitConfigs(limits)

        // If the limit configuration is locked, immediately mark user account as ACTIVE
        if (config.isLocked) {
            val user = getAllUsers()[config.userId]
            if (user != null && user.status == UserStatus.PENDING_LIMIT_SETUP) {
                saveUser(user.copy(status = UserStatus.ACTIVE))
            }
        }
        notifyDataChanged()
    }

    fun getLimitConfig(userId: String): DailyLimitConfig? = getAllLimitConfigs()[userId]

    fun getAllLimitConfigs(): Map<String, DailyLimitConfig> {
        val jsonStr = prefs.getString(KEY_LIMITS_JSON, null) ?: return emptyMap()
        val result = mutableMapOf<String, DailyLimitConfig>()
        try {
            val root = JSONObject(jsonStr)
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.getJSONObject(key)
                result[key] = DailyLimitConfig(
                    userId = obj.getString("userId"),
                    dailyLimitMinutes = obj.getInt("dailyLimitMinutes"),
                    isLocked = obj.getBoolean("isLocked"),
                    lockedAtEpochMs = if (obj.has("lockedAtEpochMs")) obj.getLong("lockedAtEpochMs") else null,
                    lastModifiedBy = obj.optString("lastModifiedBy", obj.getString("userId")),
                    lastModifiedReason = obj.optString("lastModifiedReason").takeIf { it.isNotEmpty() }
                )
            }
        } catch (_: Exception) {}
        return result
    }

    private fun saveAllLimitConfigs(limits: Map<String, DailyLimitConfig>) {
        val root = JSONObject()
        limits.forEach { (userId, config) ->
            val obj = JSONObject()
            obj.put("userId", config.userId)
            obj.put("dailyLimitMinutes", config.dailyLimitMinutes)
            obj.put("isLocked", config.isLocked)
            config.lockedAtEpochMs?.let { obj.put("lockedAtEpochMs", it) }
            obj.put("lastModifiedBy", config.lastModifiedBy)
            config.lastModifiedReason?.let { obj.put("lastModifiedReason", it) }
            root.put(userId, obj)
        }
        prefs.edit().putString(KEY_LIMITS_JSON, root.toString()).apply()
    }

    // --- Extensions ---
    fun saveExtensionRequest(request: ExtensionRequest) {
        val list = getAllExtensionRequests().toMutableList()
        val index = list.indexOfFirst { it.id == request.id }
        if (index >= 0) {
            list[index] = request
        } else {
            list.add(request)
        }
        saveAllExtensionRequests(list)
        notifyDataChanged()
    }

    fun getAllExtensionRequests(): List<ExtensionRequest> {
        val jsonStr = prefs.getString(KEY_EXTENSIONS_JSON, null) ?: return emptyList()
        val result = mutableListOf<ExtensionRequest>()
        try {
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    ExtensionRequest(
                        id = obj.getString("id"),
                        userId = obj.getString("userId"),
                        userName = obj.getString("userName"),
                        requestedMinutes = obj.getInt("requestedMinutes"),
                        reason = obj.getString("reason"),
                        status = ExtensionStatus.valueOf(obj.getString("status")),
                        grantedMinutes = obj.getInt("grantedMinutes"),
                        adminNotes = obj.optString("adminNotes").takeIf { it.isNotEmpty() },
                        requestedAtEpochMs = obj.getLong("requestedAtEpochMs"),
                        respondedAtEpochMs = if (obj.has("respondedAtEpochMs")) obj.getLong("respondedAtEpochMs") else null,
                        expiresAtEpochMs = if (obj.has("expiresAtEpochMs")) obj.getLong("expiresAtEpochMs") else null,
                        baselineUsageSecondsAtApproval = if (obj.has("baselineUsageSecondsAtApproval")) obj.getLong("baselineUsageSecondsAtApproval") else 0L,
                        usageSecondsAtRequest = if (obj.has("usageSecondsAtRequest")) obj.getLong("usageSecondsAtRequest") else 0L,
                        inviteCode = obj.optString("inviteCode").takeIf { it.isNotEmpty() }
                    )
                )
            }
        } catch (_: Exception) {}
        return result
    }

    private fun saveAllExtensionRequests(list: List<ExtensionRequest>) {
        val arr = JSONArray()
        list.forEach { req ->
            val obj = JSONObject()
            obj.put("id", req.id)
            obj.put("userId", req.userId)
            obj.put("userName", req.userName)
            obj.put("requestedMinutes", req.requestedMinutes)
            obj.put("reason", req.reason)
            obj.put("status", req.status.name)
            obj.put("grantedMinutes", req.grantedMinutes)
            req.adminNotes?.let { obj.put("adminNotes", it) }
            obj.put("requestedAtEpochMs", req.requestedAtEpochMs)
            req.respondedAtEpochMs?.let { obj.put("respondedAtEpochMs", it) }
            req.expiresAtEpochMs?.let { obj.put("expiresAtEpochMs", it) }
            obj.put("baselineUsageSecondsAtApproval", req.baselineUsageSecondsAtApproval)
            obj.put("usageSecondsAtRequest", req.usageSecondsAtRequest)
            req.inviteCode?.let { obj.put("inviteCode", it) }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_EXTENSIONS_JSON, arr.toString()).apply()
    }

    // --- Account Deletion Requests ---
    fun saveDeletionRequest(request: AccountDeletionRequest) {
        val list = getAllDeletionRequests().toMutableList()
        val index = list.indexOfFirst { it.id == request.id || it.userId == request.userId }
        if (index >= 0) {
            list[index] = request
        } else {
            list.add(request)
        }
        saveAllDeletionRequests(list)
    }

    fun getAllDeletionRequests(): List<AccountDeletionRequest> {
        val jsonStr = prefs.getString(KEY_DELETION_REQUESTS_JSON, null) ?: return emptyList()
        val result = mutableListOf<AccountDeletionRequest>()
        try {
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    AccountDeletionRequest(
                        id = obj.getString("id"),
                        userId = obj.getString("userId"),
                        userName = obj.getString("userName"),
                        userEmail = obj.getString("userEmail"),
                        reason = obj.getString("reason"),
                        status = DeletionRequestStatus.valueOf(obj.getString("status")),
                        requestedAtEpochMs = obj.getLong("requestedAtEpochMs"),
                        processedAtEpochMs = if (obj.has("processedAtEpochMs")) obj.getLong("processedAtEpochMs") else null,
                        adminNotes = obj.optString("adminNotes").takeIf { it.isNotEmpty() }
                    )
                )
            }
        } catch (_: Exception) {}
        return result
    }

    fun getDeletionRequestByUserId(userId: String): AccountDeletionRequest? {
        return getAllDeletionRequests().firstOrNull { it.userId == userId && it.status == DeletionRequestStatus.PENDING }
    }

    fun deleteDeletionRequest(requestId: String) {
        val list = getAllDeletionRequests().filterNot { it.id == requestId }
        saveAllDeletionRequests(list)
    }

    private fun saveAllDeletionRequests(list: List<AccountDeletionRequest>) {
        val arr = JSONArray()
        list.forEach { req ->
            val obj = JSONObject()
            obj.put("id", req.id)
            obj.put("userId", req.userId)
            obj.put("userName", req.userName)
            obj.put("userEmail", req.userEmail)
            obj.put("reason", req.reason)
            obj.put("status", req.status.name)
            obj.put("requestedAtEpochMs", req.requestedAtEpochMs)
            req.processedAtEpochMs?.let { obj.put("processedAtEpochMs", it) }
            req.adminNotes?.let { obj.put("adminNotes", it) }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_DELETION_REQUESTS_JSON, arr.toString()).apply()
    }

    // --- Audit Logs ---
    fun appendAuditLog(entry: AuditLogEntry) {
        val logs = getAllAuditLogs().toMutableList()
        logs.add(0, entry) // Newest first
        val arr = JSONArray()
        logs.take(200).forEach { log ->
            val obj = JSONObject()
            obj.put("id", log.id)
            obj.put("actorId", log.actorId)
            obj.put("actorRole", log.actorRole.name)
            obj.put("actionType", log.actionType.name)
            obj.put("description", log.description)
            obj.put("timestampEpochMs", log.timestampEpochMs)
            val meta = JSONObject()
            log.metadata.forEach { (k, v) -> meta.put(k, v) }
            obj.put("metadata", meta)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_AUDIT_LOGS_JSON, arr.toString()).apply()
    }

    fun getAllAuditLogs(): List<AuditLogEntry> {
        val jsonStr = prefs.getString(KEY_AUDIT_LOGS_JSON, null) ?: return emptyList()
        val result = mutableListOf<AuditLogEntry>()
        try {
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val metaObj = obj.optJSONObject("metadata")
                val metaMap = mutableMapOf<String, String>()
                metaObj?.let {
                    val keys = it.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        metaMap[k] = it.getString(k)
                    }
                }
                result.add(
                    AuditLogEntry(
                        id = obj.getString("id"),
                        actorId = obj.getString("actorId"),
                        actorRole = UserRole.valueOf(obj.getString("actorRole")),
                        actionType = AuditActionType.valueOf(obj.getString("actionType")),
                        description = obj.getString("description"),
                        timestampEpochMs = obj.getLong("timestampEpochMs"),
                        metadata = metaMap
                    )
                )
            }
        } catch (_: Exception) {}
        return result
    }

    // --- Puzzle Eligibility ---
    fun setPuzzleEligible(userId: String, eligible: Boolean) {
        prefs.edit().putBoolean(KEY_PUZZLE_ELIGIBLE + userId, eligible).apply()
    }

    fun isPuzzleEligible(userId: String): Boolean =
        prefs.getBoolean(KEY_PUZZLE_ELIGIBLE + userId, false)

    // --- Global Data Reactive Notification Flow ---
    private val _dataUpdatesFlow = MutableSharedFlow<Unit>(replay = 0, extraBufferCapacity = 1)
    val dataUpdatesFlow: SharedFlow<Unit> get() = _dataUpdatesFlow.asSharedFlow()

    fun notifyDataChanged() {
        _dataUpdatesFlow.tryEmit(Unit)
    }

    // --- Language & Settings ---
    private val _themeModeFlow = MutableStateFlow(getAppThemeMode())
    val themeModeFlow: StateFlow<String> get() = _themeModeFlow

    fun getAppThemeMode(): String = prefs.getString(KEY_APP_THEME, "SYSTEM") ?: "SYSTEM"

    fun setAppThemeMode(mode: String) {
        prefs.edit().putString(KEY_APP_THEME, mode).apply()
        _themeModeFlow.value = mode
    }

    private val _uiStyleFlow = MutableStateFlow(getAppUiStyle())
    val uiStyleFlow: StateFlow<String> get() = _uiStyleFlow

    fun getAppUiStyle(): String = prefs.getString(KEY_APP_UI_STYLE, "BENTO") ?: "BENTO"

    fun setAppUiStyle(styleId: String) {
        prefs.edit().putString(KEY_APP_UI_STYLE, styleId).apply()
        _uiStyleFlow.value = styleId
    }

    fun shouldShowUiPickerOnLaunch(): Boolean = prefs.getBoolean(KEY_SHOW_UI_PICKER_ON_LAUNCH, true)

    fun setShowUiPickerOnLaunch(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_UI_PICKER_ON_LAUNCH, show).apply()
    }

    fun getLastSeenVersionCode(): Int = prefs.getInt(KEY_LAST_SEEN_VERSION_CODE, 0)

    fun setLastSeenVersionCode(versionCode: Int) {
        prefs.edit().putInt(KEY_LAST_SEEN_VERSION_CODE, versionCode).apply()
    }

    fun getAppLanguage(): String = prefs.getString(KEY_APP_LANGUAGE, "en") ?: "en"

    fun setAppLanguage(lang: String) {
        prefs.edit().putString(KEY_APP_LANGUAGE, lang).apply()
    }

    fun isCloudSyncEnabled(): Boolean = prefs.getBoolean(KEY_CLOUD_SYNC_ENABLED, false)

    fun setCloudSyncEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CLOUD_SYNC_ENABLED, enabled).apply()
    }

    fun getCloudEndpoint(): String =
        prefs.getString(KEY_CLOUD_ENDPOINT, "https://api.limitcrosses.com/v1") ?: ""

    fun setCloudEndpoint(endpoint: String) {
        prefs.edit().putString(KEY_CLOUD_ENDPOINT, endpoint).apply()
    }

    // --- Remote Usage Telemetry (Per-User Real Screen Time) ---
    fun saveUserUsageTelemetry(telemetry: RemoteUsageTelemetry, inviteCode: String? = null, email: String? = null) {
        val all = getAllUserUsageTelemetry().toMutableMap()
        val finalInvite = inviteCode ?: telemetry.inviteCode
        val finalEmail = email ?: telemetry.userEmail
        val updated = telemetry.copy(inviteCode = finalInvite, userEmail = finalEmail)
        all[telemetry.userId] = updated
        if (!finalEmail.isNullOrBlank()) {
            all[finalEmail.lowercase()] = updated
        }
        if (!finalInvite.isNullOrBlank()) {
            all["inv_" + finalInvite.uppercase()] = updated
        }
        saveAllUserUsageTelemetry(all)
        notifyDataChanged()
    }

    fun getUserUsageTelemetry(userId: String): RemoteUsageTelemetry? = getAllUserUsageTelemetry()[userId]

    fun getUserUsageTelemetryByEmail(email: String): RemoteUsageTelemetry? =
        getAllUserUsageTelemetry()[email.lowercase()]

    fun getInviteUsageTelemetry(inviteCode: String): RemoteUsageTelemetry? =
        getAllUserUsageTelemetry()["inv_" + inviteCode.uppercase()]

    fun clearUserUsageTelemetry(userId: String, email: String? = null, inviteCode: String? = null) {
        val all = getAllUserUsageTelemetry().toMutableMap()
        all.remove(userId)
        if (!email.isNullOrBlank()) all.remove(email.lowercase())
        if (!inviteCode.isNullOrBlank()) all.remove("inv_" + inviteCode.uppercase())
        saveAllUserUsageTelemetry(all)
        notifyDataChanged()
    }

    fun getAllUserUsageTelemetry(): Map<String, RemoteUsageTelemetry> {
        val jsonStr = prefs.getString(KEY_USER_USAGE_TELEMETRY_JSON, null) ?: return emptyMap()
        val result = mutableMapOf<String, RemoteUsageTelemetry>()
        try {
            val root = JSONObject(jsonStr)
            val keys = root.keys()
            while (keys.hasNext()) {
                val uid = keys.next()
                val obj = root.getJSONObject(uid)
                result[uid] = RemoteUsageTelemetry(
                    userId = obj.getString("userId"),
                    userEmail = obj.optString("userEmail").takeIf { it.isNotEmpty() },
                    inviteCode = obj.optString("inviteCode").takeIf { it.isNotEmpty() },
                    facebookSeconds = obj.optLong("facebookSeconds", 0L),
                    instagramSeconds = obj.optLong("instagramSeconds", 0L),
                    snapchatSeconds = obj.optLong("snapchatSeconds", 0L),
                    totalUsedSeconds = obj.optLong("totalUsedSeconds", 0L),
                    timestampEpochMs = obj.optLong("timestampEpochMs", 0L)
                )
            }
        } catch (_: Exception) {}
        return result
    }

    private fun saveAllUserUsageTelemetry(map: Map<String, RemoteUsageTelemetry>) {
        val root = JSONObject()
        map.forEach { (uid, tel) ->
            val obj = JSONObject().apply {
                put("userId", tel.userId)
                put("userEmail", tel.userEmail ?: "")
                put("inviteCode", tel.inviteCode ?: "")
                put("facebookSeconds", tel.facebookSeconds)
                put("instagramSeconds", tel.instagramSeconds)
                put("snapchatSeconds", tel.snapchatSeconds)
                put("totalUsedSeconds", tel.totalUsedSeconds)
                put("timestampEpochMs", tel.timestampEpochMs)
            }
            root.put(uid, obj)
        }
        prefs.edit().putString(KEY_USER_USAGE_TELEMETRY_JSON, root.toString()).apply()
    }

    // --- Account Deletion ---
    fun deleteUserAccount(userId: String) {
        val users = getAllUsers().toMutableMap()
        val user = users[userId]
        if (user != null) {
            users[userId] = user.copy(status = UserStatus.DELETED)
            saveAllUsers(users)
        }
        val passwords = getAllPasswords().toMutableMap()
        user?.email?.let { passwords.remove(it.lowercase()) }
        saveAllPasswords(passwords)

        val limits = getAllLimitConfigs().toMutableMap()
        limits.remove(userId)
        saveAllLimitConfigs(limits)

        if (getCurrentUserId() == userId) {
            setCurrentUserId(null)
        }
        notifyDataChanged()
    }

    // --- Procedural Puzzle Seen History Persistence ---
    fun getSeenPuzzlePrompts(level: Int): Set<String> {
        return prefs.getStringSet("seen_puzzles_level_$level", emptySet()) ?: emptySet()
    }

    fun saveSeenPuzzlePrompt(level: Int, prompt: String) {
        val current = getSeenPuzzlePrompts(level).toMutableSet()
        current.add(prompt)
        prefs.edit().putStringSet("seen_puzzles_level_$level", current).apply()
    }

    fun clearSeenPuzzlePrompts(level: Int) {
        prefs.edit().remove("seen_puzzles_level_$level").apply()
    }

    // --- Feature 3: User Opt-In Optional Monitored Apps ---
    fun getOptedInOptionalPackages(): Set<String> {
        val raw = prefs.getStringSet(KEY_OPTED_IN_OPTIONAL_APPS, emptySet()) ?: emptySet()
        return raw.toSet()
    }

    fun setOptionalPackageRestricted(packageName: String, restricted: Boolean) {
        val current = getOptedInOptionalPackages().toMutableSet()
        if (restricted) {
            current.add(packageName)
        } else {
            current.remove(packageName)
        }
        prefs.edit().putStringSet(KEY_OPTED_IN_OPTIONAL_APPS, current).apply()
        notifyDataChanged()
    }

    // --- Feature 2A: Scheduled Focus / Bedtime Blackout ---
    fun getFocusSchedule(): FocusScheduleConfig {
        val jsonStr = prefs.getString(KEY_FOCUS_SCHEDULE_JSON, null) ?: return FocusScheduleConfig()
        return try {
            val obj = JSONObject(jsonStr)
            FocusScheduleConfig(
                enabled = obj.optBoolean("enabled", false),
                startMinuteOfDay = obj.optInt("startMinuteOfDay", 22 * 60 + 30),
                endMinuteOfDay = obj.optInt("endMinuteOfDay", 6 * 60 + 30),
                label = obj.optString("label", "Bedtime Focus Lock")
            )
        } catch (_: Exception) {
            FocusScheduleConfig()
        }
    }

    fun saveFocusSchedule(config: FocusScheduleConfig) {
        val obj = JSONObject().apply {
            put("enabled", config.enabled)
            put("startMinuteOfDay", config.startMinuteOfDay)
            put("endMinuteOfDay", config.endMinuteOfDay)
            put("label", config.label)
        }
        prefs.edit().putString(KEY_FOCUS_SCHEDULE_JSON, obj.toString()).apply()
        notifyDataChanged()
    }

    // --- Feature 2B: Remote Admin Instant Freeze Override ---
    fun saveUserFreezeState(state: RemoteFreezeState) {
        val map = getAllUserFreezeStates().toMutableMap()
        map[state.userId] = state
        val root = JSONObject()
        map.forEach { (uid, st) ->
            root.put(uid, JSONObject().apply {
                put("userId", st.userId)
                put("isFrozen", st.isFrozen)
                put("reason", st.reason ?: "")
                put("updatedAtEpochMs", st.updatedAtEpochMs)
            })
        }
        prefs.edit().putString(KEY_USER_FREEZE_STATES_JSON, root.toString()).apply()
        notifyDataChanged()
    }

    fun getUserFreezeState(userId: String): RemoteFreezeState? = getAllUserFreezeStates()[userId]

    fun getAllUserFreezeStates(): Map<String, RemoteFreezeState> {
        val jsonStr = prefs.getString(KEY_USER_FREEZE_STATES_JSON, null) ?: return emptyMap()
        val res = mutableMapOf<String, RemoteFreezeState>()
        try {
            val root = JSONObject(jsonStr)
            val keys = root.keys()
            while (keys.hasNext()) {
                val uid = keys.next()
                val obj = root.getJSONObject(uid)
                res[uid] = RemoteFreezeState(
                    userId = obj.getString("userId"),
                    isFrozen = obj.optBoolean("isFrozen", false),
                    reason = obj.optString("reason").takeIf { it.isNotEmpty() },
                    updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L)
                )
            }
        } catch (_: Exception) {}
        return res
    }

    // --- Feature 1: Real Daily Usage History Snapshots (dateKey -> Pair(usedMin, limitMin)) ---
    fun saveDailyUsageSnapshot(dateKey: String, usedMinutes: Int, limitMinutes: Int) {
        val all = getAllDailyUsageSnapshots().toMutableMap()
        val prev = all[dateKey]
        val finalUsed = if (prev != null) maxOf(prev.first, usedMinutes) else usedMinutes
        if (prev != null && finalUsed == prev.first && limitMinutes == prev.second) {
            return
        }
        all[dateKey] = finalUsed to limitMinutes
        val root = JSONObject()
        // Retain up to 30 most recent days
        all.entries.sortedByDescending { it.key }.take(30).forEach { (key, pair) ->
            root.put(key, JSONObject().apply {
                put("used", pair.first)
                put("limit", pair.second)
            })
        }
        prefs.edit().putString(KEY_DAILY_USAGE_SNAPSHOTS_JSON, root.toString()).apply()
    }

    fun getAllDailyUsageSnapshots(): Map<String, Pair<Int, Int>> {
        val jsonStr = prefs.getString(KEY_DAILY_USAGE_SNAPSHOTS_JSON, null) ?: return emptyMap()
        val res = mutableMapOf<String, Pair<Int, Int>>()
        try {
            val root = JSONObject(jsonStr)
            val keys = root.keys()
            while (keys.hasNext()) {
                val dateKey = keys.next()
                val obj = root.getJSONObject(dateKey)
                res[dateKey] = obj.optInt("used", 0) to obj.optInt("limit", 30)
            }
        } catch (_: Exception) {}
        return res
    }

    // --- Cosmos Seed ---
    private fun ensureInitialCosmosSeed() {
        // Cosmos topics are pre-configured with authentic NASA and ESA citations
    }

    // --- v2.3.0 Feature 2: Emergency 5m SOS Pass (1x / 7 Days) ---
    fun getSosPassState(): SosPassState? {
        val jsonStr = prefs.getString(KEY_SOS_PASS_JSON, null) ?: return null
        return try {
            val obj = JSONObject(jsonStr)
            SosPassState(
                activatedAtEpochMs = obj.optLong("activatedAtEpochMs", 0L),
                expiresAtEpochMs = obj.optLong("expiresAtEpochMs", 0L),
                reason = obj.optString("reason", "")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveSosPassState(state: SosPassState) {
        val obj = JSONObject().apply {
            put("activatedAtEpochMs", state.activatedAtEpochMs)
            put("expiresAtEpochMs", state.expiresAtEpochMs)
            put("reason", state.reason)
        }
        prefs.edit().putString(KEY_SOS_PASS_JSON, obj.toString()).apply()
        notifyDataChanged()
    }

    // --- v2.3.0 Feature 6: Per-App Sub-Caps & Weekend Flex ---
    fun getSubCapAndFlexConfig(): SubCapAndFlexConfig {
        val jsonStr = prefs.getString(KEY_SUB_CAP_FLEX_JSON, null) ?: return SubCapAndFlexConfig()
        return try {
            val obj = JSONObject(jsonStr)
            val capsObj = obj.optJSONObject("perAppMaxMinutes")
            val caps = mutableMapOf<String, Int>()
            if (capsObj != null) {
                val keys = capsObj.keys()
                while (keys.hasNext()) {
                    val pkg = keys.next()
                    val v = capsObj.optInt(pkg, 0)
                    if (v > 0) caps[pkg] = v
                }
            }
            SubCapAndFlexConfig(
                perAppMaxMinutes = caps,
                weekendFlexEnabled = obj.optBoolean("weekendFlexEnabled", false),
                weekendBonusMinutes = obj.optInt("weekendBonusMinutes", 15).coerceIn(0, 60)
            )
        } catch (_: Exception) {
            SubCapAndFlexConfig()
        }
    }

    fun saveSubCapAndFlexConfig(config: SubCapAndFlexConfig) {
        val capsObj = JSONObject()
        config.perAppMaxMinutes.forEach { (pkg, maxMin) ->
            if (maxMin > 0) capsObj.put(pkg, maxMin)
        }
        val obj = JSONObject().apply {
            put("perAppMaxMinutes", capsObj)
            put("weekendFlexEnabled", config.weekendFlexEnabled)
            put("weekendBonusMinutes", config.weekendBonusMinutes.coerceIn(0, 60))
        }
        prefs.edit().putString(KEY_SUB_CAP_FLEX_JSON, obj.toString()).apply()
        notifyDataChanged()
    }

    // --- v2.3.0 Feature 4: Anti-Bypass PIN / Biometric Lock ---
    fun isPinLockEnabled(): Boolean =
        prefs.getBoolean(KEY_PIN_LOCK_ENABLED, false) && !prefs.getString(KEY_PIN_LOCK_HASH, null).isNullOrBlank()

    fun isBiometricUnlockEnabled(): Boolean =
        prefs.getBoolean(KEY_BIOMETRIC_UNLOCK_ENABLED, true)

    fun setPinLock(pinPlain: String, biometricEnabled: Boolean) {
        val clean = pinPlain.trim()
        if (clean.length < 4) return
        val hash = SecurityManager.hashPassword("PIN_SALT_V1_$clean")
        prefs.edit()
            .putString(KEY_PIN_LOCK_HASH, hash)
            .putBoolean(KEY_PIN_LOCK_ENABLED, true)
            .putBoolean(KEY_BIOMETRIC_UNLOCK_ENABLED, biometricEnabled)
            .apply()
    }

    fun disablePinLock() {
        prefs.edit()
            .putBoolean(KEY_PIN_LOCK_ENABLED, false)
            .remove(KEY_PIN_LOCK_HASH)
            .apply()
    }

    fun verifyPin(pinPlain: String): Boolean {
        val stored = prefs.getString(KEY_PIN_LOCK_HASH, null) ?: return false
        return SecurityManager.verifyPassword("PIN_SALT_V1_${pinPlain.trim()}", stored)
    }

    // --- v2.3.0 Feature 5: In-App Unfreeze Requests ---
    fun saveUnfreezeRequest(req: UnfreezeRequest) {
        val list = getAllUnfreezeRequests().toMutableList()
        val idx = list.indexOfFirst { it.id == req.id }
        if (idx >= 0) list[idx] = req else list.add(req)
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("userId", item.userId)
                put("userEmail", item.userEmail)
                put("userName", item.userName)
                put("reason", item.reason)
                put("inviteCode", item.inviteCode ?: "")
                put("status", item.status.name)
                put("requestedAtEpochMs", item.requestedAtEpochMs)
                put("respondedAtEpochMs", item.respondedAtEpochMs ?: 0L)
                put("adminNotes", item.adminNotes ?: "")
            })
        }
        prefs.edit().putString(KEY_UNFREEZE_REQUESTS_JSON, arr.toString()).apply()
        notifyDataChanged()
    }

    fun getAllUnfreezeRequests(): List<UnfreezeRequest> {
        val jsonStr = prefs.getString(KEY_UNFREEZE_REQUESTS_JSON, null) ?: return emptyList()
        val out = mutableListOf<UnfreezeRequest>()
        try {
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                out.add(
                    UnfreezeRequest(
                        id = obj.getString("id"),
                        userId = obj.getString("userId"),
                        userEmail = obj.optString("userEmail", ""),
                        userName = obj.optString("userName", ""),
                        reason = obj.optString("reason", ""),
                        inviteCode = obj.optString("inviteCode").takeIf { it.isNotEmpty() },
                        status = ExtensionStatus.valueOf(obj.optString("status", ExtensionStatus.PENDING.name)),
                        requestedAtEpochMs = obj.optLong("requestedAtEpochMs", 0L),
                        respondedAtEpochMs = obj.optLong("respondedAtEpochMs", 0L).takeIf { it > 0L },
                        adminNotes = obj.optString("adminNotes").takeIf { it.isNotEmpty() }
                    )
                )
            }
        } catch (_: Exception) {}
        return out
    }
}

