package org.tasks

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.tasks.data.entity.CaldavAccount
import org.tasks.data.entity.CaldavAccount.Companion.TYPE_CALDAV
import org.tasks.data.entity.CaldavAccount.Companion.TYPE_GOOGLE_TASKS
import org.tasks.data.entity.CaldavCalendar
import org.tasks.data.entity.Task
import org.tasks.filters.CaldavFilter
import org.tasks.viewmodel.TaskEditViewModel

class MultilevelSubtaskLimitTest {
    private fun list(type: Int, uuid: String = "cal-1") = CaldavFilter(
        calendar = CaldavCalendar(uuid = uuid, name = "List"),
        account = CaldavAccount(uuid = "acct-1", accountType = type),
    )

    private fun state(
        parent: Long = 0,
        list: CaldavFilter? = null,
        originalList: CaldavFilter? = list,
        isDraft: Boolean = false,
        nested: Boolean = false,
    ) = TaskEditViewModel.State(
        isLoading = false,
        task = Task(id = 1, parent = parent),
        list = list,
        originalList = originalList,
        isDraft = isDraft,
        subtasksNested = nested,
    )

    @Test
    fun aTaskWithNoListYetNestsNothingAndSaysNothing() {
        assertFalse(limitsSubtaskLevels(state(parent = 3, list = null)))
    }

    @Test
    fun aTopLevelTaskCanAlwaysHaveSubtasks() {
        assertFalse(limitsSubtaskLevels(state(parent = 0, list = list(TYPE_GOOGLE_TASKS))))
    }

    @Test
    fun aCaldavSubtaskCanHaveSubtasksOfItsOwn() {
        assertFalse(limitsSubtaskLevels(state(parent = 3, list = list(TYPE_CALDAV))))
    }

    @Test
    fun aGoogleSubtaskIsAsDeepAsItGoes() {
        assertTrue(
            limitsSubtaskLevels(state(parent = 3, list = list(TYPE_GOOGLE_TASKS))),
        )
    }

    @Test
    fun anUnsavedSubtaskIsInTheSamePositionAsASavedOne() {
        assertTrue(
            limitsSubtaskLevels(
                state(parent = 0, list = list(TYPE_GOOGLE_TASKS), isDraft = true)
            ),
        )
    }

    @Test
    fun movingTheTaskToAnotherListGivesItSubtasksBack() {
        assertFalse(
            limitsSubtaskLevels(
                state(
                    parent = 3,
                    list = list(TYPE_GOOGLE_TASKS, uuid = "cal-2"),
                    originalList = list(TYPE_GOOGLE_TASKS, uuid = "cal-1"),
                )
            )
        )
    }

    @Test
    fun aSingleLevelListWithNothingNestedHasNothingToFlatten() {
        assertFalse(flattensOnSave(state(list = list(TYPE_GOOGLE_TASKS))))
    }

    @Test
    fun aSingleLevelListFlattensTheNestingItIsGiven() {
        assertTrue(flattensOnSave(state(list = list(TYPE_GOOGLE_TASKS), nested = true)))
    }

    @Test
    fun aListThatKeepsItsNestingFlattensNothing() {
        assertFalse(flattensOnSave(state(list = list(TYPE_CALDAV), nested = true)))
    }
}
