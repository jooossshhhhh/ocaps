package io.github.owner.ocaps.ui.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Metadata and downscaled icon for an installed launchable app displayed in the rules screen.
 */
data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

/**
 * Loads launchable apps via `<queries>` without requesting `QUERY_ALL_PACKAGES`.
 */
@Singleton
class InstalledAppsRepository
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        suspend fun loadLaunchableApps(): List<InstalledAppInfo> =
            withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val activities = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                val ownPackage = context.packageName

                activities
                    .asSequence()
                    .mapNotNull { info -> info.activityInfo?.applicationInfo }
                    .filter { it.packageName != ownPackage }
                    .distinctBy { it.packageName }
                    .map { appInfo ->
                        val label =
                            runCatching { pm.getApplicationLabel(appInfo).toString() }
                                .getOrDefault(appInfo.packageName)
                        val icon =
                            runCatching {
                                val drawable = pm.getApplicationIcon(appInfo)
                                drawableToImageBitmap(drawable)
                            }.getOrNull()
                        InstalledAppInfo(
                            packageName = appInfo.packageName,
                            label = label,
                            icon = icon,
                        )
                    }.sortedBy { it.label.lowercase() }
                    .toList()
            }

        private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap? =
            runCatching {
                val sizePx = ICON_SIZE_PX
                val bitmap = createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(canvas)
                bitmap.asImageBitmap()
            }.getOrNull()

        private companion object {
            const val ICON_SIZE_PX = 72
        }
    }
