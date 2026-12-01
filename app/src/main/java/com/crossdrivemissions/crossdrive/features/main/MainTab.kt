package com.crossdrivemissions.crossdrive.features.main

import androidx.annotation.StringRes
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon

enum class MainTab(
    @param:StringRes val titleRes: Int,
    val icon: CDIcon,
    @param:StringRes val emptyTitleRes: Int,
    @param:StringRes val emptyBodyRes: Int,
) {
    Home(
        titleRes = R.string.tab_home,
        icon = CDIcon.Home,
        emptyTitleRes = R.string.state_empty_home_title,
        emptyBodyRes = R.string.state_empty_home_body,
    ),
    Events(
        titleRes = R.string.tab_events,
        icon = CDIcon.Mission,
        emptyTitleRes = R.string.state_empty_events_title,
        emptyBodyRes = R.string.state_empty_events_body,
    ),
    Ministries(
        titleRes = R.string.tab_ministries,
        icon = CDIcon.People,
        emptyTitleRes = R.string.state_empty_ministries_title,
        emptyBodyRes = R.string.state_empty_ministries_body,
    ),
    Pray(
        titleRes = R.string.tab_pray,
        icon = CDIcon.Pray,
        emptyTitleRes = R.string.state_empty_pray_title,
        emptyBodyRes = R.string.state_empty_pray_body,
    ),
    Profile(
        titleRes = R.string.tab_profile,
        icon = CDIcon.User,
        emptyTitleRes = R.string.state_empty_profile_title,
        emptyBodyRes = R.string.state_empty_profile_body,
    ),
}
