package capture

import java.awt.*
import com.intellij.icons.AllIcons
import java.awt.datatransfer.StringSelection
import java.awt.event.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.concurrent.*
import javax.swing.*
import javax.swing.border.EmptyBorder

class Panel(val prefs: Options, private val title: (String)->Unit = {}) : JPanel(BorderLayout(8,8)) {
    private val thumbnails = Executors.newSingleThreadExecutor { Thread(it,"Capture thumbnails").apply { isDaemon=true } }
    private val worker = Executors.newFixedThreadPool(3) { Thread(it,"DeviceSnap").apply { isDaemon=true } }
    private var closed = false
    private var scanning = false
    private var updating = false
    private var busy = false
    private var saving = false
    private var retry = false
    private val abandon = button(tr("abandon"),tr("unlock")) {
        if (JOptionPane.showConfirmDialog(this,tr("confirm"),tr("abandon"),
                JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION) {
            target?.let { locks.remove(it.key) }
            session=null
            retry=false
            info(tr("released"))
            controls()
        }
    }
    private var session: Recording? = null
    private var target: Device? = null
    private var startTime = 0L
    private var nextRefresh = 0L
    private var wide: Boolean? = null
    private var active: Entry? = null
    private var dialog: JDialog? = null
    private val cache = mutableMapOf<String,ImageIcon>()
    private val loading = mutableSetOf<String>()
    val devices = JComboBox<Device>()
    val preview = Preview(prefs::commands) { expand() }
    private val status = JLabel(tr("discover"))
    private val history = JPanel(BorderLayout())
    private val strip = JPanel()
    private val scroll = JScrollPane(strip)
    private val toolbar = JPanel(BorderLayout(6,6))
    private val picker = JPanel(BorderLayout(4,0))
    private val actions = JPanel(GridLayout(1,2,6,0))
    private val folder = button("",tr("folders")) { settings() }
    private val collapse = button(tr("recent"),tr("collapse")) {
        prefs.collapsed = !prefs.collapsed
        layoutFor(width,height,true)
    }
    val snap = button(tr("snap"),tr("snap.tip")) { screenshot() }
    val record = button(tr("record"),tr("record.tip")) { toggle() }
    private val timer = Timer(500) {
        val now = System.currentTimeMillis()
        if (isShowing && SwingUtilities.getWindowAncestor(this)?.isActive == true && now >= nextRefresh && !scanning && session == null && !busy) refresh()
        session?.let {
            if (!saving && !retry) {
                val elapsed = clock((now-startTime)/1000.0)
                record.text = "■  $elapsed"
                title("● $elapsed")
                if (it.ended) stop()
            }
        }
    }

    init {
        border=EmptyBorder(8,8,8,8)
        devices.addActionListener {
            if (!updating) {
                prefs.selected = selected()?.key.orEmpty()
                selected()?.let { info(tr("connected", it.name)) }
                controls()
            }
        }
        devices.minimumSize=Dimension(100,28)
        picker.add(devices)
        val extras = JPanel(GridLayout(1,2,2,0))
        extras.add(iconButton(AllIcons.Actions.Refresh,tr("refresh")) { refresh() })
        extras.add(iconButton(AllIcons.General.Settings,tr("settings")) { settings() })
        picker.add(extras,BorderLayout.EAST)
        snap.isOpaque=true
        snap.isBorderPainted=false
        snap.isContentAreaFilled=true
        snap.preferredSize=Dimension(95,34)
        snap.background=Color(53,112,212)
        snap.foreground=Color.WHITE
        record.foreground=Color(229,82,82)
        actions.add(snap)
        actions.add(record)
        folder.horizontalAlignment=SwingConstants.LEFT
        folder.icon=AllIcons.Nodes.Folder
        folder.isBorderPainted=false
        folder.isContentAreaFilled=false
        scroll.border=null
        scroll.viewport.addChangeListener { loadVisible() }
        strip.addHierarchyListener { if (strip.isShowing) SwingUtilities.invokeLater { loadVisible() } }
        scroll.horizontalScrollBar.unitIncrement=24
        scroll.verticalScrollBar.unitIncrement=24
        status.border=EmptyBorder(0,4,0,0)
        status.preferredSize=Dimension(120,22)
        addComponentListener(object: ComponentAdapter() {
            override fun componentResized(e: ComponentEvent) { layoutFor(width,height) }
        })
        layoutFor(380,700)
        controls()
        prefs.history.firstOrNull { it.file.exists() }?.let(::select)
        timer.start()
        refresh()
    }
    private fun selected() = devices.selectedItem as? Device
    private fun settings() {
        if (prefs.edit(this)) {
            if (prefs.history.isEmpty()) {
                dialog?.dispose()
                active=null
                cache.clear()
                preview.clear()
                updateHistory()
            }
            controls()
            refresh()
            active?.let(::select)
        }
    }
    private fun controls() {
        val d = selected()
        val live = session != null
        devices.isEnabled = !live && !busy
        snap.isEnabled = d != null && d.status.isBlank() && !busy && !saving
        record.isEnabled = (live || snap.isEnabled) && !busy && !saving
        if (!live) record.text=tr("record")
        if (retry && !saving) record.text=tr("retry")
        abandon.isVisible=retry && !saving
        val path = if (live || active?.video == true) prefs.movies else prefs.pictures
        folder.text = path.replaceFirst(home,"~")
        folder.toolTipText = tr("paths", prefs.pictures, prefs.movies)
        if (!live && !busy && d?.status?.isNotEmpty() == true) info(d.status)
    }
    private fun info(s: String) {
        status.text=s.lineSequence().firstOrNull().orEmpty()
        status.toolTipText=s
    }
    private fun <T> async(pool: ExecutorService=worker, work: ()->T, done: (Result<T>)->Unit) {
        pool.submit {
            val result = runCatching(work)
            SwingUtilities.invokeLater { if (!closed) done(result) }
        }
    }
    fun refresh() {
        if (scanning || session != null || busy) return
        scanning=true
        val t = prefs.commands()
        val errors = mutableListOf<String>()
        async(work={ t.discover { errors.add(it) } }) { result ->
            scanning=false
            nextRefresh=System.currentTimeMillis()+5000
            if (session != null || busy) return@async
            val list=result.getOrDefault(emptyList()).toMutableList()
            val old=selected()
            if (old != null && list.none { it.key == old.key }) list.add(old.copy(status=tr("disconnected")))
            val choice=list.find { it.key == prefs.selected } ?: list.firstOrNull { it.status.isEmpty() } ?: list.firstOrNull()
            if ((0 until devices.itemCount).map(devices::getItemAt) != list) {
                updating=true
                devices.model=DefaultComboBoxModel(list.toTypedArray())
                devices.selectedItem=choice
                updating=false
                if (choice!=null) prefs.selected=choice.key
            }
            if (choice==null) info(errors.joinToString("\n").ifEmpty { tr("none") })
            else if (old != choice || status.text==tr("discover")) info(tr("connected", choice.name))
            devices.toolTipText=errors.joinToString("\n").ifBlank { choice?.key.orEmpty() }
            controls()
        }
    }

    fun layoutFor(w: Int,h: Int,force: Boolean=false) {
        val horizontal = w > h * (if (wide==true) 1.05 else 1.2) && w >= 650
        if (!force && wide==horizontal) return
        wide=horizontal
        removeAll()
        toolbar.removeAll()
        history.removeAll()
        toolbar.add(picker)
        toolbar.add(actions,if (horizontal) BorderLayout.EAST else BorderLayout.SOUTH)
        val north = JPanel(BorderLayout(6,4))
        north.add(toolbar)
        val feedback=JPanel(BorderLayout())
        feedback.add(status)
        feedback.add(abandon,BorderLayout.EAST)
        north.add(feedback,BorderLayout.SOUTH)
        add(north,BorderLayout.NORTH)
        add(preview)
        collapse.text = if (prefs.collapsed) tr("closed") else tr("expanded")
        val head = JPanel(BorderLayout(5,0))
        head.add(collapse,BorderLayout.WEST)
        head.add(folder)
        if (horizontal) {
            north.add(head,BorderLayout.WEST)
            head.preferredSize=Dimension(252,30)
            history.preferredSize=Dimension(202,120)
            if (!prefs.collapsed) add(history,BorderLayout.WEST)
        } else {
            history.add(head,BorderLayout.NORTH)
            add(history,BorderLayout.SOUTH)
        }
        if (!prefs.collapsed) history.add(scroll)
        scroll.preferredSize=Dimension(170,96)
        updateHistory()
        revalidate()
        repaint()
    }

    private fun updateHistory() {
        strip.removeAll()
        val row = wide == true
        strip.layout=BoxLayout(strip,if (row) BoxLayout.Y_AXIS else BoxLayout.X_AXIS)
        prefs.history.forEach { e ->
            val at = SimpleDateFormat("HH:mm:ss").format(Date(e.at))
            val label = if (e.video) "▶ ${e.duration}" else at
            val text = if (row) "<html>$at  ${if (e.video) label else ""}<br>${e.device.take(16).replace("&","&amp;").replace("<","&lt;")}</html>" else label
            val b = button(text,e.path) { select(e) }
            b.accessibleContext.accessibleName = if (row) "$at ${e.device} $label" else label
            val size=if (row) Dimension(196,62) else Dimension(82,82)
            b.maximumSize=size
            b.preferredSize=size
            b.minimumSize=size
            b.font=b.font.deriveFont(11f)
            b.horizontalAlignment=if (row) SwingConstants.LEFT else SwingConstants.CENTER
            if (!row) {
                b.horizontalTextPosition=SwingConstants.CENTER
                b.verticalTextPosition=SwingConstants.BOTTOM
            }
            if (e===active) b.border=BorderFactory.createLineBorder(Color(72,135,240),2,true)
            b.icon=cache[e.path]
            b.putClientProperty("entry",e)
            strip.add(b)
        }
        strip.revalidate()
        strip.repaint()
        SwingUtilities.invokeLater { loadVisible() }
    }
    private fun loadVisible() {
        if (closed || prefs.collapsed || !strip.isShowing) return
        val visible = scroll.viewport.viewRect
        val t = prefs.commands()
        strip.components.filterIsInstance<JButton>().forEach { b ->
            if (!visible.intersects(b.bounds)) return@forEach
            val e = b.getClientProperty("entry") as Entry
            if (b.icon==null && loading.add(e.path)) {
                async(thumbnails, {
                    val img=t.frame(e.file,96)
                    val factor=minOf(60.0/img.width,46.0/img.height)
                    ImageIcon(img.getScaledInstance(maxOf(1,(img.width*factor).toInt()),maxOf(1,(img.height*factor).toInt()),Image.SCALE_SMOOTH))
                }) { res ->
                    loading.remove(e.path)
                    res.onSuccess { icon ->
                        if (e !in prefs.history) return@onSuccess
                        cache[e.path]=icon
                        strip.components.filterIsInstance<JButton>().find { it.getClientProperty("entry")===e }?.icon=icon
                    }
                }
            }
        }
    }
    private fun select(e: Entry) {
        if (!e.file.exists()) { info(tr("gone", e.path)); return }
        active=e
        preview.open(e.file)
        controls()
        updateHistory()
    }
    private fun expand() {
        if (dialog!=null) { dialog?.dispose(); return }
        val e=active ?: return
        val window=JDialog(SwingUtilities.getWindowAncestor(this),e.file.name,Dialog.ModalityType.MODELESS)
        dialog=window
        window.defaultCloseOperation=WindowConstants.DISPOSE_ON_CLOSE
        val big=Preview(prefs::commands) { window.dispose() }
        preview.pause()
        window.add(big)
        var showing=e
        val navigation = JPanel(FlowLayout())
        fun move(step: Int) {
            val next=prefs.history.getOrNull(prefs.history.indexOf(showing)+step) ?: return
            showing=next
            select(next)
            window.title=next.file.name
            big.open(next.file)
        }
        navigation.add(button(tr("previous"),tr("previous.tip")) { move(-1) })
        navigation.add(button(tr("copy.path"),tr("copy.path")) {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(showing.path),null)
        })
        navigation.add(button(tr("next"),tr("next.tip")) { move(1) })
        window.add(navigation,BorderLayout.NORTH)
        window.addWindowListener(object: WindowAdapter() {
            override fun windowClosed(event: WindowEvent) { big.close(); dialog=null }
        })
        window.setSize(900,780)
        window.setLocationRelativeTo(this)
        window.isVisible=true
        big.open(e.file)
    }
    private fun saved(file: File,d: Device,duration: String="") {
        val e=Entry(file.absolutePath,d.name,System.currentTimeMillis(),duration)
        prefs.history.add(0,e)
        while (prefs.history.size>100) cache.remove(prefs.history.removeAt(100).path)
        select(e)
        val savedAt = SimpleDateFormat("HH:mm:ss").format(Date(e.at))
        info(tr("saved", d.name, savedAt))
        status.toolTipText=file.absolutePath
    }
    private fun failure(e: Throwable) { info(e.message ?: e.javaClass.simpleName) }

    private fun screenshot() {
        val d=selected() ?: return
        val tools=prefs.commands()
        val dir=File(prefs.pictures)
        val recording=locks.contains(d.key)
        busy=true
        controls()
        info(tr("capturing"))
        async(work={
            val file=tools.snap(d,dir,recording)
            file to (if (prefs.copy) runCatching { copyImage(tools.frame(file)) }.exceptionOrNull() else null)
        }) { result ->
            busy=false
            result.onSuccess { (file,err) ->
                saved(file,d)
                if (err!=null) info(tr("copy.failed", err.message))
            }.onFailure(::failure)
            controls()
        }
    }
    private fun toggle() {
        if (session != null) { stop(); return }
        val d=selected() ?: return
        if (!locks.add(d.key)) { info(tr("locked")); return }
        target=d
        val tools=prefs.commands()
        val dir=File(prefs.movies)
        busy=true
        info(tr("starting"))
        controls()
        worker.submit {
            val result=runCatching { tools.record(d,dir) }
            SwingUtilities.invokeLater {
                busy=false
                result.onSuccess {
                    session=it
                    startTime=System.currentTimeMillis()
                    if (closed) { finishOnClose(it,d); return@invokeLater }
                    info(if (d.emulated) tr("sampling") else tr("recording", d.name))
                    record.text="■  00:00"
                }.onFailure { locks.remove(d.key); failure(it) }
                controls()
            }
        }
    }
    private fun stop() {
        val rec=session ?: return
        val d=target ?: return
        if (saving) return
        saving=true
        info(tr("finalizing"))
        record.text=tr("saving")
        controls()
        val t=prefs.commands()
        worker.submit {
            val result=runCatching {
                val f=rec.finish()
                f to runCatching { clock(t.duration(f)) }.getOrDefault("")
            }
            SwingUtilities.invokeLater {
                saving=false
                if (closed) { locks.remove(d.key); return@invokeLater }
                title("")
                result.onSuccess { (f,len) ->
                    locks.remove(d.key)
                    session=null
                    retry=false
                    saved(f,d,len)
                }.onFailure {
                    retry=true
                    failure(it)
                }
                controls()
            }
        }
    }
    private fun finishOnClose(rec: Recording,d: Device) {
        CompletableFuture.runAsync { try { rec.finish() } finally { locks.remove(d.key) } }
    }
    fun close() {
        closed=true
        timer.stop()
        dialog?.dispose()
        preview.close()
        if (!saving && !retry) session?.let { finishOnClose(it,requireNotNull(target)) }
        if (retry) target?.let { locks.remove(it.key) }
        thumbnails.shutdownNow()
        worker.shutdown()
    }
    companion object { private val locks=ConcurrentHashMap.newKeySet<String>() }
}
