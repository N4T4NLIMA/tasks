package com.todoroo.astrid.api

import android.os.Parcel
import android.os.Parcelable

class MultipleSelectCriterion private constructor(
    val entryTitles: Array<out String?>?,
    val entryValues: Array<out String?>?,
) : CustomFilterCriterion() {

    constructor(
        identifier: String,
        title: String,
        sql: String?,
        valuesForNewTasks: Map<String, Any>?,
        entryTitles: Array<out String?>?,
        entryValues: Array<out String?>?,
        name: String?,
    ) : this(entryTitles, entryValues) {
        this.identifier = identifier
        this.text = title
        this.sql = sql
        valuesForNewTasks?.let { this.valuesForNewTasks.putAll(it) }
        this.name = name.orEmpty()
    }

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeStringArray(entryTitles)
        dest.writeStringArray(entryValues)
        writeToParcel(dest)
    }

    override fun toString() =
        "MultipleSelectCriterion(identifier=$identifier, text=$text, sql=$sql, name=$name, " +
            "entryTitles=${entryTitles.contentToString()}, entryValues=${entryValues.contentToString()}, " +
            "valuesForNewTasks=$valuesForNewTasks)"

    companion object {
        @JvmField
        val CREATOR = object : Parcelable.Creator<MultipleSelectCriterion> {
            override fun createFromParcel(source: Parcel) =
                MultipleSelectCriterion(source.createStringArray(), source.createStringArray())
                    .apply { readFromParcel(source) }

            override fun newArray(size: Int) = arrayOfNulls<MultipleSelectCriterion>(size)
        }
    }
}
