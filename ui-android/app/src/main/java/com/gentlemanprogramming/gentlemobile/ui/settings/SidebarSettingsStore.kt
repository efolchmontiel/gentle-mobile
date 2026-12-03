package com.gentlemanprogramming.gentlemobile.ui.settings

import com.gentlemanprogramming.gentlemobile.ui.theme.KeyValueStore

/** The sidebar's switches (issue #4): the three the phone can honour today. Two
 *  more need host data that does not exist (see the Settings card), and "mostrar
 *  paneles sin anidar" needs the panes of every space, which the app does not hold.
 *  The desktop's own set, minus what cannot mean anything on a phone — "Abrir por defecto" is "show the sidebar
 *  when there is room next to the terminal", and a phone has no room next to it.
 *  Defaults are today's behaviour, so nothing changes until a switch is flipped. */
data class SidebarSettings(
    val sortAgents: Boolean = false,
    val sortSpaces: Boolean = false,
    val useTabNames: Boolean = false,
)

/** The persisted sidebar settings, over the same [KeyValueStore] every preference
 *  uses. A garbage stored value falls back to the default, never a crash. */
class SidebarSettingsStore(private val store: KeyValueStore) {

    fun load(): SidebarSettings = SidebarSettings(
        sortAgents = store.getString(KEY_SORT_AGENTS) == "true",
        sortSpaces = store.getString(KEY_SORT_SPACES) == "true",
        useTabNames = store.getString(KEY_USE_TAB_NAMES) == "true",
    )

    fun save(settings: SidebarSettings) {
        store.putString(KEY_SORT_AGENTS, settings.sortAgents.toString())
        store.putString(KEY_SORT_SPACES, settings.sortSpaces.toString())
        store.putString(KEY_USE_TAB_NAMES, settings.useTabNames.toString())
    }

    companion object {
        const val KEY_SORT_AGENTS = "sb_sort_agents"
        const val KEY_SORT_SPACES = "sb_sort_spaces"
        const val KEY_USE_TAB_NAMES = "sb_use_tab_names"
    }
}
