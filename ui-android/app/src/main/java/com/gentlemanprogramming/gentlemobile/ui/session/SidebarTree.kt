package com.gentlemanprogramming.gentlemobile.ui.session

import androidx.annotation.StringRes
import com.gentlemanprogramming.gentlemobile.core.AgentDto
import com.gentlemanprogramming.gentlemobile.core.AgentStatusDto
import com.gentlemanprogramming.gentlemobile.core.WorkspaceRowDto
import com.gentlemanprogramming.gentlemobile.ui.AgentRowModel
import com.gentlemanprogramming.gentlemobile.ui.settings.SidebarSettings
import com.gentlemanprogramming.gentlemobile.ui.workspaces.WorkspacesModel

/**
 * The sidebar's tree (issue #4 finding 3): every space carries its branch, its own
 * status word and its agents underneath, and the settings decide both orders and
 * the names. Pure, so the shape and the settings are pinned by a test instead of by
 * reading the composable.
 */
object SidebarTree {

    /** One space and the agents under it. */
    data class Space(
        val id: String,
        val label: String,
        val branch: String?,
        /** The space's own status word, or null when there is nothing worth saying. */
        @StringRes val statusWord: Int?,
        val current: Boolean,
        val expanded: Boolean,
        val agents: List<Agent>,
    )

    /** One agent row, already named the way the settings asked for. */
    data class Agent(
        val agent: AgentDto,
        val title: String,
        val current: Boolean,
    )

    /**
     * @param tabLabels the host's tab labels by tab id, so "use tab names" can show
     *   the multiplexer's own name for the agent's tab.
     * @param collapsed the spaces the person folded away: expansion is UI state and
     *   the tree only reflects it.
     */
    fun tree(
        workspaces: List<WorkspaceRowDto>,
        agents: List<AgentDto>,
        tabLabels: Map<String, String>,
        currentWorkspaceId: String,
        currentPaneId: String,
        settings: SidebarSettings,
        collapsed: Set<String> = emptySet(),
    ): List<Space> {
        val spaces = if (settings.sortSpaces) workspaces.sortedWith(attentionFirst()) else workspaces
        return spaces.map { workspace ->
            val own = agents.filter { it.workspaceId == workspace.id }
            val ordered = if (settings.sortAgents) own.sortedByDescending { it.stateChangeSeq } else own
            Space(
                id = workspace.id,
                label = workspace.label,
                branch = workspace.branch,
                statusWord = WorkspacesModel.statusWordRes(workspace.status),
                current = workspace.id == currentWorkspaceId,
                expanded = workspace.id !in collapsed,
                agents = ordered.map { agent ->
                    Agent(
                        agent = agent,
                        title = titleFor(agent, tabLabels, settings),
                        current = agent.paneId == currentPaneId,
                    )
                },
            )
        }
    }

    private fun titleFor(
        agent: AgentDto,
        tabLabels: Map<String, String>,
        settings: SidebarSettings,
    ): String {
        val projectTitle = AgentRowModel.projectTitle(agent.cwd, agent.name)
        if (!settings.useTabNames) return projectTitle
        return tabLabels[agent.tabId]?.takeIf { it.isNotBlank() } ?: projectTitle
    }

    /** Blocked first — that is the space asking for a human — then working, done,
     *  idle and unknown; the host's own number keeps ties stable. */
    private fun attentionFirst(): Comparator<WorkspaceRowDto> =
        compareBy<WorkspaceRowDto> { priority(it.status) }.thenBy { it.number }

    private fun priority(status: AgentStatusDto): Int = when (status) {
        AgentStatusDto.BLOCKED -> 0
        AgentStatusDto.WORKING -> 1
        AgentStatusDto.DONE -> 2
        AgentStatusDto.IDLE -> 3
        AgentStatusDto.UNKNOWN -> 4
    }
}

/** The drawer's two views (issue #4 finding 2): the spaces as a tree, or the agents
 *  that are running right now, from every space. */
enum class SidebarView { SPACES, AGENTS }

/** What the drawer shows for one search box and one view. Pure, so the filtering
 *  and the empty state are pinned by a test instead of by trying the app. */
object SidebarFilter {

    /** Spaces whose own name or one of whose agents matches the query, keeping the
     *  tree's order. An empty query keeps everything. */
    fun spaces(spaces: List<SidebarTree.Space>, query: String): List<SidebarTree.Space> {
        val needle = query.trim()
        if (needle.isEmpty()) return spaces
        return spaces.filter { space ->
            space.label.contains(needle, ignoreCase = true) ||
                space.branch?.contains(needle, ignoreCase = true) == true ||
                space.agents.any { it.title.contains(needle, ignoreCase = true) }
        }
    }

    /** The running agents for the agents view: every agent the host reports, in the
     *  tree's own order, with the space it belongs to. */
    fun agents(spaces: List<SidebarTree.Space>, query: String): List<RunningAgent> {
        val needle = query.trim()
        return spaces.flatMap { space ->
            space.agents
                .filter { needle.isEmpty() || it.title.contains(needle, ignoreCase = true) }
                .map { RunningAgent(spaceLabel = space.label, agent = it) }
        }
    }

    data class RunningAgent(val spaceLabel: String, val agent: SidebarTree.Agent)
}
