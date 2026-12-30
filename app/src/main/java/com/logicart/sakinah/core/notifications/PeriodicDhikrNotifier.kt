package com.logicart.sakinah.core.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.athkar.AthkarLoader
import com.logicart.sakinah.core.data.db.CustomDhikrDao
import com.logicart.sakinah.core.data.prefs.PeriodicDhikrActiveItem
import com.logicart.sakinah.core.data.prefs.PeriodicDhikrSettings
import com.logicart.sakinah.core.data.prefs.PeriodicDhikrStyle
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.prayer.PrayerDisplayFormatter
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

data class PeriodicDhikrPoolEntry(
    val id: String,
    val categoryId: String,
    val categoryLabelAr: String,
    val categoryLabelEn: String,
    val arabic: String,
    val reference: String,
    val targetCount: Int
)

@Singleton
class PeriodicDhikrNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val customDhikrDao: CustomDhikrDao
) {
    suspend fun sendNextNotification(isImmediateTest: Boolean = false) {
        if (!hasNotificationPermission()) {
            Timber.d("POST_NOTIFICATIONS denied; skipping Periodic Dhikr notification")
            return
        }

        val settings = settingsRepository.getPeriodicDhikrSettings()
        val pool = loadPool(settings.categories)
        if (pool.isEmpty()) return

        val index = settingsRepository.nextPeriodicDhikrIndex(pool.size)
        val chosen = pool[index]
        val languagePref = settingsRepository.language.first()
        val localizedContext = PrayerDisplayFormatter.resolveLocalizedContext(context, languagePref)
        val isArabic = PrayerDisplayFormatter.isArabicLocale(localizedContext)
        val categoryLabel = if (isArabic) chosen.categoryLabelAr else chosen.categoryLabelEn

        val activeItem = PeriodicDhikrActiveItem(
            id = chosen.id,
            arabic = chosen.arabic,
            reference = chosen.reference,
            categoryLabel = categoryLabel,
            currentCount = 0,
            targetCount = chosen.targetCount.coerceAtLeast(1)
        )
        settingsRepository.savePeriodicDhikrActiveItem(activeItem)
        postNotification(
            localizedContext = localizedContext,
            settings = settings,
            activeItem = activeItem,
            silentUpdate = false
        )
        if (isImmediateTest) {
            Timber.d("Posted immediate test Periodic Dhikr notification (%s)", chosen.id)
        }
    }

    suspend fun handleIncrementAndUpdate() {
        if (!hasNotificationPermission()) return
        val settings = settingsRepository.getPeriodicDhikrSettings()
        val updated = settingsRepository.incrementPeriodicDhikrActiveCount()
        if (updated.arabic.isBlank()) return
        val languagePref = settingsRepository.language.first()
        val localizedContext = PrayerDisplayFormatter.resolveLocalizedContext(context, languagePref)
        postNotification(
            localizedContext = localizedContext,
            settings = settings,
            activeItem = updated,
            silentUpdate = true
        )
    }

    fun dismissNotification() {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
    }

    private suspend fun loadPool(selectedCategories: Set<String>): List<PeriodicDhikrPoolEntry> {
        val result = mutableListOf<PeriodicDhikrPoolEntry>()
        val categories = runCatching { AthkarLoader.loadCategories(context) }.getOrDefault(emptyList())
        val catById = categories.associateBy { it.id }

        if ("custom" in selectedCategories) {
            val customItems = runCatching { customDhikrDao.getAll() }.getOrDefault(emptyList())
            customItems.forEach { custom ->
                if (custom.arabicText.isNotBlank()) {
                    result += PeriodicDhikrPoolEntry(
                        id = "custom_${custom.id}",
                        categoryId = "custom",
                        categoryLabelAr = "أذكاري الخاصة",
                        categoryLabelEn = "My Custom Adhkar",
                        arabic = custom.arabicText,
                        reference = custom.note,
                        targetCount = custom.targetCount.coerceAtLeast(1)
                    )
                }
            }
        }

        if ("salawat" in selectedCategories) {
            result += SALAWAT_ENTRIES
        }

        selectedCategories.forEach { catId ->
            if (catId == "custom" || catId == "salawat") return@forEach
            val cat = catById[catId] ?: return@forEach
            val file = runCatching { AthkarLoader.loadCategory(context, cat) }.getOrNull() ?: return@forEach
            file.items.forEach { item ->
                if (item.arabic.isNotBlank()) {
                    result += PeriodicDhikrPoolEntry(
                        id = "${cat.id}:${item.id}",
                        categoryId = cat.id,
                        categoryLabelAr = cat.title_ar,
                        categoryLabelEn = cat.title_en,
                        arabic = item.arabic,
                        reference = item.reference,
                        targetCount = item.count.coerceAtLeast(1)
                    )
                }
            }
        }

        if (result.isEmpty()) {
            // Safe fallback if user only checked empty "custom" category
            result += SALAWAT_ENTRIES
            val fallbackCat = catById["general_tasbih"]
            if (fallbackCat != null) {
                runCatching { AthkarLoader.loadCategory(context, fallbackCat) }.getOrNull()?.items?.forEach { item ->
                    result += PeriodicDhikrPoolEntry(
                        id = "${fallbackCat.id}:${item.id}",
                        categoryId = fallbackCat.id,
                        categoryLabelAr = fallbackCat.title_ar,
                        categoryLabelEn = fallbackCat.title_en,
                        arabic = item.arabic,
                        reference = item.reference,
                        targetCount = item.count.coerceAtLeast(1)
                    )
                }
            }
        }
        return result
    }

    private suspend fun postNotification(
        localizedContext: Context,
        settings: PeriodicDhikrSettings,
        activeItem: PeriodicDhikrActiveItem,
        silentUpdate: Boolean
    ) {
        val themeMode = settingsRepository.getThemeMode()
        val accentColor = PrayerColors.argbForDailyDhikr()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(
            context = context,
            cacheKey = "periodic_dhikr",
            accentArgb = accentColor
        )

        val openPending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val nextPending = buildActionPendingIntent(PeriodicDhikrReceiver.ACTION_NEXT, REQ_NEXT)
        val snoozePending = buildActionPendingIntent(PeriodicDhikrReceiver.ACTION_SNOOZE, REQ_SNOOZE)
        val incrementPending = buildActionPendingIntent(PeriodicDhikrReceiver.ACTION_INCREMENT, REQ_INCREMENT)

        val title = activeItem.categoryLabel.ifBlank {
            localizedContext.getString(R.string.periodic_dhikr_notif_title)
        }
        val counterText = if (settings.countEnabled) {
            "${activeItem.currentCount}/${activeItem.targetCount}"
        } else {
            ""
        }

        val builder = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_PERIODIC_DHIKR)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setContentTitle(if (counterText.isNotEmpty()) "$title · $counterText" else title)
            .setContentText(activeItem.arabic)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setOnlyAlertOnce(silentUpdate)
            .setSilent(silentUpdate)
            .setContentIntent(openPending)

        when (settings.style) {
            PeriodicDhikrStyle.TEXT_ONLY -> {
                val bigText = buildString {
                    append(activeItem.arabic)
                    if (activeItem.reference.isNotBlank()) {
                        append("\n")
                        append(activeItem.reference)
                    }
                }
                builder.setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
                builder.addAction(0, localizedContext.getString(R.string.periodic_dhikr_action_next), nextPending)
                builder.addAction(0, localizedContext.getString(R.string.periodic_dhikr_action_snooze), snoozePending)
                if (settings.countEnabled) {
                    builder.addAction(0, "+1 ($counterText)", incrementPending)
                }
            }

            PeriodicDhikrStyle.CARD -> {
                val palette = OngoingPrayersNotifier.resolvePalette(localizedContext, themeMode)
                val collapsed = buildCardViews(
                    localizedContext = localizedContext,
                    palette = palette,
                    categoryTitle = title,
                    arabicText = activeItem.arabic,
                    reference = activeItem.reference,
                    counterText = counterText
                )
                builder.setCustomContentView(collapsed)
                builder.setStyle(NotificationCompat.DecoratedCustomViewStyle())
                builder.addAction(0, localizedContext.getString(R.string.periodic_dhikr_action_next), nextPending)
                builder.addAction(0, localizedContext.getString(R.string.periodic_dhikr_action_snooze), snoozePending)
                if (settings.countEnabled) {
                    builder.addAction(0, "+1 ($counterText)", incrementPending)
                }
            }

            PeriodicDhikrStyle.FULL_NOTIF -> {
                val palette = OngoingPrayersNotifier.resolvePalette(localizedContext, themeMode)
                val collapsed = buildCardViews(
                    localizedContext = localizedContext,
                    palette = palette,
                    categoryTitle = title,
                    arabicText = activeItem.arabic,
                    reference = activeItem.reference,
                    counterText = counterText
                )
                val expanded = buildFullViews(
                    localizedContext = localizedContext,
                    palette = palette,
                    themeMode = themeMode,
                    categoryTitle = title,
                    arabicText = activeItem.arabic,
                    reference = activeItem.reference,
                    counterText = counterText,
                    countEnabled = settings.countEnabled,
                    nextPending = nextPending,
                    snoozePending = snoozePending,
                    incrementPending = incrementPending
                )
                builder.setCustomContentView(collapsed)
                builder.setCustomBigContentView(expanded)
                builder.setStyle(NotificationCompat.DecoratedCustomViewStyle())
            }
        }

        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, builder.build())
        } catch (err: SecurityException) {
            Timber.w(err, "SecurityException posting Periodic Dhikr notification")
        }
    }

    private fun buildCardViews(
        localizedContext: Context,
        palette: OngoingNotificationPalette,
        categoryTitle: String,
        arabicText: String,
        reference: String,
        counterText: String
    ): RemoteViews {
        val views = RemoteViews(localizedContext.packageName, R.layout.notif_periodic_dhikr_card)
        views.setInt(R.id.periodic_dhikr_root, "setBackgroundResource", palette.bgRes)
        views.setInt(R.id.periodic_dhikr_icon, "setColorFilter", palette.accentColor)
        views.setInt(R.id.periodic_dhikr_ornament, "setColorFilter", palette.ornamentColor)
        views.setTextViewText(R.id.periodic_dhikr_category, categoryTitle)
        views.setTextColor(R.id.periodic_dhikr_category, palette.heroNameColor)
        views.setTextViewText(R.id.periodic_dhikr_body, arabicText)
        views.setTextColor(R.id.periodic_dhikr_body, palette.primaryText)

        if (counterText.isNotEmpty()) {
            views.setViewVisibility(R.id.periodic_dhikr_count_badge, View.VISIBLE)
            views.setTextViewText(R.id.periodic_dhikr_count_badge, counterText)
            views.setTextColor(R.id.periodic_dhikr_count_badge, palette.accentColor)
        } else {
            views.setViewVisibility(R.id.periodic_dhikr_count_badge, View.GONE)
        }

        if (reference.isNotBlank()) {
            views.setViewVisibility(R.id.periodic_dhikr_reference, View.VISIBLE)
            views.setTextViewText(R.id.periodic_dhikr_reference, reference)
            views.setTextColor(R.id.periodic_dhikr_reference, palette.mutedText)
        } else {
            views.setViewVisibility(R.id.periodic_dhikr_reference, View.GONE)
        }
        return views
    }

    private fun buildFullViews(
        localizedContext: Context,
        palette: OngoingNotificationPalette,
        themeMode: ThemeMode,
        categoryTitle: String,
        arabicText: String,
        reference: String,
        counterText: String,
        countEnabled: Boolean,
        nextPending: PendingIntent,
        snoozePending: PendingIntent,
        incrementPending: PendingIntent
    ): RemoteViews {
        val views = RemoteViews(localizedContext.packageName, R.layout.notif_periodic_dhikr_full)
        views.setInt(R.id.periodic_dhikr_full_root, "setBackgroundResource", palette.bgRes)
        views.setInt(R.id.periodic_dhikr_full_icon, "setColorFilter", palette.accentColor)
        views.setInt(R.id.periodic_dhikr_full_ornament, "setColorFilter", palette.ornamentColor)
        views.setInt(R.id.periodic_dhikr_full_divider, "setColorFilter", palette.ornamentColor)

        views.setTextViewText(R.id.periodic_dhikr_full_category, categoryTitle)
        views.setTextColor(R.id.periodic_dhikr_full_category, palette.heroNameColor)
        views.setTextViewText(R.id.periodic_dhikr_full_body, arabicText)
        views.setTextColor(R.id.periodic_dhikr_full_body, palette.primaryText)

        if (counterText.isNotEmpty()) {
            views.setViewVisibility(R.id.periodic_dhikr_full_counter_text, View.VISIBLE)
            views.setTextViewText(R.id.periodic_dhikr_full_counter_text, counterText)
            views.setTextColor(R.id.periodic_dhikr_full_counter_text, palette.accentColor)
        } else {
            views.setViewVisibility(R.id.periodic_dhikr_full_counter_text, View.GONE)
        }

        if (reference.isNotBlank()) {
            views.setViewVisibility(R.id.periodic_dhikr_full_reference, View.VISIBLE)
            views.setTextViewText(R.id.periodic_dhikr_full_reference, reference)
            views.setTextColor(R.id.periodic_dhikr_full_reference, palette.mutedText)
        } else {
            views.setViewVisibility(R.id.periodic_dhikr_full_reference, View.GONE)
        }

        views.setInt(R.id.periodic_dhikr_btn_snooze, "setBackgroundResource", palette.idleChipRes)
        views.setTextViewText(
            R.id.periodic_dhikr_btn_snooze,
            localizedContext.getString(R.string.periodic_dhikr_action_snooze)
        )
        views.setTextColor(R.id.periodic_dhikr_btn_snooze, palette.primaryText)
        views.setOnClickPendingIntent(R.id.periodic_dhikr_btn_snooze, snoozePending)

        views.setInt(R.id.periodic_dhikr_btn_next, "setBackgroundResource", palette.idleChipRes)
        views.setTextViewText(
            R.id.periodic_dhikr_btn_next,
            localizedContext.getString(R.string.periodic_dhikr_action_next)
        )
        views.setTextColor(R.id.periodic_dhikr_btn_next, palette.heroNameColor)
        views.setOnClickPendingIntent(R.id.periodic_dhikr_btn_next, nextPending)

        if (countEnabled) {
            views.setViewVisibility(R.id.periodic_dhikr_btn_increment, View.VISIBLE)
            views.setInt(R.id.periodic_dhikr_btn_increment, "setBackgroundResource", palette.activeChipRes)
            views.setTextColor(
                R.id.periodic_dhikr_btn_increment,
                if (themeMode == ThemeMode.ART) palette.primaryText else palette.accentColor
            )
            views.setOnClickPendingIntent(R.id.periodic_dhikr_btn_increment, incrementPending)
        } else {
            views.setViewVisibility(R.id.periodic_dhikr_btn_increment, View.GONE)
        }

        return views
    }

    private fun buildActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, PeriodicDhikrReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        const val NOTIFICATION_ID = 6650
        private const val REQ_NEXT = 6611
        private const val REQ_SNOOZE = 6612
        private const val REQ_INCREMENT = 6613

        val SALAWAT_ENTRIES = listOf(
            PeriodicDhikrPoolEntry(
                id = "salawat_1",
                categoryId = "salawat",
                categoryLabelAr = "الصلاة على النبي ﷺ",
                categoryLabelEn = "Salawat on the Prophet ﷺ",
                arabic = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا بَارَكْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ",
                reference = "صحيح البخاري (3370) ومسلم (406)",
                targetCount = 10
            ),
            PeriodicDhikrPoolEntry(
                id = "salawat_2",
                categoryId = "salawat",
                categoryLabelAr = "الصلاة على النبي ﷺ",
                categoryLabelEn = "Salawat on the Prophet ﷺ",
                arabic = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
                reference = "صحيح مسلم (408): من صلى عليّ واحدة صلى الله عليه عشراً",
                targetCount = 10
            )
        )
    }
}
