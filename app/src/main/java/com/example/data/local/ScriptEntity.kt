package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidade de persistência do Script no banco de dados local Room.
 * Armazena as configurações de execução e código shell.
 */
@Entity(tableName = "scripts")
data class ScriptEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val content: String,
    val requiresRoot: Boolean,
    val runOnBoot: Boolean,
    val createdAt: Long = System.currentTimeMillis()
)
