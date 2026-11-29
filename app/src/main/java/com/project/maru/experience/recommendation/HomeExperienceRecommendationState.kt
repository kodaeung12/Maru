package com.project.maru.experience.recommendation

import com.project.maru.experience.Experience
import com.project.maru.experience.ExperiencePeriod
import com.project.maru.experience.list.isSuitableForAge5To8

import java.time.LocalDate

internal data class HomeExperienceRecommendationState(
    val personalized: Boolean,
    val events: List<Experience>
)

private const val HOME_LIMIT = 5

internal fun eligibleHomeExperiences(events: List<Experience>, today: LocalDate): List<Experience> {
    val remaining = ExperiencePeriod(today, LocalDate.MAX)
    return events.filter { event ->
        event.title.isNotBlank() && event.location.isNotBlank() && event.date.isNotBlank() &&
            isSuitableForAge5To8(event.targetAge) && remaining.includes(event)
    }.distinctBy(RecentExperienceStore::identityOf)
}

internal fun homeExperienceRecommendations(
    history: List<RecentExperienceStore.ViewedExperience>,
    candidates: List<Experience>,
    today: LocalDate
): HomeExperienceRecommendationState {
    val eligible = eligibleHomeExperiences(candidates, today)
    val similar = SimilarExperienceRecommender.recommend(history, eligible)
    if (similar.isNotEmpty()) return HomeExperienceRecommendationState(true, similar)

    val basic = eligible.sortedWith(
        compareBy<Experience> { it.startDate?.coerceAtLeast(today) ?: LocalDate.MAX }
            .thenBy { it.title }.thenBy { it.location }.thenBy { it.date }
    ).take(HOME_LIMIT)
    return HomeExperienceRecommendationState(false, basic)
}
