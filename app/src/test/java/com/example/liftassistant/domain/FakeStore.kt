package com.example.liftassistant.domain

import com.example.liftassistant.data.Category
import com.example.liftassistant.data.Exercise
import com.example.liftassistant.data.ExerciseCategory
import com.example.liftassistant.data.ExerciseStats
import com.example.liftassistant.data.ExerciseUsage
import com.example.liftassistant.data.ExerciseWithCategories
import com.example.liftassistant.data.RoutineSlot
import com.example.liftassistant.data.RoutineSlotCategory
import com.example.liftassistant.data.RoutineSlotWithCategories
import com.example.liftassistant.data.Workout
import com.example.liftassistant.data.WorkoutExercise
import com.example.liftassistant.data.WorkoutExerciseDetail
import com.example.liftassistant.data.WorkoutRoutine
import com.example.liftassistant.data.WorkoutSet
import com.example.liftassistant.data.exerciseNameKey
import com.example.liftassistant.data.repos.CategoryRepository
import com.example.liftassistant.data.repos.ExerciseRepository
import com.example.liftassistant.data.repos.RoutineSlotRepository
import com.example.liftassistant.data.repos.WorkoutExerciseRepository
import com.example.liftassistant.data.repos.WorkoutRepository
import com.example.liftassistant.data.repos.WorkoutRoutineRepository
import com.example.liftassistant.data.RoutineSearchTerm
import com.example.liftassistant.data.repos.WorkoutSetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.util.Date

/**
 * In-memory stand-in for the database, shared by fake repositories, so use cases can be tested
 * on the JVM. Flows emit a snapshot taken when they are requested.
 */
class FakeStore {
    data class Tables(
        val categories: Map<Int, Category> = emptyMap(),
        val exercises: Map<Int, Exercise> = emptyMap(),
        val exerciseCategories: Set<ExerciseCategory> = emptySet(),
        val routines: Map<Int, WorkoutRoutine> = emptyMap(),
        val slots: Map<Int, RoutineSlot> = emptyMap(),
        val slotCategories: Set<RoutineSlotCategory> = emptySet(),
        val workouts: Map<Int, Workout> = emptyMap(),
        val workoutExercises: Map<Int, WorkoutExercise> = emptyMap(),
        val sets: Map<Int, WorkoutSet> = emptyMap()
    )

    var tables = Tables()
    private var nextId = 1

    /** Set to make the next write throw, to test rollback. */
    var failOnWrite: String? = null

    private fun newId() = nextId++

    private fun write(name: String, change: Tables.() -> Tables) {
        if (failOnWrite == name) throw IllegalStateException("write failed: $name")
        tables = tables.change()
    }

    private fun <T> idOr(id: Int, assign: (Int) -> T, existing: T): Pair<Int, T> =
        if (id == 0) newId().let { it to assign(it) } else id to existing

    val transactionRunner = Runner()

    /** Rolls the tables back if the block throws, like a database transaction. */
    inner class Runner : TransactionRunner {
        var runs = 0
            private set
        override suspend fun <T> run(block: suspend () -> T): T {
            runs++
            val before = tables
            return try {
                block()
            } catch (e: Throwable) {
                tables = before
                throw e
            }
        }
    }

    private fun withCategories(exercise: Exercise) = ExerciseWithCategories(
        exercise,
        tables.exerciseCategories.filter { it.exerciseId == exercise.id }
            .mapNotNull { tables.categories[it.categoryId] }
    )

    val categories = object : CategoryRepository {
        override fun getAllCategoriesStream(): Flow<List<Category>> = flowOf(tables.categories.values.sortedBy { it.name })
        override fun getCategoryStream(id: Int): Flow<Category?> = flowOf(tables.categories[id])
        override suspend fun insertCategory(category: Category): Long {
            val (id, row) = idOr(category.id, { category.copy(id = it) }, category)
            write("insertCategory") { copy(categories = categories + (id to row)) }
            return id.toLong()
        }
        override suspend fun insertAllCategories(categories: List<Category>) { categories.forEach { insertCategory(it) } }
        override suspend fun updateCategory(category: Category) =
            write("updateCategory") { copy(categories = categories + (category.id to category)) }
        override suspend fun deleteCategory(category: Category) =
            write("deleteCategory") {
                copy(
                    categories = categories - category.id,
                    exerciseCategories = exerciseCategories.filterNot { it.categoryId == category.id }.toSet(),
                    slotCategories = slotCategories.filterNot { it.categoryId == category.id }.toSet()
                )
            }
        override suspend fun findCategory(id: Int) = tables.categories[id]
        override suspend fun getExerciseCountForCategory(categoryId: Int): Int =
            tables.exerciseCategories.count { it.categoryId == categoryId }
    }

    val exercises = object : ExerciseRepository {
        private fun active() = tables.exercises.values.filter { !it.isArchived }
        override fun getAllExercisesWithCategoriesStream() = flowOf(active().map(::withCategories))
        override fun getExerciseWithCategoriesStream(id: Int) = flowOf(tables.exercises[id]?.let(::withCategories))
        override fun getExercisesWithCategoriesByCategoryNameStream(categoryName: String) =
            flowOf(active().map(::withCategories).filter { e -> e.categories.any { it.name == categoryName } })
        override fun getExerciseStatsStream(): Flow<Map<Int, ExerciseStats>> = flowOf(emptyMap())
        override suspend fun insertExercise(exercise: Exercise): Long {
            val normalized = exercise.normalized()
            check(normalized.nameKey == null || active().none { it.nameKey == normalized.nameKey }) {
                "unique nameKey"
            }
            val (id, row) = idOr(normalized.id, { normalized.copy(id = it) }, normalized)
            write("insertExercise") { copy(exercises = exercises + (id to row)) }
            return id.toLong()
        }
        override suspend fun insertExerciseCategory(exerciseCategory: ExerciseCategory) =
            write("insertExerciseCategory") { copy(exerciseCategories = exerciseCategories + exerciseCategory) }
        override suspend fun insertAllExerciseCategories(exerciseCategories: List<ExerciseCategory>) =
            write("insertAllExerciseCategories") { copy(exerciseCategories = this.exerciseCategories + exerciseCategories) }
        override suspend fun deleteAllCategoriesForExercise(exerciseId: Int) =
            write("deleteAllCategoriesForExercise") { copy(exerciseCategories = exerciseCategories.filterNot { it.exerciseId == exerciseId }.toSet()) }
        override suspend fun updateExercise(exercise: Exercise) =
            write("updateExercise") { copy(exercises = exercises + (exercise.id to exercise.normalized())) }
        override suspend fun deleteExercise(exercise: Exercise) =
            write("deleteExercise") { copy(exercises = exercises - exercise.id) }
        override suspend fun findExerciseUsage(exerciseId: Int) = ExerciseUsage(
            workoutCount = tables.workoutExercises.values.filter { it.exerciseId == exerciseId }.map { it.workoutId }.distinct().size,
            routineCount = tables.slots.values.filter { it.fixedExerciseId == exerciseId }.map { it.routineId }.distinct().size
        )
        override suspend fun findActiveExerciseByName(name: String) =
            active().firstOrNull { it.nameKey == exerciseNameKey(name) }
        override suspend fun findExerciseWithCategories(id: Int) = tables.exercises[id]?.let(::withCategories)
    }

    val routines = object : WorkoutRoutineRepository {
        override fun getAllWorkoutRoutineStream() = flowOf(tables.routines.values.toList())
        override fun getWorkoutRoutineStream(id: Int) = flowOf(tables.routines[id])
        override fun getRoutineSearchTermsStream() = flowOf(emptyList<RoutineSearchTerm>())
        override suspend fun insertWorkoutRoutine(workoutRoutine: WorkoutRoutine): Long {
            val (id, row) = idOr(workoutRoutine.id, { workoutRoutine.copy(id = it) }, workoutRoutine)
            write("insertWorkoutRoutine") { copy(routines = routines + (id to row)) }
            return id.toLong()
        }
        override suspend fun deleteWorkoutRoutine(workoutRoutine: WorkoutRoutine) =
            write("deleteWorkoutRoutine") { copy(routines = routines - workoutRoutine.id) }
        override suspend fun updateWorkoutRoutine(workoutRoutine: WorkoutRoutine) =
            write("updateWorkoutRoutine") { copy(routines = routines + (workoutRoutine.id to workoutRoutine)) }
        override suspend fun findWorkoutRoutine(id: Int) = tables.routines[id]
    }

    private fun withTags(slot: RoutineSlot) = RoutineSlotWithCategories(
        slot,
        tables.slotCategories.filter { it.slotId == slot.id }.mapNotNull { tables.categories[it.categoryId] }
    )

    val slots = object : RoutineSlotRepository {
        private fun ordered(routineId: Int) =
            tables.slots.values.filter { it.routineId == routineId }.sortedWith(compareBy({ it.order }, { it.id }))
        override fun getSlotsWithCategoriesForRoutineStream(routineId: Int) = flowOf(ordered(routineId).map(::withTags))
        override suspend fun updateRoutineSlot(routineSlot: RoutineSlot) =
            write("updateRoutineSlot") { copy(slots = slots + (routineSlot.id to routineSlot)) }
        private fun insertSlot(slot: RoutineSlot): Int {
            val id = newId()
            write("insertRoutineSlot") { copy(slots = slots + (id to slot.copy(id = id))) }
            return id
        }
        override suspend fun syncSlotsForRoutine(routineId: Int, slots: List<RoutineSlotWithCategories>): List<Int> {
            val existing = ordered(routineId).map { it.id }.toSet()
            val kept = slots.map { it.slot.id }.filter { it in existing }.toSet()
            val removed = existing - kept
            write("syncSlotsForRoutine") {
                copy(
                    slots = this.slots.filterKeys { it !in removed },
                    slotCategories = slotCategories.filterNot { it.slotId in removed }.toSet(),
                    // Like the database's ON DELETE SET NULL.
                    workoutExercises = workoutExercises.mapValues { (_, we) ->
                        if (we.routineSlotId in removed) we.copy(routineSlotId = null) else we
                    }
                )
            }
            return slots.map { item ->
                val owned = item.slot.copy(routineId = routineId)
                val id = if (owned.id in kept) { updateRoutineSlot(owned); owned.id } else insertSlot(owned)
                deleteCategoriesForSlot(id)
                if (owned.fixedExerciseId == null) {
                    insertSlotCategories(item.categories.map { RoutineSlotCategory(id, it.id) })
                }
                id
            }
        }
        override suspend fun insertSlotCategories(links: List<RoutineSlotCategory>) =
            write("insertSlotCategories") { copy(slotCategories = slotCategories + links) }
        override suspend fun deleteCategoriesForSlot(slotId: Int) =
            write("deleteCategoriesForSlot") { copy(slotCategories = slotCategories.filterNot { it.slotId == slotId }.toSet()) }
        override suspend fun findSlotsWithCategoriesForRoutine(routineId: Int) = ordered(routineId).map(::withTags)
        override suspend fun findSlotWithCategories(id: Int) = tables.slots[id]?.let(::withTags)
        override suspend fun findSlotsWithFixedExercise(exerciseId: Int) =
            tables.slots.values.filter { it.fixedExerciseId == exerciseId }
        override suspend fun findSlotIdsWithCategory(categoryId: Int) =
            tables.slotCategories.filter { it.categoryId == categoryId }.map { it.slotId }
    }

    val workouts = object : WorkoutRepository {
        override fun getAllWorkoutStream() = flowOf(tables.workouts.values.toList())
        override fun getWorkoutStream(id: Int) = flowOf(tables.workouts[id])
        override fun getWorkoutsForRoutineStream(routineId: Int) = flowOf(tables.workouts.values.filter { it.routineUsedId == routineId })
        override fun getInProgressWorkoutStream() = flowOf(tables.workouts.values.firstOrNull { it.endTime == null })
        override suspend fun insertWorkout(workout: Workout): Long {
            val (id, row) = idOr(workout.id, { workout.copy(id = it) }, workout)
            write("insertWorkout") { copy(workouts = workouts + (id to row)) }
            return id.toLong()
        }
        override suspend fun deleteWorkout(workout: Workout) = write("deleteWorkout") { copy(workouts = workouts - workout.id) }
        override suspend fun updateWorkout(workout: Workout) = write("updateWorkout") { copy(workouts = workouts + (workout.id to workout)) }
        override suspend fun setEndTime(workoutId: Int, endTime: Date) =
            write("setEndTime") { copy(workouts = workouts + (workoutId to workouts.getValue(workoutId).copy(endTime = endTime))) }
        override suspend fun findInProgressWorkout() = tables.workouts.values.firstOrNull { it.endTime == null }
        override suspend fun findWorkout(id: Int) = tables.workouts[id]
    }

    val workoutExercises = object : WorkoutExerciseRepository {
        override fun getExercisesForWorkoutStream(workoutId: Int) =
            flowOf(tables.workoutExercises.values.filter { it.workoutId == workoutId }.sortedWith(compareBy({ it.order }, { it.id })))
        override fun getWorkoutExerciseStream(id: Int) = flowOf(tables.workoutExercises[id])
        override fun getWorkoutExerciseDetailsStream(workoutId: Int) = flowOf(
            tables.workoutExercises.values.filter { it.workoutId == workoutId }
                .sortedWith(compareBy({ it.order }, { it.id })).map { row ->
                WorkoutExerciseDetail(
                    workoutExercise = row,
                    exercise = row.exerciseId?.let { tables.exercises[it] }?.let(::withCategories),
                    slot = row.routineSlotId?.let { tables.slots[it] }?.let(::withTags),
                    sets = tables.sets.values.filter { it.workoutExerciseId == row.id }
                )
            }
        )
        override fun getWorkoutsForExerciseStream(exerciseId: Int) = flowOf(tables.workoutExercises.values.filter { it.exerciseId == exerciseId })
        override suspend fun insertWorkoutExercise(workoutExercise: WorkoutExercise): Long {
            val (id, row) = idOr(workoutExercise.id, { workoutExercise.copy(id = it) }, workoutExercise)
            write("insertWorkoutExercise") { copy(workoutExercises = workoutExercises + (id to row)) }
            return id.toLong()
        }
        override suspend fun updateWorkoutExercise(workoutExercise: WorkoutExercise) =
            write("updateWorkoutExercise") { copy(workoutExercises = workoutExercises + (workoutExercise.id to workoutExercise)) }
        override suspend fun updateExerciseId(workoutExerciseId: Int, exerciseId: Int) =
            write("updateExerciseId") {
                copy(workoutExercises = workoutExercises + (workoutExerciseId to workoutExercises.getValue(workoutExerciseId).copy(exerciseId = exerciseId)))
            }
        override suspend fun deleteWorkoutExercise(workoutExercise: WorkoutExercise) =
            write("deleteWorkoutExercise") { copy(workoutExercises = workoutExercises - workoutExercise.id) }
        override suspend fun findExercisesForWorkout(workoutId: Int) =
            tables.workoutExercises.values.filter { it.workoutId == workoutId }.sortedWith(compareBy({ it.order }, { it.id }))
    }

    val sets = object : WorkoutSetRepository {
        private fun ordered(workoutExerciseId: Int) =
            tables.sets.values.filter { it.workoutExerciseId == workoutExerciseId }.sortedBy { it.order }
        override fun getSetsForWorkoutExerciseStream(workoutExerciseId: Int) = flowOf(ordered(workoutExerciseId))
        override suspend fun findLastTimeSets(exerciseId: Int, before: Date, excludeWorkoutId: Int): List<WorkoutSet> {
            fun completedSets(workoutId: Int) = tables.workoutExercises.values
                .filter { it.workoutId == workoutId && it.exerciseId == exerciseId }
                .sortedWith(compareBy({ it.order }, { it.id }))
                .flatMap { we -> tables.sets.values.filter { it.workoutExerciseId == we.id && it.isCompleted }.sortedWith(compareBy({ it.order }, { it.id })) }
            val workout = tables.workouts.values
                .filter { it.endTime != null && it.id != excludeWorkoutId && it.date.before(before) && completedSets(it.id).isNotEmpty() }
                .maxWithOrNull(compareBy({ it.date }, { it.id }))
                ?: return emptyList()
            return completedSets(workout.id)
        }
        override suspend fun insertWorkoutSet(workoutSet: WorkoutSet): Long {
            val (id, row) = idOr(workoutSet.id, { workoutSet.copy(id = it) }, workoutSet)
            write("insertWorkoutSet") { copy(sets = sets + (id to row)) }
            return id.toLong()
        }
        override suspend fun insertAllWorkoutSets(workoutSets: List<WorkoutSet>) { workoutSets.forEach { insertWorkoutSet(it) } }
        override suspend fun updateWorkoutSet(workoutSet: WorkoutSet) =
            write("updateWorkoutSet") { copy(sets = sets + (workoutSet.id to workoutSet)) }
        override suspend fun deleteWorkoutSet(workoutSet: WorkoutSet) =
            write("deleteWorkoutSet") { copy(sets = sets - workoutSet.id) }
        override suspend fun findSetsForWorkoutExercise(workoutExerciseId: Int) = ordered(workoutExerciseId)
    }
}
