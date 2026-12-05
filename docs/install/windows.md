# Install on Windows

## Requirements and download

Use Windows 10 or later on x64. Choose the stable installer when available, or the portable ZIP, through [the download channels](README.md#get-the-package). The x64 package is a native executable that needs no Java; the ARM64 package includes Java. Login requires Microsoft Edge WebView2 Runtime.

## Install and verify

1. [Verify the checksum](README.md#verify-a-download).
2. Run the installer, or extract the complete portable ZIP to a writable directory. To keep settings, the library and caches in a `.auvora` folder beside `Auvora.exe`, create an empty `portable.txt` next to it now, before the first launch. See [portable mode](../desktop.md#portable-mode).
3. Launch Auvora and check playback and login.
4. Restart and confirm that saved credentials return.

Keep the extracted runtime and helper files with the executable. A portable ZIP does not register an installed application or Start Menu entry.

## Scoop

The [Auvora bucket](https://github.com/zeen112/scoop-bucket) installs the portable ZIP for x64 or ARM64 and follows stable releases:

```powershell
scoop bucket add auvora https://github.com/zeen112/scoop-bucket
scoop install auvora/auvora
```

Scoop adds a Start Menu shortcut. Update with `scoop update auvora` and remove with `scoop uninstall auvora`. The in-app updater does not install over a Scoop copy.

## Update and uninstall

Back up first. Registered installations can use the stable installer update in settings. Portable installations replace their extracted directory after quitting. In portable mode, copy `portable.txt` and the `.auvora` folder into the new directory before launching it; otherwise the new copy uses the user profile instead. See [desktop updates](../desktop.md#updates-and-restore).

Uninstall a registered copy through Windows Settings, Apps. For portable copies, delete the extracted directory and shortcuts. Profile data and music outside it can remain. Sign out first if removing saved credentials.

## Common problems

Confirm the source and checksum before allowing a blocked download. Do not disable Windows security globally. For failed login, check WebView2 Runtime and the bundled helper. Include the [desktop log](../desktop.md#logs-and-profiling) in a failure report.
