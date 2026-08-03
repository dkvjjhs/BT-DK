package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversion_records")
data class ConversionRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val sourcePdfPath: String,
    val accessiblePdfPath: String,
    val textPdfPath: String,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "SUCCESS", // "SUCCESS", "FAILED", "IN_PROGRESS"
    val summarySnippet: String = ""
)
