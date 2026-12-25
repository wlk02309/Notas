package com.notas.wlk.data

import android.accounts.Account
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

sealed class DriveOperationException(message: String) : Exception(message) {
    class NotConnected : DriveOperationException("No hay una cuenta de Google conectada")
    class NeedsConsent(val intent: Intent) : DriveOperationException("Se requiere permiso para acceder a Google Drive")
    class BackupNotFound : DriveOperationException("No se encontró ninguna copia en Google Drive")
    class Network(message: String) : DriveOperationException(message)
}

@Suppress("DEPRECATION")
class GoogleDriveSyncManager(private val context: Context) {

    companion object {
        const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        private const val OAUTH_SCOPE = "oauth2:$DRIVE_APPDATA_SCOPE"
        const val BACKUP_FILE_NAME = "wolke_backup.json"

        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 20_000
    }

    private val driveScope = Scope(DRIVE_APPDATA_SCOPE)
    private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun buildClient(): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(driveScope)
            .build()
        return GoogleSignIn.getClient(context, gso)
    }

    fun getConnectedAccount(): GoogleSignInAccount? {
        val account = GoogleSignIn.getLastSignedInAccount(context) ?: return null
        return if (GoogleSignIn.hasPermissions(account, driveScope)) account else null
    }

    fun getSignInIntent(): Intent = buildClient().signInIntent

    fun parseSignInResult(data: Intent?): Result<GoogleSignInAccount> {
        return try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            val account = task.getResult(ApiException::class.java)
                ?: return Result.failure(Exception("No se pudo obtener la cuenta de Google"))
            Result.success(account)
        } catch (e: ApiException) {
            val friendly = when (e.statusCode) {
                12501 -> context.getString(com.notas.wlk.R.string.msg_drive_signin_cancelled)
                CommonStatusCodes.NETWORK_ERROR -> context.getString(com.notas.wlk.R.string.msg_drive_no_internet)
                CommonStatusCodes.DEVELOPER_ERROR -> context.getString(com.notas.wlk.R.string.msg_drive_dev_error)
                12500 -> context.getString(com.notas.wlk.R.string.msg_drive_play_services_error)
                else -> context.getString(com.notas.wlk.R.string.msg_drive_auth_error_code, e.statusCode)
            }
            Result.failure(Exception(friendly))
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "No se pudo conectar con Google"))
        }
    }

    fun signOut(onComplete: () -> Unit) {
        buildClient().signOut().addOnCompleteListener { onComplete() }
    }

    /**
     * Uploads [jsonContent] to `appDataFolder/wolke_backup.json`.
     * Updates the existing file using its `fileId` when present (never creates duplicates).
     */
    suspend fun uploadBackup(
        jsonContent: String,
        cachedFileId: String?,
        onFileIdResolved: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val signedIn = getConnectedAccount() ?: throw DriveOperationException.NotConnected()
            val androidAccount = signedIn.account ?: throw DriveOperationException.NotConnected()
            executeWithFreshToken(androidAccount) { token ->
                val payload = jsonContent.toByteArray(Charsets.UTF_8)
                var fileId = cachedFileId?.takeIf { it.isNotBlank() }

                if (fileId == null) {
                    fileId = findBackupFileId(token)
                }

                if (fileId != null) {
                    val patchCode = patchBackupMedia(token, fileId, payload)
                    if (patchCode == HttpURLConnection.HTTP_OK) {
                        onFileIdResolved(fileId)
                        return@executeWithFreshToken fileId
                    } else if (patchCode == HttpURLConnection.HTTP_NOT_FOUND) {
                        // File was removed externally; create it fresh below
                        fileId = null
                    } else if (patchCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
                        throw UnauthorizedTokenException()
                    } else {
                        throw DriveOperationException.Network("Error al actualizar copia (HTTP $patchCode)")
                    }
                }

                val createdId = createMultipartBackup(token, payload)
                onFileIdResolved(createdId)
                createdId
            }
        }
    }

    /**
     * Downloads `wolke_backup.json` from `appDataFolder`.
     */
    suspend fun downloadBackup(
        cachedFileId: String?,
        onFileIdResolved: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val signedIn = getConnectedAccount() ?: throw DriveOperationException.NotConnected()
            val androidAccount = signedIn.account ?: throw DriveOperationException.NotConnected()
            executeWithFreshToken(androidAccount) { token ->
                var fileId = cachedFileId?.takeIf { it.isNotBlank() }
                if (fileId == null) {
                    fileId = findBackupFileId(token)
                        ?: throw DriveOperationException.BackupNotFound()
                }

                val url = URL("$DRIVE_FILES_URL/$fileId?alt=media")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Authorization", "Bearer $token")
                }
                try {
                    when (val code = conn.responseCode) {
                        HttpURLConnection.HTTP_OK -> {
                            onFileIdResolved(fileId)
                            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        }
                        HttpURLConnection.HTTP_NOT_FOUND -> {
                            // Cached fileId might be stale; search once more
                            val refreshedId = findBackupFileId(token)
                                ?: throw DriveOperationException.BackupNotFound()
                            onFileIdResolved(refreshedId)
                            val retryConn = (URL("$DRIVE_FILES_URL/$refreshedId?alt=media").openConnection() as HttpURLConnection).apply {
                                requestMethod = "GET"
                                connectTimeout = CONNECT_TIMEOUT_MS
                                readTimeout = READ_TIMEOUT_MS
                                setRequestProperty("Authorization", "Bearer $token")
                            }
                            try {
                                if (retryConn.responseCode == HttpURLConnection.HTTP_OK) {
                                    retryConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                                } else {
                                    throw DriveOperationException.Network("No se pudo descargar la copia (HTTP ${retryConn.responseCode})")
                                }
                            } finally {
                                retryConn.disconnect()
                            }
                        }
                        HttpURLConnection.HTTP_UNAUTHORIZED -> throw UnauthorizedTokenException()
                        else -> throw DriveOperationException.Network("Error al descargar copia (HTTP $code)")
                    }
                } finally {
                    conn.disconnect()
                }
            }
        }
    }

    private class UnauthorizedTokenException : Exception()

    private fun <T> executeWithFreshToken(account: Account, block: (String) -> T): T {
        val token = fetchToken(account)
        return try {
            block(token)
        } catch (_: UnauthorizedTokenException) {
            runCatching { GoogleAuthUtil.clearToken(context, token) }
            val freshToken = fetchToken(account)
            block(freshToken)
        }
    }

    private fun fetchToken(account: Account): String {
        return try {
            GoogleAuthUtil.getToken(context, account, OAUTH_SCOPE)
        } catch (recoverable: UserRecoverableAuthException) {
            val intent = recoverable.intent
            if (intent != null) {
                throw DriveOperationException.NeedsConsent(intent)
            } else {
                throw DriveOperationException.Network("Se requiere autorización adicional de Google")
            }
        } catch (e: Exception) {
            throw DriveOperationException.Network(e.localizedMessage ?: "No se pudo autenticar con Google Drive")
        }
    }

    private fun findBackupFileId(token: String): String? {
        val query = URLEncoder.encode("name='$BACKUP_FILE_NAME' and trashed=false", "UTF-8")
        val url = URL("$DRIVE_FILES_URL?spaces=appDataFolder&q=$query&fields=files(id,name,modifiedTime)&pageSize=1")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $token")
        }
        try {
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_UNAUTHORIZED) throw UnauthorizedTokenException()
            if (code != HttpURLConnection.HTTP_OK) {
                throw DriveOperationException.Network("No se pudo consultar Google Drive (HTTP $code)")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = jsonParser.parseToJsonElement(body).jsonObject
            val files = root["files"]?.jsonArray ?: return null
            val first = files.firstOrNull()?.jsonObject ?: return null
            return first["id"]?.jsonPrimitive?.content
        } finally {
            conn.disconnect()
        }
    }

    private fun patchBackupMedia(token: String, fileId: String, payload: ByteArray): Int {
        val url = URL("$DRIVE_UPLOAD_URL/$fileId?uploadType=media")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "PATCH"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setFixedLengthStreamingMode(payload.size)
        }
        return try {
            conn.outputStream.use { out ->
                out.write(payload)
                out.flush()
            }
            conn.responseCode
        } finally {
            conn.disconnect()
        }
    }

    private fun createMultipartBackup(token: String, payload: ByteArray): String {
        val boundary = "notas_${UUID.randomUUID()}"
        val metadata = """{"name":"$BACKUP_FILE_NAME","parents":["appDataFolder"]}"""
        val lineEnd = "\r\n"

        val bodyBytes = ByteArrayOutputStream().apply {
            write(("--$boundary$lineEnd").toByteArray(Charsets.UTF_8))
            write(("Content-Type: application/json; charset=UTF-8$lineEnd$lineEnd").toByteArray(Charsets.UTF_8))
            write(metadata.toByteArray(Charsets.UTF_8))
            write(("$lineEnd--$boundary$lineEnd").toByteArray(Charsets.UTF_8))
            write(("Content-Type: application/json; charset=UTF-8$lineEnd$lineEnd").toByteArray(Charsets.UTF_8))
            write(payload)
            write(("$lineEnd--$boundary--$lineEnd").toByteArray(Charsets.UTF_8))
        }.toByteArray()

        val url = URL("$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            setFixedLengthStreamingMode(bodyBytes.size)
        }
        try {
            conn.outputStream.use { out ->
                out.write(bodyBytes)
                out.flush()
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_UNAUTHORIZED) throw UnauthorizedTokenException()
            if (code !in 200..299) {
                throw DriveOperationException.Network("Error al subir copia a Google Drive (HTTP $code)")
            }
            val responseText = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = jsonParser.parseToJsonElement(responseText).jsonObject
            return root["id"]?.jsonPrimitive?.content
                ?: error("Respuesta inesperada de Google Drive al crear respaldo")
        } finally {
            conn.disconnect()
        }
    }
}
