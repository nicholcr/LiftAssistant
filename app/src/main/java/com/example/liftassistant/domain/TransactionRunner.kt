package com.example.liftassistant.domain

/**
 * Runs a block of repository writes as one database transaction: either every write lands or
 * none does. Use cases depend on this interface rather than on Room, so they can be unit-tested
 * with a runner that simply calls the block.
 *
 * Reads inside [run] must use the repositories' one-shot `find…` functions, not `Flow.first()`.
 */
interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}
