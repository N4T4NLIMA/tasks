package org.tasks.backup

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import org.tasks.data.dao.DirtyDao
import org.tasks.data.dao.TaskDao
import org.tasks.data.TaskSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tasks.extensions.lenientJson
import org.tasks.broadcast.RefreshBroadcaster
import org.tasks.R
import org.tasks.analytics.Firebase
import org.tasks.caldav.VtodoCache
import org.tasks.data.dao.AlarmDao
import org.tasks.data.dao.CaldavDao
import org.tasks.data.dao.FilterDao
import org.tasks.data.dao.LocationDao
import org.tasks.data.dao.TagDao
import org.tasks.data.dao.TagDataDao
import org.tasks.data.dao.TaskAttachmentDao
import org.tasks.data.dao.TaskListMetadataDao
import org.tasks.data.dao.UserActivityDao
import org.tasks.data.entity.Attachment
import org.tasks.data.entity.CaldavAccount
import org.tasks.data.entity.CaldavCalendar
import org.tasks.data.entity.Filter
import org.tasks.data.entity.Place
import org.tasks.data.entity.Tag
import org.tasks.data.entity.TagData
import org.tasks.data.entity.TaskAttachment
import org.tasks.data.entity.TaskListMetadata
import org.tasks.extensions.forEach
import org.tasks.extensions.jsonString
import org.tasks.preferences.Preferences
import timber.log.Timber
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

@Suppress("PLATFORM_CLASS_MAPPED_TO_KOTLIN")
class TasksJsonImporter @Inject constructor(
    private val tagDataDao: TagDataDao,
    private val userActivityDao: UserActivityDao,
    private val taskDao: TaskDao,
    private val dirtyDao: DirtyDao,
    private val taskSaver: TaskSaver,
    private val locationDao: LocationDao,
    private val refreshBroadcaster: RefreshBroadcaster,
    private val alarmDao: AlarmDao,
    private val tagDao: TagDao,
    private val filterDao: FilterDao,
    private val taskAttachmentDao: TaskAttachmentDao,
    private val caldavDao: CaldavDao,
    private val preferences: Preferences,
    private val taskListMetadataDao: TaskListMetadataDao,
    private val vtodoCache: VtodoCache,
    private val firebase: Firebase,
) {
    suspend fun importTasks(
        context: Context,
        backupFile: Uri?,
        onProgress: (suspend (String) -> Unit)? = null
    ): ImportResult {
        Timber.d("Importing backup file $backupFile")
        return importTasks(
            context,
            { context.contentResolver.openInputStream(backupFile!!)!! },
            onProgress,
        )
    }

    internal suspend fun importTasks(
        context: Context,
        inputStreamProvider: () -> InputStream,
        onProgress: (suspend (String) -> Unit)? = null
    ): ImportResult = withContext(Dispatchers.IO) {
        val result = ImportResult()
        val accountUuidMap = mutableMapOf<String, String>()
        val calendarUuidMap = mutableMapOf<String, String>()
        try {
            val version = importMetadata(context, inputStreamProvider, accountUuidMap, calendarUuidMap)
            importTasks(context, inputStreamProvider, onProgress, result, calendarUuidMap)
            Timber.d("Updating parents")
            caldavDao.updateParents(force = true)
            firebase.logEvent(
                R.string.event_settings_click,
                R.string.param_type to "import_backup_success",
                R.string.param_value to version.toString(),
                R.string.param_task_count to result.taskCount,
                R.string.param_import_count to result.importCount,
                R.string.param_skip_count to result.skipCount,
            )
        } catch (e: Exception) {
            Timber.e(e)
            firebase.logEvent(
                R.string.event_settings_click,
                R.string.param_type to "import_backup_failed",
                R.string.param_error to e.javaClass.simpleName
            )
            if (e !is IOException) {
                throw e
            }
        }
        refreshBroadcaster.broadcastRefresh()
        result
    }

    private suspend fun importMetadata(
        context: Context,
        inputStreamProvider: () -> InputStream,
        accountUuidMap: MutableMap<String, String>,
        calendarUuidMap: MutableMap<String, String>,
    ): Int {
        val `is` = inputStreamProvider()
        val bufferedReader = `is`.bufferedReader(Charsets.UTF_8)
        val reader = JsonReader(bufferedReader)
        reader.isLenient = true
        val ignoreKeys = ignorePrefs.map { context.getString(it) }
        reader.beginObject()
        var version = 0
        while (reader.hasNext()) {
            when (val name = reader.nextName()) {
                "version" -> version = reader.nextInt().also { Timber.d("Backup version: $it") }
                "timestamp" -> reader.nextLong().let { Timber.d("Backup timestamp: $it") }
                "data" -> {
                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (val element = reader.nextName()) {
                            "places" -> reader.forEach<Place> { place ->
                                if (locationDao.getByUid(place.uid!!) == null) {
                                    locationDao.insert(
                                        place
                                    )
                                }
                            }
                            "tags" -> reader.forEach<TagData> { tagData ->
                                findTagData(tagData)?.let {
                                    return@forEach
                                }
                                tagDataDao.insert(
                                    tagData
                                )
                            }
                            "filters" -> reader.forEach<Filter> { filter ->
                                if (filterDao.getByName(filter.title!!) == null) {
                                    filterDao.insert(filter)
                                }
                            }
                            "caldavAccounts" -> reader.forEach<CaldavAccount> { account ->
                                if (caldavDao.getAccountByUuid(account.uuid!!) != null) {
                                    return@forEach
                                }
                                val existing = findExistingAccount(account)
                                if (existing != null) {
                                    accountUuidMap[account.uuid!!] = existing.uuid!!
                                } else {
                                    caldavDao.insert(account)
                                }
                            }
                            "caldavCalendars" -> reader.forEach<CaldavCalendar> { calendar ->
                                if (caldavDao.getCalendarByUuid(calendar.uuid!!) != null) {
                                    return@forEach
                                }
                                val remappedAccount = accountUuidMap[calendar.account] ?: calendar.account
                                val existingByUrl = calendar.url
                                    ?.takeIf { it.isNotBlank() }
                                    ?.let { url ->
                                        caldavDao.getCalendarByUrl(remappedAccount!!, url)
                                    }
                                if (existingByUrl != null) {
                                    calendarUuidMap[calendar.uuid!!] = existingByUrl.uuid!!
                                } else {
                                    caldavDao.insert(
                                        calendar.copy(account = remappedAccount)
                                    )
                                }
                            }
                            "taskListMetadata" -> reader.forEach<TaskListMetadata> { tlm ->
                                val id = tlm.filter.takeIf { it?.isNotBlank() == true } ?: tlm.tagUuid!!
                                if (taskListMetadataDao.fetchByTagOrFilter(id) == null) {
                                    taskListMetadataDao.insert(tlm)
                                }
                            }
                            "taskAttachments" -> reader.forEach<TaskAttachment> { attachment ->
                                if (taskAttachmentDao.getAttachment(attachment.remoteId) == null) {
                                    taskAttachmentDao.insert(attachment)
                                }
                            }
                            "intPrefs" ->
                                lenientJson.decodeFromString<Map<String, Integer>>(reader.jsonString())
                                    .filterNot { (key, _) -> ignoreKeys.contains(key) }
                                    .forEach { (k, v) -> preferences.setInt(k, v as Int) }
                            "longPrefs" ->
                                lenientJson.decodeFromString<Map<String, java.lang.Long>>(reader.jsonString())
                                    .filterNot { (key, _) -> ignoreKeys.contains(key) }
                                    .forEach { (k, v) -> preferences.setLong(k, v as Long)}
                            "stringPrefs" ->
                                lenientJson.decodeFromString<Map<String, String>>(reader.jsonString())
                                    .filterNot { (k, _) -> ignoreKeys.contains(k) }
                                    .forEach { (k, v) -> preferences.setString(k, v)}
                            "boolPrefs" ->
                                lenientJson.decodeFromString<Map<String, java.lang.Boolean>>(reader.jsonString())
                                    .filterNot { (k, _) -> ignoreKeys.contains(k) }
                                    .forEach { (k, v) -> preferences.setBoolean(k, v as Boolean) }
                            "setPrefs" ->
                                lenientJson.decodeFromString<Map<String, Set<String>>>(reader.jsonString())
                                    .filterNot { (k, _) -> ignoreKeys.contains(k) }
                                    .forEach { (k, v) -> preferences.setStringSet(k, v as HashSet<String>)}
                            else -> {
                                Timber.w("Skipping $element")
                                reader.skipValue()
                            }
                        }
                    }
                    reader.endObject()
                }
                else -> {
                    Timber.w("Skipping $name")
                    reader.skipValue()
                }
            }
        }
        reader.close()
        bufferedReader.close()
        `is`.close()
        return version
    }

    private suspend fun importTasks(
        context: Context,
        inputStreamProvider: () -> InputStream,
        onProgress: (suspend (String) -> Unit)?,
        result: ImportResult,
        calendarUuidMap: Map<String, String>,
    ) {
        val `is` = inputStreamProvider()
        val bufferedReader = `is`.bufferedReader(Charsets.UTF_8)
        val reader = JsonReader(bufferedReader)
        reader.isLenient = true
        reader.beginObject()
        while (reader.hasNext()) {
            when (val name = reader.nextName()) {
                "data" -> {
                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (val element = reader.nextName()) {
                            "tasks" -> {
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    val rawJson = reader.jsonString()
                                    val backup = lenientJson.decodeFromString<TaskBackup>(rawJson)
                                    result.taskCount++
                                    onProgress?.invoke(
                                        context.getString(R.string.import_progress_read, result.taskCount)
                                    )
                                    importTask(backup, result, calendarUuidMap)
                                }
                                reader.endArray()
                            }
                            else -> {
                                Timber.w("Skipping $element")
                                reader.skipValue()
                            }
                        }
                    }
                    reader.endObject()
                }
                else -> {
                    Timber.w("Skipping $name")
                    reader.skipValue()
                }
            }
        }
        reader.close()
        bufferedReader.close()
        `is`.close()
    }

    private suspend fun importTask(
        backup: TaskBackup,
        result: ImportResult,
        calendarUuidMap: Map<String, String>,
    ) {
        val task = backup.task
        val syncedVersion = backup.syncedVersion ?: 0L
        val dirtyVersion = backup.dirtyVersion ?: (syncedVersion + 1)
        taskDao.fetch(task.uuid)
            ?.let {
                result.skipCount++
                return
            }
        if (
            backup.caldavTasks
                ?.filter { it.deleted == 0L }
                ?.any {
                    val calendar = calendarUuidMap[it.calendar] ?: it.calendar
                    val existing = if (
                        it.obj.isNullOrBlank() ||
                        it.obj == "null.ics" // caused by an old bug
                    ) {
                        it.remoteId?.let { remoteId ->
                            caldavDao.getTaskByRemoteId(calendar!!, remoteId)
                        }
                    } else {
                        caldavDao.getTask(calendar!!, it.obj!!)
                    }
                    existing != null
                } == true
        ) {
            result.skipCount++
            return
        }
        task.suppressRefresh()
        task.suppressSync()
        taskDao.createNew(task)
        val taskId = task.id
        val taskUuid = task.uuid
        backup.alarms
            ?.map { it.copy(task = taskId) }
            ?.let { alarmDao.insert(it) }
        backup.comments?.forEach { comment ->
            comment.targetId = taskUuid
            userActivityDao.createNew(comment)
        }
        backup.tags?.forEach tags@ { tag ->
            val tagData = findTagData(tag) ?: return@tags
            tagDao.insert(
                tag.copy(
                    task = taskId,
                    taskUid = task.remoteId,
                    tagUid = tagData.remoteId
                )
            )
        }
        backup.geofences?.forEach { geofence ->
            locationDao.insert(
                geofence.copy(task = taskId)
            )
        }
        backup.attachments
            ?.mapNotNull { taskAttachmentDao.getAttachment(it.attachmentUid) }
            ?.map {
                Attachment(
                    task = taskId,
                    fileId = it.id!!,
                    attachmentUid = it.remoteId,
                )
            }
            ?.let { taskAttachmentDao.insert(it) }
        backup.caldavTasks?.forEach { caldavTask ->
            val remappedCalendar = calendarUuidMap[caldavTask.calendar] ?: caldavTask.calendar
            val id = caldavDao.insert(caldavTask.copy(task = taskId, calendar = remappedCalendar))
            if (!caldavTask.isDeleted()) {
                dirtyDao.setDirtyState(id, dirtyVersion, syncedVersion)
            }
        }
        backup.vtodo?.let {
            val caldavTask =
                backup.caldavTasks?.firstOrNull { t -> !t.isDeleted() } ?: return@let
            val remappedCalendar = calendarUuidMap[caldavTask.calendar] ?: caldavTask.calendar
            val caldavCalendar = caldavDao.getCalendar(remappedCalendar!!) ?: return@let
            vtodoCache.putVtodo(caldavCalendar, caldavTask.copy(calendar = remappedCalendar), it)
        }
        result.importCount++
    }

    private suspend fun findExistingAccount(account: CaldavAccount): CaldavAccount? =
        caldavDao.getAccounts().firstOrNull { existing ->
            existing.accountType == account.accountType &&
                    when {
                        account.url?.isNotBlank() == true ->
                            existing.url == account.url &&
                                    existing.username == account.username
                        account.username?.isNotBlank() == true ->
                            existing.username == account.username
                        else -> false
                    }
        }

    private suspend fun findTagData(tagData: TagData) =
            findTagData(tagData.remoteId!!, tagData.name!!)

    private suspend fun findTagData(tag: Tag) = findTagData(tag.tagUid!!, tag.name!!)

    private suspend fun findTagData(uid: String, name: String): TagData? =
            tagDataDao.getByUuid(uid) ?: tagDataDao.getTagByName(name)

    class ImportResult {
        var taskCount = 0
        var importCount = 0
        var skipCount = 0
    }

    companion object {
        private val ignorePrefs = intArrayOf(
                R.string.p_current_version,
                R.string.p_backups_android_backup_last,
                R.string.p_device_install_version,
                R.string.p_last_backup,
                R.string.p_install_date,
        )
    }
}
