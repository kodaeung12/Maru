package com.project.maru

import android.os.Bundle
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController

class AgeEducationFragment : Fragment(R.layout.fragment_age_edu) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val navController = findNavController()
        view.findViewById<TextView>(R.id.tvTopTitle).text = getString(R.string.title_age_edu)
        view.findViewById<View>(R.id.btnBack).setOnClickListener { navController.navigateUp() }

        val title = view.findViewById<TextView>(R.id.tvAgeEducationTitle)
        val description = view.findViewById<TextView>(R.id.tvAgeEducationDescription)
        val activityList = view.findViewById<LinearLayout>(R.id.layoutEducationActivities)
        val sourceLink = view.findViewById<TextView>(R.id.tvEducationSource)
        val tabs = listOf(
            "0-2" to R.id.tabAge02,
            "3-5" to R.id.tabAge35,
            "6" to R.id.tabAge6,
            "7" to R.id.tabAge7,
            "8" to R.id.tabAge8,
            "parent" to R.id.tabAgeParent
        )

        fun selectCategory(category: String) {
            val recommendation = EducationRecommendations.find(category)
            tabs.forEach { (key, tabId) ->
                val tab = view.findViewById<TextView>(tabId)
                val selected = key == recommendation.key
                tab.setBackgroundResource(if (selected) R.drawable.community_chip_on else R.drawable.community_chip_off)
                tab.setTextColor(ContextCompat.getColor(
                    requireContext(),
                    if (selected) android.R.color.white else R.color.maru_pink
                ))
            }

            title.text = recommendation.title
            description.text = recommendation.description
            activityList.removeAllViews()
            recommendation.activities.forEach { activity ->
                val item = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_education_activity, activityList, false)
                item.findViewById<TextView>(R.id.textEducationActivityTitle).text = activity.title
                item.findViewById<TextView>(R.id.textEducationActivityDescription).text = activity.description
                activityList.addView(item)
            }
            sourceLink.text = "참고한 공식 자료 보기  ·  ${recommendation.sourceLabel}"
            sourceLink.contentDescription = "${recommendation.sourceLabel} 열기"
            sourceLink.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(recommendation.sourceUrl))
                try {
                    startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(requireContext(), R.string.education_source_unavailable, Toast.LENGTH_SHORT).show()
                }
            }
        }

        tabs.forEach { (category, tabId) ->
            view.findViewById<View>(tabId).setOnClickListener { selectCategory(category) }
        }
        val defaultCategory = EducationRecommendations.defaultKey(resources.getInteger(R.integer.child_age))
        val requestedCategory = arguments?.getString("category")
            ?.takeIf { candidate -> tabs.any { it.first == candidate } }
            ?: defaultCategory
        selectCategory(requestedCategory)
    }
}
