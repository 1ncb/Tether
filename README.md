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
- **Apps**: List installed homebrew apps and launch them with proper user ID handling (DO NOT USE THIS, IT CURRENTLY CRASHES YOUR CONSOLE)
- **Klog**: Live capture of PS4 kernel logs for debugging payloads

The app patches the DirectPackageInstaller payload to support:
- Launching apps with `@APPID` prefix (requires user service initialization)
- Installing PKGs from PS4 disk paths (experimental, requires local patch)

## Recent Fixes

### 2026-12-22
Fixed console discovery feature:
1. **AppVm.kt**: Fixed console discovery to properly add discovered consoles to the list (was modifying local variable instead of class property)
2. **DdpDiscovery.kt**: Improved error handling and response tracking for DDP protocol
3. **Compilation fixes**: Fixed Kotlin compilation errors (val/var reassignment, deprecated API usage, named arguments)

**Note**: Make sure your PS4 console has PayLoader Server enabled and is on the same Wi-Fi network as your Android device. The DDP discovery sends a broadcast request on UDP port 987 and waits for PS4 responses.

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
- Auto-scroll to latest logs
- Log size management (auto-trims old entries)

### Console Discovery
- **DDP Protocol**: PlayStation Device Discovery Protocol over UDP 987
- Auto-discover PS4 consoles on local network
- Parse console name, IP, and system information
- Auto-add discovered consoles to list

### Remote Control
- **Second Screen Protocol**: Full remote control over TCP
- Wake up PS4 from sleep
- Send PS button presses
- Full D-pad control (UP, DOWN, LEFT, RIGHT)
- Full face button control (CIRCLE, X, TRIANGLE, SQUARE)
- OPTION button support
- Hold duration control for key presses
- Credential-based authentication

### Credential Management
- Store console credentials locally
- Auto-fill credentials for selected console
- Secure credential storage using Android SharedPreferences
- Per-console credential support

### Keep PKG Feature
- Option to copy PKG before installation
- Requires 2x storage space
- Prevents installation from moving original file
- Useful for testing without affecting installed packages

### Progress Tracking
- Upload/download progress bars
- File size formatting (B/KB/MB/GB)
- Real-time status updates
- Error messages with troubleshooting hints

### Advanced Features
- **Multiple console support**: Add and manage multiple PS4 consoles
- **Port scanning**: Scan common ports to find open loaders
- **Live status**: Real-time connection status for each console
- **Filtering**: Filter klog output by keyword
- **Batch operations**: Upload multiple files at once
- **Custom directories**: Set custom FTP directory for PKG management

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

| Port | Purpose | Protocol |
|------|---------|----------|
| 9090 | Payload loader (GoldHEN) | TCP |
| 3232 | Kernel log capture | TCP |
| 2121 | FTP server (PS4) | TCP |
| 9898 | HTTP file server (Android) | HTTP |
| 12800 | Remote Package Installer API | HTTP |
| 987 | PlayStation Device Discovery Protocol (DDP) | UDP |
| 1987 | DDP host request port | TCP |

### File Transfer

- **FTP**: Full read/write support with progress tracking
  - List directory contents
  - Download files
  - Upload files
  - Delete files
  - Custom directory support
  - Progress callbacks
- **HTTP Server**: Range support for large files (important for PKG installation)
  - Supports byte ranges for large file downloads
  - Multi-part/form-data upload support
- **File Size**: Shows file sizes in B/KB/MB/GB format

### Payload Protocol

The app sends payloads over TCP using the following format:

1. **Connection**: Connect to `IP:PORT` (default 9090)
2. **Handshake**: Send payload data (binary)
3. **Response**: Receive status code (200 = success, 400 = error)

### Remote Control Protocol

Second Screen Protocol implementation:

1. **Connect**: Establish TCP connection with authentication
2. **Wake Up**: Send wake-up packet to PS4
3. **Key Press**: Send button press with hold duration
4. **PS Button**: Send PS button press

### DDP Protocol Details

PlayStation Device Discovery Protocol (UDP 987):

**Request Format**:
```
SRCH * HTTP/1.1
device-discovery-protocol-version:00030010
client-type:vr
host-id:aa:bb:cc:dd:ee:ff
host-type:ps4
host-name:probe
host-request-port:1987
```

**Response Format**:
```
HTTP/1.1 200 Ok
host-id:78C8814D1207
host-type:PS4
host-name:PIRATE-STATION-4
host-request-port:997
device-discovery-protocol-version:00020020
system-version:13520001
```

**Timeout**: 3000ms default discovery timeout

### Package Installation Methods

1. **FTP Upload**: Upload file to PS4, then install from `/data/pkg`
2. **One-tap Install**: Direct installation via Remote Package Installer API
3. **Local Install**: Install file already on PS4 disk (experimental)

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
4. Refresh the app list

### Klog Not Capturing
**Error**: No logs appearing or connection fails

**Solution**:
1. Verify klog port (default 3232) is open in GoldHEN settings
2. Check that PayLoader Server is enabled
3. Try scanning ports from CONSOLES tab
4. Verify console IP and port settings

### Payload Installation Fails
**Error**: Payload fails to install or crashes

**Solution**:
1. Ensure PayLoader Server is enabled (OFF then ON)
2. Do NOT use REFRESH/SCAN before sending payload
3. Check that the payload file is valid (not corrupted)
4. Verify console IP and port settings
5. Check klog for error messages

### Keep PKG Fails
**Error**: Installation fails when Keep PKG is ON

**Solution**:
1. Ensure PS4 has enough storage (requires 2x space)
2. Check PS4 storage space
3. Try with Keep PKG OFF first

### App Won't Launch
**Error**: App crashes immediately after launch

**Solution**:
1. Ensure you're using a build with the user service patch
2. Check klog for crash information
3. Verify the app ID is correct
4. Try launching from `/user/app` directly via FTP

## Development

### Project Structure

```
Tether/
├── app/
│   └── src/main/
│       ├── java/com/example/ps4ctl/
│       │   ├── AppVm.kt          # Main view model
│       │   ├── Dpi.kt            # Payload runner
│       │   ├── DdpDiscovery.kt   # DDP protocol implementation
│       │   ├── Ftp.kt            # FTP client
│       │   ├── HttpHost.kt       # HTTP file server
│       │   ├── MainActivity.kt   # UI layout
│       │   ├── Ps4Client.kt      # Network utilities
│       │   ├── Sfo.kt            # Param.SFO parser
│       │   └── SecondScreenProtocol.kt  # Remote control protocol
│       └── assets/
│           └── payload.bin       # Patched DirectPackageInstaller
├── tools/
│   ├── patch_payload.py          # Payload patching script
│   └── main.c                    # Payload source (for patching)
├── build.gradle.kts              # Gradle build config
└── README.md
```

### Building

```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Run tests
./gradlew test

# Clean build
./gradlew clean
```

### Code Style

- Kotlin with Android Jetpack Compose
- Follow Kotlin coding conventions
- Use Coroutines for async operations
- ViewModel for UI state management
- Repository pattern for data layer

### Testing

- Manual testing on physical devices
- Unit tests for utility functions
- Integration tests for network protocols

### Known Issues

- Local install feature is experimental
- DDP discovery may miss some consoles in crowded networks
- Some payloads may require specific PayLoader Server settings

### Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Submit a pull request

## Architecture

### MVVM Architecture

The app follows the Model-View-ViewModel (MVVM) pattern:

- **Model**: Data classes (Console, FtpEntry, AppEntry, etc.)
- **View**: Jetpack Compose UI
- **ViewModel**: AppVm - handles business logic and state

### Network Layer

- **TCP Client**: Ps4Client.kt - handles payload and klog connections
- **UDP Client**: DdpDiscovery.kt - handles PS4 discovery
- **FTP Client**: Ftp.kt - handles file transfers
- **HTTP Server**: HttpHost.kt - serves files to PS4

### Data Flow

1. User action → UI → ViewModel
2. ViewModel → Coroutines → Network Client
3. Network Client → Data Response → ViewModel
4. ViewModel → State Update → UI Refresh

### State Management

- `mutableStateListOf` for lists (consoles, payloads, etc.)
- `mutableStateOf` for single values (selected, msg, etc.)
- `mutableStateMapOf` for status tracking

## Troubleshooting

### Common Issues

1. **App crashes on launch**
   - Check Android version (requires 8.0+)
   - Verify permissions are granted

2. **Connection timeouts**
   - Check network connectivity
   - Verify PS4 and phone are on same network
   - Check firewall settings

3. **Payload not loading**
   - Ensure PayLoader Server is enabled
   - Wait 5 seconds after toggling PayLoader Server
   - Check payload file format

4. **FTP errors**
   - Verify FTP port is open
   - Check PS4 FTP settings
   - Ensure credentials are correct

## License

This project uses DirectPackageInstaller as a base. See original license.

## Credits

- **DirectPackageInstaller**: https://github.com/marcussacana/DirectPackageInstaller
- **GoldHEN**: https://github.com/TheOfficialFloW/GoldHEN
- **PS4 SDK**: PlayStation 4 development tools
- **Android Jetpack**: Modern Android development libraries

## Acknowledgments

- PS4 homebrew community
- GoldHEN developers
- All contributors and testers

## Support

If you encounter issues or have questions:

1. Check the Troubleshooting section
2. Search existing GitHub issues
3. Open a new issue with detailed information
4. Provide logs from the klog tab

## Changelog

### Version 1.0.0 (2026-12-22)
- Initial release
- Payload management
- PKG installation (FTP, RPI, local)
- App launching with user ID handling
- Kernel log capture with crash detection
- Console discovery via DDP protocol
- Remote control via Second Screen Protocol
- Credential management
- Keep PKG feature
- Multiple console support
- Port scanning

### Version 0.9.0 (2026-12-21)
- Beta testing phase
- Basic payload support
- FTP file management
- Initial DDP discovery
- Remote control implementation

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
- **PS4 SDK**: PlayStation 4 development tools
- **Android Jetpack**: Modern Android development libraries
- **Kotlin**: https://kotlinlang.org

## Acknowledgments

- PS4 homebrew community
- GoldHEN developers
- All contributors and testers
- DirectPackageInstaller maintainers

## Support

If you encounter issues or have questions:

1. Check the Troubleshooting section
2. Search existing GitHub issues
3. Open a new issue with detailed information
4. Provide logs from the klog tab

## Roadmap

### Planned Features

- [ ] Push notifications for console status
- [ ] Multiple console profiles
- [ ] Scheduled tasks (auto-launch payloads)
- [ ] Custom payload templates
- [ ] Batch operations (install multiple PKGs at once)
- [ ] Cloud backup for credentials
- [ ] Dark mode support
- [ ] Widget for quick console access
- [ ] Web interface for remote control
- [ ] Multi-language support
- [ ] Advanced log analysis tools

### Future Enhancements

- Support for other loaders (Mira, etc.)
- Improved DDP discovery with multicast
- Automatic port detection
- Better crash reporting
- Integration with homebrew app store
- Remote console management from PC

## Security

### Data Storage

- Credentials are stored locally using Android SharedPreferences
- No data is transmitted to external servers
- All communication is encrypted (if supported by protocol)
- Keep PKG copies are stored on PS4, not on phone

### Privacy

- App only connects to manually added PS4 consoles
- No automatic network scanning (except DDP discovery)
- No tracking or analytics
- Open source - audit the code yourself

## FAQ

**Q: Is this safe to use?**
A: Yes, all communication is local to your network. No data is sent to external servers.

**Q: Will this brick my PS4?**
A: No, the app only sends payloads and installs packages. It doesn't modify system files.

**Q: Does this work on OFW?**
A: This app is designed for homebrew environments (GoldHEN, Mira, etc.) with PayLoader Server enabled.

**Q: Can I use this with multiple PS4s?**
A: Yes, you can add multiple consoles and switch between them easily.

**Q: What's the difference between FTP and RPI installation?**
A: FTP uploads the file to PS4 first, then installs it. RPI sends it directly without uploading. FTP is more reliable, RPI is faster.

**Q: Why does Keep PKG require 2x space?**
A: The app copies the file to a temporary location before installation, then deletes the original. This prevents the installer from moving the file to a different location.

**Q: How do I export logs?**
A: Go to the KLOG tab, click SAVE, and select where to save the log file. Logs are saved as plain text.

**Q: Can I customize the payload port?**
A: Yes, you can set a custom payload port when adding a console.

**Q: Does this work over mobile data?**
A: Yes, as long as both PS4 and phone have internet access, it works over any network.

**Q: What's the maximum log file size?**
A: Logs are automatically trimmed to 20,000 lines to prevent memory issues.

**Q: Can I use this with other loaders besides GoldHEN?**
A: The app is tested primarily with GoldHEN but should work with any loader that supports PayLoader Server on port 9090.

## Disclaimer

This tool is intended for educational and homebrew purposes only. The authors are not responsible for any damage to your PS4 console or any other device. Use at your own risk.

By using this application, you agree to these terms and conditions.

## Version History

### Version 1.0.0 (2026-12-22)
- Initial stable release
- Complete feature set
- All major features implemented
- Bug fixes and optimizations

### Version 0.9.0 (2026-12-21)
- Beta testing
- Core functionality implemented
- DDP discovery added
- Remote control protocol added

### Version 0.8.0 (2026-12-20)
- Early development
- Basic payload support
- FTP client implementation

## Contact

- **Issues**: [GitHub Issues](https://github.com/yourusername/Tether/issues)
- **Discussions**: [GitHub Discussions](https://github.com/yourusername/Tether/discussions)
- **Pull Requests**: Welcome!

## Contributing

Contributions are welcome! Please:

1. Fork the repository
2. Create a feature branch
3. Make your changes with clear comments
4. Test thoroughly
5. Submit a pull request

### Development Guidelines

- Follow the existing code style
- Add comments for complex logic
- Write tests for new features
- Update documentation
- Test on multiple devices
- Ensure backward compatibility

## Resources

- [GoldHEN Wiki](https://github.com/TheOfficialFloW/GoldHEN/wiki)
- [DirectPackageInstaller](https://github.com/marcussacana/DirectPackageInstaller)
- [PS4 PKG Installation Guide](https://github.com/TheOfficialFloW/GoldHEN/wiki/Installing-PKGs)
- [Android Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Kotlin Documentation](https://kotlinlang.org/docs/home.html)

## Disclaimer (Again)

This software is provided "as is", without warranty of any kind, express or implied, including but not limited to the warranties of merchantability, fitness for a particular purpose and noninfringement. In no event shall the authors or copyright holders be liable for any claim, damages or other liability, whether in an action of contract, tort or otherwise, arising from, out of or in connection with the software or the use or other dealings in the software.

## End of Document

Thank you for using Tether! 🎮

