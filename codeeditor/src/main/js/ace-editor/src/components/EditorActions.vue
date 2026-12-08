<template>
  <div class="actions-container" @mousedown.prevent>
    <Space.Compact class="wrap" size="middle" wrap>
      <Dropdown v-model:open="apiMenuOpen" :trigger="['click']" overlay-class-name="rhino-api-dropdown">
        <Button :size="size" class="dbutton" :icon="renderIcon('menu')">
          <span>API</span>
        </Button>
        <template #overlay>
          <Menu mode="inline" class="rhino-api-menu" @click="onApiMenuClick">
            <SubMenu v-for="module in rhinoApiMenuData" :key="module.key" :title="module.label">
              <MenuItem v-for="member in module.members" :key="`${module.key}/${member.key}`">
                {{ member.label }}
              </MenuItem>
            </SubMenu>
          </Menu>
        </template>
      </Dropdown>
      <Dropdown :trigger="['click']">
        <Button :size="size" class="dbutton" :icon="renderIcon('edit')">
          <span>编辑</span>
        </Button>
        <template #overlay>
          <Menu @click="onEditMenuClick">
            <MenuItem v-for="item in editMenu" :key="item.key">
              {{ item.label }}
            </MenuItem>
            <SubMenu key="go-to-line" title="跳转">
              <MenuItem key="go-to-start">文件开始</MenuItem>
              <MenuItem key="go-to-end">文件末尾</MenuItem>
              <MenuItem key="go-to-custom-line">自定义行</MenuItem>
            </SubMenu>
            <MenuDivider />
            <MenuItem key="format">格式化文档</MenuItem>
          </Menu>
        </template>
      </Dropdown>
      <Button @click="emit('run')" :size="size" class="dbutton" :icon="renderIcon('run')">
        <span>运行</span>
      </Button>
      <Button :size="size" class="dbutton" :icon="renderIcon('undo')" @click="emit('undo')">
        <span>撤销</span>
      </Button>
      <Button :size="size" class="dbutton" :icon="renderIcon('redo')" @click="emit('redo')">
        <span>重做</span>
      </Button>
      <Button :size="size" class="dbutton" :icon="renderIcon('save')" @click="emit('save')">
        <span>保存</span>
        <span v-if="isDirty" class="dirty-indicator" aria-hidden="true"></span>
      </Button>
    </Space.Compact>
    <Modal v-model:open="customLineDialogOpen" title="跳转到行" cancel-text="取消" ok-text="跳转" @ok="jumpToCustomLine">
      <p>请输入行号（1 - {{ lineCount }}）</p>
      <InputNumber v-model:value="customLine" :min="1" :max="lineCount" :precision="0" style="width: 100%" />
    </Modal>
  </div>
</template>
<script setup lang="ts">
import { computed, h, ref } from "vue";
import type { SizeType } from "ant-design-vue/es/config-provider";
import type { MenuProps } from "ant-design-vue";
import {
  message,
  Space,
  Button,
  Dropdown,
  Menu,
  MenuItem,
  SubMenu,
  MenuDivider,
  Modal,
  InputNumber,
} from "ant-design-vue";
import rhinoApiMenuData from "../rhinoApiMenuData.json";

const props = defineProps<{
  isDirty: boolean;
  lineCount: number;
}>();

type EditCommand = "find-replace" | "toggle-fold" | "go-to-start" | "go-to-end" | "format";
type IconName = "menu" | "edit" | "run" | "undo" | "redo" | "save";

const emit = defineEmits<{
  (event: "focus-editor"): void;
  (event: "insert-text", text: string): void;
  (event: "edit-command", command: EditCommand): void;
  (event: "go-to-line", line: number): void;
  (event: "undo"): void;
  (event: "redo"): void;
  (event: "save"): void;
  (event: "run"): void;
}>();

const size: SizeType = "middle";
const editMenu: { key: EditCommand; label: string }[] = [
  { key: "find-replace", label: "查找/替换" },
  { key: "toggle-fold", label: "折叠/展开" },
];
const customLineDialogOpen = ref(false);
const customLine = ref<number | undefined>(1);
const apiMenuOpen = ref(false);
const canJumpToCustomLine = computed(() => customLine.value !== undefined
  && Number.isInteger(customLine.value)
  && customLine.value >= 1
  && customLine.value <= props.lineCount);
const iconPaths: Record<IconName, string> = {
  menu: "M4 6h16M4 12h16M4 18h16",
  edit: "M12 20h9M16.5 3.5a2.1 2.1 0 0 1 3 3L8 18l-4 1 1-4Z",
  run: "M8 5v14l11-7Z",
  undo: "M9 14 4 9l5-5M4 9h10a6 6 0 0 1 0 12h-2",
  redo: "m15 14 5-5-5-5m5 5H10a6 6 0 0 0 0 12h2",
  save: "M5 3h12l4 4v14H3V3h2m2 0v6h10V3M7 21v-8h10v8",
};

function renderIcon(name: IconName) {
  return h("svg", {
    class: "action-icon",
    viewBox: "0 0 24 24",
    fill: "none",
    stroke: "currentColor",
    "stroke-width": 1.8,
    "stroke-linecap": "round",
    "stroke-linejoin": "round",
    "aria-hidden": "true",
  }, [h("path", { d: iconPaths[name] })]);
}

const onEditMenuClick: MenuProps["onClick"] = ({ key }) => {
  if (key === "go-to-custom-line") {
    customLine.value = 1;
    customLineDialogOpen.value = true;
    return;
  }

  const command = [...editMenu.map((item) => item.key), "go-to-start" as const, "go-to-end" as const, "format" as const]
    .find((item) => item === String(key));
  if (command) emit("edit-command", command);
};

const onApiMenuClick: MenuProps["onClick"] = ({ key }) => {
  const [moduleKey, memberKey] = String(key).split("/");
  const member = rhinoApiMenuData
    .find((module) => module.key === moduleKey)
    ?.members.find((item) => item.key === memberKey);
  if (!member) return;

  emit("insert-text", member.insertText);
  apiMenuOpen.value = false;
};

function jumpToCustomLine() {
  if (!canJumpToCustomLine.value || customLine.value === undefined) {
    message.error(`请输入 1 到 ${props.lineCount} 之间的行号`);
    return;
  }
  emit("go-to-line", customLine.value);
  customLineDialogOpen.value = false;
}

</script>
<style scoped>
.actions-container {
  display: flex;
  justify-content: center;
}

.dbutton {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  height: 45px;
  font-size: 1.2em;
}

.dirty-indicator {
  position: absolute;
  top: 6px;
  right: 6px;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #8c8c8c;
}

.action-icon {
  width: 18px;
  height: 18px;
}

.dbutton span {
  font-size: 0.5em;
}

:global(.rhino-api-dropdown) {
  max-height: 70vh;
  overflow-y: auto;
  overscroll-behavior: contain;
}

:global(.rhino-api-dropdown .rhino-api-menu) {
  width: min(160px, calc(70vw));
  max-height: 70vh;
  overflow-y: auto;
}
</style>