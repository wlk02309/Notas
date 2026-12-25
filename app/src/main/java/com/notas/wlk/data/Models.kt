package com.notas.wlk.data

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.notas.wlk.R
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Serializable
enum class NoteType {
    TEXT,
    CHECKLIST
}

@Serializable
enum class NoteColor(@StringRes val labelRes: Int) {
    DEFAULT(R.string.color_default),
    CORAL(R.string.color_coral),
    PEACH(R.string.color_peach),
    SAND(R.string.color_sand),
    MINT(R.string.color_mint),
    SAGE(R.string.color_sage),
    FOG(R.string.color_fog),
    STORM(R.string.color_storm),
    DUSK(R.string.color_dusk),
    BLOSSOM(R.string.color_blossom),
    CLAY(R.string.color_clay),
    CHALK(R.string.color_chalk)
}

@Immutable
@Serializable
data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val checked: Boolean = false
)

@Immutable
@Serializable
data class Note(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String = "",
    val type: NoteType = NoteType.TEXT,
    val checklist: List<ChecklistItem> = emptyList(),
    val color: NoteColor = NoteColor.DEFAULT,
    val labels: List<String> = emptyList(),
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAt: String? = null,
    val createdAt: String = DateUtils.nowIso(),
    val updatedAt: String = DateUtils.nowIso()
) {
    fun isEffectivelyEmpty(): Boolean {
        val hasTitle = title.isNotBlank()
        val hasContent = content.isNotBlank()
        val hasItems = checklist.any { it.text.isNotBlank() }
        return !hasTitle && !hasContent && !hasItems
    }

    fun toShareBody(): String = when (type) {
        NoteType.CHECKLIST -> checklist
            .filter { it.text.isNotBlank() }
            .joinToString("\n") { item ->
                val prefix = if (item.checked) "[x] " else "[ ] "
                prefix + item.text.trim()
            }
        NoteType.TEXT -> content.trim()
    }

    fun toPlainText(): String = buildString {
        if (title.isNotBlank()) {
            append(title.trim())
            append("\n")
        }
        if (type == NoteType.CHECKLIST && checklist.isNotEmpty()) {
            if (isNotEmpty()) append("\n")
            checklist.forEach { item ->
                if (item.text.isNotBlank()) {
                    append(if (item.checked) "[x] " else "[ ] ")
                    append(item.text.trim())
                    append("\n")
                }
            }
        } else if (content.isNotBlank()) {
            if (isNotEmpty()) append("\n")
            append(content.trim())
        }
    }.trim()

    fun matchesQueryNormalized(normalizedQuery: String): Boolean {
        if (normalizedQuery.isEmpty()) return true
        return title.contains(normalizedQuery, ignoreCase = true) ||
            content.contains(normalizedQuery, ignoreCase = true) ||
            checklist.any { it.text.contains(normalizedQuery, ignoreCase = true) } ||
            labels.any { it.contains(normalizedQuery, ignoreCase = true) }
    }
}

@Immutable
@Serializable
data class NotesDatabase(
    val schemaVersion: Int = 1,
    val updatedAt: String = DateUtils.nowIso(),
    val labels: List<String> = emptyList(),
    val notes: List<Note> = emptyList()
)

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark)
}

enum class SortOrder(@StringRes val labelRes: Int) {
    CUSTOM(R.string.sort_custom),
    CREATED_AT(R.string.sort_created),
    UPDATED_AT(R.string.sort_updated)
}

enum class TypeFilter(@StringRes val labelRes: Int) {
    ALL(R.string.filter_all),
    TEXT(R.string.filter_text),
    CHECKLIST(R.string.filter_checklist)
}

sealed interface NavSection {
    data object Notes : NavSection
    data object Archive : NavSection
    data object Trash : NavSection
    data class Label(val name: String) : NavSection
}

object UrlUtils {
    private val urlRegex = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""", RegexOption.IGNORE_CASE)

    fun extractUrls(text: String, maxCount: Int = 3): List<String> {
        if (!text.contains("http", ignoreCase = true)) return emptyList()
        return urlRegex.findAll(text)
            .map { it.value.trimEnd('.', ',', ';', ':', ')', ']', '!', '?') }
            .filter { it.length > 10 }
            .distinct()
            .take(maxCount)
            .toList()
    }

    fun displayHost(url: String): String {
        return runCatching {
            val host = android.net.Uri.parse(url).host.orEmpty()
            host.removePrefix("www.").ifBlank { url }
        }.getOrDefault(url)
    }
}

object DateUtils {
    private val isoFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
    }

    private val epochCache = ConcurrentHashMap<String, Long>()

    fun nowIso(): String = isoFormat.get()!!.format(Date())

    fun parseIsoMillis(iso: String): Long {
        epochCache[iso]?.let { return it }
        val parsed = try {
            isoFormat.get()!!.parse(iso)?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
        if (epochCache.size > 512) epochCache.clear()
        epochCache[iso] = parsed
        return parsed
    }

    fun isJustNow(iso: String): Boolean {
        val millis = parseIsoMillis(iso)
        if (millis == 0L) return false
        val diffMs = System.currentTimeMillis() - millis
        return diffMs in 0..59_999L
    }

    fun formatDisplay(iso: String, context: Context? = null): String {
        val millis = parseIsoMillis(iso)
        if (millis == 0L) return iso
        val nowMillis = System.currentTimeMillis()
        val diffMs = nowMillis - millis
        if (diffMs in 0..59_999L) {
            return context?.getString(R.string.date_now) ?: "Now"
        }

        val locale = Locale.getDefault()
        val calDate = Calendar.getInstance().apply { timeInMillis = millis }
        val calNow = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val sameYear = calDate.get(Calendar.YEAR) == calNow.get(Calendar.YEAR)
        val pattern = if (sameYear) "d MMM, HH:mm" else "d MMM yyyy"
        val formatter = SimpleDateFormat(pattern, locale).apply {
            timeZone = TimeZone.getDefault()
        }
        return formatter.format(Date(millis))
    }
}
