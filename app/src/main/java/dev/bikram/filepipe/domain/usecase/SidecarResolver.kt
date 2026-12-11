package dev.bikram.filepipe.domain.usecase

import android.provider.DocumentsContract
import dev.bikram.filepipe.data.repository.FileEntry
import dev.bikram.filepipe.data.repository.FileOperationRepository
import dev.bikram.filepipe.data.repository.canonicalFilesystemIdentity
import dev.bikram.filepipe.data.repository.canonicalIdentity
import dev.bikram.filepipe.data.repository.normalizeSourcePath
import dev.bikram.filepipe.domain.model.OperationMode
import dev.bikram.filepipe.domain.model.Rule
import dev.bikram.filepipe.domain.model.SidecarMapping
import javax.inject.Inject

/**
 * @property entries the matched files, each immediately followed by its sidecars.
 * @property skippedSharedSidecars sidecars left alone because another media file with the same name
 * stem (say `Photo.dng` next to a moving `Photo.jpg`) is not moving with them.
 */
data class SidecarResolution(
    val entries: List<FileEntry>,
    val skippedSharedSidecars: List<FileEntry> = emptyList(),
)

/** Adds the sidecars of the files a rule matched, when [Rule.includeSidecars] is on and applies. */
class SidecarResolver
    @Inject
    constructor(
        private val fileOperationRepository: FileOperationRepository,
    ) {
        suspend fun withSidecars(
            rule: Rule,
            primaries: List<FileEntry>,
            filesystemAccessEnabled: Boolean,
        ): SidecarResolution {
            if (!rule.includeSidecars || primaries.isEmpty() || !SidecarMapping.qualifies(rule.fileExtensions)) {
                return SidecarResolution(primaries)
            }

            val sourcePaths = rule.sourceFolderPaths.distinctBy { path -> normalizeSourcePath(path, filesystemAccessEnabled) }
            val excludedFolder = rule.destinationFolderPath.takeIf { rule.operationMode != OperationMode.DELETE }

            suspend fun scan(extensions: Collection<String>): List<FileEntry> =
                sourcePaths
                    .flatMap { path ->
                        fileOperationRepository.listMatchingFiles(
                            folderUriString = path,
                            extensions = extensions.toList(),
                            scanSubdirectories = rule.scanSubdirectories,
                            filesystemAccessEnabled = filesystemAccessEnabled,
                            excludedFolderUriString = excludedFolder,
                        )
                    }.distinctBy { entry -> entry.canonicalIdentity() }

            val candidates = scan(SidecarMapping.sidecarExtensionsFor(rule.fileExtensions))
            if (candidates.isEmpty()) return SidecarResolution(primaries)
            return pairSidecars(primaries, candidates, scan(SidecarMapping.MEDIA_EXTENSIONS))
        }
    }

/**
 * Pairs [candidates] (every sidecar-typed file in the scanned folders) with [primaries].
 *
 * Two names are recognised, case-insensitively and only within one folder: `clip.mp4.xmp` belongs to
 * exactly `clip.mp4`; `clip.xmp` belongs to every media file in [allMedia] named `clip.*`. The second
 * form is shared, so it follows only when all of those files are moving. Otherwise it stays put:
 * moving it would orphan the media file left behind.
 */
internal fun pairSidecars(
    primaries: List<FileEntry>,
    candidates: List<FileEntry>,
    allMedia: List<FileEntry>,
): SidecarResolution {
    val primaryIdentities = primaries.mapTo(hashSetOf()) { entry -> entry.canonicalIdentity() }
    val primariesByName = primaries.associateBy { entry -> entry.parentIdentity() to entry.name.lowercase() }
    val mediaByStem = allMedia.groupBy { entry -> entry.parentIdentity() to entry.name.substringBeforeLast('.').lowercase() }

    val sidecarsByPrimary = linkedMapOf<String, MutableList<FileEntry>>()
    val claimedIdentities = hashSetOf<String>()
    val skippedShared = mutableListOf<FileEntry>()

    for (candidate in candidates) {
        val identity = candidate.canonicalIdentity()
        // Already matched by the rule itself, or claimed through another owner.
        if (identity in primaryIdentities || identity in claimedIdentities) continue

        val parent = candidate.parentIdentity()
        val sidecarExtension = candidate.name.substringAfterLast('.').lowercase()
        val base = candidate.name.substringBeforeLast('.').lowercase()

        val exactOwner = primariesByName[parent to base]
        if (exactOwner != null && sidecarExtension in SidecarMapping.sidecarExtensionsForFileName(exactOwner.name)) {
            sidecarsByPrimary.getOrPut(exactOwner.canonicalIdentity()) { mutableListOf() } += candidate
            claimedIdentities += identity
            continue
        }

        val owners =
            mediaByStem[parent to base].orEmpty().filter { owner ->
                sidecarExtension in SidecarMapping.sidecarExtensionsForFileName(owner.name)
            }
        val movingOwners = owners.filter { owner -> owner.canonicalIdentity() in primaryIdentities }
        when {
            movingOwners.isEmpty() -> {}

            movingOwners.size < owners.size -> {
                skippedShared += candidate
            }

            else -> {
                sidecarsByPrimary.getOrPut(movingOwners.first().canonicalIdentity()) { mutableListOf() } += candidate
                claimedIdentities += identity
            }
        }
    }

    val entries =
        primaries.flatMap { primary ->
            listOf(primary) + sidecarsByPrimary[primary.canonicalIdentity()].orEmpty()
        }
    return SidecarResolution(entries, skippedShared)
}

/**
 * Identity of the containing folder, equal for siblings and unequal across folders. Falls back to a
 * value unique to the file when the folder cannot be determined, so an unknown parent never pairs files.
 */
private fun FileEntry.parentIdentity(): String {
    if (uri.scheme == "content") {
        val parentUri = parentDocumentUri
        return runCatching {
            if (parentUri != null) {
                "${parentUri.authority}:${DocumentsContract.getDocumentId(parentUri)}"
            } else {
                val documentId = DocumentsContract.getDocumentId(uri)
                // Only path-shaped ids (e.g. "primary:DCIM/a.mp4") reveal their parent.
                if ('/' in documentId) "${uri.authority}:${documentId.substringBeforeLast('/')}" else uri.toString()
            }
        }.getOrDefault(uri.toString())
    }
    val path = uri.path ?: return uri.toString()
    return java.io
        .File(path)
        .parent
        ?.let { parent -> canonicalFilesystemIdentity(parent) } ?: uri.toString()
}
