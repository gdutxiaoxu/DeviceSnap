package capture

import java.io.File
import javax.imageio.ImageIO

fun main(args: Array<String>) {
    protocols()
    val root = File("build/测试 media")
    val tools = Tools()
    val devices = tools.discover { println(it) }
    println(devices)
    for (id in args) {
        val d = devices.single { it.id == id && it.status.isEmpty() }
        val photo = tools.snap(d,File(root,"images"))
        val image = ImageIO.read(photo)
        println("$photo ${image.width} x ${image.height}")
        if (d.platform == Platform.Simulator) command(listOf("xcrun","simctl","launch",d.id,"com.apple.mobilesafari"))
        if (d.platform == Platform.Android && d.id.startsWith("emulator-"))
            command(tools.target(d)+listOf("shell","input","keyevent","KEYCODE_HOME"))
        Thread.sleep(700)
        val rec = tools.record(d,File(root,"video"))
        Thread.sleep(1800)
        if (d.platform == Platform.Simulator) command(listOf("xcrun","simctl","launch",d.id,"com.apple.Preferences"))
        if (d.emulated) {
            command(tools.target(d)+listOf("shell","aa","start","-b","com.huawei.hmos.settings","-a","com.huawei.hmos.settings.MainAbility"))
        }
        if (d.platform == Platform.Android) {
            command(tools.target(d)+listOf("shell","am","start","-a","android.settings.SETTINGS"))
            Thread.sleep(1200)
            command(tools.target(d)+listOf("shell","input","keyevent","KEYCODE_BACK"))
        }
        Thread.sleep(2200)
        val f = rec.finish()
        println("$f ${f.length()}")
        check(completeMovie(f))
        check(tools.frame(f).height > 0)
        val seconds = command(listOf(tools.tool("ffprobe"),"-v","error","-show_entries","format=duration","-of","csv=p=0",f.path))
        println("duration=$seconds")
        check(seconds.toDouble() > 0.5)
        command(listOf(tools.tool("ffmpeg"),"-v","error","-xerror","-i",f.path,"-vf","fps=20","-f","null","-"))
        println("PASS ${d.platform} ${d.name} decoding")
    }
}
