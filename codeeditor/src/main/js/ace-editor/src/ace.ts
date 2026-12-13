import { edit } from 'ace-code'
import type { Editor } from 'ace-code'
import { LanguageProvider } from 'ace-linters/build/ace-linters'
import type { TsServiceOptions } from 'ace-linters/build/ace-linters'
import { Mode as TypeScriptMode } from 'ace-code/src/mode/typescript'
import { Mode as JavaScriptMode } from 'ace-code/src/mode/javascript'
import { Mode as JsonMode } from 'ace-code/src/mode/json'
import { Search } from 'ace-code/src/ext/searchbox'
import * as chromeTheme from 'ace-code/src/theme/chrome'
import 'ace-code/src/ext/language_tools'
import { ref } from 'vue'
import {
    getCurrentFile,
    getV6Types as fetchV6Types,
    getV7Types as fetchV7Types,
    notifyDirtyChanged,
    type EditorFile,
    type TypeFiles,
} from './host_call'

const modes = {
    typescript: new TypeScriptMode(),
    javascript: new JavaScriptMode(),
    json: new JsonMode(),
}
const sampleCode = `interface Greeting {
  name: string
}
  
function greet(person: Greeting): string {
  return \`Hello, \${person.name}!\`
}

log(greet({ name: 'Ace' }))
`

const languageWorker = new Worker(
    new URL('./language-service-worker.ts', import.meta.url), {
    type: 'module',
})
const languageProvider = LanguageProvider.create(languageWorker)

export const cursor = ref({ row: 1, column: 1 })
export const characterCount = ref(0)
export const lineCount = ref(1)
export const language = ref<keyof typeof modes>('typescript')
export const currentFile = ref<EditorFile | null>(null)
export const isDirty = ref(false)

let typeFileVersion = 0
let savedContent = ''
let activeEditor: Editor | null = null
let lastNotifiedDirty: boolean | undefined

function updateDirty(content: string) {
    const dirty = content !== savedContent
    isDirty.value = dirty
    if (lastNotifiedDirty !== dirty) {
        lastNotifiedDirty = dirty
        notifyDirtyChanged(dirty)
    }
}

function registerTypes(files: TypeFiles, version: 'v6' | 'v7') {
    typeFileVersion += 1
    const extraLibs: NonNullable<TsServiceOptions['extraLibs']> = {}
    for (const [path, content] of Object.entries(files)) {
        extraLibs[path] = { content, version: typeFileVersion }
    }
    const nodeRuntime = version === 'v7'
    languageProvider.setGlobalOptions('typescript', {
        compilerOptions: {
            lib: ['esnext'],
            target: 'esnext',
            module: 'esnext',
            moduleResolution: 'node10',
            baseUrl: `/types/${version}`,
            paths: {
                '@/*': ['*'],
                ...(nodeRuntime ? { 'node:*': ['node_modules/@types/node/*.d.ts'] } : {}),
            },
            allowSyntheticDefaultImports: true,
            esModuleInterop: true,
            skipLibCheck: true,
            ...(nodeRuntime ? {
                types: ['node'],
                typeRoots: ['/types/v7/node_modules/@types'],
            } : {}),
        },
        extraLibs,
    })
}

export async function getV6Types() {
    registerTypes(await fetchV6Types(), 'v6')
}

export async function getV7Types() {
    registerTypes(await fetchV7Types(), 'v7')
}

function getLanguage(file: EditorFile | null): keyof typeof modes {
    switch (file?.extension.toLowerCase()) {
        case 'json':
            return 'json'
        case 'js':
        case 'jsx':
        case 'mjs':
        case 'cjs':
        case 'nodejs':
            return 'javascript'
        default:
            return 'typescript'
    }
}

function usesNodeTypes(file: EditorFile | null): boolean {
    return ['cjs', 'mjs', 'nodejs', 'ts'].includes(file?.extension.toLowerCase() ?? '')
}

function initConfig(editor: Editor, file: EditorFile | null) {
    editor.setTheme(chromeTheme)
    language.value = getLanguage(file)
    editor.session.setMode(modes[language.value])
    editor.setOptions({
        fontSize: '14px',
        showPrintMargin: false,
        tabSize: 2,
        useSoftTabs: true,
        wrap: false,
        enableMobileMenu: true,
        enableBasicAutocompletion: true,
        enableLiveAutocompletion: true,
    })
}

export async function createAceEditor(el: HTMLElement): Promise<Editor> {
    const file = await getCurrentFile()
    currentFile.value = file
    if (usesNodeTypes(file)) {
        await getV7Types()
    } else {
        await getV6Types()
    }

    const editor = edit(el, {
        value: file?.content ?? sampleCode
    })
    activeEditor = editor
    savedContent = editor.getValue()
    initConfig(editor, file)
    languageProvider.registerEditor(editor, { filePath: file?.path ?? 'main.ts' })
    editor.session.on('change', updateStatus)
    editor.selection.on('changeCursor', updateStatus)
    function updateStatus() {
        const position = editor.getCursorPosition()
        const content = editor.getValue()
        cursor.value = { row: position.row + 1, column: position.column + 1 }
        characterCount.value = content.length
        lineCount.value = editor.session.getLength()
        if (currentFile.value) {
            currentFile.value = {
                ...currentFile.value,
                content,
                length: content.length,
                size: new TextEncoder().encode(content).length,
            }
        }
        updateDirty(content)
    }
    updateStatus()
    return editor
}

export function markEditorSaved(content: string): void {
    savedContent = content
    updateDirty(activeEditor?.getValue() ?? content)
}

export function formatCode(): void {
    languageProvider.format()
}

export function showFindReplace(): void {
    if (activeEditor) Search(activeEditor, true)
}

export function toggleFold(): void {
    const session = activeEditor?.session
    if (!session) return
    if (session.getAllFolds().length > 0) {
        session.unfold()
    } else {
        session.foldAll()
    }
}
