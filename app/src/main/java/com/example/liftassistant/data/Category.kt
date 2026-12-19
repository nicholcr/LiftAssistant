package com.example.liftassistant.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
/**
 * A tag for exercises and flexible routine slots ("category" in the code, "tag" in the UI).
 * Built-in tags are the defaults seeded on install; they can't be renamed or deleted, so slots
 * that use them never break (section 5.1).
 */
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    @ColumnInfo(defaultValue = "0") val isBuiltIn: Boolean = false
)