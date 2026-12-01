package com.crossdrivemissions.crossdrive.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.crossdrivemissions.crossdrive.R

enum class CDIcon(
    @param:DrawableRes val drawableRes: Int,
) {
    ArrowRight(R.drawable.ic_cd_arrow_right),
    Bell(R.drawable.ic_cd_bell),
    Bible(R.drawable.ic_cd_bible),
    Boat(R.drawable.ic_cd_boat),
    Calendar(R.drawable.ic_cd_calendar),
    Camera(R.drawable.ic_cd_camera),
    Check(R.drawable.ic_cd_check),
    ChevronLeft(R.drawable.ic_cd_chevron_left),
    ChevronRight(R.drawable.ic_cd_chevron_right),
    Church(R.drawable.ic_cd_church),
    Close(R.drawable.ic_cd_close),
    Document(R.drawable.ic_cd_document),
    Download(R.drawable.ic_cd_download),
    Give(R.drawable.ic_cd_give),
    Globe(R.drawable.ic_cd_globe),
    Health(R.drawable.ic_cd_health),
    Home(R.drawable.ic_cd_home),
    Mail(R.drawable.ic_cd_mail),
    MapPin(R.drawable.ic_cd_map_pin),
    Meals(R.drawable.ic_cd_meals),
    Menu(R.drawable.ic_cd_menu),
    Message(R.drawable.ic_cd_message),
    Mission(R.drawable.ic_cd_mission),
    People(R.drawable.ic_cd_people),
    Peso(R.drawable.ic_cd_peso),
    Phone(R.drawable.ic_cd_phone),
    Play(R.drawable.ic_cd_play),
    Plus(R.drawable.ic_cd_plus),
    Pray(R.drawable.ic_cd_pray),
    Search(R.drawable.ic_cd_search),
    Settings(R.drawable.ic_cd_settings),
    Share(R.drawable.ic_cd_share),
    Stay(R.drawable.ic_cd_stay),
    User(R.drawable.ic_cd_user),
    Van(R.drawable.ic_cd_van),
    Video(R.drawable.ic_cd_video),
}

@Composable
fun CDIconView(
    icon: CDIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Icon(
        painter = painterResource(icon.drawableRes),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint,
    )
}

@Composable
fun CDLogoLockup(
    modifier: Modifier = Modifier,
    darkGround: Boolean = isSystemInDarkTheme(),
    contentDescription: String? = null,
) {
    val res = if (darkGround) R.drawable.img_cd_lockup_white else R.drawable.img_cd_lockup_ink
    Image(
        painter = painterResource(res),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}
