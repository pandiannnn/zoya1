package com.example.data.repository

import com.example.domain.model.AiPersonality
import com.example.domain.model.AiReply
import com.example.domain.model.AppLanguage
import kotlinx.coroutines.delay

/**
 * Single AI boundary for ZOYA.
 * Because Firebase setup was declined, this interface is backed by [PlaceholderAiRepository]
 * returning clearly labeled sample responses. No API key or direct REST client is used.
 */
interface AiRepository {
    suspend fun generateReply(
        prompt: String,
        language: AppLanguage,
        personality: AiPersonality,
        contextMessages: List<Pair<String, String>>,
    ): AiReply

    fun detectDeviceAction(prompt: String): String?
}

class PlaceholderAiRepository : AiRepository {

    override suspend fun generateReply(
        prompt: String,
        language: AppLanguage,
        personality: AiPersonality,
        contextMessages: List<Pair<String, String>>,
    ): AiReply {
        delay(420L)
        val clean = prompt.trim()
        val action = detectDeviceAction(clean)
        val prefix = "[Sample AI Response — Firebase Required for Live Gemini]"

        val toneTag = when (personality) {
            AiPersonality.FRIENDLY -> "Happy to help!"
            AiPersonality.FUNNY -> "Beep boop, jokes aside!"
            AiPersonality.PROFESSIONAL -> "Summary response:"
            AiPersonality.CASUAL -> "Sure thing!"
            AiPersonality.MOTIVATIONAL -> "You've got this!"
            AiPersonality.CALM -> "Let's take this calmly."
            AiPersonality.SIMPLE -> "Quick answer:"
        }

        val actionNote = if (action != null) {
            "\n\nSuggested device action detected: $action (tap the action chip below to run it on Android)."
        } else {
            ""
        }

        val contextHint = if (contextMessages.isNotEmpty()) {
            " (Following up on ${contextMessages.size} recent message${if (contextMessages.size == 1) "" else "s"} in this session.)"
        } else {
            ""
        }

        val body = when (language) {
            AppLanguage.TAMIL -> "$toneTag நீங்கள் கேட்டது: \"$clean\".$contextHint இது மாதிரி (preview) பதில் மட்டுமே. நேரடி Gemini AI பதில்களைப் பெற Firebase AI Logic-ஐ இயக்கவும்.$actionNote"
            AppLanguage.TANGLISH -> "$toneTag Neenga kettadhu: \"$clean\".$contextHint Idhu preview sample response dhaan. Live Gemini AI replies ku Firebase AI Logic enable pannunga.$actionNote"
            AppLanguage.MALAYALAM -> "$toneTag നിങ്ങൾ ചോദിച്ചത്: \"$clean\".$contextHint ഇത് ഒരു സാമ്പിൾ (preview) മറുപടിയാണ്. തത്സമയ Gemini AI-നായി Firebase AI Logic പ്രവർത്തനക്ഷമമാക്കുക.$actionNote"
            AppLanguage.HINDI -> "$toneTag आपने पूछा: \"$clean\".$contextHint यह एक सैंपल (preview) उत्तर है। लाइव Gemini AI उत्तरों के लिए कृपया Firebase AI Logic सक्षम करें।$actionNote"
            AppLanguage.ENGLISH -> "$toneTag You asked: \"$clean\".$contextHint This is a preview placeholder reply formatted in your ${personality.displayName} style. Enable Firebase AI Logic in AI Studio to connect live Gemini intelligence.$actionNote"
        }

        return AiReply(
            text = "$prefix\n$body",
            isPlaceholder = true,
            suggestedAction = action,
        )
    }

    override fun detectDeviceAction(prompt: String): String? {
        val lower = prompt.lowercase()
        return when {
            "youtube" in lower -> "OPEN_YOUTUBE"
            "wi-fi" in lower || "wifi" in lower -> "OPEN_WIFI"
            "bluetooth" in lower -> "OPEN_BLUETOOTH"
            "display" in lower || "brightness" in lower -> "OPEN_DISPLAY"
            "sound" in lower || "volume" in lower -> "OPEN_SOUND"
            "battery" in lower || "charge" in lower -> "CHECK_BATTERY"
            "alarm" in lower -> "SET_ALARM"
            "reminder" in lower || "remind me" in lower -> "CREATE_REMINDER"
            "browser" in lower || "chrome" in lower || "google" in lower -> "OPEN_BROWSER"
            "settings" in lower -> "OPEN_SETTINGS"
            "device info" in lower || "phone info" in lower || "android version" in lower -> "DEVICE_INFO"
            else -> null
        }
    }
}
