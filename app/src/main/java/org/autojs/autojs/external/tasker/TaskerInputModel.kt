package org.autojs.autojs.external.tasker

import com.joaomgcd.taskerpluginlibrary.input.TaskerInputField
import com.joaomgcd.taskerpluginlibrary.input.TaskerInputRoot
import org.autojs.autojs.external.ScriptIntents

@TaskerInputRoot
class TaskerInputModel(
    @TaskerInputField(key = ScriptIntents.EXTRA_KEY_PATH)
    var path: String? = null,
    @TaskerInputField(key = ScriptIntents.EXTRA_KEY_PRE_EXECUTE_SCRIPT)
    var script: String? = null,
) {
    constructor() : this(null, null)
}
