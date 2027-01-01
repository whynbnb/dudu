package me.whynbnb.dudu.service.terminal

/** True when a tab has no live connection and activating it should start a new one. */
internal fun SessionStatus.isClosedConnection(): Boolean =
    this == SessionStatus.Disconnected || this == SessionStatus.Error
