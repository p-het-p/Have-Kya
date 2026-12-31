package com.example.data

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

class TimetableDataSource {
  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  suspend fun loadFromAssets(context: Context): TimetableCatalog = withContext(Dispatchers.IO) {
    val metaStream = context.assets.open("timetable/timetable_meta.json")
    val coreStream = context.assets.open("timetable/core_timetable.json")
    val minorStream = context.assets.open("timetable/minor_tracks.json")
    loadFromStreams(metaStream, coreStream, minorStream)
  }

  fun loadFromStreams(
    metaStream: InputStream,
    coreStream: InputStream,
    minorStream: InputStream
  ): TimetableCatalog {
    val metaAdapter = moshi.adapter(TimetableMetaJson::class.java)
    val coreAdapter = moshi.adapter(CoreTimetableJson::class.java)
    val minorAdapter = moshi.adapter(MinorTracksJson::class.java)

    val meta = metaStream.bufferedReader().use {
      requireNotNull(metaAdapter.fromJson(it.readText())) { "Invalid timetable_meta.json" }
    }
    val core = coreStream.bufferedReader().use {
      requireNotNull(coreAdapter.fromJson(it.readText())) { "Invalid core_timetable.json" }
    }
    val minors = minorStream.bufferedReader().use {
      requireNotNull(minorAdapter.fromJson(it.readText())) { "Invalid minor_tracks.json" }
    }

    val periods = meta.periods
      .sortedBy { it.number }
      .map {
        PeriodSlot(
          number = it.number,
          start = it.start,
          end = it.end,
          startMinutes = TimeFormatters.parseMinutes(it.start),
          endMinutes = TimeFormatters.parseMinutes(it.end)
        )
      }

    return TimetableCatalog(
      meta = meta,
      periods = periods,
      periodByNumber = periods.associateBy { it.number },
      subjectsByKey = meta.subjects.associateBy { it.key },
      teachersByCode = meta.teachers.associateBy { it.code },
      coreRows = core.rows,
      minorTracks = minors.tracks.sortedBy { it.number }
    )
  }
}
