package com.example.liftassistant.domain.exercise

import com.example.liftassistant.data.Category
import com.example.liftassistant.data.repos.CategoryRepository
import com.example.liftassistant.data.repos.RoutineSlotRepository
import com.example.liftassistant.domain.TransactionRunner

/**
 * Renames a category and every flexible routine slot that refers to it by name, in one
 * transaction. Returns the renamed category, or null when [newName] is blank.
 *
 * Slots refer to categories by name until schema v4 links them by id; then this becomes a
 * single update.
 */
class RenameCategory(
    private val categoryRepository: CategoryRepository,
    private val routineSlotRepository: RoutineSlotRepository,
    private val transactionRunner: TransactionRunner
) {
    suspend operator fun invoke(category: Category, newName: String): Category? {
        val name = newName.trim()
        if (name.isEmpty()) return null
        return transactionRunner.run {
            val renamed = category.copy(name = name)
            categoryRepository.updateCategory(renamed)
            routineSlotRepository.getAllSlotsWithCategoryLabel(category.name).forEach { slot ->
                routineSlotRepository.updateRoutineSlot(slot.copy(categoryLabel = name))
            }
            renamed
        }
    }
}
