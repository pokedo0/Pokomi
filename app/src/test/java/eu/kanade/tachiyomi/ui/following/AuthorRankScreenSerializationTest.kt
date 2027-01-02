package eu.kanade.tachiyomi.ui.following

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream

class AuthorRankScreenSerializationTest {

    @Test
    fun `AuthorRankScreen can be serialized and deserialized without throwing`() {
        val screen = AuthorRankScreen(initialAuthorId = 42L)

        val bytes = ByteArrayOutputStream().use { baos ->
            ObjectOutputStream(baos).use { oos ->
                oos.writeObject(screen)
            }
            baos.toByteArray()
        }

        val restored = ByteArrayInputStream(bytes).use { bais ->
            ObjectInputStream(bais).use { ois ->
                ois.readObject() as AuthorRankScreen
            }
        }

        restored.key shouldBe screen.key
    }

    @Test
    fun `saved anchor notification delivers latest saved anchor and clears cleanly`() = runTest {
        AuthorRankScreen.clearPendingSavedAnchor()
        AuthorRankScreen.notifySaved(7L)
        AuthorRankScreen.notifySaved(99L)

        AuthorRankScreen.savedAnchorFlow.first() shouldBe 99L
        AuthorRankScreen.clearPendingSavedAnchor()
    }
}
