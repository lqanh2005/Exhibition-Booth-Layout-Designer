package com.lqanh.exhibitionboothlayoutdesigner.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class LayoutSnapshot(val booth: Booth, val items: List<PlacedItem>)

private val json = Json { ignoreUnknownKeys = true }

fun LayoutSnapshot.encode(): String = json.encodeToString(LayoutSnapshot.serializer(), this)

fun decodeSnapshot(text: String): LayoutSnapshot = json.decodeFromString(LayoutSnapshot.serializer(), text)

data class LayoutVersion(
    val id: Long,
    val boothId: Long,
    val label: String,
    val createdAt: Long,
    val snapshot: LayoutSnapshot,
)
