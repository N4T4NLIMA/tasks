package org.tasks.data.entity

import org.tasks.data.entity.CaldavAccount.Companion.TYPE_GOOGLE_TASKS
import org.tasks.data.entity.CaldavAccount.Companion.TYPE_LOCAL
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CaldavAccountTest {
    @Test
    fun googleTasksPushesItsHierarchySomewhereElseEntirely() {
        assertFalse(CaldavAccount.pushesRemoteParent(TYPE_GOOGLE_TASKS))
    }

    @Test
    fun aLocalListKeepsTheColumnInStepEvenThoughNothingPushesIt() {
        assertTrue(CaldavAccount.pushesRemoteParent(TYPE_LOCAL))
    }

    @Test
    fun anAccountTypeNobodyRecognisesIsTreatedAsCaldav() {
        assertTrue(CaldavAccount.pushesRemoteParent(null))
    }
}
