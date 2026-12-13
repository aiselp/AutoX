import { callHandler, isAutox } from './js_bridge'

export interface EditorFile {
    path: string
    name: string
    extension: string
    content: string
    length: number
    size: number
    lastModified: number
}

export type TypeFiles = Record<string, string>

function isRecord(value: unknown): value is Record<string, unknown> {
    return typeof value === 'object' && value !== null && !Array.isArray(value)
}

function isStringRecord(value: unknown): value is TypeFiles {
    return isRecord(value) && Object.values(value).every((item) => typeof item === 'string')
}

function isEditorFile(value: unknown): value is EditorFile {
    if (!isRecord(value)) return false
    return typeof value.path === 'string'
        && typeof value.name === 'string'
        && typeof value.extension === 'string'
        && typeof value.content === 'string'
        && typeof value.length === 'number'
        && typeof value.size === 'number'
        && typeof value.lastModified === 'number'
}

function callHostHandler(event: string, data?: string): Promise<Record<string, unknown>> {
    return new Promise((resolve, reject) => {
        const dispatched = callHandler(event, data, (result) => {
            try {
                const response: unknown = JSON.parse(result)
                if (!isRecord(response)) {
                    throw new Error(`Invalid response from ${event}`)
                }
                if ('error' in response) {
                    throw new Error(typeof response.error === 'string' ? response.error : `Request ${event} failed`)
                }
                resolve(response)
            } catch (error) {
                reject(error)
            }
        })
        if (!dispatched) {
            reject(new Error('AutoX host bridge is unavailable'))
        }
    })
}

export async function getCurrentFile(): Promise<EditorFile | null> {
    if (!isAutox()) return null
    const response = await callHostHandler('file.getCurrent')
    if (response.available === false) {
        return null
    }
    if (!isEditorFile(response.file)) {
        throw new Error('The host returned invalid current file metadata')
    }
    return response.file
}

export async function saveFile(content: string): Promise<EditorFile> {
    const response = await callHostHandler('file.save', content)
    if (!isEditorFile(response.file)) {
        throw new Error('The host returned invalid saved file metadata')
    }
    return response.file
}

export async function runScript(): Promise<void> {
    const response = await callHostHandler('script.run')
    if (response.started !== true) {
        throw new Error('The host did not start the script')
    }
}

export function notifyDirtyChanged(isDirty: boolean): void {
    if (isAutox()) {
        callHandler('editor.dirtyChanged', String(isDirty))
    }
}

async function getTypes(version: 'v6' | 'v7'): Promise<TypeFiles> {
    if (!isAutox()) return {}
    const response = await callHostHandler(`types.${version}`)
    if (!isStringRecord(response.files)) {
        throw new Error(`The host returned invalid ${version} type declarations`)
    }
    return response.files
}

export function getV6Types(): Promise<TypeFiles> {
    return getTypes('v6')
}

export function getV7Types(): Promise<TypeFiles> {
    return getTypes('v7')
}
