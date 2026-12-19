package com.evoxfix.charginginfo

import android.widget.TextView
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class HookEntry : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.android.systemui") return

        val indicationClass = XposedHelpers.findClassIfExists(
            "com.android.systemui.statusbar.phone.KeyguardIndicationTextView",
            lpparam.classLoader,
        ) ?: return

        val enforceThreeLines = { view: Any ->
            if (view is TextView) {
                view.isSingleLine = false
                if (view.maxLines < 3) {
                    view.maxLines = 3
                }
            }
        }

        XposedBridge.hookAllConstructors(
            indicationClass,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    enforceThreeLines(param.thisObject)
                }
            },
        )

        XposedBridge.hookAllMethods(
            indicationClass,
            "onFinishInflate",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    enforceThreeLines(param.thisObject)
                }
            },
        )

        XposedBridge.hookAllMethods(
            indicationClass,
            "switchIndication",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    enforceThreeLines(param.thisObject)
                }
            },
        )

        XposedHelpers.findAndHookMethod(
            TextView::class.java,
            "setMaxLines",
            Int::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (indicationClass.isInstance(param.thisObject)) {
                        val requested = param.args[0] as Int
                        if (requested in 1..2) {
                            param.args[0] = 3
                        }
                    }
                }
            },
        )

        XposedHelpers.findAndHookMethod(
            TextView::class.java,
            "setSingleLine",
            Boolean::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (indicationClass.isInstance(param.thisObject) && param.args[0] == true) {
                        param.args[0] = false
                    }
                }
            },
        )

        XposedBridge.log("EvoXChargingInfoFix: hooked KeyguardIndicationTextView (3-line mode)")
    }
}
