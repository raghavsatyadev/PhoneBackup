# Settings for AI agents

Every PhoneBackup setting lives in one JSON file. The format is
[settings.schema.json](settings.schema.json); [settings.example.json](settings.example.json) is an
example. PhoneBackup is offline and has no account, so this file is the whole configuration.

The schema describes every setting: what it does, its allowed values and its default.
[settings.defaults.json](settings.defaults.json) has the settings at their fresh-install values, a
starting point to fill in. Its `servers` list is empty, which removes every saved PC; `uploadDir` is
left out. Importing a file overwrites every setting it lists, so use the defaults file whole only on
a fresh install; on an install already in use, ask for `settings.current.json` (below) and start from
it, or send only the settings to change. On a fresh install, open the app once first so its settings folder exists.

The file holds the saved PCs (`servers`: name, address, pairing token, the PC's id, and which one
gets photos) and, in the PC app only, `uploadDir`, the folder photos from phones are saved in.
`servers` replaces the whole list; leave it out to keep the list as it is. The pairing tokens are
in plain text, so keep the file private. The album and tags typed on the share screen are not in it.

## PC app

The PC app uses the same files in its config folder: `%APPDATA%\phonebackup` on Windows,
`~/Library/Application Support/phonebackup` on macOS, `~/.config/phonebackup` on Linux (the folder
that also holds the server's `upload_token`). While the app runs:

- Make an empty `settings-export.request` there to get `settings.current.json`, which holds every
  setting in plain text. It is written within about 3 seconds and deleted about a minute later. The
  app writes it only when the request file is there, and removes a leftover copy at startup.
- Write `settings-import.json` there; it is applied within about 3 seconds, the result goes to
  `settings-import.result.json`, and the dropped file is deleted.

`uploadDir` must be a full folder path the PC can write to; the change goes through the server on
the same PC, as it does when it is changed in the app. The phone ignores `uploadDir`.

On the PC, a `servers` list without "This PC" removes it only until the app restarts, when it is added
again. `uploadDir` is missing from `settings.current.json` when the server was not running yet; it
appears in the next export once the server runs.

## Android over adb

The app reads and writes the file in its own external files folder. Only the app and adb can write
there, so no permission or exported component is involved.

```sh
PKG=io.github.raghavsatyadev.phonebackup   # debug builds: io.github.raghavsatyadev.phonebackup.debug
DIR=/sdcard/Android/data/$PKG/files

# Read every current setting: ask, open the app, and pull the file while the app is on screen
adb shell touch $DIR/settings-export.request
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
adb pull $DIR/settings.current.json

# Change settings: send only the fields to change, or a whole exported file
adb push my-settings.json $DIR/settings-import.json
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1   # applied when the app resumes

# Check what happened
adb pull $DIR/settings-import.result.json
```

`settings-import.result.json` looks like
`{"ok": true, "applied": ["..."], "ignored": [], "errors": []}`. A field that fails a check is
listed in `errors` and skipped; the other fields still apply. Unknown keys are listed in `ignored`.
The dropped file is deleted after the import.

`settings.current.json` is plain text, so the app writes it only when `settings-export.request` is
there, and deletes it when the app leaves the screen.

The folder is created the first time the app starts, so open the app once before the first push. If
the app is already on screen, send it to the background and back to apply a new file.
