package xyz.ggorg.easyspot.shizuku

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import androidx.core.net.toUri
import xyz.ggorg.easyspot.R

object ShizukuUtils {
    /** The upstream Shizuku manager: recommended when no Shizuku API provider is installed. */
    const val PACKAGE_NAME = "moe.shizuku.privileged.api"

    /**
     * Every Shizuku manager app (upstream Shizuku and forks such as Shizako) registers a
     * receiver for this action so `rish` can ask it for the binder. Querying it finds any
     * installed Shizuku API provider without hard-coding package names.
     */
    const val ACTION_REQUEST_BINDER = "rikka.shizuku.intent.action.REQUEST_BINDER"

    private val PLAY_STORE_APP_URI: Uri = "market://details?id=${PACKAGE_NAME}".toUri()
    private val PLAY_STORE_APP_WEBURI: Uri =
        "https://play.google.com/store/apps/details?id=${PACKAGE_NAME}".toUri()

    /**
     * Package names of the installed and enabled apps that provide the Shizuku API.
     */
    fun getInstalledProviders(context: Context): List<String> {
        val packageManager = context.packageManager

        val upstream = listOf(PACKAGE_NAME).filter { isPackageEnabled(packageManager, it) }
        val byAction =
            queryBroadcastReceivers(packageManager, Intent(ACTION_REQUEST_BINDER))
                .mapNotNull { it.activityInfo?.packageName }

        return (upstream + byAction).distinct()
    }

    private fun isPackageEnabled(
        packageManager: PackageManager,
        packageName: String,
    ): Boolean =
        runCatching {
            packageManager.getApplicationInfo(packageName, 0).enabled
        }.getOrElse { false }

    private fun queryBroadcastReceivers(
        packageManager: PackageManager,
        intent: Intent,
    ): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryBroadcastReceivers(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryBroadcastReceivers(intent, 0)
        }

    fun openPlayStoreListing(context: Context) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .addCategory(Intent.CATEGORY_BROWSABLE)
                    .setData(PLAY_STORE_APP_URI),
            )
        } catch (_: ActivityNotFoundException) {
            val intent =
                Intent(Intent.ACTION_VIEW)
                    .addCategory(Intent.CATEGORY_BROWSABLE)
                    .setData(PLAY_STORE_APP_WEBURI)

            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            }
        }
    }

    /**
     * Opens the installed Shizuku API provider so the user can start its service, letting
     * them choose when several are installed, or the Play Store listing when none is.
     */
    fun startShizukuActivity(context: Context) {
        val launchIntents =
            getInstalledProviders(context).mapNotNull {
                context.packageManager.getLaunchIntentForPackage(it)
            }

        val intent =
            when (launchIntents.size) {
                0 -> {
                    openPlayStoreListing(context)
                    return
                }

                1 -> {
                    launchIntents.single()
                }

                else -> {
                    Intent
                        .createChooser(
                            launchIntents.first(),
                            context.getString(R.string.home_statuslist_shizuku_chooser),
                        ).putExtra(
                            Intent.EXTRA_INITIAL_INTENTS,
                            launchIntents.drop(1).toTypedArray(),
                        )
                }
            }

        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            openPlayStoreListing(context)
        }
    }
}
