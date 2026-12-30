package com.yaash.offvox.engine

import org.json.JSONArray
import org.json.JSONObject

/**
 * Parses JSON event arrays returned by `tinyasr_session_push` and `tinyasr_session_finish`.
 */
object TinyAsrEventParser {
    fun parse(jsonRaw: String?): List<SpeechEvent> {
        if (jsonRaw.isNullOrBlank()) return emptyList()
        val array = try {
            JSONArray(jsonRaw)
        } catch (_: Exception) {
            return emptyList()
        }

        val events = ArrayList<SpeechEvent>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            when (obj.optString("type")) {
                "commit" -> {
                    val words = parseWords(obj.optJSONArray("words"))
                    val text = joinWords(words)
                    if (text.isNotEmpty()) {
                        events.add(SpeechEvent.Commit(text, words))
                    }
                }
                "replace" -> {
                    val words = parseWords(obj.optJSONArray("words"))
                    val text = joinWords(words)
                    events.add(SpeechEvent.Replace(text, words))
                }
                "partial" -> {
                    val openWords = parseWords(obj.optJSONArray("open"))
                    val tailWords = parseWords(obj.optJSONArray("tail"))
                    val combined = joinWords(openWords + tailWords)
                    events.add(SpeechEvent.Partial(combined))
                }
                "eou" -> {
                    events.add(
                        SpeechEvent.EndOfUtterance(
                            atSeconds = obj.optDouble("at", 0.0),
                            probability = obj.optDouble("p", 0.0)
                        )
                    )
                }
            }
        }
        return events
    }

    private fun parseWords(arr: JSONArray?): List<TimedWord> {
        if (arr == null || arr.length() == 0) return emptyList()
        val list = ArrayList<TimedWord>(arr.length())
        for (i in 0 until arr.length()) {
            val item: JSONObject = arr.optJSONObject(i) ?: continue
            val text = item.optString("text", "")
            if (text.isEmpty()) continue
            list.add(
                TimedWord(
                    text = text,
                    start = item.optDouble("start", 0.0),
                    end = item.optDouble("end", 0.0),
                    join = item.optBoolean("join", false)
                )
            )
        }
        return list
    }

    internal fun joinWords(words: List<TimedWord>): String {
        if (words.isEmpty()) return ""
        val sb = StringBuilder()
        for (word in words) {
            val t = word.text
            if (sb.isEmpty()) {
                sb.append(t)
            } else if (word.join || t == "\n" || t == "\n\n" || sb.endsWith("\n")) {
                sb.append(t)
            } else {
                sb.append(' ').append(t)
            }
        }
        return sb.toString()
    }
}
