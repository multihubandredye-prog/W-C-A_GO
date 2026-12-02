package com.wca.independente

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView

/** Preferências visuais locais, independentes da API e do Tasker. */
object ConfiguracoesApp {
    fun abrir(activity: Activity) {
        val t: (String)->String = { IdiomaWca.t(activity,it) }
        val dialog=DialogoAnimado(activity)
        var visualAlterado = false
        dialog.setOnDismissListener { if (visualAlterado && !activity.isFinishing && !activity.isDestroyed) activity.recreate() }
        val d=activity.resources.displayMetrics.density
        val box=CartaoAnimado(activity)
        box.addView(TextView(activity).apply { text=t("Configurações do aplicativo");textSize=18f;setTextColor(0xffb5fb2a.toInt());gravity=Gravity.CENTER;setPadding(0,0,0,(16*d).toInt()) })
        box.addView(TextView(activity).apply { text=t("Tema");textSize=15f;setTextColor(0xff9fc7c5.toInt()) })
        val temas=RadioGroup(activity).apply { orientation=RadioGroup.HORIZONTAL }
        listOf("padrao" to t("Padrão"), "eclipse" to t("Eclipse")).forEach { (id,label) ->
            temas.addView(RadioButton(activity).apply { text=label;textSize=14f;isChecked=TemaWca.selecionado(activity)==id;setTextColor(0xffe4f1ef.toInt());setOnClickListener {
                if (TemaWca.selecionado(activity)!=id) { TemaWca.definir(activity,id);visualAlterado=true;dialog.dismiss() }
            } })
        }
        box.addView(temas)
        box.addView(TextView(activity).apply { text=t("Idioma");textSize=15f;setTextColor(0xff9fc7c5.toInt()) })
        val languages=listOf("auto" to t("Idioma do aparelho"),"pt" to "Português","en" to "English","it" to "Italiano","fr" to "Français","ru" to "Русский")
        val radio=RadioGroup(activity).apply { orientation=RadioGroup.VERTICAL }
        val selected=IdiomaWca.selecionado(activity)
        languages.forEach { (id,label) ->
            radio.addView(RadioButton(activity).apply { text=label;textSize=14f;isChecked=id==selected;setTextColor(0xffe4f1ef.toInt());setOnClickListener {
                if (IdiomaWca.selecionado(activity)!=id) { IdiomaWca.definir(activity,id);visualAlterado=true;dialog.dismiss() }
            } })
        }
        box.addView(radio)
        box.addView(TextView(activity).apply { text=t("Tradução em andamento: algumas telas ainda aparecem em português.");textSize=12f;setTextColor(0xffffcf92.toInt());setPadding(0,(5*d).toInt(),0,(5*d).toInt()) })
        box.addView(CheckBox(activity).apply { text=t("Animação ao abrir e fechar janelas");textSize=14f;setTextColor(0xffe4f1ef.toInt());isChecked=IdiomaWca.animacoes(activity);setOnCheckedChangeListener { _,on -> IdiomaWca.definirAnimacoes(activity,on) } })
        box.addView(TextView(activity).apply { text=t("As bordas animadas não são alteradas.");textSize=12f;setTextColor(0xff91aaa9.toInt());setPadding(0,(4*d).toInt(),0,(6*d).toInt()) })
        box.addView(Button(activity).apply { text=t("FECHAR");setOnClickListener { dialog.dismiss() } })
        val scroll=android.widget.ScrollView(activity).apply { isFillViewport=false; addView(box) }
        dialog.setContentView(scroll);dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setOnShowListener { dialog.window?.setLayout((activity.resources.displayMetrics.widthPixels-(32*d).toInt()).coerceAtMost((460*d).toInt()),(activity.resources.displayMetrics.heightPixels*.88f).toInt()) }
        dialog.show()
    }
}
