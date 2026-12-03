package com.gentlemanprogramming.gentlemobile.ui.session

import com.gentlemanprogramming.gentlemobile.R
import com.gentlemanprogramming.gentlemobile.core.AgentDto
import com.gentlemanprogramming.gentlemobile.core.AgentStatusDto
import com.gentlemanprogramming.gentlemobile.core.WorkspaceRowDto
import com.gentlemanprogramming.gentlemobile.ui.settings.SidebarSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The sidebar tree (issue #4 finding 3) and the settings that shape it: the
 *  spaces in the host's order or by attention, the agents in the host's order or
 *  by activity, and the tab name instead of the project title when asked. */
class SidebarTreeTest {

    private fun workspace(
        id: String,
        label: String,
        branch: String? = null,
        number: ULong = 0uL,
        status: AgentStatusDto = AgentStatusDto.IDLE,
    ) = WorkspaceRowDto(
        id = id,
        number = number,
        label = label,
        focused = false,
        status = status,
        branch = branch,
        agentCount = 0uL,
    )

    private fun agent(
        paneId: String,
        workspaceId: String,
        cwd: String? = "/home/x/project",
        seq: ULong = 0uL,
        tabId: String = "$workspaceId:t1",
    ) = AgentDto(
        name = "pi",
        kind = null,
        status = AgentStatusDto.IDLE,
        cwd = cwd,
        focused = false,
        paneId = paneId,
        workspaceId = workspaceId,
        tabId = tabId,
        stateChangeSeq = seq,
    )

    private fun tree(
        workspaces: List<WorkspaceRowDto>,
        agents: List<AgentDto>,
        settings: SidebarSettings = SidebarSettings(),
        tabLabels: Map<String, String> = emptyMap(),
        currentWorkspaceId: String = "",
        currentPaneId: String = "",
        collapsed: Set<String> = emptySet(),
    ) = SidebarTree.tree(
        workspaces = workspaces,
        agents = agents,
        tabLabels = tabLabels,
        currentWorkspaceId = currentWorkspaceId,
        currentPaneId = currentPaneId,
        settings = settings,
        collapsed = collapsed,
    )

    @Test
    fun `each space carries its agents in the host's order`() {
        val spaces = tree(
            workspaces = listOf(workspace("w1", "gentle-mobile", "main"), workspace("w2", "notes")),
            agents = listOf(agent("p2", "w2"), agent("p1", "w1"), agent("p3", "w1")),
        )
        assertEquals(2, spaces.size)
        assertEquals("w1", spaces[0].id)
        assertEquals("main", spaces[0].branch)
        assertEquals(listOf("p1", "p3"), spaces[0].agents.map { it.agent.paneId })
        assertEquals("w2", spaces[1].id)
        assertEquals(listOf("p2"), spaces[1].agents.map { it.agent.paneId })
    }

    @Test
    fun `the current space and pane are marked`() {
        val spaces = tree(
            workspaces = listOf(workspace("w1", "one"), workspace("w2", "two")),
            agents = listOf(agent("p1", "w1"), agent("p2", "w2")),
            currentWorkspaceId = "w2",
            currentPaneId = "p2",
        )
        assertFalse(spaces[0].current)
        assertTrue(spaces[1].current)
        assertFalse(spaces[0].agents[0].current)
        assertTrue(spaces[1].agents[0].current)
    }

    @Test
    fun `by default the spaces stay in the host's order`() {
        val spaces = tree(
            workspaces = listOf(
                workspace("idle", "idle", number = 1uL),
                workspace("blocked", "blocked", number = 2uL, status = AgentStatusDto.BLOCKED),
            ),
            agents = emptyList(),
        )
        assertEquals(listOf("idle", "blocked"), spaces.map { it.id })
    }

    @Test
    fun `sorting spaces puts the ones needing attention first`() {
        val spaces = tree(
            workspaces = listOf(
                workspace("unknown", "unknown", number = 1uL, status = AgentStatusDto.UNKNOWN),
                workspace("idle", "idle", number = 2uL, status = AgentStatusDto.IDLE),
                workspace("done", "done", number = 3uL, status = AgentStatusDto.DONE),
                workspace("working", "working", number = 4uL, status = AgentStatusDto.WORKING),
                workspace("blocked", "blocked", number = 5uL, status = AgentStatusDto.BLOCKED),
            ),
            agents = emptyList(),
            settings = SidebarSettings(sortSpaces = true),
        )
        assertEquals(listOf("blocked", "working", "done", "idle", "unknown"), spaces.map { it.id })
    }

    @Test
    fun `sorting agents puts the most recent activity first`() {
        val spaces = tree(
            workspaces = listOf(workspace("w1", "one")),
            agents = listOf(
                agent("old", "w1", seq = 3uL),
                agent("newest", "w1", seq = 67uL),
                agent("middle", "w1", seq = 20uL),
            ),
            settings = SidebarSettings(sortAgents = true),
        )
        assertEquals(listOf("newest", "middle", "old"), spaces[0].agents.map { it.agent.paneId })
    }

    @Test
    fun `tab names replace the project title only when the host has one`() {
        val agents = listOf(
            agent("p1", "w1", cwd = "/home/x/gentle-mobile", tabId = "t1"),
            agent("p2", "w1", cwd = "/home/x/other", tabId = "t2"),
        )
        val byProject = tree(workspaces = listOf(workspace("w1", "one")), agents = agents)
        assertEquals(listOf("gentle-mobile", "other"), byProject[0].agents.map { it.title })

        val byTab = tree(
            workspaces = listOf(workspace("w1", "one")),
            agents = agents,
            settings = SidebarSettings(useTabNames = true),
            tabLabels = mapOf("t1" to "develop"),
        )
        assertEquals(listOf("develop", "other"), byTab[0].agents.map { it.title })
    }

    @Test
    fun `a collapsed space stays folded`() {
        val spaces = tree(
            workspaces = listOf(workspace("w1", "one")),
            agents = listOf(agent("p1", "w1")),
            collapsed = setOf("w1"),
        )
        assertFalse(spaces[0].expanded)
        assertEquals(1, spaces[0].agents.size)
    }

    @Test
    fun `the space row carries its own status word`() {
        val spaces = tree(
            workspaces = listOf(
                workspace("blocked", "blocked", status = AgentStatusDto.BLOCKED),
                workspace("idle", "idle", status = AgentStatusDto.IDLE),
            ),
            agents = emptyList(),
        )
        assertEquals(R.string.status_needs_you, spaces[0].statusWord)
        assertNull(spaces[1].statusWord)
    }

    @Test
    fun `an empty query keeps every space`() {
        val spaces = tree(
            workspaces = listOf(workspace("w1", "gentle-mobile"), workspace("w2", "notes")),
            agents = emptyList(),
        )
        assertEquals(2, SidebarFilter.spaces(spaces, "  ").size)
    }

    @Test
    fun `the search matches a space, its branch or one of its agents`() {
        val spaces = tree(
            workspaces = listOf(
                workspace("w1", "gentle-mobile", "feat/sidebar"),
                workspace("w2", "notes"),
            ),
            agents = listOf(agent("p1", "w2", cwd = "/home/x/etl-web")),
        )
        assertEquals(listOf("w1"), SidebarFilter.spaces(spaces, "gentle").map { it.id })
        assertEquals(listOf("w1"), SidebarFilter.spaces(spaces, "feat/").map { it.id })
        assertEquals(listOf("w2"), SidebarFilter.spaces(spaces, "etl").map { it.id })
        assertTrue(SidebarFilter.spaces(spaces, "nothing-here").isEmpty())
    }

    @Test
    fun `the agents view lists every agent with the space it belongs to`() {
        val spaces = tree(
            workspaces = listOf(workspace("w1", "one"), workspace("w2", "two")),
            agents = listOf(agent("p1", "w1", cwd = "/x/alpha"), agent("p2", "w2", cwd = "/x/beta")),
        )
        val running = SidebarFilter.agents(spaces, "")
        assertEquals(listOf("alpha", "beta"), running.map { it.agent.title })
        assertEquals(listOf("one", "two"), running.map { it.spaceLabel })
    }

    @Test
    fun `with no agent running the agents view is empty`() {
        val spaces = tree(workspaces = listOf(workspace("w1", "one")), agents = emptyList())
        assertTrue(SidebarFilter.agents(spaces, "").isEmpty())
    }
}
