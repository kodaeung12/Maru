package com.project.maru.experience.data

import com.project.maru.BuildConfig
import com.project.maru.experience.Experience
import com.project.maru.experience.list.isSuitableForAge5To8
import com.project.maru.experience.list.toExperience
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

internal const val SEOUL_CULTURE_PAGE_SIZE = 1000

internal object SeoulCultureFirstPage {
    var cached: SeoulCultureData? = null
        private set

    internal fun remember(data: SeoulCultureData) {
        if (cached == null) cached = data
    }
}

internal fun enqueueCulturePage(
    start: Int,
    end: Int,
    onResult: (Call<SeoulCultureResponse>, SeoulCultureData?) -> Unit
): Call<SeoulCultureResponse> {
    val call = SeoulCultureRetrofit.apiService.getCultureEvents(BuildConfig.SEOUL_API_KEY, start, end)
    call.enqueue(object : Callback<SeoulCultureResponse> {
        override fun onResponse(call: Call<SeoulCultureResponse>, response: Response<SeoulCultureResponse>) {
            if (call.isCanceled) return
            val data = response.body()?.aiViewCulture?.takeIf {
                response.isSuccessful && (start != 1 || it.row.isNotEmpty() || it.list_total_count == 0)
            }
            if (start == 1 && data != null) SeoulCultureFirstPage.remember(data)
            onResult(call, data)
        }

        override fun onFailure(call: Call<SeoulCultureResponse>, error: Throwable) {
            if (!call.isCanceled) onResult(call, null)
        }
    })
    return call
}

internal fun SeoulCultureData.familyExperiences(): List<Experience> =
    row.map { it.toExperience() }.filter { isSuitableForAge5To8(it.targetAge) }
