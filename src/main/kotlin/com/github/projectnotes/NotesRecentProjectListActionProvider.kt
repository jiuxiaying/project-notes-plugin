package com.github.projectnotes

import com.intellij.ide.RecentProjectListActionProvider
import com.intellij.ide.ReopenProjectAction
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.AnActionWrapper

class NotesRecentProjectListActionProvider : RecentProjectListActionProvider() {

    override fun getActions(addClearListItem: Boolean, useGroups: Boolean): List<AnAction> {
        return super.getActions(addClearListItem, useGroups).map { action ->
            if (action is ReopenProjectAction) {
                NoteDecoratedAction(action)
            } else {
                action
            }
        }
    }
}

private class NoteDecoratedAction(
    private val original: ReopenProjectAction
) : AnActionWrapper(original) {

    override fun update(e: AnActionEvent) {
        original.update(e)
        val note = ProjectNotesService.getInstance().getNote(original.projectPath)
        if (note.isNotBlank()) {
            val name = e.presentation.text ?: return
            e.presentation.setText("$name  ·  $note", false)
        }
    }
}
