package dev.ashdavies.cloud.events

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.Qualifier
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

@BindingContainer
@ContributesTo(AppScope::class)
internal object LocalDateBindings {

    @Today
    @Provides
    fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
}

@Qualifier
@Target(
    AnnotationTarget.FUNCTION,
    AnnotationTarget.VALUE_PARAMETER,
)
internal annotation class Today
