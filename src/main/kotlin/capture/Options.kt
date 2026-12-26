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
    var copy = false
    var collapsed = false
    fun commands() = Tools(tools.toMap(), ports)

    fun edit(parent: Component): Boolean {
        val form = JPanel(GridLayout(0,1,0,5))
        fun field(label: String, value: String, mode: Int = -1): JTextField {
            val row = JPanel(BorderLayout(8,0))
            row.add(JLabel(label).apply { preferredSize=Dimension(116,26) },BorderLayout.WEST)
            val input = JTextField(value,29)
            row.add(input)
            if (mode >= 0) row.add(button("…",tr("browse")) {
                val chooser = JFileChooser(input.text.ifEmpty { home })
                chooser.fileSelectionMode = mode
                if (chooser.showOpenDialog(parent)==JFileChooser.APPROVE_OPTION) input.text=chooser.selectedFile.absolutePath
            }, BorderLayout.EAST)
            form.add(row)
            return input
        }
        val pics = field(tr("images"), pictures,JFileChooser.DIRECTORIES_ONLY)
        val vids = field(tr("movies"), movies,JFileChooser.DIRECTORIES_ONLY)
        val clip = JCheckBox(tr("clipboard"),copy)
        form.add(clip)
        val port = field(tr("ports"),ports)
        port.toolTipText = tr("ports.tip")
        form.add(JLabel(tr("tools")))
        val paths = listOf("adb","hdc","xcrun","ffmpeg","ffprobe").associateWith {
            field(it,tools[it].orEmpty(),JFileChooser.FILES_ONLY)
        }
        fun abs(input: JTextField) = input.text.trim().replaceFirst(Regex("^~/"),"$home/")
        val results = JLabel()
        val checkPaths = button(tr("check"), tr("found")) {
            val lookup = Tools(paths.mapValues { abs(it.value) })
            val missing = paths.keys.filter { lookup.find(it) == null }
            results.text = if (missing.isEmpty()) tr("found") else tr("absent") + " · " + missing.joinToString()
        }
        form.add(JPanel(BorderLayout(8,0)).apply {
            add(checkPaths, BorderLayout.WEST)
            add(results)
        })
        val clear = JCheckBox(tr("clear"))
        form.add(clear)
        form.add(JLabel("DeviceSnap · gdutxiaoxu · https://github.com/gdutxiaoxu/DeviceSnap"))
        while (JOptionPane.showConfirmDialog(parent,form,tr("settings.title"),JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            if (!File(abs(pics)).isAbsolute || !File(abs(vids)).isAbsolute ||
                port.text.split(',').any { (it.trim().toIntOrNull() ?: 0) !in 1..65535 } ||
                paths.values.any { it.text.isNotBlank() && !executable(File(abs(it))) }) {
                JOptionPane.showMessageDialog(parent,tr("invalid"))
                continue
            }
            if (clear.isSelected) history.clear()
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
