package eu.kanade.tachiyomi.data.sync.service

import com.google.api.client.googleapis.json.GoogleJsonError
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.http.HttpHeaders
import com.google.api.client.http.HttpResponseException
import com.google.api.services.drive.DriveScopes
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class GoogleDriveSyncServiceHelperTest {

    @Test
    fun `hasRequiredDriveSyncScope accepts granted appdata scope`() {
        hasRequiredDriveSyncScope("${DriveScopes.DRIVE_FILE} ${DriveScopes.DRIVE_APPDATA}") shouldBe true
        hasRequiredDriveSyncScope(DriveScopes.DRIVE_APPDATA) shouldBe true
    }

    @Test
    fun `hasRequiredDriveSyncScope rejects empty or missing appdata scope`() {
        hasRequiredDriveSyncScope("") shouldBe false
        hasRequiredDriveSyncScope("   ") shouldBe false
        hasRequiredDriveSyncScope(DriveScopes.DRIVE_FILE) shouldBe false
    }

    @Test
    fun `hasRequiredDriveSyncScope allows omitted scope header`() {
        hasRequiredDriveSyncScope(null) shouldBe true
    }

    @Test
    fun `isInsufficientDrivePermissions detects 403 insufficientPermissions reason`() {
        val errorInfo = GoogleJsonError.ErrorInfo().apply {
            reason = "insufficientPermissions"
            message = "Insufficient Permission"
        }
        val details = GoogleJsonError().apply {
            code = 403
            message = "Request had insufficient authentication scopes."
            errors = listOf(errorInfo)
        }
        val exception = GoogleJsonResponseException(
            HttpResponseException.Builder(403, "Forbidden", HttpHeaders()),
            details,
        )

        exception.isInsufficientDrivePermissions() shouldBe true
    }

    @Test
    fun `isInsufficientDrivePermissions ignores unrelated 403 errors`() {
        val errorInfo = GoogleJsonError.ErrorInfo().apply {
            reason = "storageQuotaExceeded"
            message = "The user's Drive storage quota has been exceeded."
        }
        val details = GoogleJsonError().apply {
            code = 403
            message = "The user's Drive storage quota has been exceeded."
            errors = listOf(errorInfo)
        }
        val exception = GoogleJsonResponseException(
            HttpResponseException.Builder(403, "Forbidden", HttpHeaders()),
            details,
        )

        exception.isInsufficientDrivePermissions() shouldBe false
    }
}
