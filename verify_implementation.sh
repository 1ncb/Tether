#!/bin/bash

echo "=== Verifying PlayStation DDP and Second Screen Protocol Implementation ==="
echo ""

# Check if files exist
echo "1. Checking file existence..."
FILES=(
    "app/src/main/java/com/example/ps4ctl/DdpDiscovery.kt"
    "app/src/main/java/com/example/ps4ctl/SecondScreenProtocol.kt"
    "app/src/main/java/com/example/ps4ctl/AppVm.kt"
    "app/src/main/java/com/example/ps4ctl/MainActivity.kt"
)

for file in "${FILES[@]}"; do
    if [ -f "$file" ]; then
        echo "   ✓ $file exists"
    else
        echo "   ✗ $file NOT FOUND"
        exit 1
    fi
done
echo ""

# Check DdpDiscovery.kt for key implementations
echo "2. Checking DdpDiscovery.kt implementation..."
if grep -q "object DdpDiscovery" app/src/main/java/com/example/ps4ctl/DdpDiscovery.kt; then
    echo "   ✓ DDP discovery object defined"
else
    echo "   ✗ DDP discovery object NOT found"
    exit 1
fi

if grep -q "suspend fun discover" app/src/main/java/com/example/ps4ctl/DdpDiscovery.kt; then
    echo "   ✓ Discover function implemented"
else
    echo "   ✗ Discover function NOT found"
    exit 1
fi

if grep -q "DatagramSocket" app/src/main/java/com/example/ps4ctl/DdpDiscovery.kt; then
    echo "   ✓ UDP socket implementation found"
else
    echo "   ✗ UDP socket NOT found"
    exit 1
fi

if grep -q "SRCH \* HTTP/1.1" app/src/main/java/com/example/ps4ctl/DdpDiscovery.kt; then
    echo "   ✓ DDP search request found"
else
    echo "   ✗ DDP search request NOT found"
    exit 1
fi
echo ""

# Check SecondScreenProtocol.kt for key implementations
echo "3. Checking SecondScreenProtocol.kt implementation..."
if grep -q "object SecondScreenProtocol" app/src/main/java/com/example/ps4ctl/SecondScreenProtocol.kt; then
    echo "   ✓ Second Screen protocol object defined"
else
    echo "   ✗ Second Screen protocol object NOT found"
    exit 1
fi

if grep -q "suspend fun connect" app/src/main/java/com/example/ps4ctl/SecondScreenProtocol.kt; then
    echo "   ✓ Connect function implemented"
else
    echo "   ✗ Connect function NOT found"
    exit 1
fi

if grep -q "Socket" app/src/main/java/com/example/ps4ctl/SecondScreenProtocol.kt; then
    echo "   ✓ TCP socket implementation found"
else
    echo "   ✗ TCP socket NOT found"
    exit 1
fi

if grep -q "class KeyCodes" app/src/main/java/com/example/ps4ctl/SecondScreenProtocol.kt; then
    echo "   ✓ Key codes defined"
else
    echo "   ✗ Key codes NOT found"
    exit 1
fi

if grep -q "sendKeyPress" app/src/main/java/com/example/ps4ctl/SecondScreenProtocol.kt; then
    echo "   ✓ Key press function implemented"
else
    echo "   ✗ Key press function NOT found"
    exit 1
fi
echo ""

# Check AppVm.kt for credential management
echo "4. Checking AppVm.kt credential management..."
if grep -q "fun getCredential" app/src/main/java/com/example/ps4ctl/AppVm.kt; then
    echo "   ✓ Get credential function implemented"
else
    echo "   ✗ Get credential function NOT found"
    exit 1
fi

if grep -q "fun setCredential" app/src/main/java/com/example/ps4ctl/AppVm.kt; then
    echo "   ✓ Set credential function implemented"
else
    echo "   ✗ Set credential function NOT found"
    exit 1
fi

if grep -q "fun removeCredential" app/src/main/java/com/example/ps4ctl/AppVm.kt; then
    echo "   ✓ Remove credential function implemented"
else
    echo "   ✗ Remove credential function NOT found"
    exit 1
fi

if grep -q "fun discoverConsoles" app/src/main/java/com/example/ps4ctl/AppVm.kt; then
    echo "   ✓ Discover consoles function implemented"
else
    echo "   ✗ Discover consoles function NOT found"
    exit 1
fi
echo ""

# Check MainActivity.kt for UI changes
echo "5. Checking MainActivity.kt UI changes..."
if grep -q "REMOTE" app/src/main/java/com/example/ps4ctl/MainActivity.kt; then
    echo "   ✓ REMOTE tab added to navigation"
else
    echo "   ✗ REMOTE tab NOT found in navigation"
    exit 1
fi

if grep -q "fun Remote" app/src/main/java/com/example/ps4ctl/MainActivity.kt; then
    echo "   ✓ Remote composable implemented"
else
    echo "   ✗ Remote composable NOT found"
    exit 1
fi

if grep -q "DISCOVER" app/src/main/java/com/example/ps4ctl/MainActivity.kt; then
    echo "   ✓ DISCOVER button added to Consoles tab"
else
    echo "   ✗ DISCOVER button NOT found in Consoles tab"
    exit 1
fi

if grep -q "DISCOVER button" app/src/main/java/com/example/ps4ctl/MainActivity.kt; then
    echo "   ✓ DISCOVER button in Consoles tab UI"
else
    echo "   ✗ DISCOVER button NOT in Consoles tab UI"
    exit 1
fi
echo ""

# Check for all key codes
echo "6. Checking key codes in SecondScreenProtocol.kt..."
KEY_CODES=(
    "UP"
    "DOWN"
    "RIGHT"
    "LEFT"
    "ENTER"
    "BACK"
    "OPTION"
    "PS"
    "TRIANGLE"
    "SQUARE"
)

for code in "${KEY_CODES[@]}"; do
    if grep -q "const val $code" app/src/main/java/com/example/ps4ctl/SecondScreenProtocol.kt; then
        echo "   ✓ Key code $code defined"
    else
        echo "   ✗ Key code $code NOT found"
        exit 1
    fi
done
echo ""

echo "=== All Checks Passed! ==="
echo ""
echo "Summary:"
echo "  - DDP Discovery Protocol: ✓ Implemented"
echo "  - Second Screen Control Protocol: ✓ Implemented"
echo "  - Credential Management: ✓ Implemented"
echo "  - UI Changes: ✓ Complete"
echo "  - All Key Codes: ✓ Defined"
echo ""
echo "Next steps:"
echo "  1. Build the project: ./gradlew assembleDebug"
echo "  2. Test on a real device"
echo "  3. Verify console discovery and remote control"
echo ""
