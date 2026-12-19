package com.example.liftassistant.domain.exercise

import com.example.liftassistant.data.Category
import com.example.liftassistant.data.RoutineSlotCategory
import com.example.liftassistant.data.repos.CategoryRepository
import com.example.liftassistant.data.repos.RoutineSlotRepository
import com.example.liftassistant.domain.TransactionRunner

/**
 * Deletes a custom tag (section 5.1). Built-in tags can't be deleted. If flexible routine slots
 * use the tag, the user must pick a [replacementId] first; those slots get the replacement tag in
 * the same transaction, so no slot is left without it. Exercises simply lose the tag (R-CAT-3).
 */
class DeleteCategory(
    private val categoryRepository: CategoryRepository,
    private val routineSlotRepository: RoutineSlotRepository,
    private val transactionRunner: TransactionRunner
) {
    sealed interface Result {
        data object Deleted : Result
        data object BuiltIn : Result
        /** [slotCount] routine slots use the tag; call again with a replacement. */
        data class NeedsReplacement(val slotCount: Int) : Result
    }

    suspend operator fun invoke(category: Category, replacementId: Int? = null): Result =
        transactionRunner.run {
            val stored = categoryRepository.findCategory(category.id) ?: return@run Result.Deleted
            if (stored.isBuiltIn) return@run Result.BuiltIn
            val slotIds = routineSlotRepository.findSlotIdsWithCategory(stored.id)
            val replacement = replacementId?.takeIf { it != stored.id }
            if (slotIds.isNotEmpty()) {
                if (replacement == null) return@run Result.NeedsReplacement(slotIds.size)
                routineSlotRepository.insertSlotCategories(
                    slotIds.map { RoutineSlotCategory(slotId = it, categoryId = replacement) }
                )
            }
            categoryRepository.deleteCategory(stored)
            Result.Deleted
        }
}
