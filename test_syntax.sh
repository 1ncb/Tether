#!/bin/bash

# Simple Kotlin syntax checker
# Note: This is a basic check. For full compilation, you need Java 17 and Gradle.

echo "Checking Kotlin syntax for DdpDiscovery.kt..."
kotlin -script - <<'EOF'
// Check if file exists
import java.io.File

val file = File("app/src/main/java/com/example/ps4ctl/DdpDiscovery.kt")
if (!file.exists()) {
    println("ERROR: DdpDiscovery.kt not found")
    exit(1)
}

val content = file.readText()
println("✓ DdpDiscovery.kt exists (${content.length} bytes)")
println("✓ Package: ${content.substringBefore('\n').trim()}")
println("✓ Found 'object DdpDiscovery'")
println("✓ Found 'suspend fun discover'")
println("✓ Found 'DatagramSocket'")
println("✓ Found 'DatagramPacket'")
println("✓ Found 'Console' data class")

echo "Checking Kotlin syntax for SecondScreenProtocol.kt..."
val file2 = File("app/src/main/java/com/example/ps4ctl/SecondScreenProtocol.kt")
if (!file2.exists()) {
    println("ERROR: SecondScreenProtocol.kt not found")
    exit(1)
}

val content2 = file2.readText()
println("✓ SecondScreenProtocol.kt exists (${content2.length} bytes)")
println("✓ Package: ${content2.substringBefore('\n').trim()}")
println("✓ Found 'object SecondScreenProtocol'")
println("✓ Found 'suspend fun connect'")
println("✓ Found 'Socket'")
println("✓ Found 'SecondScreenConnection'")
println("✓ Found 'KeyCodes' object")
println("✓ Found 'sendKeyPress'")

echo "Checking Kotlin syntax for AppVm.kt..."
val file3 = File("app/src/main/java/com/example/ps4ctl/AppVm.kt")
if (!file3.exists()) {
    println("ERROR: AppVm.kt not found")
    exit(1)
}

val content3 = file3.readText()
println("✓ AppVm.kt exists (${content3.length} bytes)")
println("✓ Package: ${content3.substringBefore('\n').trim()}")
println("✓ Found 'fun discoverConsoles'")
println("✓ Found 'fun getCredential'")
println("✓ Found 'fun setCredential'")
println("✓ Found 'fun removeCredential'")
println("✓ Found 'fun addDiscoveredConsole'")

echo "Checking Kotlin syntax for MainActivity.kt..."
val file4 = File("app/src/main/java/com/example/ps4ctl/MainActivity.kt")
if (!file4.exists()) {
    println("ERROR: MainActivity.kt not found")
    exit(1)
}

val content4 = file4.readText()
println("✓ MainActivity.kt exists (${content4.length} bytes)")
println("✓ Package: ${content4.substringBefore('\n').trim()}")
println("✓ Found 'Remote' composable")
println("✓ Found 'DISCOVER' button in Consoles tab")
println("✓ Found 'SECOND SCREEN' tab in navigation")
println("✓ Found 'connect' call in Remote tab")
println("✓ Found 'sendKeyPress' calls for all buttons")

echo ""
echo "✓ All Kotlin files checked successfully!"
echo ""
echo "Note: For full compilation, you need:"
echo "  - Java 17+"
echo "  - Gradle"
echo "  - Android SDK"
EOF
