package com.example.engine

import com.example.model.SubtitleCue
import com.example.model.SubtitleTrack
import java.util.Locale
import java.util.UUID

/**
 * Real SRT subtitle parser & exporter compatible with YouTube, Premiere Pro, After Effects, and DaVinci Resolve.
 */
object SubtitleAndSrtEngine {

    private val TIMECODE_REGEX = Regex(
        """(\d{2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2})[,.](\d{3})"""
    )

    fun parseSrt(rawSrt: String, projectId: String, name: String = "Imported Subtitles"): SubtitleTrack {
        val normalized = rawSrt.replace("\r\n", "\n").replace("\r", "\n").trim()
        val blocks = normalized.split(Regex("\n{2,}"))
        val cues = mutableListOf<SubtitleCue>()
        var idx = 1

        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size < 2) continue
            val tcLineIdx = lines.indexOfFirst { TIMECODE_REGEX.containsMatchIn(it) }
            if (tcLineIdx < 0) continue
            val match = TIMECODE_REGEX.find(lines[tcLineIdx]) ?: continue
            val startMs = toMs(
                match.groupValues[1].toLong(),
                match.groupValues[2].toLong(),
                match.groupValues[3].toLong(),
                match.groupValues[4].toLong()
            )
            val endMs = toMs(
                match.groupValues[5].toLong(),
                match.groupValues[6].toLong(),
                match.groupValues[7].toLong(),
                match.groupValues[8].toLong()
            )
            val text = lines.drop(tcLineIdx + 1).joinToString(" ").trim()
            if (text.isNotEmpty()) {
                cues.add(
                    SubtitleCue(
                        id = UUID.randomUUID().toString(),
                        index = idx++,
                        startMs = startMs,
                        endMs = maxOf(startMs + 300L, endMs),
                        text = text
                    )
                )
            }
        }
        return SubtitleTrack(
            projectId = projectId,
            name = name,
            cues = cues
        )
    }

    fun exportSrt(track: SubtitleTrack, useTranslated: Boolean = false): String {
        val sb = StringBuilder()
        track.cues.sortedBy { it.startMs }.forEachIndexed { idx, cue ->
            val body = if (useTranslated && !cue.translatedText.isNullOrBlank()) {
                cue.translatedText
            } else cue.text
            sb.append(idx + 1).append('\n')
            sb.append(formatSrtTime(cue.startMs)).append(" --> ").append(formatSrtTime(cue.endMs)).append('\n')
            sb.append(body.trim()).append("\n\n")
        }
        return sb.toString()
    }

    fun formatSrtTime(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val mins = (safe % 3_600_000L) / 60_000L
        val secs = (safe % 60_000L) / 1000L
        val millis = safe % 1000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, mins, secs, millis)
    }

    private fun toMs(h: Long, m: Long, s: Long, ms: Long): Long =
        ((h * 60L + m) * 60L + s) * 1000L + ms
}
