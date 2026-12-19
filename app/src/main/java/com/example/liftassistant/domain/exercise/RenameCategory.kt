package com.example.liftassistant.domain.exercise

import com.example.liftassistant.data.Category
import com.example.liftassistant.data.repos.CategoryRepository
import com.example.liftassistant.domain.TransactionRunner

/**
 * Renames a tag. Slots and exercises link to tags by id, so nothing else needs updating.
 * Returns the renamed tag, or null when [newName] is blank or the tag is built in (built-in tags
 * can't be renamed, section 5.1).
 */
class RenameCategory(
    private val categoryRepository: CategoryRepository,
    private val transactionRunner: TransactionRunner
) {
    suspend operator fun invoke(category: Category, newName: String): Category? {
        val name = newName.trim()
        if (name.isEmpty() || category.isBuiltIn) return null
        return transactionRunner.run {
            val stored = categoryRepository.findCategory(category.id) ?: return@run null
            if (stored.isBuiltIn) return@run null
            stored.copy(name = name).also { categoryRepository.updateCategory(it) }
        }
    }
}
