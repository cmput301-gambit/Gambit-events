package com.campsitereservationapp.ui.theme

import androidx.compose.ui.graphics.Color

val CampBackground = Color(0xFFEDE7D9)
val CampPrimary: Color get() = cb(Color(0xFF55713D), Color(0xFF0072B2))
val CampSecondary: Color get() = cb(Color(0xFFA0C4E8), Color(0xFFE69F00))
val CampHover = Color(0xFF4F3824)
val CampText = Color(0xFF000000)
val CampTertiary = Color(0xFFC3C4C2) //Grey
val CampWhite = Color(0xFFFFFFFF)

/** Dark green for page titles. */
val CampPrimaryDark = Color(0xFF2C3E2B)

/** Pale green behind the user's own chat bubbles and other light green highlights. */
val CampPrimaryLight = Color(0xFFDCE5D3)

/** Light cream for popups and boxes that sit inside a grey card. */
val CampCream = Color(0xFFF5F1EA)

/** Yellow for stars and "not selected" lottery results. */
val CampYellow = Color(0xFFE2C044)

/** Red for delete, remove and reject buttons. */
val CampRed: Color get() = cb(Color(0xFFD94040), Color(0xFFD55E00))

/** Dark grey for small helper text such as dates and device IDs. */
val CampSubtleText = Color(0xFF4A4A4A)

/** Mid grey for outlines and "already read" dots. */
val CampOutline = Color(0xFF8A8A8A)
