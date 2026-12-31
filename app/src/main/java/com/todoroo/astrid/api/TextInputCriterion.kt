package com.todoroo.astrid.api

import android.os.Parcel
import android.os.Parcelable

class TextInputCriterion private constructor(
    private val prompt: String?,
    val hint: String?,
) : CustomFilterCriterion() {

    constructor(
        identifier: String,
        title: String,
        sql: String,
        prompt: String,
        hint: String,
        name: String,
    ) : this(prompt, hint) {
        this.identifier = identifier
        this.text = title
        this.sql = sql
        this.name = name
    }

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(prompt)
        dest.writeString(hint)
        writeToParcel(dest)
    }

    override fun toString() =
        "TextInputCriterion(identifier=$identifier, text=$text, sql=$sql, name=$name, " +
            "prompt=$prompt, hint=$hint, valuesForNewTasks=$valuesForNewTasks)"

    companion object {
        @JvmField
        val CREATOR = object : Parcelable.Creator<TextInputCriterion> {
            override fun createFromParcel(source: Parcel) =
                TextInputCriterion(source.readString(), source.readString())
                    .apply { readFromParcel(source) }

            override fun newArray(size: Int) = arrayOfNulls<TextInputCriterion>(size)
        }
    }
}
