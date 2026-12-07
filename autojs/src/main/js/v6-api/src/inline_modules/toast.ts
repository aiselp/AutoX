import { setGlobal } from "@/utils";

const _runtime = runtime as any

/**
 * 以气泡显示信息 message 几秒。(具体时间取决于安卓系统，一般都是 2 秒)。
 * 注意，信息的显示是"异步"执行的。
 * @param message 要显示的信息
 */
export function toast(text: string) {
    _runtime.toast(text);
}

/**
 * 相当于 toast(message); log(message)。
 * 显示信息 message 并在控制台中输出。
 * @param message 要显示的信息
 */
export function toastLog(text: string) {
    _runtime.toast(text);
    global.log(text);
}

type _toast = typeof toast
type _toastLog = typeof toastLog

declare global {
    /**
        * 以气泡显示信息 message 几秒。(具体时间取决于安卓系统，一般都是 2 秒)。
        * 注意，信息的显示是"异步"执行的。
        * @param message 要显示的信息
    */
    var toast: _toast
    /**
        * 相当于 toast(message); log(message)。
        * 显示信息 message 并在控制台中输出。
        * @param message 要显示的信息
    */
    var toastLog: _toastLog
}

setGlobal({
    toast, toastLog
})
