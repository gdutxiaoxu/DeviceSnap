package capture

import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

// Check the top-level MP4 boxes before publishing or cleaning the device copy.
fun completeMovie(file: File): Boolean = RandomAccessFile(file,"r").use { data ->
    val boxes = mutableSetOf<String>()
    while (data.filePointer < data.length()) {
        val offset = data.filePointer
        if (data.length()-offset < 8) return false
        var size = data.readInt().toLong() and 0xffffffffL
        val kind = ByteArray(4)
        data.readFully(kind)
        if (size == 1L) {
            if (data.length()-offset < 16) return false
            size = data.readLong()
        } else if (size == 0L) size=data.length()-offset
        if (size < data.filePointer-offset || size > data.length()-offset) return false
        boxes.add(String(kind,Charsets.US_ASCII))
        data.seek(offset+size)
    }
    boxes.containsAll(listOf("ftyp","moov","mdat"))
}

class Output(dir: File, d: Device, ext: String) {
    private val date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"))
    private val name = d.name.replace(Regex("[^\\p{L}0-9_.-]"), "_").take(48)
    val id = "dc_" + UUID.randomUUID().toString().replace("-","")
    val file = File(dir, "${d.platform}_${name}_${date}_${id.takeLast(5)}.$ext")
    val partial = File(dir, ".$id.$ext")
    init {
        Files.createDirectories(dir.toPath())
        require(dir.canWrite()) { tr("write", dir) }
    }
    fun commit(): File {
        check(partial.length() > 0) { tr("empty") }
        if (file.extension == "mp4") {
            check(completeMovie(partial)) { tr("bad.video", partial) }
        } else check(ImageIO.read(partial) != null) { tr("bad.image") }
        Files.move(partial.toPath(), file.toPath())
        return file
    }
}

// Some paired iPhones expose Screen Recording without Capture Screenshot.
// Only fall back on an explicit unsupported-capability response, never on a permission error.
private fun Tools.iphoneImage(t: List<String>, id: String, path: String, recording: Boolean) {
    try {
        command(t + listOf("screenshot","--device",id,"--destination",path),timeout=45)
        return
    } catch (e: IllegalStateException) {
        val errorText=e.message.orEmpty()
        if ("com.apple.coredevice.feature.capturescreenshot" !in errorText ||
            "CoreDeviceError error 1001" !in errorText) throw e
    }
    check(!recording) { tr("iphone.busy") }
    val ffmpeg=tool("ffmpeg")
    val temp=Files.createTempDirectory("device-capture-shot-")
    val clip=temp.resolve("frame.mp4")
    try {
        command(t + listOf("screenrecording","--device",id,"--destination",clip.toString(),
            "--duration","0.4","--codec","h264"),timeout=45)
        command(listOf(ffmpeg,"-nostdin","-v","error","-i",clip.toString(),"-frames:v","1","-y",path))
    } finally {
        Files.deleteIfExists(clip)
        Files.deleteIfExists(temp)
    }
}

fun Tools.snap(d: Device, dir: File, recording: Boolean = false): File {
    val t = target(d)
    val out = Output(dir,d,if (d.platform == Platform.Harmony) "jpeg" else "png")
    val path = out.partial.absolutePath
    when (d.platform) {
        Platform.Android -> command(t + listOf("exec-out","screencap","-p"),out.partial)
        Platform.Harmony -> {
            val remote = "/data/local/tmp/${out.id}.jpeg"
            command(t + listOf("shell","snapshot_display","-f",remote))
            command(t + listOf("file","recv",remote,path))
            val file = out.commit()
            runCatching { command(t + listOf("shell","rm",remote)) }
            return file
        }
        Platform.IOS -> iphoneImage(t,d.id,path,recording)
        Platform.Simulator -> command(t + listOf("screenshot",path))
    }
    return out.commit()
}

interface Recording {
    val ended: Boolean
    fun finish(): File
}

fun Tools.record(d: Device, dir: File): Recording {
    val out = Output(dir,d,"mp4")
    val t = target(d)
    if (d.platform == Platform.Harmony) {
        if (d.emulated) return HarmonyEmulator(t,out,tool("ffmpeg"))
        return HarmonyRecording(t, out)
    }
    val remote = "/sdcard/Download/${out.id}.mp4"
    val path = out.partial.absolutePath
    val args = when(d.platform) {
        Platform.Android -> t + listOf("shell","echo \$\$; exec screenrecord $remote")
        Platform.Simulator -> t + listOf("recordVideo","--codec=h264",path)
        Platform.IOS -> t + listOf("screenrecording","--device",d.id,"--destination",path,"--codec","h264")
        else -> error(tr("unknown"))
    }
    val log = Files.createTempFile("capture-record-", ".log").toFile()
    val p = try {
        ProcessBuilder(args).redirectErrorStream(true).redirectOutput(log).start()
    } catch (e: Exception) {
        log.delete()
        throw e
    }
    val android = d.platform == Platform.Android
    var pid: Int? = null
    if (android) {
        for (i in 1..80) {
            pid = log.useLines { lines -> lines.firstOrNull()?.trim()?.toIntOrNull() }
            if (pid != null || !p.isAlive) break
            Thread.sleep(50)
        }
        if (pid == null || pid < 2) {
            p.destroy()
            val detail = log.readText().take(200)
            log.delete()
            error(tr("process", detail))
        }
    }
    return object: Recording {
        override val ended get() = !p.isAlive
        private var signalled = false
        override fun finish(): File {
            if (!signalled && p.isAlive) {
                if (android) {
                    val script = "if grep -q '${out.id}' /proc/$pid/cmdline; then kill -2 $pid; else exit 1; fi"
                    command(t + listOf("shell",script))
                } else command(listOf("/bin/kill","-INT",p.pid().toString()))
                signalled = true
            }
            check(p.waitFor(25,TimeUnit.SECONDS)) { tr("wait") }
            val msg = log.takeIf { it.exists() }?.readText().orEmpty().takeLast(350)
            log.delete()
            check(p.exitValue() in listOf(0,130)) { msg.ifBlank { tr("exit", p.exitValue()) } }
            if (android) command(t + listOf("pull",remote,path),timeout=180)
            val file = out.commit()
            if (android) runCatching { command(t + listOf("shell","rm",remote)) }
            return file
        }
    }
}

private class HarmonyRecording(val t: List<String>, val out: Output): Recording {
    private val service = t + listOf("shell","aa","start","-b","com.huawei.hmos.screenrecorder",
        "-a","com.huawei.hmos.screenrecorder.ServiceExtAbility")
    private val name = "${out.id}.mp4"
    private var stopAttempted = false
    override val ended get() = stopAttempted
    private fun invoke(args: List<String>) {
        val result = command(args)
        check(!result.contains(Regex("(?i)error|failed|denied"))) { result }
    }
    init { invoke(service + listOf("--ps","CustomizedFileName",name)) }

    override fun finish(): File {
        if (!stopAttempted) {
            stopAttempted = true
            invoke(service)
        }
        val query = t + listOf("shell","mediatool","query",name,"-u")
        for (i in 1..20) {
            Thread.sleep(500)
            val info = command(query)
            val uri = Regex("file://media/[A-Za-z0-9_./%-]+").find(info)?.value
            val paths = if (uri != null) command(t + listOf("shell","mediatool","recv",uri,"/data/local/tmp")) else info
            val remote = Regex("/[A-Za-z0-9_./-]+\\.mp4").findAll(paths).map { it.value }
                .firstOrNull { it.endsWith("/$name") } ?: continue
            command(t + listOf("file","recv",remote,out.partial.absolutePath),timeout=180)
            val file = out.commit()
            if (uri != null && remote == "/data/local/tmp/$name") runCatching { command(t + listOf("shell","rm",remote)) }
            return file
        }
        error(tr("missing", name))
    }
}
