<template>
    <div class="bottom-shortcuts">
        <div class="left-shortcuts">
            <Button class="button" type="text" @focus="blurButton">
                <span>💧</span>
            </Button>
            <template v-for="shortcut in shortcuts" :key="shortcut.key">
                <Button class="button" type="text" :aria-label="shortcut.description"
                    :icon="shortcut.icon ? renderIcon(shortcut.icon) : undefined" @click="shortcut.action"
                    @focus="blurButton">
                    <span v-if="shortcut.label">{{ shortcut.label }}</span>
                </Button>
            </template>
        </div>
        <div class="symbols-scroll">
            <Button v-for="symbol in symbols" :key="symbol.hint" class="button symbol-button" type="text"
                :aria-label="`插入 ${symbol.hint}`" @click="inputText(symbol.insertText)" @focus="blurButton">
                {{ symbol.hint }}
            </Button>
        </div>
    </div>
</template>

<script setup lang="ts">
import { h } from 'vue'
import { Button } from 'ant-design-vue'

type ShortcutIcon = 'select-line' | 'copy'
type Shortcut = {
    key: string
    description: string
    label?: string
    icon?: ShortcutIcon
    action: () => void
}

const emit = defineEmits<{
    (event: 'insert-text', text: string): void
    (event: 'move-cursor', rowOffset: number, columnOffset: number): void
    (event: 'select-line'): void
    (event: 'copy-selection'): void
}>()

const shortcuts: Shortcut[] = [
    { key: 'select-line', description: '选择当前行', icon: 'select-line', action: () => emit('select-line') },
    { key: 'up', description: '光标上移一行', label: '↑', action: () => moveCursorByOffset(-1, 0) },
    { key: 'copy', description: '复制选中内容', icon: 'copy', action: () => emit('copy-selection') },
    { key: 'tab', description: '插入缩进', label: 'Tab', action: () => inputText('\t') },
    { key: 'left', description: '光标左移一格', label: '←', action: () => moveCursorByOffset(0, -1) },
    { key: 'down', description: '光标下移一行', label: '↓', action: () => moveCursorByOffset(1, 0) },
    { key: 'right', description: '光标右移一格', label: '→', action: () => moveCursorByOffset(0, 1) },
]

const symbols = [
    { hint: '(', insertText: '(' },
    { hint: ')', insertText: ')' },
    { hint: '{', insertText: '{' },
    { hint: '}', insertText: '}' },
    { hint: "'", insertText: "'" },
    { hint: '"', insertText: '"' },
    { hint: '`', insertText: '`' },
    { hint: ';', insertText: ';' },
    { hint: ',', insertText: ',' },
    { hint: ':', insertText: ':' },
    { hint: '.', insertText: '.' },
    { hint: '$', insertText: '$' },
    { hint: '[', insertText: '[' },
    { hint: ']', insertText: ']' },
    { hint: '+', insertText: '+' },
    { hint: '-', insertText: '-' },
    { hint: '*', insertText: '*' },
    { hint: '/', insertText: '/' },
    { hint: '=>', insertText: ' => ' },
    { hint: '&&', insertText: ' && ' },
    { hint: '||', insertText: ' || ' },
    { hint: '??', insertText: ' ?? ' },
    { hint: '?.', insertText: '?.' },
]

function renderIcon(name: ShortcutIcon) {
    const paths: Record<ShortcutIcon, string[]> = {
        'select-line': ['M4 5h16', 'M4 9h16', 'M4 13h16', 'M4 17h16'],
        copy: ['M8 8h12v12H8z', 'M16 8V4H4v12h4'],
    }
    return h('svg', {
        viewBox: '0 0 24 24',
        width: 18,
        height: 18,
        fill: 'none',
        stroke: 'currentColor',
        'stroke-width': 1.8,
        'stroke-linecap': 'round',
        'stroke-linejoin': 'round',
        'aria-hidden': 'true',
    }, paths[name].map((d) => h('path', { d })))
}

function inputText(text: string) {
    emit('insert-text', text)
}

function blurButton(event: FocusEvent) {
    if (event.currentTarget instanceof HTMLElement) event.currentTarget.blur()
}

function moveCursorByOffset(rowOffset: number, columnOffset: number) {
    emit('move-cursor', rowOffset, columnOffset)
}

</script>

<style scoped>
.bottom-shortcuts {
    display: flex;
    flex: 0 0 72px;
    width: 100%;
    min-width: 0;
    height: 72px;
    overflow: hidden;
    border-top: 1px solid #e8ebf2;
    background: #fff;
}

.left-shortcuts {
    display: grid;
    flex: 0 0 40%;
    width: 45%;
    grid-template-columns: repeat(4, 32px);
    grid-template-rows: repeat(2, 32px);
    justify-content: space-around;
    align-content: center;
    overflow: hidden;
}

.symbols-scroll {
    display: flex;
    flex: 1;
    min-width: 0;
    flex-wrap: wrap;
    align-content: flex-start;
    overflow-x: hidden;
    overflow-y: auto;
    margin-left: 3px;
}

.button {
    width: 35px;
    height: 40px;
    flex: 0 0 auto;
    min-width: 30px;
    padding: 0 5px;
    text-align: center;
}
</style>
