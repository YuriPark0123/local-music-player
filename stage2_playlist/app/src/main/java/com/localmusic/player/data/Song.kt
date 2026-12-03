package com.localmusic.player.data

import android.net.Uri
import java.text.Collator
import java.util.Locale

data class Song(
    val id: Long,
    /** 확장자를 뺀 파일 이름 */
    val title: String,
    val fileName: String,
    /** 소문자 확장자 (mp3, m4a …) */
    val ext: String,
    /** 예: /Music/Demos */
    val folder: String,
    val sizeBytes: Long,
    val dateModifiedSec: Long,
    val durationMs: Long,
    val mimeType: String,
    val uri: Uri,
)

enum class SortKey(val label: String, val desc: String, val ascHint: String, val descHint: String) {
    NAME("이름", "파일 이름 기준", "A → Z, 가 → 하", "Z → A, 하 → 가"),
    DATE("수정한 날짜", "파일이 저장·수정된 시간", "오래된 것부터", "최신 것부터"),
    SIZE("파일 크기", "용량", "작은 것부터", "큰 것부터"),
    DURATION("재생 시간", "곡 길이", "짧은 것부터", "긴 것부터");

    companion object {
        fun from(name: String?): SortKey = entries.firstOrNull { it.name == name } ?: NAME
    }
}

fun sortSongs(list: List<Song>, key: SortKey, ascending: Boolean): List<Song> {
    val collator = Collator.getInstance(Locale.KOREAN)
    val byName = Comparator<Song> { a, b -> collator.compare(a.title, b.title) }
    val cmp: Comparator<Song> = when (key) {
        SortKey.NAME -> byName
        SortKey.DATE -> compareBy<Song> { it.dateModifiedSec }.then(byName)
        SortKey.SIZE -> compareBy<Song> { it.sizeBytes }.then(byName)
        SortKey.DURATION -> compareBy<Song> { it.durationMs }.then(byName)
    }
    return list.sortedWith(if (ascending) cmp else cmp.reversed())
}
