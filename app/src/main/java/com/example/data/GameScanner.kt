package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import com.example.model.ControlMode
import com.example.model.GameEntry
import com.example.model.InstalledAppCandidate

class GameScanner(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    private val iconCache = object : LruCache<String, Bitmap>(48) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

    private val knownNativeGamepadPackages = setOf(
        "com.mojang.minecraftpe",
        "com.mojang.minecrafttrialpe",
        "com.roblox.client",
        "org.ppsspp.ppsspp",
        "org.ppsspp.ppssppgold",
        "com.retroarch",
        "com.retroarch.aarch64",
        "org.dolphinemu.dolphinemu",
        "com.github.stenzek.duckstation",
        "xyz.aethersx2.android",
        "org.citra.citra_emu",
        "com.playdigious.deadcells.mobile",
        "com.chucklefish.stardewvalley",
        "com.and.games505.TerrariaPaid",
        "com.gameloft.android.ANMP.GloftA9HM",
        "com.gameloft.android.ANMP.GloftA8HM",
        "com.vectorunit.purple.googleplay",
        "com.aquiris.horizonchase",
        "com.rockstargames.gtasa",
        "com.rockstargames.gtavc",
        "com.miHoYo.GenshinImpact"
    )

    private val knownTouchOnlyGameHints = listOf(
        "com.dts.freefire",
        "com.tencent.ig",
        "com.pubg.",
        "com.activision.callofduty",
        "com.mobile.legends",
        "com.riotgames.league.wildrift",
        "com.supercell."
    )

    private val knownGamePackageHints = listOf(
        "minecraft", "roblox", "freefire", "pubg", "ppsspp", "retroarch",
        "dolphinemu", "duckstation", "aethersx2", "citra", "gameloft",
        "supercell", "genshin", "callofduty", "asphalt", "deadcells",
        "stardew", "terraria", "emulator", "yuzu", "melonds", "drastic",
        "snes9x", "epsxe", "mupen64", "scummvm", "pojav", "brawlstars",
        "wildrift", "mobile.legends", "standoff", "fortnite", "horizonchase",
        "gtasa", "gtavc"
    )

    fun scanInstalledGames(): List<GameEntry> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = queryLauncherActivities(launcherIntent)
        val selfPkg = context.packageName
        val results = mutableListOf<GameEntry>()
        val seen = HashSet<String>()

        for (ri in resolveInfos) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == selfPkg || !seen.add(pkg)) continue

            val appInfo = ri.activityInfo.applicationInfo ?: continue
            val isCatGame = isAppMarkedAsGame(appInfo)
            val isKnownHint = isKnownGamePackage(pkg)
            if (!isCatGame && !isKnownHint) continue

            val pkgInfo = getPackageInfoSafe(pkg)
            val label = ri.loadLabel(packageManager)?.toString()?.takeIf { it.isNotBlank() }
                ?: appInfo.loadLabel(packageManager)?.toString()
                ?: pkg
            val nativeSupport = detectNativeGamepadSupport(pkg)
            val canLaunch = packageManager.getLaunchIntentForPackage(pkg) != null

            results.add(
                GameEntry(
                    packageName = pkg,
                    displayName = label,
                    versionName = pkgInfo?.versionName ?: "1.0",
                    isCategoryGame = isCatGame,
                    isManuallyAdded = false,
                    supportsNativeController = nativeSupport,
                    preferredMode = if (nativeSupport) ControlMode.NATIVE_CONTROLLER else ControlMode.TOUCH_MAPPING,
                    canLaunch = canLaunch,
                    targetSdkVersion = appInfo.targetSdkVersion
                )
            )
        }
        return results.sortedBy { it.displayName.lowercase() }
    }

    fun getAllLaunchableApps(): List<InstalledAppCandidate> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = queryLauncherActivities(launcherIntent)
        val selfPkg = context.packageName
        val seen = HashSet<String>()

        return resolveInfos.mapNotNull { ri ->
            val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == selfPkg || !seen.add(pkg)) return@mapNotNull null
            val appInfo = ri.activityInfo.applicationInfo ?: return@mapNotNull null
            val pkgInfo = getPackageInfoSafe(pkg)
            val label = ri.loadLabel(packageManager)?.toString()?.takeIf { it.isNotBlank() }
                ?: appInfo.loadLabel(packageManager)?.toString()
                ?: pkg

            InstalledAppCandidate(
                packageName = pkg,
                displayName = label,
                versionName = pkgInfo?.versionName ?: "1.0",
                isCategoryGame = isAppMarkedAsGame(appInfo),
                supportsNativeHint = detectNativeGamepadSupport(pkg)
            )
        }.sortedBy { it.displayName.lowercase() }
    }

    fun inspectPackage(packageName: String, customLabel: String? = null): GameEntry? {
        return try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, 0)
            }
            val pkgInfo = getPackageInfoSafe(packageName)
            val label = customLabel?.takeIf { it.isNotBlank() }
                ?: appInfo.loadLabel(packageManager)?.toString()?.takeIf { it.isNotBlank() }
                ?: packageName
            val nativeSupport = detectNativeGamepadSupport(packageName)
            val canLaunch = packageManager.getLaunchIntentForPackage(packageName) != null

            GameEntry(
                packageName = packageName,
                displayName = label,
                versionName = pkgInfo?.versionName ?: "1.0",
                isCategoryGame = isAppMarkedAsGame(appInfo),
                isManuallyAdded = true,
                supportsNativeController = nativeSupport,
                preferredMode = if (nativeSupport) ControlMode.NATIVE_CONTROLLER else ControlMode.TOUCH_MAPPING,
                canLaunch = canLaunch,
                targetSdkVersion = appInfo.targetSdkVersion
            )
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    fun isPackageInstalled(packageName: String): Boolean {
        return getPackageInfoSafe(packageName) != null
    }

    fun getLaunchIntent(packageName: String): Intent? {
        return packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun loadAppIconBitmap(packageName: String): Bitmap? {
        iconCache.get(packageName)?.let { return it }
        return try {
            val drawable = packageManager.getApplicationIcon(packageName)
            val bmp = drawableToBitmap(drawable, 128)
            iconCache.put(packageName, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun detectNativeGamepadSupport(packageName: String): Boolean {
        val lower = packageName.lowercase()
        if (knownNativeGamepadPackages.any { lower == it.lowercase() }) return true
        if (knownTouchOnlyGameHints.any { lower.startsWith(it.lowercase()) }) return false
        return lower.contains("minecraft") ||
            lower.contains("roblox") ||
            lower.contains("ppsspp") ||
            lower.contains("retroarch") ||
            lower.contains("dolphinemu") ||
            lower.contains("duckstation") ||
            lower.contains("aethersx2") ||
            lower.contains("citra")
    }

    private fun isAppMarkedAsGame(appInfo: ApplicationInfo): Boolean {
        val flagGame = @Suppress("DEPRECATION") (appInfo.flags and ApplicationInfo.FLAG_IS_GAME != 0)
        val catGame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appInfo.category == ApplicationInfo.CATEGORY_GAME
        } else {
            false
        }
        return flagGame || catGame
    }

    private fun isKnownGamePackage(pkg: String): Boolean {
        val lower = pkg.lowercase()
        return knownGamePackageHints.any { lower.contains(it) }
    }

    private fun queryLauncherActivities(intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        }

    private fun getPackageInfoSafe(packageName: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    private fun drawableToBitmap(drawable: Drawable, targetSizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, targetSizePx, targetSizePx, true)
        }
        val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
