package tachiyomi.domain.authorSubscription.interactor

import tachiyomi.domain.authorSubscription.repository.AuthorSubscriptionRepository

class UpdateAuthorSubscriptionUnreadUpdate(
    private val repository: AuthorSubscriptionRepository,
) {

    suspend fun await(id: Long, hasUnreadUpdate: Boolean) {
        repository.updateHasUnreadUpdate(id = id, hasUnreadUpdate = hasUnreadUpdate)
    }

    suspend fun awaitClearAll() {
        repository.clearAllUnreadUpdates()
    }
}
