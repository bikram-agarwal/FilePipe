package dev.bikram.filepipe.domain.model

/**
 * Which companion ("sidecar") files can belong to which media files.
 *
 * Deliberately code, not user data: the rule only stores an on/off switch ([Rule.includeSidecars]).
 * Keeping the table here means a new pairing ships with the app without a DB or backup change.
 */
object SidecarMapping {
    /** Camera RAW formats. They are media files for pairing, though not part of [IMAGE_EXTENSIONS]. */
    val RAW_EXTENSIONS = setOf("dng", "cr2", "cr3", "nef", "arw", "orf", "rw2", "raf", "pef", "srw")

    /** Every extension that can own a sidecar, used to spot a sidecar shared by several media files. */
    val MEDIA_EXTENSIONS: Set<String> = IMAGE_EXTENSIONS + VIDEO_EXTENSIONS + RAW_EXTENSIONS

    private val IMAGE_SIDECARS = setOf("xmp", "aae")
    private val VIDEO_SIDECARS = setOf("xmp", "srt", "vtt", "nfo")
    private val RAW_SIDECARS = setOf("xmp")

    /** Sidecar extensions (lowercase, no dot) a file with [primaryExtension] can have. */
    fun sidecarExtensionsForExtension(primaryExtension: String): Set<String> {
        val clean = primaryExtension.trim().removePrefix(".").lowercase()
        return when (clean) {
            in IMAGE_EXTENSIONS -> IMAGE_SIDECARS
            in VIDEO_EXTENSIONS -> VIDEO_SIDECARS
            in RAW_EXTENSIONS -> RAW_SIDECARS
            else -> emptySet()
        }
    }

    /** Sidecar extensions the media file named [fileName] can have. */
    fun sidecarExtensionsForFileName(fileName: String): Set<String> {
        val lastDot = fileName.lastIndexOf('.')
        if (lastDot <= 0) return emptySet()
        return sidecarExtensionsForExtension(fileName.substring(lastDot + 1))
    }

    /** Union of the sidecar extensions for every extension in a rule's list. */
    fun sidecarExtensionsFor(ruleExtensions: List<String>): Set<String> = ruleExtensions.flatMapTo(linkedSetOf()) { sidecarExtensionsForExtension(it) }

    /**
     * Whether the sidecar option applies to a rule with [ruleExtensions]. It never does for "all
     * files": there the sidecars already match on their own.
     */
    fun qualifies(ruleExtensions: List<String>): Boolean = ruleExtensions.none { isAllFilesExtension(it) } && sidecarExtensionsFor(ruleExtensions).isNotEmpty()
}
