package com.todoroo.astrid.api

import android.os.Parcel
import android.os.Parcelable
import java.util.Objects

abstract class CustomFilterCriterion : Parcelable {
    val valuesForNewTasks: MutableMap<String, Any> = HashMap()
    var identifier: String = ""
    var text: String = ""
    var sql: String? = null
    var name: String = ""

    protected fun writeToParcel(dest: Parcel) {
        dest.writeString(identifier)
        dest.writeString(text)
        dest.writeString(sql)
        dest.writeMap(valuesForNewTasks)
        dest.writeString(name)
    }

    @Suppress("DEPRECATION")
    protected fun readFromParcel(source: Parcel) {
        identifier = source.readString().orEmpty()
        text = source.readString().orEmpty()
        sql = source.readString()
        source.readMap(valuesForNewTasks, javaClass.classLoader)
        name = source.readString().orEmpty()
    }

    override fun describeContents() = 0

    override fun equals(other: Any?): Boolean =
        this === other ||
            (other is CustomFilterCriterion &&
                valuesForNewTasks == other.valuesForNewTasks &&
                identifier == other.identifier &&
                text == other.text &&
                sql == other.sql &&
                name == other.name)

    override fun hashCode() = Objects.hash(valuesForNewTasks, identifier, text, sql, name)
}
