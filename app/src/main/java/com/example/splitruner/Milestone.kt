package com.example.splitruner

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Parcelize
@Entity(
    tableName = "milestones",
    // Define a relação: cada milestone pertence a uma "Run"
    foreignKeys = [ForeignKey(
        entity = Run::class,
        parentColumns = ["id"],
        childColumns = ["runId"],
        onDelete = ForeignKey.CASCADE // Se uma "Run" for deletada, seus marcos também serão.
    )]
)
data class Milestone(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val runId: Long, // A ID da "Run" à qual este marco pertence
    val name: String,
    val imageUri: String?
) : Parcelable