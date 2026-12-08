import { XML } from "@/ui";

/**
 * rawWindow 的可选配置。后续新增选项时在这里扩展，脚本的调用方式保持不变。
 */
export interface RawWindowOptions {
    /** 窗口初始 x 坐标（相对屏幕左上角，px） */
    x?: number;
    /** 窗口初始 y 坐标（相对屏幕左上角，px） */
    y?: number;
    /** 窗口初始宽度（px），默认包裹内容 */
    width?: number;
    /** 窗口初始高度（px），默认包裹内容 */
    height?: number;
    /** 是否可触摸，默认 true */
    touchable?: boolean;
    /** 是否覆盖状态栏，默认 false */
    coverStatusBar?: boolean;
}

function window(xml: XML | string): any {
    if (typeof (xml) !== 'string') {
        xml = xml.toXMLString();
    }
    let window;
    ui.run(() => {
        window = wrap(runtime.floaty.window(function (context: android.Context, parent: unknown) {
            runtime.ui.layoutInflater.setContext(context);
            return runtime.ui.layoutInflater.inflate(xml.toString(), parent, true);
        }));
    })
    return window;
}

function rawWindow(xml: XML | string, options?: RawWindowOptions): any {
    if (typeof (xml) !== 'string') {
        xml = xml.toXMLString();
    }
    let window;
    ui.run(() => {
        window = wrap(runtime.floaty.rawWindow(function (context: android.Context, parent: unknown) {
            runtime.ui.layoutInflater.setContext(context);
            return runtime.ui.layoutInflater.inflate(xml.toString(), parent, true);
        }, options || {}));
    })
    return window;
}

function wrap(window: any) {
    var proxyObject = new com.stardust.autojs.rhino.ProxyJavaObject(global, window, window.getClass());
    proxyObject.__proxy__ = {
        set: function (name: string, value: unknown) {
            window[name] = value;
        },
        get: function (name: string) {
            var value = window[name];
            if (typeof (value) == 'undefined') {
                if (!value) {
                    value = window.findView(name);
                }
                if (!value) {
                    value = undefined;
                }
            }
            return value;
        }
    };
    return proxyObject;
}
/**
 * 自定义 Toast 的可选配置。
 * bg / textColor 为 Android COLOR 整数（如 colors.parseColor("#DD333333")），
 * icon 为 base64 图片（可带 data:image/...;base64, 前缀）。
 */
interface CustomToastConfig {
    /** 是否同时输出到控制台，默认 false */
    log?: boolean;
    /** 显示时长（毫秒），默认 2000 */
    duration?: number;
    /** 重力方向（android.view.Gravity 常量），默认 Gravity.BOTTOM */
    gravity?: number;
    /** x 偏移（px），默认 0 */
    xOffset?: number;
    /** y 偏移（px），默认 150 */
    yOffset?: number;
    /** 透明度 0~1，默认 1 */
    alpha?: number;
    /** 背景色（COLOR 整数），默认 #DD333333 */
    bg?: number;
    /** 文字颜色（COLOR 整数），默认白色 */
    textColor?: number;
    /** 文字大小（sp），默认 16 */
    textSize?: number;
    /** 圆角半径（dp），默认 8 */
    radius?: number;
    /** 内边距（dp），默认 8 */
    padding?: number;
    /** 图标的 base64 字符串，默认无 */
    icon?: string;
    /** 是否立即覆盖当前 Toast（否则排队），默认 false */
    override?: boolean;
}
const toastX = runtime.floaty.toastX;
/** 设置自定义 Toast 的默认配置，后续 toast.show() 未指定的字段沿用该配置。 */
function initToastConfig(config: CustomToastConfig) {
    toastX.init(config);
}
/**
     * 以自定义样式显示消息（队列化）。
     * @param message 要显示的信息
     * @param config 本次显示的配置，未指定的字段沿用 toast.init() 设置的默认值
 */
function showToast(message: string, config?: CustomToastConfig) {
    if (!checkPermission()) throw new Error("showToast() 需要悬浮窗权限");
    if (arguments.length >= 2) {
        toastX.show(message, config);
    } else {
        toastX.show(message);
    }
}

function closeAll(): void {
    return runtime.floaty.closeAll();
}

function checkPermission(): boolean {
    return runtime.floaty.checkPermission();
}

function requestPermission() {
    return runtime.floaty.requestPermission();
}

var floaty = {
    window,
    rawWindow,
    closeAll,
    checkPermission,
    requestPermission,
    initToastConfig,
    showToast,
};
export default floaty;