package com.wca.independente

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager

/** Serviço preparado para a integração futura; não lê telas, registra texto ou executa cliques nesta versão. */
class AssistenteAcessibilidade : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit
    companion object {
        fun habilitado(context: Context): Boolean {
            val manager = context.getSystemService(AccessibilityManager::class.java) ?: return false
            val expected = ComponentName(context, AssistenteAcessibilidade::class.java)
            return manager.isEnabled && manager.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any {
                val info = it.resolveInfo?.serviceInfo ?: return@any false
                ComponentName(info.packageName, info.name) == expected
            }
        }
    }
}
