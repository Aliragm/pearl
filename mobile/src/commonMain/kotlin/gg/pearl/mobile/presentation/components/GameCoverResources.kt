package gg.pearl.mobile.presentation.components

import gg.pearl.mobile.mobile.generated.resources.Res
import gg.pearl.mobile.mobile.generated.resources.gtavi
import org.jetbrains.compose.resources.DrawableResource

fun defaultGameCover(): DrawableResource = Res.drawable.gtavi

fun gameCoverDescription(gameName: String): String = "Capa de $gameName"
