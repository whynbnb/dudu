## Opening Files
For SSH and Tailscale SSH hosts, switch to Files from the toolbox or the terminal tab bar. The file browser starts at the remote home directory for the connection and supports pull-to-refresh style reloading and a filter field.

Local shell sessions do not support SFTP files.

## Browsing and file actions
- Tap a folder to enter it; use the breadcrumb/up control to go back.
- Tap a file to open it. Text files open in the editor; images, Markdown and logs open in the preview sheet with an option to open externally.
- Use the action menu for rename, delete, permissions and new file/folder.
- Permissions accepts an octal mode such as 644 for files or 755 for scripts and folders.
- Long-press or use Select to enter multi-select mode, then copy or move selected items to a destination folder. Copying and moving are queued transfers.

## Editing and previews
The remote editor saves directly to the server. It highlights common languages and provides Find & jump tools: search text, replace all, and go to a line number. Large or binary files are rejected with a message instead of opening as text.

File preview supports images, Markdown (with Preview/Source toggle) and text/log files. When inline preview is not possible, use Open with to hand the file to another app.

## Uploads, folder upload and downloads
Use the upload actions in the Files screen:
- Upload files opens the system picker for one or more files.
- Upload folder recursively uploads a directory tree.
- Tap a file action or use the preview's download action to save locally through the system file picker.
- Downloads can stream directly to a local destination.
- Conflict handling asks whether to Replace, Keep both or Skip existing files; folder conflicts offer merge/replace, keep both or skip folder.

All transfers run through a background transfer queue with progress. Open Queue to see queued, in progress, done, failed and cancelled items. You can cancel a running transfer, retry a failed one, or resume a partially completed upload/download. Finished items can be cleared from the queue.

## Folder ZIP export
Folders can be exported recursively as a ZIP archive through the file action. This is convenient for downloading a whole project or log directory without selecting files individually.

## Share sheet and attachments
Sharing text to Dudu inserts it into the active terminal. Sharing one or more files uploads them over SFTP to the active session's working directory and inserts the shell-quoted path or paths. If no session is open, Dudu asks you to open one first.

From the terminal toolbox, Attach file picks a file, uploads it to the current PWD and inserts the path; Paste image does the same for an image on the clipboard.

## Limits
This version does not expose SFTP as a system DocumentsProvider, does not mirror/sync folders automatically, and does not copy directly from one host to another. Download the files locally or use an intermediate archive if you need to move them between hosts.
