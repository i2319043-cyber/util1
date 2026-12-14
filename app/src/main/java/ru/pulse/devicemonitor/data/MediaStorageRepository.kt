package ru.pulse.devicemonitor.data

import android.Manifest
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import ru.pulse.devicemonitor.domain.MediaCategoryUsage
import ru.pulse.devicemonitor.domain.MediaStorageSummary

object MediaStoragePermissions {
    fun requestedPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= 34 -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO,
        )
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    internal fun canReadImages(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= 34 -> hasPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ||
            hasPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            hasPermission(context, Manifest.permission.READ_MEDIA_IMAGES)
        else -> hasPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    internal fun canReadVideos(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= 34 -> hasPermission(context, Manifest.permission.READ_MEDIA_VIDEO) ||
            hasPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            hasPermission(context, Manifest.permission.READ_MEDIA_VIDEO)
        else -> hasPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    internal fun canReadAudio(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            hasPermission(context, Manifest.permission.READ_MEDIA_AUDIO)
        else -> hasPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    private fun hasPermission(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

class MediaStorageRepository(context: Context) {
    private val appContext = context.applicationContext

    fun readSummary(): MediaStorageSummary {
        val partialVisualPermission = Build.VERSION.SDK_INT >= 34 &&
            hasPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) &&
            (!hasPermission(Manifest.permission.READ_MEDIA_IMAGES) ||
                !hasPermission(Manifest.permission.READ_MEDIA_VIDEO))
        return MediaStorageSummary(
            photos = queryCategory(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                MediaStoragePermissions.canReadImages(appContext),
            ),
            videos = queryCategory(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                MediaStoragePermissions.canReadVideos(appContext),
            ),
            audio = queryCategory(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                MediaStoragePermissions.canReadAudio(appContext),
            ),
            visualAccessLimited = partialVisualPermission,
        )
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    private fun queryCategory(uri: Uri, hasPermission: Boolean): MediaCategoryUsage {
        if (!hasPermission) return MediaCategoryUsage()
        return try {
            var itemCount = 0
            var sizeBytes = 0L
            appContext.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                val sizeColumn = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                while (cursor.moveToNext()) {
                    itemCount++
                    if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) {
                        val itemSize = cursor.getLong(sizeColumn).coerceAtLeast(0L)
                        sizeBytes = if (Long.MAX_VALUE - sizeBytes < itemSize) {
                            Long.MAX_VALUE
                        } else {
                            sizeBytes + itemSize
                        }
                    }
                }
            }
            MediaCategoryUsage(hasAccess = true, itemCount = itemCount, sizeBytes = sizeBytes)
        } catch (_: SecurityException) {
            MediaCategoryUsage()
        } catch (_: IllegalArgumentException) {
            MediaCategoryUsage()
        }
    }
}
