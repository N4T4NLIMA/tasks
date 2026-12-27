package org.tasks.compose.quickadd

import com.todoroo.astrid.service.TaskCreator
import org.tasks.data.GoogleTask
import org.tasks.data.createDueDate
import org.tasks.data.dao.CaldavDao
import org.tasks.data.dao.TagDataDao
import org.tasks.data.entity.CaldavTask
import org.tasks.data.entity.Tag
import org.tasks.data.entity.TagData
import org.tasks.data.entity.Task
import org.tasks.filters.CaldavFilter
import org.tasks.filters.Filter
import org.tasks.time.DateTime
import java.time.LocalDate
import java.time.LocalTime

/** O que foi preenchido na adição rápida. Campos nulos mantêm o padrão da lista atual. */
data class QuickAddDraft(
    val title: String,
    val notes: String,
    val date: LocalDate?,
    val time: LocalTime?,
    val rrule: String?,
    val priority: Int?,
    val list: CaldavFilter?,
    val tags: List<String>,
)

class QuickAddStore(
    private val taskCreator: TaskCreator,
    private val caldavDao: CaldavDao,
    private val tagDataDao: TagDataDao,
) {
    suspend fun lists(): List<CaldavFilter> =
        caldavDao.getCalendars()
            .filterNot { it.readOnly() }
            .mapNotNull { calendar ->
                calendar.account
                    ?.let { caldavDao.getAccountByUuid(it) }
                    ?.let { CaldavFilter(calendar = calendar, account = it) }
            }

    suspend fun tags(): List<String> = tagDataDao.tagDataOrderedByName().mapNotNull { it.name }

    /** Salva direto, sem abrir o editor. */
    suspend fun save(draft: QuickAddDraft, filter: Filter): Task {
        val tags = ensureTags(draft.tags)
        return taskCreator.basicQuickAddTask(draft.title, filter, parseTitle = false) {
            apply(it, draft, tags)
        }
    }

    /** Tarefa ainda não salva, para continuar no editor completo. */
    suspend fun unsaved(draft: QuickAddDraft, filter: Filter): Task {
        val tags = ensureTags(draft.tags)
        return taskCreator.createWithValues(filter, draft.title, parseTitle = false)
            .also { apply(it, draft, tags) }
    }

    private suspend fun ensureTags(names: List<String>): List<String> =
        names.mapNotNull { name ->
            val tag = tagDataDao.getTagByName(name)
                ?: tagDataDao.createDirty(TagData(name = name))
                ?: tagDataDao.getTagByName(name)
            tag?.name
        }

    private fun apply(task: Task, draft: QuickAddDraft, tags: List<String>) {
        if (draft.notes.isNotBlank()) {
            task.notes = draft.notes.trim()
        }
        val date = draft.date ?: if (draft.time != null || draft.rrule != null) LocalDate.now() else null
        if (date != null) {
            val millis = DateTime(
                date.year, date.monthValue, date.dayOfMonth,
                draft.time?.hour ?: 12, draft.time?.minute ?: 0,
            ).millis
            task.dueDate = createDueDate(
                if (draft.time == null) Task.URGENCY_SPECIFIC_DAY else Task.URGENCY_SPECIFIC_DAY_TIME,
                millis,
            )
        }
        draft.rrule?.let { task.recurrence = it }
        draft.priority?.let { task.priority = it }
        draft.list?.let {
            // a chave do Google Tasks tem precedência ao salvar, então só uma delas pode existir
            task.removeTransitory(GoogleTask.KEY)
            task.removeTransitory(CaldavTask.KEY)
            task.putTransitory(if (it.isGoogleTasks) GoogleTask.KEY else CaldavTask.KEY, it.uuid)
        }
        if (tags.isNotEmpty()) {
            task.putTransitory(Tag.KEY, ArrayList((task.tags + tags).distinct()))
        }
    }
}
