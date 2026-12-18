package cz.zavodyaut.app.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiPeople
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tornado
import androidx.compose.material.icons.filled.Waves
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

// Texts and colours as on the web (web/src/labels.ts, Badges.tsx) and in the iOS app (Model/Labels.swift).

val Discipline.label: String
    get() = when (this) {
        Discipline.Rally -> "Rally"
        Discipline.Rallysprint -> "Rallysprint"
        Discipline.Vrch -> "Závod do vrchu"
        Discipline.Autocross -> "Autokros"
        Discipline.Slalom -> "Autoslalom"
        Discipline.Okruh -> "Okruh"
        Discipline.Drift -> "Drift"
        Discipline.Regularity -> "Regularity"
        Discipline.Historic -> "Historická vozidla"
        Discipline.Jiny -> "Jiné"
    }

val Discipline.argb: Long
    get() = when (this) {
        Discipline.Rally -> 0xFFEF4444
        Discipline.Rallysprint -> 0xFFF97316
        Discipline.Vrch -> 0xFFF59E0B
        Discipline.Autocross -> 0xFFCA8A04
        Discipline.Slalom -> 0xFF14B8A6
        Discipline.Okruh -> 0xFF3B82F6
        Discipline.Drift -> 0xFFA855F7
        Discipline.Regularity -> 0xFF06B6D4
        Discipline.Historic -> 0xFFA8A29E
        Discipline.Jiny -> 0xFF64748B
    }

val Discipline.color: Color get() = Color(argb)

/** "#EF4444" for map layers. */
val Discipline.hex: String get() = "#%06X".format(argb and 0xFFFFFF)

val Discipline.icon: ImageVector
    get() = when (this) {
        Discipline.Rally -> Icons.Filled.DirectionsCar
        Discipline.Rallysprint -> Icons.Filled.Bolt
        Discipline.Vrch -> Icons.Filled.Landscape
        Discipline.Autocross -> Icons.Filled.Waves
        Discipline.Slalom -> Icons.Filled.ChangeHistory
        Discipline.Okruh -> Icons.Filled.SportsScore
        Discipline.Drift -> Icons.Filled.Tornado
        Discipline.Regularity -> Icons.Filled.Timer
        Discipline.Historic -> Icons.Filled.Star
        Discipline.Jiny -> Icons.Filled.Flag
    }

/** Words a visitor may search a discipline by (src/api.ts DISCIPLINE_WORDS). */
val Discipline.searchWords: String
    get() = when (this) {
        Discipline.Rally -> "rally rallye"
        Discipline.Rallysprint -> "rallysprint rally sprint"
        Discipline.Vrch -> "zavod do vrchu vrch"
        Discipline.Autocross -> "autokros autocross rallycross"
        Discipline.Slalom -> "autoslalom slalom"
        Discipline.Okruh -> "okruh okruhy"
        Discipline.Drift -> "drift"
        Discipline.Regularity -> "regularity pravidelnost"
        Discipline.Historic -> "historicka historic veterani"
        Discipline.Jiny -> ""
    }

/** Raced on public roads closed for the race (rally stages, hill climbs). */
val Discipline.closesRoads: Boolean
    get() = this == Discipline.Rally || this == Discipline.Rallysprint || this == Discipline.Vrch

val Level.label: String
    get() = when (this) {
        Level.Mcr -> "MČR"
        Level.Pohar -> "Pohár / seriál"
        Level.Regionalni -> "Regionální"
        Level.Volny -> "Volný závod"
    }

val Level.color: Color
    get() = when (this) {
        Level.Mcr -> Color(0xFFE11D2E)
        Level.Pohar -> Color(0xFF2563EB)
        Level.Regionalni -> Color(0xFF15803D)
        Level.Volny -> Color(0xFF6B7280)
    }

val OrganizerFlag.label: String
    get() = when (this) {
        OrganizerFlag.Cancelled -> "Zrušeno pořadatelem"
        OrganizerFlag.Postponed -> "Odloženo"
        OrganizerFlag.DateChanged -> "Změna termínu?"
    }

val LinkKind.icon: ImageVector
    get() = when (this) {
        LinkKind.Harmonogram -> Icons.Filled.Schedule
        LinkKind.Mapa -> Icons.Filled.Map
        LinkKind.Divaci -> Icons.Filled.EmojiPeople
        LinkKind.Propozice -> Icons.Filled.Description
        LinkKind.Plakat -> Icons.Filled.Image
        LinkKind.Video -> Icons.Filled.PlayCircle
        LinkKind.Jine -> Icons.Filled.Link
    }
