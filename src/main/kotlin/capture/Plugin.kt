package capture

import com.intellij.openapi.actionSystem.*
import com.intellij.icons.AllIcons
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.components.*
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.*
import com.intellij.ui.content.ContentFactory
import com.intellij.openapi.Disposable
import javax.swing.SwingUtilities

@State(name="DeviceCapture", storages=[Storage("deviceCapture.xml",roamingType=RoamingType.DISABLED)])
@Service(Service.Level.APP)
class Settings : PersistentStateComponent<Options> {
    private var data = Options()
    override fun getState() = data
    override fun loadState(state: Options) { data = state }
}

class Factory : ToolWindowFactory {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        uiLocale = com.intellij.DynamicBundle.getLocale()
        if (!com.intellij.openapi.util.SystemInfo.isMac) {
            val label = javax.swing.JLabel(tr("mac"), javax.swing.SwingConstants.CENTER)
            toolWindow.contentManager.addContent(ContentFactory.getInstance().createContent(label, "", false))
            return
        }
        val ui = Panel(service<Settings>().state) { title ->
            toolWindow.setTitle(title)
        }
        toolWindow.setTitleActions(listOf(object : DumbAwareAction(tr("dock"), null, AllIcons.Actions.SwapPanels) {
            override fun actionPerformed(e: AnActionEvent) {
                val bottom = toolWindow.anchor == ToolWindowAnchor.BOTTOM
                toolWindow.setAnchor(if (bottom) ToolWindowAnchor.RIGHT else ToolWindowAnchor.BOTTOM, null)
            }
        }))
        val content = ContentFactory.getInstance().createContent(ui, "", false)
        content.setDisposer(Disposable { ui.close() })
        toolWindow.contentManager.addContent(content)
    }
}

abstract class CaptureAction(private val record: Boolean): DumbAwareAction() {
    override fun actionPerformed(e: AnActionEvent) {
        val w = ToolWindowManager.getInstance(e.project ?: return).getToolWindow("DeviceSnap") ?: return
        w.show {
            val p = w.contentManager.selectedContent?.component as? Panel ?: return@show
            SwingUtilities.invokeLater { if (record) p.record.doClick() else p.snap.doClick() }
        }
    }
}
class Screenshot : CaptureAction(false)
class Record : CaptureAction(true)
