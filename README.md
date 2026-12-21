<p align="center">
  <img src="fartcon.png" alt="Tether Logo" width="200" />
</p>

<h1 align="center">Tether</h1>

<p align="center">
  Android app for managing PS4 consoles over Wi-Fi. Sends payloads, manages PKGs via FTP, launches installed apps, and captures kernel logs.
</p>

## Overview

PS4 Ctl connects to your PS4 console over Wi-Fi and provides a unified interface for:

- **Payloads**: Send custom payloads (`.bin`/`.elf`) to GoldHEN or similar loaders
- **PKGs**: Upload and install PS4 packages via FTP or Remote Package Installer API
- **Apps**: List installed homebrew apps and launch them with proper user ID handling
- **Klog**: Live capture of PS4 kernel logs for debugging payloads

The app patches the DirectPackageInstaller payload to support:
- Launching apps with `@APPID` prefix (requires user service initialization)
- Installing PKGs from PS4 disk paths (experimental, requires local patch)

## Features

### Payload Management
- Import payloads from Android storage
- Send payloads to connected PS4 via TCP
- Launch payloads with proper user service initialization (fixes launch crashes on GoldHEN)

### Package Management
- **FTP**: Full file browser with upload/delete
  - List packages on `/data/pkg` or custom directory
  - Upload multiple files at once
  - Delete packages
- **One-tap install**: Send phone files directly to PS4 via HTTP server + Remote Package Installer
- **Local install**: Install PKGs already on PS4 (experimental, requires payload patch)

### App Management
- List installed apps from `/user/app` via FTP
- Launch apps using `@APPID` prefix
- App titles are read from `param.sfo` metadata

### Console Management
- Add PS4 consoles with IP, payload port, klog port, and FTP port
- Scan for open ports (2121, 3232, 12800, 744, 1337, 8080)
- Live connection status display

### Kernel Log (klog)
- Live capture of PS4 kernel logs via TCP
- Real-time filtering
- Save logs to Android storage
- Auto-detects payload crashes and displays summary

## Requirements & Setup

### PS4 Console
- **Firmware**: Any (tested on GoldHEN 2.0+)
- **Payload Server**: GoldHEN or similar with PayLoader Server enabled
  - Go to **Servers Settings** → toggle **PayLoader Server** OFF then ON
  - Do NOT use the "Refresh/Scan" button before sending payloads
- **Network**: Both PS4 and Android device must be on the same Wi-Fi network

### Android Device
- **OS**: Android 8.0+ (required for Kotlin Compose)
- **Permissions**: Internet, Network State
- **Storage**: Required for importing payloads and PKGs

## Installation

### Build from Source

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd Tether
   ```

2. **Build the APK**
   ```bash
   ./gradlew assembleDebug
   ```

3. **Install the APK**
   - Transfer `app/build/outputs/apk/debug/app-debug.apk` to your Android device
   - Install using your file manager or `adb install app-debug.apk`

### Required Payload File

The app requires a patched `payload.bin` file in `app/src/main/assets/payload.bin`. This file is built from DirectPackageInstaller:

```bash
# Build the payload (requires DirectPackageInstaller source)
cd tools
python3 patch_payload.py main.c
make
cp payload.bin ../app/src/main/assets/payload.bin
cd ..
```

**Note**: CI builds include the pre-patched payload. For local builds, ensure `tools/patch_payload.py` has been run and the patched payload is placed in `app/src/main/assets/payload.bin`.

## Usage

### 1. Add a Console

1. Open PS4 Ctl
2. Go to **CONSOLES** tab
3. Click **SCAN** to detect open ports (optional)
4. Enter console IP (e.g., `192.168.1.50`)
5. Set ports:
   - **Payload Port**: Default 9090 (GoldHEN default)
   - **Klog Port**: Default 3232 (kernel log)
   - **FTP Port**: Default 2121
6. Click **ADD**

### 2. Send a Payload

1. Go to **PAYLOADS** tab
2. Click **IMPORT** and select a `.bin` or `.elf` file
3. Select your console from the list
4. Click **SEND**
5. Check the klog tab for success/failure messages

### 3. Install PKGs

#### Method A: FTP Upload
1. Go to **PKGS** tab
2. Select your console
3. Set the target directory (default: `/data/pkg`)
4. Click **UPLOAD** to select multiple files from Android storage
5. Files appear in the list with install buttons

#### Method B: One-tap Install (Phone → PS4)
1. Go to **PKGS** tab
2. Select your console
3. Click **PUSH** and select PKG files from Android storage
4. App automatically:
   - Starts HTTP server on phone
   - Sends files to PS4 via Remote Package Installer API
   - Shows progress and status

#### Method C: Local Install (PS4 Disk → PS4)
1. Go to **PKGS** tab
2. Select your console
3. Click **REFRESH** to list files on PS4
4. Click **INST** on a package to install it from PS4 disk
5. **Note**: This requires the local-install patch in payload.bin

### 4. Launch Apps

1. Go to **APPS** tab
2. Click **REFRESH** to list installed apps
3. Click **LAUNCH** on any app

The app uses the `@APPID` prefix to launch apps with proper user ID handling. If the payload lacks this patch, launch will fail.

### 5. Capture Kernel Logs

1. Go to **KLOG** tab
2. Click **CONNECT**
3. Logs appear in real-time with live filtering
4. Click **SAVE** to export logs to Android storage
5. Click **DISCONNECT** to stop capturing

**Crash Detection**: After launching a payload, the klog tab automatically searches for crash information (signal, reason, RIP, RAX) and displays it if a crash occurs.

## Technical Details

### Payload Patching

The app patches DirectPackageInstaller's `main.c` to support:

- **`@APPID`**: Launch installed apps using `sceSystemServiceLaunchApp`
  - Initializes user service (`libSceUserService.sprx`)
  - Retrieves foreground user ID
  - Uses fallback to initial user ID if unavailable

- **`/path/to/pkg`**: Install PKG from PS4 disk
  - Optional: Copy file to `/user/data/dpi_copy.pkg` first (when KEEP PKG is ON)
  - Calls `sceAppInstUtilAppInstallPkg(path, 0)`

- **HTTP URLs**: Normal BGFT download path

### Port Usage

| Port | Purpose |
|------|---------|
| 9090 | Payload loader (TCP) |
| 3232 | Kernel log (TCP) |
| 2121 | FTP server (PS4) |
| 9898 | HTTP file server (Android) |
| 12800 | Remote Package Installer API (HTTP) |

### File Transfer

- **FTP**: Full read/write support with progress tracking
- **HTTP Server**: Range support for large files (important for PKG installation)
- **File Size**: Shows file sizes in B/KB/MB/GB format

## Troubleshooting

### Payload Refused
**Error**: `loader refused`

**Solution**:
1. Go to PS4 **Servers Settings**
2. Toggle **PayLoader Server** OFF then ON
3. Wait 5 seconds
4. Retry sending payload in PS4 Ctl (do NOT use REFRESH/SCAN first)

### App Launch Crash
**Error**: App crashes immediately after launch

**Solution**: Ensure you're using a build with the user service patch applied. The latest CI builds include this fix.

### FTP Connection Failed
**Error**: `FTP: connection refused` or `FTP: timeout`

**Solution**:
1. Verify PS4 is connected to the same Wi-Fi network
2. Check FTP port (default 2121) is open in GoldHEN settings
3. Try scanning ports from the CONSOLES tab

### No Apps Listed
**Solution**:
1. Verify FTP connection works
2. Go to `/user/app` directory
3. Apps must match pattern `XXXXX` (4 uppercase letters + 5 digits)

## Project Structure

```
Tether/
├── app/
│   └── src/main/
│       ├── java/com/example/ps4ctl/
│       │   ├── AppVm.kt          # Main view model
│       │   ├── Dpi.kt            # Payload runner
│       │   ├── Ftp.kt            # FTP client
│       │   ├── HttpHost.kt       # HTTP file server
│       │   ├── MainActivity.kt   # UI layout
│       │   ├── Ps4Client.kt      # Network utilities
│       │   └── Sfo.kt            # Param.SFO parser
│       └── assets/
│           └── payload.bin       # Patched DirectPackageInstaller
├── tools/
│   └── patch_payload.py          # Payload patching script
├── build.gradle.kts              # Gradle build config
└── README.md
```

## License

This project uses DirectPackageInstaller as a base. See original license.

## Credits

- **DirectPackageInstaller**: https://github.com/marcussacana/DirectPackageInstaller
- **GoldHEN**: https://github.com/TheOfficialFloW/GoldHEN


