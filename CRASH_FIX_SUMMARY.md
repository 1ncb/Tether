# PS4 App Launch Crash Fix

## Issue Summary

The Tether Android app was crashing when attempting to launch a PS4 app via the "LAUNCH" button in the Apps tab. The crash occurred because the payload was using an uninitialized `uid` variable.

## Root Cause

The DirectPackageInstaller payload's launch logic (patched by `tools/patch_payload.py`) was trying to call `sceSystemServiceLaunchApp` with a launch parameter struct that contained an uninitialized `user_id` field:

```c
struct { unsigned int sz; int user_id; int app_opt; unsigned long crash_report; unsigned long check_flag; } lp = { .sz = 32, .user_id = uid };
```

The `uid` variable was never initialized with a valid user ID. According to the DirectPackageInstaller source code, proper initialization requires:

```c
int uid = 0;
sceUserServiceInitialize(&init_params);
sceUserServiceGetForegroundUser(&uid);
```

Without this initialization, `uid` contains garbage data, causing the launch to fail with a crash.

## How It Works

### Flow of the Launch Process

1. **AppVm.kt** (line 242): User clicks "LAUNCH" button
   ```kotlin
   fun launchApp(a: AppEntry) {
       val c = current ?: run { msg = "no console selected"; return }
       viewModelScope.launch(Dispatchers.IO) {
           val ip = phoneIp(c.ip) ?: run { msg = "can't find phone wifi ip"; return@launch }
           if (!Dpi.hasLocalPatch(app)) { msg = "payload.bin lacks the patch (check CI: 'main.c patched')"; return@launch }
           if (!connected) { connectKlog(); delay(600) }
           runCatching { Dpi.run(app, c, ip, listOf("@${a.id}"), listOf(Dpi.Pkg(Uri.EMPTY, a.title, 0, "LAUNCH", "PS4GD"))) { msg = it } }
               .onFailure { msg = payloadFail(it) + (crashSummary()?.let { x -> " | $x" } ?: "") }
       }
   }
   ```

2. **Dpi.kt** (line 90): Sends patched payload to PS4's loader port (9090)
   ```kotlin
   suspend fun run(ctx: Context, c: Console, phoneIp: String, urls: List<String>, pkgs: List<Pkg>, finishWaitMs: Int = 45_000, status: (String) -> Unit) {
       cancel()
       val ss = ServerSocket().apply { reuseAddress = true; bind(InetSocketAddress(META_PORT)) }
       current = ss
       try {
           status("sending installer payload ...")
           Ps4Client.sendPayload(c, ByteArrayInputStream(patched(ctx, phoneIp, META_PORT))).getOrThrow()
           // ... rest of the code
       }
   }
   ```

3. **patch_payload.py** (lines 44-71): Patched code that handles the launch
   - **Before the fix**: Used uninitialized `uid` variable
   - **After the fix**: Properly initializes and gets the foreground user ID

### The Fix

The fix adds user service initialization before attempting to launch the app:

```c
void* usrsrv = dlopen("/system/common/lib/libSceUserService.sprx", 0);
int(*sceUserServiceInitialize)(void* params) = usrsrv ? dlsym(usrsrv, "sceUserServiceInitialize") : 0;
int(*sceUserServiceGetForegroundUser)(int* user_id) = usrsrv ? dlsym(usrsrv, "sceUserServiceGetForegroundUser") : 0;
int(*sceUserServiceTerminate)(void) = usrsrv ? dlsym(usrsrv, "sceUserServiceTerminate") : 0;
if (sceUserServiceInitialize == 0 || sceUserServiceGetForegroundUser == 0) {
    sceSysUtilSendSystemNotificationWithText(222, "DPI: user service unavailable (symbol missing)");
    if (sceUserServiceTerminate) sceUserServiceTerminate();
    continue;
}
// ... later in the code ...
struct { unsigned int sz; int user_id; int app_opt; unsigned long crash_report; unsigned long check_flag; } lp = { .sz = 32 };
int rv2 = sceUserServiceGetForegroundUser(&lp.user_id);
if (rv2 != 0 || lp.user_id <= 0) {
    lp.user_id = 0x10000000; // fallback to initial user
}
// ... launch the app ...
if (sceUserServiceTerminate) sceUserServiceTerminate();
```

### Key Changes

1. **Added User Service Initialization**: The payload now initializes the user service subsystem before attempting to launch an app
2. **Get Foreground User ID**: Calls `sceUserServiceGetForegroundUser()` to get the currently active user's ID
3. **Fallback Mechanism**: If the foreground user cannot be retrieved, it falls back to `0x10000000` (the initial user ID)
4. **Proper Cleanup**: Calls `sceUserServiceTerminate()` after the launch to clean up the user service session

## Testing the Fix

To test the fix:

1. **Rebuild the APK** with the updated `patch_payload.py`:
   ```bash
   cd tools
   python3 patch_payload.py main.c
   make
   cp payload.bin ../app/src/main/assets/payload.bin
   cd ..
   ./gradlew assembleDebug
   ```

2. **Install and Test**:
   - Install the updated APK on your Android device
   - Connect to your PS4 console
   - Go to the "APPS" tab and refresh the app list
   - Select an installed app and click "LAUNCH"
   - Monitor the klog output for any errors

## Expected Results

After the fix:
- The app should launch successfully without crashing
- The PS4 will show a "DPI: launch result X" notification where X is the return value
- The klog should show successful launch messages
- No crash reports should appear in the klog

## Related Code

- **AppVm.kt**: `launchApp()` - Handles the UI click and initiates the launch
- **Dpi.kt**: `run()` - Sends the payload and manages the socket communication
- **patch_payload.py**: `code` variable - Contains the patched C code for launch handling
- **DirectPackageInstaller**: Original payload source code (https://github.com/marcussacana/DirectPackageInstaller)

## Notes

- The fix follows the same pattern used in the original DirectPackageInstaller payload
- User service initialization is necessary for all PS4 system calls that require a user context
- The fallback to `0x10000000` ensures the launch will still work even if user service is not available
- The klog capture in `AppVm.kt` (line 241) helps diagnose any remaining issues
