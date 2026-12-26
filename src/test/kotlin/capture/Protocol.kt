package capture

import java.io.File
import java.nio.file.Files
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

fun protocols() {
    val dir = Files.createTempDirectory(File("build").toPath(),"fixture ").toFile()
    val fake = File("src/test/double.py").copyTo(File(dir,"tool"))
    check(fake.setExecutable(true))
    val tools=Tools(listOf("adb","hdc","xcrun").associateWith { fake.absolutePath },"5037,5048")
    val img=BufferedImage(120,200,BufferedImage.TYPE_INT_RGB)
    for (type in listOf("png","jpeg")) ImageIO.write(img,type,File(dir,"sample.$type"))
    command(listOf(tools.tool("ffmpeg"),"-loglevel","error","-f","lavfi","-i","testsrc2=s=120x200:r=20:d=2",
        "-c:v","libx264",File(dir,"sample.mp4").absolutePath))
    val list=tools.discover { error(it) }
    check(list.size==4 && list.map { it.key }.distinct().size==4)
    for (d in list.filter { it.platform!=Platform.Android }) {
        val f=tools.snap(d,dir)
        check(tools.frame(f).width==120)
        val recording=tools.record(d,dir)
        if (d.platform==Platform.IOS) {
            for(i in 1..100) {
                if(File(dir,"recording").exists()) break
                Thread.sleep(30)
            }
        } else {
            check(runCatching { recording.finish() }.exceptionOrNull()?.message=="fake disconnect")
        }
        val video=recording.finish()
        check(tools.duration(video)==2.0)
        check(tools.frame(video,200,1.0).height==200)
        println("PASS fixture ${d.platform} screenshot, recording, replay")
    }
    check(File(dir,"calls").readLines().count { "ServiceExtAbility" in it }==2)
    check(list.single { it.platform==Platform.IOS }.status.isEmpty())
    File(dir,"disabled").createNewFile()
    check(tools.discover().single { it.platform==Platform.IOS }.status==tr("developer"))
    println("PASS iPhone developer mode state")
    println("PASS retry without repeated Harmony stop, multiple ADB ports")
}
