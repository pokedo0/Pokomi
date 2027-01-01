package eu.kanade.tachiyomi.data.sync.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.api.client.auth.oauth2.TokenResponseException
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeTokenRequest
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets
import com.google.api.client.googleapis.auth.oauth2.GoogleCredential
import com.google.api.client.googleapis.auth.oauth2.GoogleTokenResponse
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.http.InputStreamContent
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.google.api.services.drive.model.File
import eu.kanade.domain.sync.SyncPreferences
import eu.kanade.tachiyomi.data.backup.models.Backup
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import logcat.LogPriority
import logcat.logcat
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.pkm.PKMR
import tachiyomi.i18n.sy.SYMR
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.IOException
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

// PKM -->
class GoogleDriveAuthException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

internal fun GoogleJsonResponseException.isInsufficientDrivePermissions(): Boolean {
    if (statusCode != 403) return false
    val reasons = details?.errors?.mapNotNull { it.reason }.orEmpty()
    if (reasons.any { it.equals("insufficientPermissions", ignoreCase = true) }) {
        return true
    }
    val text = buildString {
        details?.message?.let { append(it).append(' ') }
        message?.let { append(it) }
    }
    return text.contains("insufficientPermissions", ignoreCase = true) ||
        text.contains("Insufficient Permission", ignoreCase = true) ||
        text.contains("ACCESS_TOKEN_SCOPE_INSUFFICIENT", ignoreCase = true)
}

internal fun hasRequiredDriveSyncScope(scopeHeader: String?): Boolean {
    val grantedScopes = scopeHeader
        ?.split(' ')
        ?.filter { it.isNotBlank() }
        ?.toSet()
        ?: return true
    return DriveScopes.DRIVE_APPDATA in grantedScopes
}
// PKM <--

class GoogleDriveSyncService(context: Context, json: Json, syncPreferences: SyncPreferences) : SyncService(
    context,
    json,
    syncPreferences,
) {
    constructor(context: Context) : this(
        context,
        Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        },
        Injekt.get<SyncPreferences>(),
    )

    enum class DeleteSyncDataStatus {
        NOT_INITIALIZED,
        NO_FILES,
        SUCCESS,
        ERROR,
    }

    private val appName = context.stringResource(MR.strings.app_name)

    private val remoteFileName = "${appName}_sync.proto.gz"

    private val googleDriveService = GoogleDriveService(context)

    private val protoBuf: ProtoBuf = Injekt.get()

    override suspend fun doSync(syncData: SyncData): Backup? {
        beforeSync()

        try {
            val remoteSData = pullSyncData()

            if (remoteSData != null) {
                // Get local unique device ID
                val localDeviceId = syncPreferences.uniqueDeviceID()
                val lastSyncDeviceId = remoteSData.deviceId

                // Log the device IDs
                logcat(LogPriority.DEBUG, "SyncService") {
                    "Local device ID: $localDeviceId, Last sync device ID: $lastSyncDeviceId"
                }

                // check if the last sync was done by the same device if so overwrite the remote data with the local data
                return if (lastSyncDeviceId == localDeviceId) {
                    val finalSyncData = preserveRemoteFollowingWhenDisabled(syncData, remoteSData)
                    pushSyncData(finalSyncData)
                    finalSyncData.backup
                } else {
                    // Merge the local and remote sync data
                    val mergedSyncData = mergeSyncData(syncData, remoteSData)
                    pushSyncData(mergedSyncData)
                    mergedSyncData.backup
                }
            }

            pushSyncData(syncData)
            return syncData.backup
            // PKM -->
        } catch (e: CancellationException) {
            throw e
        } catch (e: GoogleDriveAuthException) {
            throw e
        } catch (e: GoogleJsonResponseException) {
            if (e.isInsufficientDrivePermissions()) {
                googleDriveService.clearTokens()
                logcat(LogPriority.ERROR, e, "SyncService") {
                    "Google Drive sync missing required permissions"
                }
                throw GoogleDriveAuthException(
                    context.stringResource(PKMR.strings.google_drive_missing_permissions),
                    e,
                )
            }
            if (e.statusCode == 401) {
                googleDriveService.clearTokens()
                logcat(LogPriority.ERROR, e, "SyncService") {
                    "Google Drive access token rejected (401)"
                }
                throw GoogleDriveAuthException(
                    context.stringResource(PKMR.strings.google_drive_auth_expired),
                    e,
                )
            }
            val detailMessage = e.details?.message ?: e.message ?: "Google Drive error (${e.statusCode})"
            logcat(LogPriority.ERROR, e, "SyncService") { "Error syncing: $detailMessage" }
            throw Exception(detailMessage, e)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e, "SyncService") { "Error syncing: ${e.message}" }
            throw e
        }
        // PKM <--
    }

    // KMK -->
    private fun preserveRemoteFollowingWhenDisabled(localSyncData: SyncData, remoteSyncData: SyncData): SyncData {
        if (syncPreferences.getSyncSettings().following) return localSyncData

        val localBackup = localSyncData.backup ?: return localSyncData
        val remoteFollowing = remoteSyncData.backup?.backupFollowing ?: return localSyncData

        return localSyncData.copy(
            backup = localBackup.copy(
                backupFollowing = remoteFollowing,
            ),
        )
    }
    // KMK <--

    private suspend fun beforeSync() {
        googleDriveService.refreshToken()
    }

    private fun pullSyncData(): SyncData? {
        val drive = googleDriveService.driveService
            ?: throw Exception(context.stringResource(SYMR.strings.google_drive_not_signed_in))

        val fileList = getAppDataFileList(drive)
        if (fileList.isEmpty()) {
            logcat(LogPriority.INFO) { "No files found in app data" }
            return null
        }

        val gdriveFileId = fileList[0].id
        logcat(LogPriority.DEBUG) { "Google Drive File ID: $gdriveFileId" }

        try {
            drive.files().get(gdriveFileId).executeMediaAsInputStream().use { inputStream ->
                GZIPInputStream(inputStream).use { gzipInputStream ->
                    val byteArray = gzipInputStream.readBytes()
                    val backup = protoBuf.decodeFromByteArray(Backup.serializer(), byteArray)
                    val deviceId = fileList[0].appProperties["deviceId"] ?: ""
                    return SyncData(deviceId = deviceId, backup = backup)
                }
            }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e) { "Error downloading file" }
            throw Exception("Failed to download sync data: ${e.message}", e)
        }
    }

    private suspend fun pushSyncData(syncData: SyncData) {
        val drive = googleDriveService.driveService
            ?: throw Exception(context.stringResource(SYMR.strings.google_drive_not_signed_in))

        val fileList = getAppDataFileList(drive)
        val backup = syncData.backup ?: return

        val byteArray = protoBuf.encodeToByteArray(Backup.serializer(), backup)
        if (byteArray.isEmpty()) {
            throw IllegalStateException(context.stringResource(MR.strings.empty_backup_error))
        }

        PipedOutputStream().use { pos ->
            PipedInputStream(pos).use { pis ->
                withIOContext {
                    launch {
                        GZIPOutputStream(pos).use { gzipOutputStream ->
                            gzipOutputStream.write(byteArray)
                        }
                    }

                    val mediaContent = InputStreamContent("application/octet-stream", pis)

                    if (fileList.isNotEmpty()) {
                        val fileId = fileList[0].id
                        val fileMetadata = File().apply {
                            name = remoteFileName
                            mimeType = "application/octet-stream"
                            appProperties = mapOf("deviceId" to syncData.deviceId)
                        }
                        drive.files().update(fileId, fileMetadata, mediaContent).execute()
                        logcat(LogPriority.DEBUG) {
                            "Updated existing sync data file in Google Drive with file ID: $fileId"
                        }
                    } else {
                        val fileMetadata = File().apply {
                            name = remoteFileName
                            mimeType = "application/octet-stream"
                            parents = listOf("appDataFolder")
                            appProperties = mapOf("deviceId" to syncData.deviceId)
                        }
                        val uploadedFile = drive.files().create(fileMetadata, mediaContent)
                            .setFields("id")
                            .execute()
                        logcat(LogPriority.DEBUG) {
                            "Created new sync data file in Google Drive with file ID: ${uploadedFile.id}"
                        }
                    }
                }
            }
        }
    }

    private fun getAppDataFileList(drive: Drive): MutableList<File> {
        try {
            // Search for the existing file by name in the appData folder
            // KMK -->
            // The file is uploaded as application/octet-stream, and the type Drive stores for it isn't up to us, so
            // match the name alone. If more than one file got created, take the last one written.
            val query = "name = '$remoteFileName'"
            // KMK <--
            val fileList = drive.files()
                .list()
                .setSpaces("appDataFolder")
                .setQ(query)
                // KMK -->
                .setOrderBy("modifiedTime desc")
                // KMK <--
                .setFields("files(id, name, createdTime, appProperties)")
                .execute()
                .files
            logcat { "AppData folder file list: $fileList" }

            return fileList
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e) { "Error listing sync data in appData folder" }
            // PKM -->
            throw e
            // PKM <--
        }
    }

    suspend fun deleteSyncDataFromGoogleDrive(): DeleteSyncDataStatus {
        // PKM -->
        if (syncPreferences.googleDriveRefreshToken.get().isBlank()) {
            logcat(LogPriority.ERROR) { "Google Drive service not initialized" }
            return DeleteSyncDataStatus.NOT_INITIALIZED
        }

        return withIOContext {
            try {
                googleDriveService.refreshToken()
                val drive = googleDriveService.driveService
                    ?: return@withIOContext DeleteSyncDataStatus.NOT_INITIALIZED

                val appDataFileList = getAppDataFileList(drive)

                if (appDataFileList.isEmpty()) {
                    this@GoogleDriveSyncService
                        .logcat(LogPriority.DEBUG) { "No sync data file found in appData folder of Google Drive" }
                    DeleteSyncDataStatus.NO_FILES
                } else {
                    for (file in appDataFileList) {
                        drive.files().delete(file.id).execute()
                        this@GoogleDriveSyncService.logcat(
                            LogPriority.DEBUG,
                        ) { "Deleted sync data file in appData folder of Google Drive with file ID: ${file.id}" }
                    }
                    DeleteSyncDataStatus.SUCCESS
                }
            } catch (e: Exception) {
                this@GoogleDriveSyncService.logcat(LogPriority.ERROR, throwable = e) {
                    "Error occurred while interacting with Google Drive"
                }
                DeleteSyncDataStatus.ERROR
            }
        }
        // PKM <--
    }
}

class GoogleDriveService(private val context: Context) {
    var driveService: Drive? = null
    companion object {
        const val REDIRECT_URI = "app.pokomi.google.oauth:/oauth2redirect"
    }
    private val syncPreferences = Injekt.get<SyncPreferences>()

    init {
        initGoogleDriveService()
    }

    /**
     * Initializes the Google Drive service by obtaining the access token and refresh token from the SyncPreferences
     * and setting up the service using the obtained tokens.
     */
    private fun initGoogleDriveService() {
        val accessToken = syncPreferences.googleDriveAccessToken.get()
        val refreshToken = syncPreferences.googleDriveRefreshToken.get()

        if (accessToken == "" || refreshToken == "") {
            driveService = null
            return
        }

        setupGoogleDriveService(accessToken, refreshToken)
    }

    /**
     * Launches an Intent to open the user's default browser for Google Drive sign-in.
     * The Intent carries the authorization URL, which prompts the user to sign in
     * and grant the application permission to access their Google Drive account.
     * @return An Intent configured to launch a browser for Google Drive OAuth sign-in.
     */
    fun getSignInIntent(): Intent {
        val authorizationUrl = generateAuthorizationUrl()

        return Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse(authorizationUrl)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Generates the authorization URL required for the user to grant the application
     * permission to access their Google Drive account.
     * Sets the approval prompt to "force" to ensure that the user is always prompted to grant access,
     * even if they have previously granted access.
     * @return The authorization URL.
     */
    private fun generateAuthorizationUrl(): String {
        val jsonFactory: GsonFactory = GsonFactory.getDefaultInstance()
        val secrets = GoogleClientSecrets.load(
            jsonFactory,
            context.assets.open("client_secrets.json").reader(),
        )

        val flow = GoogleAuthorizationCodeFlow.Builder(
            NetHttpTransport(),
            jsonFactory,
            secrets,
            listOf(DriveScopes.DRIVE_FILE, DriveScopes.DRIVE_APPDATA),
        ).setAccessType("offline").build()

        return flow.newAuthorizationUrl()
            .setRedirectUri(REDIRECT_URI)
            .setApprovalPrompt("force")
            .build()
    }
    // PKM -->
    internal fun clearTokens() {
        syncPreferences.googleDriveAccessToken.set("")
        syncPreferences.googleDriveRefreshToken.set("")
        driveService = null
    }
    // PKM <--

    internal suspend fun refreshToken() = withIOContext {
        val refreshToken = syncPreferences.googleDriveRefreshToken.get()

        // PKM -->
        if (refreshToken.isBlank()) {
            throw GoogleDriveAuthException(context.stringResource(SYMR.strings.google_drive_not_signed_in))
        }
        // PKM <--

        val jsonFactory: GsonFactory = GsonFactory.getDefaultInstance()
        val secrets = GoogleClientSecrets.load(
            jsonFactory,
            context.assets.open("client_secrets.json").reader(),
        )

        val credential = GoogleCredential.Builder()
            .setJsonFactory(jsonFactory)
            .setTransport(NetHttpTransport())
            .setClientSecrets(secrets)
            .build()

        credential.refreshToken = refreshToken

        try {
            credential.refreshToken()
            // PKM -->
            val newAccessToken = credential.accessToken
            if (newAccessToken.isNullOrBlank()) {
                clearTokens()
                throw GoogleDriveAuthException(context.stringResource(PKMR.strings.google_drive_auth_expired))
            }
            val currentRefreshToken = credential.refreshToken ?: refreshToken
            // Save the new access token
            syncPreferences.googleDriveAccessToken.set(newAccessToken)
            setupGoogleDriveService(newAccessToken, currentRefreshToken)
            // PKM <--
        } catch (e: TokenResponseException) {
            // PKM -->
            if (e.details?.error == "invalid_grant") {
                // The refresh token is invalid, clear stale tokens and prompt the user to sign in again
                clearTokens()
                this@GoogleDriveService.logcat(LogPriority.ERROR, throwable = e) {
                    "Refresh token is invalid, prompt user to sign in again"
                }
                throw GoogleDriveAuthException(
                    context.stringResource(PKMR.strings.google_drive_auth_expired),
                    e,
                )
            } else {
                // Token refresh failed; handle this situation
                val detailMessage = e.details?.errorDescription ?: e.message ?: "Unknown error"
                this@GoogleDriveService.logcat(LogPriority.ERROR, throwable = e) {
                    "Failed to refresh access token: $detailMessage"
                }
                throw Exception(detailMessage, e)
            }
            // PKM <--
        } catch (e: IOException) {
            // Token refresh failed; handle this situation
            this@GoogleDriveService.logcat(LogPriority.ERROR, throwable = e) { "Failed to refresh access token" }
            this@GoogleDriveService.logcat(LogPriority.ERROR) { "Google Drive sync will be disabled" }
            throw e.message?.let { Exception(it, e) } ?: Exception("Unknown error", e)
        }
    }

    /**
     * Sets up the Google Drive service using the provided access token and refresh token.
     * @param accessToken The access token obtained from the SyncPreferences.
     * @param refreshToken The refresh token obtained from the SyncPreferences.
     */
    private fun setupGoogleDriveService(accessToken: String, refreshToken: String) {
        val jsonFactory: GsonFactory = GsonFactory.getDefaultInstance()
        val secrets = GoogleClientSecrets.load(
            jsonFactory,
            context.assets.open("client_secrets.json").reader(),
        )

        val credential = GoogleCredential.Builder()
            .setJsonFactory(jsonFactory)
            .setTransport(NetHttpTransport())
            .setClientSecrets(secrets)
            .build()

        credential.accessToken = accessToken
        credential.refreshToken = refreshToken

        driveService = Drive.Builder(
            NetHttpTransport(),
            jsonFactory,
            credential,
        ).setApplicationName(context.stringResource(MR.strings.app_name))
            .build()
    }

    /**
     * Handles the authorization code returned after the user has granted the application permission to access their
     * Google Drive account.
     * It obtains the access token and refresh token using the authorization code, saves the tokens to the
     * SyncPreferences, sets up the Google Drive service using the obtained tokens, and initializes the service.
     * @param authorizationCode The authorization code obtained from the OAuthCallbackServer.
     * @param activity The current activity.
     * @param onSuccess A callback function to be called on successful authorization.
     * @param onFailure A callback function to be called on authorization failure.
     */
    fun handleAuthorizationCode(
        authorizationCode: String,
        activity: Activity,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
    ) {
        // PKM -->
        try {
            val jsonFactory: GsonFactory = GsonFactory.getDefaultInstance()
            val secrets = GoogleClientSecrets.load(
                jsonFactory,
                context.assets.open("client_secrets.json").reader(),
            )

            val tokenResponse: GoogleTokenResponse = GoogleAuthorizationCodeTokenRequest(
                NetHttpTransport(),
                jsonFactory,
                secrets.installed.clientId,
                secrets.installed.clientSecret,
                authorizationCode,
                REDIRECT_URI,
            ).setGrantType("authorization_code").execute()

            if (!hasRequiredDriveSyncScope(tokenResponse.scope)) {
                clearTokens()
                logcat(LogPriority.ERROR) {
                    "Google Drive login completed without required appDataFolder scope: ${tokenResponse.scope}"
                }
                activity.runOnUiThread {
                    onFailure(context.stringResource(PKMR.strings.google_drive_missing_permissions))
                }
                return
            }

            // Save the access token and refresh token
            val accessToken = tokenResponse.accessToken
            val refreshToken = tokenResponse.refreshToken
                ?: syncPreferences.googleDriveRefreshToken.get().takeIf { it.isNotBlank() }

            if (accessToken.isNullOrBlank() || refreshToken.isNullOrBlank()) {
                clearTokens()
                activity.runOnUiThread {
                    onFailure(context.stringResource(PKMR.strings.google_drive_auth_expired))
                }
                return
            }

            // Save the tokens to SyncPreferences
            syncPreferences.googleDriveAccessToken.set(accessToken)
            syncPreferences.googleDriveRefreshToken.set(refreshToken)

            setupGoogleDriveService(accessToken, refreshToken)
            initGoogleDriveService()

            activity.runOnUiThread {
                onSuccess()
            }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e) { "Failed to handle authorization code" }
            activity.runOnUiThread {
                onFailure(e.localizedMessage ?: "Unknown error")
            }
        }
        // PKM <--
    }
}
