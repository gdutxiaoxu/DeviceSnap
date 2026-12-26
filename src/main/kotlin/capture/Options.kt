package capture

import java.awt.*
import java.io.File
import javax.swing.*

class Entry(var path: String="", var device: String="", var at: Long=0, var duration: String="") {
    val file get() = File(path)
    val video get() = path.endsWith(".mp4")
}

class Options {
    var pictures = "$home/Pictures/DeviceSnap"
    var movies = "$home/Movies/DeviceSnap"
    var selected = ""
    var ports = "5037"
    var tools = mutableMapOf<String,String>()
    var history = mutableListOf<Entry>()
    var copy = true
    var collapsed = false
    fun commands() = Tools(tools.toMap(), ports)

    fun edit(parent: Component): Boolean {
        val form = JPanel(GridLayout(0,1,0,5))
        fun field(label: String, value: String, mode: Int = -1): JTextField {
            val row = JPanel(BorderLayout(8,0))
            row.add(JLabel(label).apply { preferredSize=Dimension(90,26) },BorderLayout.WEST)
            val input = JTextField(value,29)
            row.add(input)
            if (mode >= 0) row.add(button("…","浏览") {
                val chooser = JFileChooser(input.text.ifEmpty { home })
                chooser.fileSelectionMode = mode
                if (chooser.showOpenDialog(parent)==JFileChooser.APPROVE_OPTION) input.text=chooser.selectedFile.absolutePath
            }, BorderLayout.EAST)
            form.add(row)
            return input
        }
        val pics = field("截图目录", pictures,JFileChooser.DIRECTORIES_ONLY)
        val vids = field("录屏目录", movies,JFileChooser.DIRECTORIES_ONLY)
        val clip = JCheckBox("截图后自动复制原图",copy)
        form.add(clip)
        val port = field("ADB 端口",ports)
        port.toolTipText = "多个端口用英文逗号分隔，例如 5037,5048"
        form.add(JLabel("工具路径 · 留空自动查找"))
        val paths = listOf("adb","hdc","xcrun","ffmpeg","ffprobe").associateWith {
            field(it,tools[it].orEmpty(),JFileChooser.FILES_ONLY)
        }
        while (JOptionPane.showConfirmDialog(parent,form,"DeviceSnap 设置",JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            fun abs(input: JTextField) = input.text.trim().replaceFirst(Regex("^~/"),"$home/")
            if (!File(abs(pics)).isAbsolute || !File(abs(vids)).isAbsolute ||
                port.text.split(',').any { (it.trim().toIntOrNull() ?: 0) !in 1..65535 } ||
                paths.values.any { it.text.isNotBlank() && !File(abs(it)).canExecute() }) {
                JOptionPane.showMessageDialog(parent,"请检查保存目录、端口和工具路径")
                continue
            }
            pictures=abs(pics)
            movies=abs(vids)
            copy=clip.isSelected
            ports=port.text
            tools=paths.mapValues { abs(it.value) }.filterValues { it.isNotBlank() }.toMutableMap()
            return true
        }
        return false
    }
}
