package com.gentlemanprogramming.gentlemobile.ui.sessions

import com.gentlemanprogramming.gentlemobile.pair.SavedHostEntry
import com.gentlemanprogramming.gentlemobile.ui.theme.KeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The last-session record and the startup decision: what a process kill
 *  must not forget, and when a cold start may act on it. */
class SessionRestoreTest {

    private class FakeStore : KeyValueStore {
        val map = mutableMapOf<String, String>()
        override fun getString(key: String): String? = map[key]
        override fun putString(key: String, value: String) {
            map[key] = value
        }
    }

    private val record = LastSession(
        host = "10.0.0.5",
        port = "22",
        user = "gentle",
        workspaceId = "ws-1",
        paneId = "pane-7",
        cwd = "/home/gentle/project",
        agentName = "claude",
    )

    private val savedHost = SavedHostEntry(
        name = "studio",
        host = "10.0.0.5",
        port = "22",
        user = "gentle",
    )

    // ---- the record store ----

    @Test
    fun a_fresh_store_has_no_record() {
        assertNull(LastSessionStore(FakeStore()).load())
    }

    @Test
    fun a_saved_record_round_trips() {
        val store = FakeStore()
        LastSessionStore(store).save(record)
        assertEquals(record, LastSessionStore(store).load())
    }

    @Test
    fun a_missing_cwd_round_trips_as_null() {
        val store = FakeStore()
        LastSessionStore(store).save(record.copy(cwd = null))
        assertNull(LastSessionStore(store).load()?.cwd)
    }

    @Test
    fun clearing_removes_the_record() {
        val store = FakeStore()
        val sessions = LastSessionStore(store)
        sessions.save(record)
        sessions.clear()
        assertNull(sessions.load())
    }

    @Test
    fun a_garbage_stored_value_reads_as_no_record() {
        val store = FakeStore()
        store.map[LastSessionStore.KEY] = "not\ta\trecord"
        assertNull(LastSessionStore(store).load())
    }

    @Test
    fun a_tab_in_a_field_never_breaks_the_record() {
        val store = LastSessionStore(FakeStore())
        store.save(record.copy(cwd = "/a\tb", agentName = "x\ny"))
        val back = store.load()
        assertEquals("/a b", back?.cwd)
        assertEquals("x y", back?.agentName)
    }

    @Test
    fun a_wrong_field_count_reads_as_no_record() {
        val store = FakeStore()
        store.map[LastSessionStore.KEY] = "h\t22\tu\tw\tp\t/c"
        assertNull(LastSessionStore(store).load())
    }

    @Test
    fun a_blank_host_or_pane_reads_as_no_record() {
        val store = FakeStore()
        store.map[LastSessionStore.KEY] = " \t22\tu\tw\tp\t\tn"
        assertNull(LastSessionStore(store).load())
        store.map[LastSessionStore.KEY] = "h\t22\tu\tw\t \t\tn"
        assertNull(LastSessionStore(store).load())
    }

    // ---- the startup decision ----

    @Test
    fun no_record_means_no_restore() {
        assertEquals(RestoreDecision.None, SessionRestore.decide(null, listOf(savedHost)))
    }

    @Test
    fun a_record_matching_a_saved_host_restores_it() {
        assertEquals(
            RestoreDecision.Restore(savedHost, record),
            SessionRestore.decide(record, listOf(savedHost)),
        )
    }

    @Test
    fun a_renamed_saved_host_still_restores() {
        val renamed = savedHost.copy(name = "the new name")
        assertEquals(
            RestoreDecision.Restore(renamed, record),
            SessionRestore.decide(record, listOf(renamed)),
        )
    }

    @Test
    fun a_record_for_a_deleted_host_is_stale() {
        assertEquals(RestoreDecision.Stale, SessionRestore.decide(record, emptyList()))
    }

    @Test
    fun a_record_for_a_changed_user_is_stale() {
        assertEquals(
            RestoreDecision.Stale,
            SessionRestore.decide(record, listOf(savedHost.copy(user = "someone-else"))),
        )
    }

    @Test
    fun a_saved_host_with_surrounding_whitespace_still_restores() {
        // The form saves the host fields untrimmed; the record is written
        // trimmed. The match must not go stale over that difference.
        val padded = savedHost.copy(host = " 10.0.0.5 ", port = "22 ", user = " gentle")
        assertEquals(
            RestoreDecision.Restore(padded, record),
            SessionRestore.decide(record, listOf(padded)),
        )
    }

    @Test
    fun a_cleared_record_decides_none() {
        val store = LastSessionStore(FakeStore())
        store.save(record)
        store.clear()
        assertEquals(RestoreDecision.None, SessionRestore.decide(store.load(), listOf(savedHost)))
    }
}
