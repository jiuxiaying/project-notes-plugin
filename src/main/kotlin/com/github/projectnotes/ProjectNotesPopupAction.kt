package com.github.projectnotes

import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.Presentation
import com.intellij.openapi.actionSystem.ex.CustomComponentAction
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.util.Key
import com.intellij.openapi.wm.IdeFrame
import com.intellij.openapi.wm.WindowManager
import com.intellij.ui.JBColor
import com.intellij.ui.RoundedLineBorder
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.Cursor
import java.awt.Dimension
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.SwingUtilities
import javax.swing.border.CompoundBorder

class ProjectNotesPopupAction : AnAction(
    "Project Notes",
    "Show project notes popup",
    AllIcons.Actions.Edit
), CustomComponentAction, DumbAware {

    companion object {
        private const val BOUND_PROJECT_KEY = "ProjectNotes.boundProject"
        private val PRES_PROJECT_KEY = Key.create<Project>("ProjectNotes.presProject")
    }

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT

    override fun createCustomComponent(presentation: Presentation, place: String): JComponent {
        val label = JLabel().apply {
            icon = AllIcons.General.Note
            iconTextGap = JBUI.scale(6)
            font = JBUI.Fonts.toolbarFont()
            foreground = JBColor.foreground()
            isOpaque = false
            text = "Add note..."
        }

        val panel = object : JPanel(BorderLayout()) {
            override fun getPreferredSize(): Dimension {
                val pref = super.getPreferredSize()
                val h = JBUI.scale(30)
                return Dimension(pref.width, h)
            }
        }.apply {
            isOpaque = false
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            border = CompoundBorder(
                RoundedLineBorder(JBColor.border(), JBUI.scale(6)),
                JBUI.Borders.empty(0, 8)
            )
            add(label, BorderLayout.CENTER)
        }

        val mouseHandler = object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                showPopup(panel)
            }
            override fun mouseEntered(e: MouseEvent) {
                label.foreground = JBUI.CurrentTheme.Link.Foreground.ENABLED
            }
            override fun mouseExited(e: MouseEvent) {
                label.foreground = JBColor.foreground()
            }
        }
        panel.addMouseListener(mouseHandler)
        label.addMouseListener(mouseHandler)

        return panel
    }

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = true
        val project = e.project
        if (project != null && !project.isDisposed) {
            e.presentation.putClientProperty(PRES_PROJECT_KEY, project)
        }
    }

    override fun updateCustomComponent(component: JComponent, presentation: Presentation) {
        val panel = component as? JPanel ?: return
        val label = panel.getComponent(0) as? JLabel ?: return

        val project = getBoundProject(panel, presentation)
        refreshLabel(label, project)
    }

    /**
     * Get the project permanently bound to this component.
     * Once bound, it never changes (unless the project is disposed).
     */
    private fun getBoundProject(panel: JPanel, presentation: Presentation): Project? {
        val existing = panel.getClientProperty(BOUND_PROJECT_KEY) as? Project
        if (existing != null && !existing.isDisposed) {
            return existing
        }

        val resolved = resolveProject(panel, presentation)
        if (resolved != null) {
            panel.putClientProperty(BOUND_PROJECT_KEY, resolved)
        }
        return resolved
    }

    private fun resolveProject(component: JComponent, presentation: Presentation): Project? {
        val fromPresentation = presentation.getClientProperty(PRES_PROJECT_KEY)
        if (fromPresentation != null && !fromPresentation.isDisposed) {
            return fromPresentation
        }

        val window = SwingUtilities.getWindowAncestor(component)
        if (window is IdeFrame) {
            val p = window.project
            if (p != null && !p.isDisposed) return p
        }

        for (p in ProjectManager.getInstance().openProjects) {
            if (p.isDisposed) continue
            val ideFrame = WindowManager.getInstance().getIdeFrame(p)
            if (ideFrame != null) {
                val frameComponent = ideFrame.component
                if (frameComponent != null && SwingUtilities.isDescendingFrom(component, frameComponent)) {
                    return p
                }
            }
        }

        return null
    }

    private fun refreshLabel(label: JLabel, project: Project?) {
        if (project != null && !project.isDefault && !project.isDisposed) {
            val projectPath = project.basePath ?: return
            val note = ProjectNotesService.getInstance().getNote(projectPath)
            label.text = if (note.isNotBlank()) note else "Add note..."
            label.foreground = if (note.isNotBlank()) JBColor.foreground() else JBColor.GRAY
        } else {
            label.text = "Add note..."
            label.foreground = JBColor.GRAY
        }
    }

    private fun showPopup(owner: JComponent) {
        val disposable = Disposer.newDisposable("ProjectNotesPopup")

        val panel = ProjectNotesPanelBuilder.buildPanel(disposable).apply {
            preferredSize = Dimension(480, 500)
        }

        val popup = JBPopupFactory.getInstance()
            .createComponentPopupBuilder(panel, panel)
            .setTitle("Project Notes")
            .setMovable(true)
            .setResizable(true)
            .setRequestFocus(true)
            .setCancelOnClickOutside(true)
            .setCancelOnOtherWindowOpen(false)
            .createPopup()

        Disposer.register(popup, disposable)
        popup.showUnderneathOf(owner)
    }

    override fun actionPerformed(e: AnActionEvent) {
        val comp = e.inputEvent?.component as? JComponent ?: return
        showPopup(comp)
    }
}
