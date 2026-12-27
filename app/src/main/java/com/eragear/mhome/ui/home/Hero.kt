package com.eragear.mhome.ui.home

import com.eragear.mhome.data.tv.Backdrop
import com.eragear.mhome.data.tv.PreviewProgram
import com.eragear.mhome.data.tv.TvArt
import com.eragear.mhome.data.tv.WatchNextProgram

/**
 * What the header shows: the hero carousel at the top, or the focused card of the first row
 * (docs/design/design-language.md, "Header").
 */
data class HeroModel(
    /** Same as the card's [HomeItem.key]. */
    val key: String,
    /** Package whose art and label the header names, if any. */
    val appPackage: String?,
    /** The source line above or below the title, like the provider logo on Google TV. */
    val provider: String,
    val title: String,
    val meta: List<String>,
    val description: String?,
    /** Label of the hero button; what it opens is the carousel item itself. */
    val cta: String,
    val backdrop: Backdrop,
)

/** Builds header copy. Pure (no Android types) so the wording rules are unit tested. */
object Hero {

    fun program(program: PreviewProgram, appLabel: String): HeroModel = HeroModel(
        key = "p:${program.id}",
        appPackage = program.packageName,
        provider = appLabel,
        title = program.title,
        meta = Format.meta(program.type, program.shortDescription, program.durationMs),
        description = Format.description(program.longDescription, program.shortDescription),
        cta = "Watch on $appLabel",
        backdrop = TvArt.backdrop(program.art),
    )

    /** A Continue watching card, when the user moved that row to the top (it becomes immersive). */
    fun watchNext(program: WatchNextProgram, appLabel: String): HeroModel = HeroModel(
        key = "wn:${program.id}",
        appPackage = program.packageName,
        provider = appLabel,
        title = program.title,
        meta = listOfNotNull(
            program.episodeTitle?.takeIf { it.isNotBlank() },
            Format.remaining(program.positionMs, program.durationMs),
        ),
        description = Format.description(program.longDescription, program.shortDescription),
        cta = "Resume on $appLabel",
        backdrop = TvArt.backdrop(program.art),
    )

    fun shortcut(item: HomeItem.Shortcut, appLabel: String): HeroModel = HeroModel(
        key = item.key,
        appPackage = item.packageName,
        provider = appLabel,
        title = item.title,
        meta = listOf(item.subtitle),
        description = null,
        cta = "Open in $appLabel",
        backdrop = Backdrop.Ambient,
    )

    /** No app has published anything yet: explain where content comes from. */
    fun welcome(): HeroModel = HeroModel(
        key = "welcome",
        appPackage = null,
        provider = "Home",
        title = "Your home screen",
        meta = emptyList(),
        description = "Channels and Continue watching from your TV apps will show up here automatically. " +
            "No ads, no sponsored content.",
        cta = "Add apps",
        backdrop = Backdrop.Ambient,
    )

    fun grantPermission(): HeroModel = HeroModel(
        key = HomeItem.GrantPermission.key,
        appPackage = null,
        provider = "Home",
        title = "Allow channel access",
        meta = emptyList(),
        description = "This permission is needed to show channels and Continue watching from your TV apps. " +
            "Without it, only apps are shown.",
        cta = "Grant permission",
        backdrop = Backdrop.Ambient,
    )

    fun providerError(message: String): HeroModel = HeroModel(
        key = HomeItem.ProviderError(message).key,
        appPackage = null,
        provider = "Home",
        title = "Couldn't load channels",
        meta = emptyList(),
        description = message,
        cta = "Retry",
        backdrop = Backdrop.Ambient,
    )
}

/** Formatting shared by cards and the hero. */
object Format {
    /** Parts longer than this are prose, not meta chips. */
    private const val MaxMetaChars = 32

    private val TypeLabels = mapOf(
        0 to "Movie", 1 to "Series", 2 to "Season", 3 to "Episode", 4 to "Video", 5 to "Event",
        6 to "Channel", 7 to "Track", 8 to "Album", 9 to "Artist", 10 to "Playlist", 11 to "Station",
        12 to "Game",
    )

    fun typeLabel(type: Int?): String? = type?.let(TypeLabels::get)

    /** "18:42" or "1:02:00". */
    fun duration(ms: Long): String {
        val total = (ms + 500) / 1000
        val h = total / 3600
        val m = total % 3600 / 60
        val s = total % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    /** "25 min left" or "1 hr 6 min left"; null when the app did not report a duration. */
    fun remaining(positionMs: Long, durationMs: Long): String? {
        if (durationMs <= 0) return null
        val minutes = ((durationMs - positionMs).coerceAtLeast(0) + 30_000) / 60_000
        val left = minutes.coerceAtLeast(1)
        return when {
            left < 60 -> "$left min left"
            left % 60 == 0L -> "${left / 60} hr left"
            else -> "${left / 60} hr ${left % 60} min left"
        }
    }

    /**
     * Type badge, then the short description split on " • ", then the duration. Apps that put a
     * sentence in short_description get no chips from it; [description] shows it instead.
     */
    fun meta(type: Int?, shortDescription: String?, durationMs: Long): List<String> {
        val parts = splitMeta(shortDescription).takeIf { p -> p.all { it.length <= MaxMetaChars } }.orEmpty()
        return (listOfNotNull(typeLabel(type)) + parts + listOfNotNull(durationMs.takeIf { it > 0 }?.let(::duration)))
            .distinct()
    }

    fun description(longDescription: String?, shortDescription: String?): String? =
        longDescription?.takeIf { it.isNotBlank() }
            ?: shortDescription?.takeIf { s -> splitMeta(s).any { it.length > MaxMetaChars } }

    private fun splitMeta(text: String?): List<String> =
        text?.split("•")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
}
