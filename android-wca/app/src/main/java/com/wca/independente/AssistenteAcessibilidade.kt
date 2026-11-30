package com.wca.independente

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import java.lang.ref.WeakReference

/** Só atua após escolha explícita do usuário e somente na janela WhatsApp selecionada. */
class AssistenteAcessibilidade : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var packageNameExpected: String? = null
    private var pendingCode: String? = null
    private var stage = 0
    private var deadline = 0L
    private var absoluteDeadline = 0L
    private val tick = object : Runnable {
        override fun run() {
            val pkg = packageNameExpected ?: return
            if (SystemClock.elapsedRealtime() >= deadline || SystemClock.elapsedRealtime() >= absoluteDeadline) { cancelar(); return }
            val root = rootInActiveWindow
            try {
                if (root != null && root.packageName?.toString() == pkg) {
                    when (stage) {
                        1 -> if (click(root, "$pkg:id/button_open_qr_code_scanner", listOf("Conectar dispositivo", "Conectar um dispositivo", "Vincular dispositivo", "Vincular um dispositivo", "Link a device", "Link device", "Связать устройство", "Gerät verknüpfen"))) { stage = 2; deadline = SystemClock.elapsedRealtime() + 20_000 }
                        2 -> if (click(root, "$pkg:id/link_with_phone_number_button", listOf("Conectar com número de telefone", "Conectar com número", "Vincular com número de telefone", "Vincular com número", "Link with phone number", "Link with phone", "Связать по номеру телефона", "Mit Telefonnummer", "Numéro de téléphone"))) { stage = 3; deadline = SystemClock.elapsedRealtime() + 15_000 }
                        3 -> {
                            val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                            try {
                                val code = pendingCode
                                if (code != null && focused != null && focused.packageName?.toString() == pkg && focused.isEditable) {
                                    val args = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, code) }
                                    if (focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) cancelar()
                                }
                            } finally { focused?.recycle() }
                        }
                    }
                }
            } finally { root?.recycle() }
            if (packageNameExpected != null) handler.postDelayed(this, 500)
        }
    }
    private fun click(root: AccessibilityNodeInfo, viewId: String, labels: List<String>): Boolean {
        val byId = root.findAccessibilityNodeInfosByViewId(viewId) ?: emptyList()
        val candidates = if (byId.isNotEmpty()) byId else labels.flatMap { root.findAccessibilityNodeInfosByText(it) ?: emptyList() }
        try {
            for (node in candidates) {
                // Busca por texto exige correspondência completa para evitar cliques ambíguos.
                if (byId.isEmpty() && labels.none { it.equals(node.text?.toString()?.trim(), true) || it.equals(node.contentDescription?.toString()?.trim(), true) }) continue
                var target: AccessibilityNodeInfo? = node
                while (target != null && !target.isClickable) target = target.parent
                if (target != null && target.isEnabled && target.packageName?.toString() == packageNameExpected && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            }
        } finally { candidates.forEach { it.recycle() } }
        return false
    }
    private fun iniciar(packageName: String, code: String) {
        cancelar()
        if (packageName !in listOf("com.whatsapp", "com.whatsapp.w4b") || !code.matches(Regex("[A-Za-z0-9-]{6,20}"))) return
        packageNameExpected = packageName; pendingCode = code; stage = 1
        deadline = SystemClock.elapsedRealtime() + 15_000
        absoluteDeadline = SystemClock.elapsedRealtime() + 30_000
        handler.post(tick)
    }
    private fun cancelar() {
        handler.removeCallbacks(tick); packageNameExpected = null; pendingCode = null; stage = 0; deadline = 0L; absoluteDeadline = 0L
    }
    override fun onServiceConnected() { super.onServiceConnected(); instance = WeakReference(this) }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = cancelar()
    override fun onDestroy() { cancelar(); if (instance.get() === this) instance.clear(); super.onDestroy() }
    companion object {
        private var instance = WeakReference<AssistenteAcessibilidade>(null)
        fun iniciarAssistencia(context: Context, pkg: String, code: String): Boolean {
            if (!habilitado(context)) return false
            val service = instance.get() ?: return false
            service.handler.post { service.iniciar(pkg, code) }
            return true
        }
        fun cancelarAssistencia() { instance.get()?.let { service -> service.handler.post { service.cancelar() } } }
        // O Android pode manter a autorização registrada mas ainda não reconectar o serviço.
        fun autorizado(context: Context): Boolean {
            val expected = ComponentName(context, AssistenteAcessibilidade::class.java)
            val raw = runCatching { android.provider.Settings.Secure.getString(context.contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) }.getOrNull().orEmpty()
            return raw.split(':').any { ComponentName.unflattenFromString(it) == expected }
        }
        fun habilitado(context: Context): Boolean {
            val manager = context.getSystemService(AccessibilityManager::class.java) ?: return false
            val expected = ComponentName(context, AssistenteAcessibilidade::class.java)
            return instance.get() != null && manager.isEnabled && manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any {
                val info = it.resolveInfo?.serviceInfo ?: return@any false
                ComponentName(info.packageName, info.name) == expected
            }
        }
    }
}
