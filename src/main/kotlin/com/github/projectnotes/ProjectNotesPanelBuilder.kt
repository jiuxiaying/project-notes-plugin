package com.github.projectnotes

import com.intellij.ide.RecentProjectsManager
import com.intellij.ide.RecentProjectsManager.RecentProjectsChange
import com.intellij.ide.RecentProjectsManagerBase
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.util.io.FileUtil
import com.intellij.ui.DocumentAdapter
import com.intellij.ui.JBColor
import com.intellij.ui.SearchTextField
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextField
import com.intellij.util.PathUtil
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.BorderLayout
import java.awt.Component
import java.awt.Dimension
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.ScrollPaneConstants
import javax.swing.event.DocumentEvent

object ProjectNotesPanelBuilder {

    fun buildPanel(parentDisposable: Disposable): JComponent {
        val mainPanel = JPanel(BorderLayout()).apply {
            border = JBUI.Borders.empty(8, 8)
        }

        val listContainer = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            isOpaque = false
        }

        val scrollPane = JBScrollPane(listContainer).apply {
            horizontalScrollBarPolicy = ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
            isOpaque = false
            viewport.isOpaque = false
            border = JBUI.Borders.emptyTop(6)
        }

        val searchField = SearchTextField(false).apply {
            textEditor.emptyText.text = "Search projects..."
        }

        var filterText = ""

        fun rebuildList() {
            listContainer.removeAll()
            val manager = RecentProjectsManagerBase.getInstanceEx()
            val notesService = ProjectNotesService.getInstance()
            val paths = manager.getRecentPaths()

            for (projectPath in paths) {
                val projectName = manager.getProjectName(projectPath)
                val displayPath = FileUtil.getLocationRelativeToUserHome(
                    PathUtil.toSystemDependentName(projectPath), false
                )

                if (filterText.isNotEmpty()) {
                    val query = filterText.lowercase()
                    val note = notesService.getNote(projectPath).lowercase()
                    if (!projectName.lowercase().contains(query)
                        && !displayPath.lowercase().contains(query)
                        && !note.contains(query)
                    ) {
                        continue
                    }
                }

                val card = createProjectCard(projectPath, projectName, displayPath, notesService)
                listContainer.add(card)
                listContainer.add(Box.createRigidArea(Dimension(0, JBUI.scale(4))))
            }

            if (listContainer.componentCount == 0) {
                val emptyLabel = JBLabel("No projects found").apply {
                    foreground = UIUtil.getInactiveTextColor()
                    alignmentX = Component.CENTER_ALIGNMENT
                    border = JBUI.Borders.emptyTop(40)
                }
                listContainer.add(emptyLabel)
            }

            listContainer.revalidate()
            listContainer.repaint()
        }

        searchField.addDocumentListener(object : DocumentAdapter() {
            override fun textChanged(e: DocumentEvent) {
                filterText = searchField.text.trim()
                rebuildList()
            }
        })

        mainPanel.add(searchField, BorderLayout.NORTH)
        mainPanel.add(scrollPane, BorderLayout.CENTER)

        val connection = ApplicationManager.getApplication().messageBus.connect(parentDisposable)
        connection.subscribe(RecentProjectsManager.RECENT_PROJECTS_CHANGE_TOPIC, object : RecentProjectsChange {
            override fun change() {
                rebuildList()
            }
        })

        rebuildList()
        return mainPanel
    }

    private fun createProjectCard(
        projectPath: String,
        projectName: String,
        displayPath: String,
        notesService: ProjectNotesService
    ): JPanel {
        val card = JPanel(GridBagLayout()).apply {
            isOpaque = false
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, JBColor.border()),
                JBUI.Borders.empty(8, 6)
            )
        }

        val gbc = GridBagConstraints()

        val icon = try {
            RecentProjectsManagerBase.getInstanceEx().getProjectIcon(projectPath, true)
        } catch (_: Exception) {
            null
        }

        val iconLabel = JBLabel(icon).apply {
            border = JBUI.Borders.emptyRight(8)
        }

        gbc.gridx = 0
        gbc.gridy = 0
        gbc.gridheight = 2
        gbc.anchor = GridBagConstraints.NORTHWEST
        gbc.fill = GridBagConstraints.NONE
        card.add(iconLabel, gbc)

        val nameLabel = JBLabel(projectName).apply {
            font = JBUI.Fonts.label(13.0f).asBold()
        }
        gbc.gridx = 1
        gbc.gridy = 0
        gbc.gridheight = 1
        gbc.weightx = 1.0
        gbc.fill = GridBagConstraints.HORIZONTAL
        gbc.anchor = GridBagConstraints.WEST
        gbc.insets = JBUI.insetsBottom(2)
        card.add(nameLabel, gbc)

        val pathLabel = JBLabel(displayPath).apply {
            foreground = UIUtil.getInactiveTextColor()
            font = JBUI.Fonts.smallFont()
        }
        gbc.gridy = 1
        gbc.insets = JBUI.insetsBottom(4)
        card.add(pathLabel, gbc)

        val noteField = JBTextField(notesService.getNote(projectPath)).apply {
            emptyText.text = "Add note..."
        }

        noteField.document.addDocumentListener(object : DocumentAdapter() {
            override fun textChanged(e: DocumentEvent) {
                notesService.setNote(projectPath, noteField.text)
            }
        })

        gbc.gridx = 1
        gbc.gridy = 2
        gbc.insets = JBUI.emptyInsets()
        card.add(noteField, gbc)

        card.maximumSize = Dimension(Int.MAX_VALUE, card.preferredSize.height)

        return card
    }
}
