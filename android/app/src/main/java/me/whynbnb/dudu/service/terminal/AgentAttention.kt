package me.whynbnb.dudu.service.terminal

import me.whynbnb.dudu.plugin.api.ProgramStatus

/** A tab that currently reports a program/agent state worth showing in the attention inbox. */
data class AgentAttentionItem(
    val tabId: String,
    val label: String,
    val hostLabel: String,
    val status: ProgramStatus,
)
