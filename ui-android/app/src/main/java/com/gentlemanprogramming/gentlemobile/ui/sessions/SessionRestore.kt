package com.gentlemanprogramming.gentlemobile.ui.sessions

import com.gentlemanprogramming.gentlemobile.pair.SavedHostEntry
import com.gentlemanprogramming.gentlemobile.ui.theme.KeyValueStore

/**
 * The open session a process kill would otherwise forget: the saved-host
 * identity plus the pane that was open. Written when a session opens,
 * cleared on every deliberate exit, read once on a cold start.
 */
data class LastSession(
    val host: String,
    val port: String,
    val user: String,
    val workspaceId: String,
    val paneId: String,
    val cwd: String?,
    val agentName: String,
)

/**
 * The persisted last-session record, one tab-separated line over the same
 * [KeyValueStore] every preference uses — beside the saved hosts. Tabs and
 * line breaks are stripped from the fields at save time, and anything
 * stored that does not parse back reads as "no record": a corrupted value
 * must never block the app from starting on the hosts list.
 */
class LastSessionStore(private val store: KeyValueStore) {

    fun load(): LastSession? {
        val fields = store.getString(KEY)?.split('\t') ?: return null
        if (fields.size != 7) return null
        val (host, port, user, workspaceId, paneId) = fields
        if (host.isBlank() || paneId.isBlank()) return null
        return LastSession(
            host = host,
            port = port,
            user = user,
            workspaceId = workspaceId,
            paneId = paneId,
            cwd = fields[5].ifEmpty { null },
            agentName = fields[6],
        )
    }

    fun save(session: LastSession) {
        val fields = listOf(
            session.host,
            session.port,
            session.user,
            session.workspaceId,
            session.paneId,
            session.cwd.orEmpty(),
            session.agentName,
        )
        store.putString(KEY, fields.joinToString("\t") { clean(it) })
    }

    /** An empty stored value stands for "no record": the store has no
     *  remove, and a stale record must never resurrect a closed session. */
    fun clear() {
        store.putString(KEY, "")
    }

    companion object {
        const val KEY = "last_session_v1"

        private fun clean(field: String): String =
            field.replace('\t', ' ').replace('\n', ' ')
    }
}

/** What a cold start does about the last-session record. */
sealed interface RestoreDecision {
    /** No record: land on the hosts list, as always. */
    data object None : RestoreDecision

    /** The record no longer matches a saved host: clear it and land on the
     *  hosts list. */
    data object Stale : RestoreDecision

    /** Reconnect [host] and reopen [session]'s pane. */
    data class Restore(val host: SavedHostEntry, val session: LastSession) : RestoreDecision
}

object SessionRestore {

    /**
     * The startup decision. A record restores only the host it was written
     * against: the address (host, port) and user must still be saved — the
     * name may differ, a rename keeps the address. Anything else is stale
     * and must be cleared, never retried.
     */
    fun decide(record: LastSession?, savedHosts: List<SavedHostEntry>): RestoreDecision {
        if (record == null) return RestoreDecision.None
        // The form saves its fields untrimmed while the record is written
        // trimmed, so the match normalizes both sides or it goes stale over
        // a stray space.
        val host = savedHosts.firstOrNull {
            it.host.trim().equals(record.host, ignoreCase = true) &&
                it.port.trim() == record.port &&
                it.user.trim() == record.user
        } ?: return RestoreDecision.Stale
        return RestoreDecision.Restore(host, record)
    }
}
