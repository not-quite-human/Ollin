package dev.ollin.core.designsystem.component

import androidx.annotation.DrawableRes
import dev.ollin.core.designsystem.R
import dev.ollin.core.model.Category

/** Material Symbols (Apache 2.0) generic glyphs, bundled as vector drawables. */
object OllinIcons {
    val Dashboard = R.drawable.ic_dashboard
    val Add = R.drawable.ic_add_circle
    val Alerts = R.drawable.ic_notifications
    val Settings = R.drawable.ic_settings
    val Warning = R.drawable.ic_warning
    val Error = R.drawable.ic_error
    val Ok = R.drawable.ic_check_circle
    val Help = R.drawable.ic_help
    val Info = R.drawable.ic_info
    val Schedule = R.drawable.ic_schedule
    val Key = R.drawable.ic_key
    val Lock = R.drawable.ic_lock
    val Visibility = R.drawable.ic_visibility
    val VisibilityOff = R.drawable.ic_visibility_off
    val Copy = R.drawable.ic_content_copy
    val OpenInNew = R.drawable.ic_open_in_new
    val Refresh = R.drawable.ic_refresh
    val Delete = R.drawable.ic_delete
    val More = R.drawable.ic_more_vert
    val Back = R.drawable.ic_arrow_back
    val Check = R.drawable.ic_check

    @DrawableRes
    fun category(category: Category): Int =
        when (category) {
            Category.STATIC_HOSTING -> R.drawable.ic_language
            Category.SERVERLESS -> R.drawable.ic_bolt
            Category.WEB_SERVICE -> R.drawable.ic_cloud
            Category.POSTGRES -> R.drawable.ic_database
            Category.AI_API -> R.drawable.ic_smart_toy
            Category.GPU_NOTEBOOK -> R.drawable.ic_memory
            Category.DYNAMIC_DNS -> R.drawable.ic_dns
            Category.CLOUD_CREDITS -> R.drawable.ic_savings
        }
}
