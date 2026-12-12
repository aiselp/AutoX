<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { characterCount, cursor, createAceEditor, currentFile, formatCode, isDirty, language, lineCount, markEditorSaved, showFindReplace, toggleFold } from './ace'
import { message } from 'ant-design-vue'
import BottomShortcuts from './components/BottomShortcuts.vue'
import EditorActions from './components/EditorActions.vue'
import { runScript, saveFile } from './host_call'
import { isAutox, registerHandler } from './js_bridge'


const editorEl = ref<HTMLElement | null>(null)
let editor: Awaited<ReturnType<typeof createAceEditor>> | null = null
const showBottomShortcuts = ref(false)
if (import.meta.env.DEV) {
  showBottomShortcuts.value = true
}

if (isAutox()) {
  registerHandler('app.onKeyboardDidShow', () => {
    showBottomShortcuts.value = true
  })
  registerHandler('app.onKeyboardDidHide', () => {
    showBottomShortcuts.value = false
  })
}

onMounted(() => {
  if (!editorEl.value) return
  void createAceEditor(editorEl.value).then((currentEditor) => {
    editor = currentEditor
  }).catch((error: unknown) => {
    console.error('Unable to initialize editor', error)
  })
})

function focusEditor() {
  editor?.focus()
}

function undo() {
  editor?.undo()
}

function redo() {
  editor?.redo()
}

function insertShortcutText(text: string) {
  if (!editor) return
  editor.insert(text)
  if (['{}', '[]', '()', "''", '""'].includes(text)) {
    editor.navigateLeft()
  }
  editor.focus()
}

function moveCursorByOffset(rowOffset: number, columnOffset: number) {
  if (!editor) return
  if (rowOffset < 0) editor.navigateUp(-rowOffset)
  else if (rowOffset > 0) editor.navigateDown(rowOffset)
  if (columnOffset < 0) editor.navigateLeft(-columnOffset)
  else if (columnOffset > 0) editor.navigateRight(columnOffset)
  editor.focus()
}

function selectCurrentLine() {
  if (!editor) return
  editor.selection.selectLine()
  editor.focus()
}

async function copySelection() {
  if (!editor) return
  const text = editor.getCopyText()
  if (!text) {
    message.info('请先选择要复制的内容')
    return
  }
  try {
    if (!navigator.clipboard?.writeText) {
      throw new Error('当前环境不支持访问剪贴板')
    }
    await navigator.clipboard.writeText(text)
    message.success('已复制')
  } catch (error) {
    console.error('Unable to copy selected editor text', error)
    message.error(error instanceof Error ? error.message : '复制失败')
  } finally {
    editor.focus()
  }
}

function handleEditCommand(command: string) {
  if (!editor) return
  if (command === 'find-replace') {
    showFindReplace()
  } else if (command === 'toggle-fold') {
    toggleFold()
  } else if (command === 'format') {
    formatCode()
  } else if (command === 'go-to-start') {
    goToLine(1)
  } else if (command === 'go-to-end') {
    const lastLine = editor.session.getLength()
    goToLine(lastLine, editor.session.getLine(lastLine - 1).length)
  }
}

function goToLine(line: number, column = 0) {
  if (!editor) return
  editor.gotoLine(line, column)
  editor.focus()
}

function saveCurrentFile() {
  if (!editor) return
  void saveFile(editor.getValue()).then((savedFile) => {
    currentFile.value = savedFile
    markEditorSaved(savedFile.content)
  }).catch((error: unknown) => {
    console.error('Unable to save current file', error)
  })
}

function runCurrentFile() {
  if (!editor) return
  void saveFile(editor.getValue()).then((savedFile) => {
    currentFile.value = savedFile
    markEditorSaved(savedFile.content)
    return runScript()
  }).catch((error: unknown) => {
    console.error('Unable to run current file', error)
    message.error(error instanceof Error ? error.message : '运行失败')
  })
}
</script>

<template>
  <main class="workspace">
    <section class="page-content">
      <section class="editor-card" aria-label="代码编辑器">
        <EditorActions :is-dirty="isDirty" :line-count="lineCount" @focus-editor="focusEditor"
          @insert-text="insertShortcutText" @undo="undo" @redo="redo" @save="saveCurrentFile" @run="runCurrentFile"
          @edit-command="handleEditCommand" @go-to-line="goToLine" />

        <div ref="editorEl" class="editor"></div>
        <BottomShortcuts v-if="showBottomShortcuts" @insert-text="insertShortcutText" @move-cursor="moveCursorByOffset"
          @select-line="selectCurrentLine" @copy-selection="copySelection" />
        <footer class="statusbar">
          <span class="status-language">{{ language }}</span>
          <span>行 {{ cursor.row }}，列 {{ cursor.column }}</span>
          <span class="status-spacer"></span>
          <div class="file-tab">
            <span class="file-dot"></span>
            <span>{{ currentFile?.name ?? (language === 'json' ? 'data.json' : language === 'javascript' ? 'main.js' :
              'main.ts') }}</span>
          </div>
          <span>{{ characterCount }} 个字符</span>
          <span>UTF-8</span>
        </footer>
      </section>
    </section>
  </main>
</template>

<style scoped>
.workspace {
  display: flex;
  width: 100%;
  height: 100vh;
  height: 100dvh;
  min-height: 0;
}

.page-content {
  display: flex;
  width: min(100% - 48px, 1000px);
  min-height: 0;
  margin: 0 auto;
}

.editor-card {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
  border: 1px solid #e3e7ef;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 12px 32px rgb(34 45 76 / 6%);
}



.file-tab {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 100%;
  color: #414b60;
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
  font-size: 12px;
}

.file-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #6678e4;
}

.editor {
  flex: 1 1 0;
  width: 100%;
  min-height: 0;
}

.statusbar {
  display: flex;
  flex: 0 0 34px;
  align-items: center;
  gap: 18px;
  padding: 0 14px;
  border-top: 1px solid #eaedf3;
  background: #fbfcfe;
  color: #858da0;
  font-size: 11px;
}

.status-language {
  color: #5669d6;
  font-weight: 600;
}

.status-spacer {
  flex: 1;
}

@media (max-width: 600px) {
  .page-content {
    width: 100%;
  }

  .statusbar {
    gap: 10px;
    padding: 0 10px;
    font-size: 10px;
  }
}
</style>
