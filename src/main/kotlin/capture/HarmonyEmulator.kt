package capture

import java.io.File
import java.nio.file.Files
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** API 20 emulators expose the recorder service but fail with 5400103.
 * Feed JPEG frames straight into FFmpeg, repeating the last sample for slow transfers.
 */
class HarmonyEmulator(private val t: List<String>, private val out: Output, ffmpeg: String) : Recording {
    private val remote = "/data/local/tmp/${out.id}.jpeg"
    private val frame = Files.createTempFile("capture-", ".jpeg").toFile()
    private val log = Files.createTempFile("capture-encoder-", ".log").toFile()
    private val encoder = ProcessBuilder(ffmpeg,"-v","error","-f","image2pipe","-framerate","10",
        "-vcodec","mjpeg","-i","pipe:0","-an","-vf","scale=trunc(iw/2)*2:trunc(ih/2)*2",
        "-c:v","libx264","-preset","veryfast","-pix_fmt","yuv420p",out.partial.absolutePath)
        .redirectError(log).start()
    @Volatile private var stopped = false
    private val result = CompletableFuture<File>()
    override val ended get() = result.isDone

    init {
        Thread({
            try {
                encoder.outputStream.buffered().use { input ->
                    val begin=System.nanoTime()
                    var count=0L
                    do {
                        val snap=command(t+listOf("shell","snapshot_display","-f",remote))
                        check(!snap.contains("fail",true)) { snap }
                        command(t+listOf("file","recv",remote,frame.absolutePath))
                        val data=frame.readBytes()
                        check(data.size>2 && data[0]==(-1).toByte() && data[1]==(-40).toByte()) { tr("frame") }
                        val elapsed=(System.nanoTime()-begin)/100_000_000
                        do {
                            input.write(data)
                            count++
                        } while (count < elapsed)
                        val wait=(begin + count*100_000_000 - System.nanoTime())/1_000_000
                        if (wait>0) Thread.sleep(wait)
                    } while (!stopped)
                }
                check(encoder.waitFor(20,TimeUnit.SECONDS) && encoder.exitValue()==0) { tr("encode") }
                result.complete(out.commit())
            } catch (e: Exception) {
                result.completeExceptionally(IllegalStateException(log.readText().takeLast(220).ifBlank { e.message },e))
            } finally {
                if (encoder.isAlive) encoder.destroyForcibly()
                frame.delete()
                log.delete()
                runCatching { command(t+listOf("shell","rm",remote)) }
            }
        },"HarmonyOS emulator capture").apply { isDaemon=true; start() }
    }
    override fun finish(): File {
        stopped=true
        return result.get(50,TimeUnit.SECONDS)
    }
}
