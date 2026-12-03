package com.gentlemanprogramming.gentlemobile.ui.settings

import com.gentlemanprogramming.gentlemobile.ui.theme.KeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The sidebar's six real switches: today's behaviour as the default, one
 *  round trip through a single store, and a garbage value falling back to the
 *  default instead of crashing. */
class SidebarSettingsStoreTest {

    private class FakeStore : KeyValueStore {
        val map = mutableMapOf<String, String>()
        override fun getString(key: String): String? = map[key]
        override fun putString(key: String, value: String) {
            map[key] = value
        }
    }

    @Test
    fun the_defaults_preserve_today_s_behaviour() {
        val defaults = SidebarSettings()
        assertFalse(defaults.sortAgents)
        assertFalse(defaults.sortSpaces)
        assertFalse(defaults.useTabNames)
    }

    @Test
    fun a_saved_setting_survives_the_round_trip() {
        val store = FakeStore()
        val settings = SidebarSettingsStore(store)
        val all = SidebarSettings(
            sortAgents = true,
            sortSpaces = true,
            useTabNames = true,
        )
        settings.save(all)
        assertEquals(all, settings.load())
    }

    @Test
    fun each_switch_is_written_under_its_own_key() {
        val store = FakeStore()
        SidebarSettingsStore(store).save(SidebarSettings(useTabNames = true))
        assertEquals("true", store.map[SidebarSettingsStore.KEY_USE_TAB_NAMES])
        assertEquals("false", store.map[SidebarSettingsStore.KEY_SORT_AGENTS])
    }

    @Test
    fun a_garbage_value_falls_back_to_the_default() {
        val store = FakeStore()
        store.putString(SidebarSettingsStore.KEY_SORT_AGENTS, "maybe")
        assertFalse(SidebarSettingsStore(store).load().sortAgents)
    }

    @Test
    fun an_empty_store_loads_the_defaults() {
        assertEquals(SidebarSettings(), SidebarSettingsStore(FakeStore()).load())
    }
}
