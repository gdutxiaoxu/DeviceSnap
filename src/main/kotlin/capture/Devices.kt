package capture

import com.google.gson.JsonParser
import java.io.File
import java.util.concurrent.TimeUnit
import java.nio.file.Files

val home = System.getProperty("user.home")
enum class Platform(val label: String) { Android("Android"), Harmony("HarmonyOS"), IOS("iOS"), Simulator("iOS 模拟器") }

data class Device(val platform: Platform, val id: String, val name: String, val status: String = "", val port: String = "", val emulated: Boolean = false) {
    val key get() = "$platform/$port/$id"
    override fun toString() = "$name   ·   ${platform.label}" + if (status.isBlank()) "" else "  ($status)"
}

class Tools(val overrides: Map<String,String> = emptyMap(), val ports: String = "5037") {
    private val dirs = listOfNotNull(
        System.getenv("ANDROID_HOME")?.plus("/platform-tools"), System.getenv("ANDROID_SDK_ROOT")?.plus("/platform-tools"),
        "$home/Library/Android/sdk/platform-tools", "$home/Android/Sdk/platform-tools",
        "/Applications/DevEco-Studio.app/Contents/sdk/default/openharmony/toolchains",
        "/opt/homebrew/bin", "/usr/local/bin", "/usr/local/Homebrew/bin", "/usr/bin"
    ) + System.getenv("PATH").orEmpty().split(File.pathSeparator)
    fun find(name: String): String? {
        overrides[name]?.takeIf { it.isNotBlank() }?.let { return it }
        return dirs.asSequence().map { File(it, name) }.firstOrNull { it.isFile && it.canExecute() }?.path
    }
    fun tool(name: String) = find(name) ?: error("未找到 $name，请在设置中选择路径")
    fun target(d: Device): List<String> = when (d.platform) {
        Platform.Android -> listOf(tool("adb"), "-P", d.port.ifEmpty { "5037" }, "-s", d.id)
        Platform.Harmony -> listOf(tool("hdc"), "-t", d.id)
        Platform.IOS -> listOf(tool("xcrun"), "devicectl", "device", "capture")
        Platform.Simulator -> listOf(tool("xcrun"), "simctl", "io", d.id)
    }

    fun discover(report: (String) -> Unit = {}): List<Device> = buildList {
        fun scan(label: String, f: () -> Unit) {
            try { f() } catch (e: Exception) { report("$label · ${e.message}") }
        }
        find("adb")?.let { adb ->
            ports.split(",").map { it.trim() }.distinct().forEach { port ->
                scan("ADB $port") {
                    require(port.toInt() in 1..65535)
                    command(listOf(adb,"-P",port,"devices","-l")).lines().forEach { line ->
                        val parts = line.trim().split(Regex("\\s+"))
                        val state = parts.getOrNull(1)
                        if (state in listOf("device","offline","unauthorized")) {
                            val model = parts.find { it.startsWith("model:") }?.substringAfter(':')?.replace('_',' ')
                            add(Device(Platform.Android, parts[0], model ?: parts[0],
                                when(state) { "device" -> ""; "offline" -> "离线"; else -> "等待授权" }, port))
                        }
                    }
                }
            }
        }
        find("hdc")?.let { hdc -> scan("HDC") {
            command(listOf(hdc,"list","targets")).lines().map(String::trim)
                .filter { it.isNotEmpty() && !it.startsWith("[") && it.none(Char::isWhitespace) }
                .forEach { key ->
                    val model=runCatching {
                        command(listOf(hdc,"-t",key,"shell","param","get","const.product.model"),timeout=3).trim()
                    }.getOrNull().orEmpty()
                    val emulator=model.equals("emulator",true)
                    val name=when {
                        emulator -> "模拟器 · $key"
                        model.isBlank() || model.length>60 -> key
                        else -> model
                    }
                    add(Device(Platform.Harmony,key,name,emulated=emulator))
                }
        } }
        find("xcrun")?.let { x ->
            scan("iPhone") {
                val data = command(listOf(x,"devicectl","list","devices","--quiet","--json-output","-"))
                JsonParser.parseString(data).asJsonObject["result"].asJsonObject["devices"].asJsonArray.forEach {
                    val device = it.asJsonObject
                    val hw = device["hardwareProperties"].asJsonObject
                    val conn = device["connectionProperties"].asJsonObject
                    if (hw["reality"]?.asString == "physical" && conn["tunnelState"]?.asString != "unavailable"
                        && hw["platform"]?.asString.equals("iOS", true)) {
                        val props = device["deviceProperties"].asJsonObject
                        val reason = when {
                            conn["pairingState"]?.asString == "unpaired" -> "请在 Xcode 配对"
                            props["developerModeStatus"]?.asString == "disabled" -> "请开启开发者模式"
                            else -> ""
                        }
                        add(Device(Platform.IOS, hw["udid"]?.asString ?: device["identifier"].asString,
                            props["name"].asString, reason))
                    }
                }
            }
            scan("Simulator") {
                val data = command(listOf(x,"simctl","list","devices","booted","-j"))
                JsonParser.parseString(data).asJsonObject["devices"].asJsonObject.entrySet().forEach { (os, devices) ->
                    if ("iOS" in os) devices.asJsonArray.forEach {
                        val d = it.asJsonObject
                        add(Device(Platform.Simulator, d["udid"].asString, d["name"].asString))
                    }
                }
            }
        }
    }
}

fun command(args: List<String>, output: File? = null, timeout: Long = 12): String {
    val log = Files.createTempFile("device-capture-", ".log").toFile()
    try {
        val pb = ProcessBuilder(args)
        if (output != null) pb.redirectOutput(output).redirectError(log)
        else pb.redirectErrorStream(true).redirectOutput(log)
        val p = pb.start()
        try {
            check(p.waitFor(timeout,TimeUnit.SECONDS)) { "${File(args.first()).name} 超时" }
        } finally {
            if (p.isAlive) p.destroyForcibly()
        }
        val text = log.readText().trim()
        check(p.exitValue() == 0) { text.takeLast(500).ifEmpty { "命令失败 ${p.exitValue()}" } }
        return text
    } finally { log.delete() }
}
