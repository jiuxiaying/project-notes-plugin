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

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT

    override fun createCustomComponent(presentation: Presentation, place: String): JComponent {
        val label = JLabel().apply {
            icon = AllIcons.General.Note
            iconTextGap = JBUI.scale(6)
            font = JBUI.Fonts.toolbarFont()
            foreground = JBColor.foreground()
            isOpaque = false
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

        refreshLabel(label)
        return panel
    }

    override fun updateCustomComponent(component: JComponent, presentation: Presentation) {
        val panel = component as? JPanel ?: return
        val label = panel.getComponent(0) as? JLabel ?: return
        refreshLabel(label)
    }

    private fun refreshLabel(label: JLabel) {
        val project = findCurrentProject()
        if (project != null && !project.isDefault) {
            val projectPath = project.basePath ?: return
            val note = ProjectNotesService.getInstance().getNote(projectPath)
            label.text = if (note.isNotBlank()) note else "Add note..."
            label.foreground = if (note.isNotBlank()) JBColor.foreground() else JBColor.GRAY
        } else {
            label.text = "No project"
            label.foreground = JBColor.GRAY
        }
    }

    private fun findCurrentProject(): Project? {
        val openProjects = ProjectManager.getInstance().openProjects
        if (openProjects.isEmpty()) return null
        if (openProjects.size == 1) return openProjects[0]
        val focusedWindow = WindowManager.getInstance().mostRecentFocusedWindow
        for (p in openProjects) {
            val frame = WindowManager.getInstance().getFrame(p)
            if (frame == focusedWindow ||
                (focusedWindow != null && SwingUtilities.isDescendingFrom(focusedWindow, frame))
            ) return p
        }
        return openProjects.firstOrNull()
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

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = true
    }
}
