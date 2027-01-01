package me.whynbnb.dudu.ui.screens.Terminal

enum class TerminalTabMode {
    Classic,
    Strip,
}

enum class TerminalTabPlacement {
    Top,
    Bottom,
    Sidebar,
}

enum class TerminalToolboxMode {
    Floating,
    SidebarLeft,
    SidebarRight,
    ;

    val isSidebar: Boolean
        get() = this != Floating
}
