package com.shiny.music.db

/** One song's listening totals over all time. Times are epoch milliseconds (UTC); [totalMs] is play time. */
data class SongListeningStat(
    val songId: String,
    val title: String,
    val plays: Int,
    val totalMs: Long,
    val firstPlayed: Long,
    val lastPlayed: Long,
)

/** One song's listening on one calendar day ([day] is `yyyy-MM-dd`, in the phone's time zone). */
data class DayListeningStat(
    val day: String,
    val songId: String,
    val title: String,
    val plays: Int,
    val totalMs: Long,
)
