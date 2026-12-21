# PlayStation DDP Discovery and Second Screen Control Implementation

## Overview

This implementation ports the PlayStation Device Discovery Protocol (DDP) and Second Screen control protocol from slopchain to a native Kotlin Android app in Tether.

## Features

### 1. Auto-Discovery (CONSOLES tab)

- **DDP UDP Broadcast**: Automatically discovers PS4 consoles on the LAN
- **Protocol**: Sends `SRCH * HTTP/1.1` on UDP port 987
- **Response Parsing**: Extracts IP address, host name, and firmware version
- **DISCOVER Button**: One-tap discovery to populate consoles list

### 2. Manual Remote Control (REMOTE tab)

- **Second Screen Pairing Flow**: Manual PIN entry (8-digit code from Settings → Mobile App Connection Settings → Add Device)
- **Credential Storage**: Saves credentials locally in SharedPreferences
- **Remote Input Protocol**: Full controller support including:
  - Wake Up
  - PS Button
  - D-Pad (Up, Down, Left, Right)
  - Cross (X), Circle, Triangle, Square
  - Options

## Protocol Details

### DDP (UDP 987)

**Request:**
```
SRCH * HTTP/1.1
device-discovery-protocol-version:00030010
client-type:vr
host-id:aa:bb:cc:dd:ee:ff
host-type:ps4
host-name:probe
host-request-port:1987
```

**Response:**
```
HTTP/1.1 200 Ok
host-id:78C8814D1207
host-type:PS4
host-name:PIRATE-STATION-4
host-request-port:997
device-discovery-protocol-version:00020020
system-version:13520001
```

### Second Screen Control (TCP 997)

**Handshake Sequence:**
1. Client hello (28 bytes)
2. Console ack (36 bytes)
3. Client handshake (280 bytes)
4. Login packet (384 bytes) - encrypted with credential
5. Console login reply (16 bytes)

**Key Press Format (48 bytes):**
```
10 00 00 00   length = 16
1c 00 00 00   type   = 0x1c
00 04 00 00   remote-control operation
00 00 00 00
10 00 00 00
1c 00 00 00
<key  u32 LE> key code, offset 24
00 00 00 00
10 00 00 00
1c 00 00 00
<hold u32 LE> hold time in ms, offset 40
00 00 00 00
```

## Usage

### 1. Discover Consoles

1. Go to the **CONSOLES** tab
2. Tap the **DISCOVER** button
3. Wait 3 seconds for the console to respond
4. Discovered consoles will be added to the list

### 2. Pair and Control

1. Go to the **REMOTE** tab
2. Enter the console IP address
3. Enter the 64-character credential (hex string)
   - Get this from Settings → Mobile App Connection Settings → Add Device on the PS4
   - Or use the credential from a previously saved console
4. Tap **CONNECT**
5. Use the remote control buttons to interact with the PS4:
   - **WAKE UP**: Wakes the console from standby
   - **PS**: Sends the PS button press
   - **D-Pad**: Navigate the XMB
   - **X**: Select (Enter)
   - **CIRCLE**: Back
   - **TRIANGLE**: Triangle button
   - **SQUARE**: Square button
   - **OPTION**: Options menu

### 3. Save Credentials

- The credential is automatically saved when you connect
- Credentials are stored in SharedPreferences for future use
- To remove a credential, delete the console and tap **DISCONNECT** in the REMOTE tab

## Technical Details

### Files Created

1. **DdpDiscovery.kt**: DDP protocol implementation for console discovery
2. **SecondScreenProtocol.kt**: Second Screen control protocol implementation

### Files Modified

1. **AppVm.kt**:
   - Added `discoverConsoles()` function
   - Added credential management (`getCredential()`, `setCredential()`, `removeCredential()`)
   - Added `addDiscoveredConsole()` function

2. **MainActivity.kt**:
   - Added **REMOTE** tab to navigation
   - Updated CONSOLES tab with DISCOVER button
   - Implemented full remote control UI with buttons for all controls

### Key Codes

```kotlin
object KeyCodes {
    const val UP = 1
    const val DOWN = 2
    const val RIGHT = 4
    const val LEFT = 8
    const val ENTER = 16      // X button
    const val BACK = 32       // Circle button
    const val OPTION = 64
    const val PS = 128
    const val TRIANGLE = 3
    const val SQUARE = 2
}
```

## Security Notes

- Credentials are stored locally in SharedPreferences in plaintext
- Credentials are a bearer token for console control
- Do not share verbose logs or credentials
- Credentials are tied to the PSN account and are validated by the console on every login

## Troubleshooting

### Connection Failed

1. Ensure the console is on the same network
2. Verify the IP address is correct
3. Check that the credential is valid (64 hex characters)
4. Ensure the console is not in rest mode (send Wake Up first)

### Console Not Discovered

1. Check that the console is powered on
2. Ensure the console is not in rest mode
3. Try scanning again (sometimes takes a few attempts)
4. Check console firewall settings

## Building

To build the app:

```bash
./gradlew assembleDebug
```

Note: Requires Java 17 and Gradle to be installed on the system.

## Testing

To test the implementation:

1. Enable debug mode in the app
2. Verify DDP discovery works by checking the log output
3. Pair with a PS4 using the 8-digit PIN from the console
4. Test remote control buttons one by one
5. Verify credentials are saved and can be reused

## References

- [slopchain/PAIRING.md](../slopchain/slopbreak/PAIRING.md) - PS4 pairing flow details
- [slopchain/docs/protocol.md](../slopchain/slopbreak/docs/protocol.md) - Protocol specifications
- [slopchain/slopbreak/autojb.py](../slopchain/slopbreak/autojb.py) - Reference Python implementation
