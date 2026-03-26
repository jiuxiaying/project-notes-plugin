package com.github.projectnotes

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

@Service(Service.Level.APP)
@State(name = "ProjectNotes", storages = [Storage("project_notes.xml")])
class ProjectNotesService : PersistentStateComponent<ProjectNotesService.State> {

    data class State(
        var notes: MutableMap<String, String> = mutableMapOf()
    )

    private var myState = State()

    override fun getState(): State = myState

    override fun loadState(state: State) {
        myState = state
    }

    fun getNote(projectPath: String): String {
        return myState.notes[projectPath] ?: ""
    }

    fun setNote(projectPath: String, note: String) {
        if (note.isBlank()) {
            myState.notes.remove(projectPath)
        } else {
            myState.notes[projectPath] = note
        }
    }

    companion object {
        @JvmStatic
        fun getInstance(): ProjectNotesService {
            return ApplicationManager.getApplication().getService(ProjectNotesService::class.java)
        }
    }
}
