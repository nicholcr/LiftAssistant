package com.example.liftassistant.data

import androidx.room.withTransaction
import com.example.liftassistant.domain.TransactionRunner

class RoomTransactionRunner(private val database: LiftAssistantDatabase) : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = database.withTransaction(block)
}
