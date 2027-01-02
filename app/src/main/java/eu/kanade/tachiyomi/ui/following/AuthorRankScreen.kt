package eu.kanade.tachiyomi.ui.following

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.util.Screen
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import eu.kanade.presentation.following.AuthorRankScreen as AuthorRankContent

// PKM -->
class AuthorRankScreen(
    private val initialAuthorId: Long?,
) : Screen() {
    // PKM <--

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val screenModel = rememberScreenModel { AuthorRankScreenModel(initialAuthorId) }
        val state by screenModel.state.collectAsState()

        AuthorRankContent(
            state = state,
            onReorder = screenModel::reorder,
            onTogglePinned = screenModel::togglePinned,
            onMoveToTop = screenModel::moveToTop,
            onMoveToBottom = screenModel::moveToBottom,
            onRemoveAuthor = screenModel::removeAuthor,
            onDismissError = screenModel::dismissError,
            onSave = {
                screenModel.save(
                    // PKM -->
                    onSaved = ::notifySaved,
                    // PKM <--
                    navigateUp = navigator::pop,
                )
            },
            navigateUp = navigator::pop,
        )
    }

    // PKM -->
    companion object {
        private val savedAnchorEvent = Channel<Long>(Channel.CONFLATED)

        internal val savedAnchorFlow: Flow<Long>
            get() = savedAnchorEvent.receiveAsFlow()

        internal fun clearPendingSavedAnchor() {
            savedAnchorEvent.tryReceive()
        }

        internal fun notifySaved(anchorId: Long?) {
            if (anchorId != null) {
                savedAnchorEvent.trySend(anchorId)
            }
        }
    }
    // PKM <--
}
