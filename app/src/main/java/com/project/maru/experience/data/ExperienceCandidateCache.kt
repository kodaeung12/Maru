package com.project.maru.experience.data

import com.project.maru.experience.Experience

internal object ExperienceCandidateCache {
    var candidates: List<Experience> = emptyList()
        private set

    @Volatile
    var completed: List<Experience>? = null
        private set

    fun seed(events: List<Experience>) {
        if (candidates.isEmpty() && completed == null) candidates = events.toList()
    }

    fun publish(events: List<Experience>, complete: Boolean) {
        candidates = events.toList()
        if (complete) completed = candidates
    }
}