package org.autojs.autojs.external.tasker

import android.content.Context
import com.joaomgcd.taskerpluginlibrary.action.TaskerPluginRunnerActionNoOutput
import com.joaomgcd.taskerpluginlibrary.input.TaskerInput
import com.joaomgcd.taskerpluginlibrary.runner.TaskerPluginResult
import com.joaomgcd.taskerpluginlibrary.runner.TaskerPluginResultSucess
import com.stardust.autojs.script.StringScriptSource
import org.autojs.autojs.model.script.ScriptFile
import org.autojs.autojs.model.script.Scripts

class TaskerActionRunner : TaskerPluginRunnerActionNoOutput<TaskerInputModel>() {
    override fun run(context: Context, input: TaskerInput<TaskerInputModel>): TaskerPluginResult<Unit> {
        val regular = input.regular
        val path = regular.path
        val script = regular.script

        if (path != null) {
            Scripts.run(ScriptFile(path))
        } else if (script != null) {
            Scripts.run(StringScriptSource(script))
        }
        return TaskerPluginResultSucess()
    }
}
