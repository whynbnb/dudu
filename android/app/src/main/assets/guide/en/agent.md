## Program status badges
Programs can report activity with OSC 7501. Dudu parses those reports and shows program icons and status badges on tabs and in the terminal. Statuses distinguish working, waiting for you, needs permission/question/sign-in, done and failed. If a program does not send OSC 7501, its status cannot be detected automatically.

## Notifications
When a program requests attention, Dudu posts a local notification on the Program status channel. Notifications include quick actions when possible: open the tab, inline reply, send Enter, send Esc and dismiss. The foreground SSH session notification keeps active sessions alive and offers Disconnect.

Programs can also send standard desktop notifications through OSC 9/99/777. These appear on the Terminal notifications channel.

On first use Android may ask for notification permission. Allow it if you want background status and session notifications.

## Agent inbox
Open Agents from the terminal toolbox to see the cross-host attention inbox. It aggregates sessions that need you, have an error, finished or are working, across hosts. Each row offers Open to switch to that tab and Enter/Esc actions to answer or interrupt quickly. An empty inbox means no active program status has been reported yet.

## Multiline prompts and attachments
Agents often need structured or multiline input:
- Use Multiline editor to compose, tidy (normalize line endings, trim trailing spaces, collapse blank runs) and send a prompt.
- Recent prompts are kept in history for quick reuse.
- Attach file uploads a local file over SFTP to the current working directory and inserts the quoted path.
- Paste image uploads an image from the clipboard and inserts its path.
- Multi-line clipboard pastes are intercepted by the Edit before paste editor so you can review them first.

## Git review
Open Git review from the toolbox on a saved SSH host. It runs in the active tab's current directory and shows the branch, porcelain working-tree status and unstaged diff. Use Refresh after changing files. The panel reports when the directory is not a git repository or when no unstaged diff exists.

## Hosted previews
Quick select detects localhost and IP addresses on screen and opens them in the external browser. In-app localhost preview with automatic port forwarding is not implemented yet; forward the port manually in the host profile if you need to reach a dev server.
