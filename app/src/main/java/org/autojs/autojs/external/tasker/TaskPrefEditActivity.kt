package org.autojs.autojs.external.tasker

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.aiselp.autox.ui.material3.components.BackTopAppBar
import com.aiselp.autox.ui.material3.theme.AppTheme
import com.joaomgcd.taskerpluginlibrary.config.TaskerPluginConfig
import com.joaomgcd.taskerpluginlibrary.config.TaskerPluginConfigHelperNoOutput
import com.joaomgcd.taskerpluginlibrary.input.TaskerInput
import org.autojs.autojs.model.explorer.ExplorerDirPage
import org.autojs.autojs.model.explorer.ExplorerItem
import org.autojs.autojs.model.explorer.Explorers
import org.autojs.autojs.ui.BaseActivity
import org.autojs.autojs.ui.edit.EditorView
import org.autojs.autojs.ui.explorer.ExplorerViewKt
import org.autojs.autoxjs.R

/**
 * Created by Stardust on 2017/3/27.
 */
class TaskPrefEditActivity : BaseActivity() {
    private var selectedScriptFilePath: String? = null
    private var preExecuteScript: String? by mutableStateOf(null)

    private val taskerConfig = object : TaskerPluginConfig<TaskerInputModel> {
        override val context: Context get() = this@TaskPrefEditActivity
        override fun finish() = this@TaskPrefEditActivity.finish()
        override fun getIntent(): Intent? = this@TaskPrefEditActivity.intent
        override fun setResult(resultCode: Int, data: Intent) =
            this@TaskPrefEditActivity.setResult(resultCode, data)

        override fun assignFromInput(input: TaskerInput<TaskerInputModel>) {
            selectedScriptFilePath = input.regular.path
            preExecuteScript = input.regular.script
        }

        override val inputForTasker: TaskerInput<TaskerInputModel>
            get() = TaskerInput(TaskerInputModel(selectedScriptFilePath, preExecuteScript))
    }

    private val helper by lazy {
        object :
            TaskerPluginConfigHelperNoOutput<TaskerInputModel, TaskerActionRunner>(taskerConfig) {
            override val inputClass = TaskerInputModel::class.java
            override val runnerClass = TaskerActionRunner::class.java

            override fun addToStringBlurb(
                input: TaskerInput<TaskerInputModel>,
                blurbBuilder: StringBuilder
            ) {
                if (input.regular.path.isNullOrEmpty() && input.regular.script.isNullOrEmpty()) {
                    blurbBuilder.append(getString(R.string.text_path_is_empty))
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        helper.onCreate()

        val explorerViewKt = ExplorerViewKt(this).apply {
            setExplorer(
                Explorers.external(),
                ExplorerDirPage.createRoot(Environment.getExternalStorageDirectory())
            )
            setOnItemClickListener { _, item: ExplorerItem? ->
                selectedScriptFilePath = item?.path
                helper.finishForTasker()
            }
        }

        setContent {
            val launcher = rememberLauncherForActivityResult(
                ScriptEditActivityResult(
                    getString(R.string.text_pre_execute_script),
                    getString(R.string.summary_pre_execute_script),
                )
            ) { result ->
                if (result.resultCode == RESULT_OK) {
                    preExecuteScript = result.data?.getStringExtra(EditorView.EXTRA_CONTENT)
                }
            }
            BackHandler {
                if (explorerViewKt.canGoBack()) {
                    explorerViewKt.goBack()
                } else {
                    helper.finishForTasker()
                }
            }
            AppTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(8.dp)
                ) {
                    BackTopAppBar(
                        title = stringResource(id = R.string.text_please_choose_a_script),
                        actions = {
                            TextButton(onClick = {
                                preExecuteScript = null
                                selectedScriptFilePath = null
                            }) {
                                Text(text = stringResource(id = R.string.text_clear))
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton (
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { launcher.launch(preExecuteScript) }
                    ) {
                        Text(text = stringResource(id = R.string.text_edit_prepare_script))
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    AndroidView(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        factory = { explorerViewKt }
                    )
                }
            }
        }
    }

    class ScriptEditActivityResult(private val title: String, private val summary: String) :
        ActivityResultContract<String?, ActivityResult>() {
        override fun createIntent(context: Context, input: String?): Intent {
            return Intent(context, TaskerScriptEditActivity::class.java)
                .putExtra(EditorView.EXTRA_CONTENT, input ?: "")
                .putExtra("summary", summary)
                .putExtra(EditorView.EXTRA_NAME, title)
        }

        override fun parseResult(resultCode: Int, intent: Intent?): ActivityResult {
            return ActivityResult(resultCode, intent)
        }
    }
}
