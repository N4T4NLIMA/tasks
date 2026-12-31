package com.todoroo.astrid.api

import android.os.Parcel
import android.os.Parcelable

class BooleanCriterion() : CustomFilterCriterion() {

    constructor(identifier: String, title: String, sql: String) : this() {
        this.identifier = identifier
        this.text = title
        this.sql = sql
        this.name = title
    }

    override fun writeToParcel(dest: Parcel, flags: Int) = writeToParcel(dest)

    companion object {
        @JvmField
        val CREATOR = object : Parcelable.Creator<BooleanCriterion> {
            override fun createFromParcel(source: Parcel) =
                BooleanCriterion().apply { readFromParcel(source) }

            override fun newArray(size: Int) = arrayOfNulls<BooleanCriterion>(size)
        }
    }
}
