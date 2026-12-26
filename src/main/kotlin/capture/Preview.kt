package capture

import java.awt.*
import com.intellij.icons.AllIcons
import java.awt.datatransfer.*
import java.awt.event.*
import java.awt.image.BufferedImage
import java.awt.image.DataBufferByte
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import javax.imageio.ImageIO
import javax.swing.*
import kotlin.math.*

fun button(label: String, tip: String, action: () -> Unit) = JButton(label).apply {
    toolTipText = tip
    isFocusable = false
    margin = Insets(3,7,3,7)
    addActionListener { action() }
}

fun iconButton(icon: Icon, tip: String, action: () -> Unit) = button("",tip,action).apply {
    this.icon=icon
    preferredSize=Dimension(32,30)
    isBorderPainted=false
    isContentAreaFilled=false
    accessibleContext.accessibleName=tip
}

fun copyImage(image: BufferedImage) {
    Toolkit.getDefaultToolkit().systemClipboard.setContents(object : Transferable {
        override fun getTransferDataFlavors() = arrayOf(DataFlavor.imageFlavor)
        override fun isDataFlavorSupported(f: DataFlavor) = f == DataFlavor.imageFlavor
        override fun getTransferData(f: DataFlavor): Any {
            if (!isDataFlavorSupported(f)) throw UnsupportedFlavorException(f)
            return image
        }
    },null)
}

fun clock(seconds: Double) = "%02d:%02d".format(seconds.toInt()/60, seconds.toInt()%60)

fun Tools.duration(file: File): Double = command(listOf(tool("ffprobe"),"-v","error",
    "-show_entries","format=duration","-of","csv=p=0",file.absolutePath)).let { if (it == "N/A") 0.0 else it.toDouble() }

fun Tools.frame(file: File, width: Int = 800, at: Double = 0.0): BufferedImage {
    if (file.extension != "mp4") return ImageIO.read(file) ?: error(tr("read"))
    val tmp = File.createTempFile("capture-frame-", ".png")
    try {
        command(listOf(tool("ffmpeg"),"-nostdin","-loglevel","error","-ss",at.toString(),"-i",file.absolutePath,
            "-frames:v","1","-vf","scale=$width:$width:force_original_aspect_ratio=decrease","-y",tmp.path))
        return ImageIO.read(tmp) ?: error(tr("no.frame"))
    } finally { tmp.delete() }
}

class Preview(private val tools: () -> Tools, val expand: () -> Unit) : JPanel(BorderLayout()) {
    private val worker = Executors.newSingleThreadExecutor { Thread(it,"Capture preview").apply { isDaemon=true } }
    private val version = AtomicLong()
    @Volatile private var decoder: Process? = null
    private var file: File? = null
    private var length = 0.0
    private var playing = false
    private var zoom = 1.0
    private var position = 0.0
    private var drag = Point()
    var image: BufferedImage? = null
        private set
    private val canvas = object : JPanel() {
        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val img = image ?: return
            val s = min(width.toDouble()/img.width,height.toDouble()/img.height)*zoom
            val w = (s*img.width).roundToInt()
            val h = (s*img.height).roundToInt()
            val x = max(0,(w-width)/2)
            val y = max(0,(h-height)/2)
            drag = Point(drag.x.coerceIn(-x,x),drag.y.coerceIn(-y,y))
            (g as Graphics2D).setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            g.drawImage(img,(width-w)/2+drag.x,(height-h)/2+drag.y,w,h,null)
        }
    }
    private val message = JLabel(tr("welcome"), SwingConstants.CENTER)
    private val bar = JPanel(BorderLayout(4,0))
    private val play = button("▶",tr("play")) { if (playing) pause() else start() }.apply { preferredSize=Dimension(36,28) }
    private val time = JLabel()
    private val slider = JSlider(0,1000,0)
    private var updating = false

    init {
        minimumSize = Dimension(100,90)
        preferredSize = Dimension(300,400)
        canvas.layout = BorderLayout()
        canvas.add(message)
        canvas.background = Color(25,27,31)
        message.foreground = Color(182,187,195)
        add(canvas)
        add(bar, BorderLayout.SOUTH)
        val listener = object : MouseAdapter() {
            var origin = Point()
            override fun mousePressed(e: MouseEvent) { origin=e.point }
            override fun mouseDragged(e: MouseEvent) {
                drag.translate(e.x-origin.x,e.y-origin.y)
                origin=e.point
                canvas.repaint()
            }
            override fun mouseClicked(e: MouseEvent) { if (e.clickCount == 2 && file != null) expand() }
            override fun mouseWheelMoved(e: MouseWheelEvent) {
                if (file?.extension != "mp4") scale(1.15.pow(-e.preciseWheelRotation))
            }
        }
        canvas.addMouseListener(listener)
        canvas.addMouseMotionListener(listener)
        canvas.addMouseWheelListener(listener)
        slider.preferredSize = Dimension(75,22)
        slider.addChangeListener {
            if (!updating && !slider.valueIsAdjusting && length > 0) {
                val resume = playing
                pause()
                position = length * slider.value / 1000
                if (resume) start() else loadFrame(max(0.0,position-0.05))
            }
        }
    }
    private fun scale(factor: Double) {
        zoom = if (factor == 0.0) 1.0 else (zoom*factor).coerceIn(0.25,12.0)
        canvas.repaint()
    }
    fun clear() {
        pause()
        file = null
        image = null
        bar.removeAll()
        message.text = tr("welcome")
        message.toolTipText = null
        revalidate()
        repaint()
    }
    fun open(f: File) {
        pause()
        file = f
        zoom = 1.0
        drag = Point()
        length = 0.0
        position = 0.0
        image = null
        bar.removeAll()
        message.text = tr("loading")
        val actions = JPanel(FlowLayout(FlowLayout.CENTER,3,3))
        if (f.extension == "mp4") {
            play.isEnabled = false
            time.text = ""
            actions.add(play)
            actions.add(time)
            bar.add(actions,BorderLayout.WEST)
            bar.add(slider)
        } else {
            actions.add(iconButton(AllIcons.Actions.Copy,tr("copy")) { image?.let(::copyImage) })
            actions.add(iconButton(AllIcons.General.ZoomOut,tr("out")) { scale(0.8) })
            actions.add(iconButton(AllIcons.General.FitContent,tr("fit")) { scale(0.0) })
            actions.add(iconButton(AllIcons.General.ZoomIn,tr("in")) { scale(1.25) })
            bar.add(actions)
        }
        val end = JPanel(FlowLayout(FlowLayout.RIGHT,3,3))
        end.add(iconButton(AllIcons.Actions.OpenNewTab,tr("open")) { Desktop.getDesktop().open(f) })
        end.add(iconButton(AllIcons.General.ExpandComponent,tr("expand"),expand))
        bar.add(end,BorderLayout.EAST)
        revalidate()
        repaint()
        loadFrame(0.0)
    }
    private fun loadFrame(at: Double) {
        val f = file ?: return
        val t = tools()
        val resolution = if (width > 900) 1280 else 800
        val id = version.incrementAndGet()
        worker.submit {
            if (id != version.get()) return@submit
            try {
                val img = t.frame(f,resolution,at)
                val len = if (f.extension=="mp4") t.duration(f) else 0.0
                SwingUtilities.invokeLater {
                    if (id == version.get()) {
                        length = len
                        play.isEnabled = len > 0
                        slider.isEnabled = len > 0
                        if (len == 0.0 && f.extension=="mp4") time.text = tr("duration")
                        render(img,position)
                    }
                }
            } catch (e: Exception) {
                SwingUtilities.invokeLater {
                    if (id == version.get()) {
                        message.text = tr("preview.failed")
                        message.toolTipText = e.message
                    }
                }
            }
        }
    }
    private fun render(img: BufferedImage, seconds: Double) {
        image = img
        message.text = ""
        position = seconds
        if (length > 0) {
            updating = true
            if (!slider.valueIsAdjusting) slider.value = (seconds*1000/length).roundToInt()
            time.text = "${clock(seconds)} / ${clock(length)}"
            updating = false
        }
        canvas.repaint()
    }
    fun pause() {
        version.incrementAndGet()
        decoder?.destroyForcibly()
        playing = false
        play.text = "▶"
    }
    fun close() { pause(); worker.shutdownNow() }

    private fun start() {
        val f = file ?: return
        val img = image ?: return
        if (position >= length-0.05) position=0.0
        val from = position
        val t = tools()
        val id = version.incrementAndGet()
        play.text = "Ⅱ"
        playing = true
        worker.submit {
            try {
                val w = img.width
                val h = img.height
                val args = listOf(t.tool("ffmpeg"),"-nostdin","-v","error","-ss",from.toString(),"-i",f.absolutePath,
                    "-an","-vf","fps=20,scale=$w:$h","-pix_fmt","bgr24","-f","rawvideo","pipe:1")
                val p = ProcessBuilder(args).redirectError(ProcessBuilder.Redirect.DISCARD).start()
                decoder = p
                try {
                    val frames = Array(2) { BufferedImage(w,h,BufferedImage.TYPE_3BYTE_BGR) }
                    var index = 0
                    val begin = System.nanoTime()
                    while (id == version.get()) {
                        val frame = frames[index % 2]
                        val bytes = (frame.raster.dataBuffer as DataBufferByte).data
                        if (p.inputStream.readNBytes(bytes,0,bytes.size) < bytes.size) break
                        val delay = (begin + index*50_000_000L - System.nanoTime())/1_000_000
                        if (delay > 0) Thread.sleep(delay)
                        val at = from + index++ / 20.0
                        SwingUtilities.invokeAndWait { if (version.get() == id) render(frame,at) }
                    }
                    if (id == version.get()) check(index > 0 && p.waitFor() == 0)
                } finally { p.destroyForcibly(); decoder=null }
                SwingUtilities.invokeLater { if (version.get()==id) { render(image ?: img,length); pause() } }
            } catch (e: Exception) {
                SwingUtilities.invokeLater { if (version.get()==id) { pause(); message.text=tr("play.failed") } }
            }
        }
    }
}
