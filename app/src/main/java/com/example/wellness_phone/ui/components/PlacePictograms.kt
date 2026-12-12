package com.example.wellness_phone.ui.components

import androidx.annotation.DrawableRes
import com.example.wellness_phone.R
import com.example.wellness_phone.data.model.PlaceCategory

/** The pictogram drawn in a place's pin and next to its name in the place sheet. */
@DrawableRes
fun PlaceCategory.pictogram(): Int = when (this) {
    PlaceCategory.HACKATHON -> R.drawable.ic_place_hackathon
    PlaceCategory.GYM -> R.drawable.ic_place_gym
    PlaceCategory.PARK -> R.drawable.ic_place_park
    PlaceCategory.LIBRARY -> R.drawable.ic_place_library
    PlaceCategory.CAFE -> R.drawable.ic_place_cafe
    PlaceCategory.MUSEUM -> R.drawable.ic_place_museum
    PlaceCategory.CINEMA -> R.drawable.ic_place_cinema
    PlaceCategory.OWN_PIN -> R.drawable.ic_flag
    PlaceCategory.GENERIC -> R.drawable.ic_place_generic
}
