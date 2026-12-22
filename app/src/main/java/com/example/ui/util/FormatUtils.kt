package com.example.ui.util

import com.example.R
import com.example.data.local.CourseSeedData
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatInr(amount: Int): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
    return "₹${formatter.format(amount)}"
}

fun formatDateTime(timestampMillis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    return sdf.format(Date(timestampMillis))
}

fun courseImageRes(courseId: String): Int {
    return when (courseId) {
        CourseSeedData.COURSE_DIGITAL_MARKETING -> R.drawable.img_course_marketing
        CourseSeedData.COURSE_SHARE_MARKET -> R.drawable.img_course_share_market
        CourseSeedData.COURSE_TEAM_WORK -> R.drawable.img_team_build_network
        CourseSeedData.COURSE_SAVE_MONEY -> R.drawable.img_wallet_rewards_banner
        else -> {
            val gallery = listOf(
                R.drawable.img_brand_hero,
                R.drawable.img_real_team_meeting,
                R.drawable.img_level_growth_banner,
                R.drawable.img_wallet_rewards_banner,
                R.drawable.img_team_build_network
            )
            val idx = (courseId.hashCode() and Int.MAX_VALUE) % gallery.size
            gallery[idx]
        }
    }
}
