package com.wca.independente.tarefas

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import org.json.JSONObject
import java.time.*
import java.util.concurrent.Executors

/** Alarmes são recriados a partir do arquivo privado. Ocorrências atrasadas são descartadas. */
object AgendaAndroid {
    private const val PREF="agenda_android"
    private fun alarme(c: Context)=c.getSystemService(AlarmManager::class.java)
    fun permitido(c:Context)=Build.VERSION.SDK_INT<31 || alarme(c).canScheduleExactAlarms()
    private fun pendente(c:Context,id:String,rev:String="",quando:Long=0):PendingIntent {
        val intent=Intent(c,AlarmePerfilReceiver::class.java).setData(Uri.Builder().scheme("wca-agenda").authority("perfil").appendPath(id).build())
            .putExtra("id",id).putExtra("rev",rev).putExtra("quando",quando)
        return PendingIntent.getBroadcast(c,0,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
    internal fun proxima(f:JSONObject, agora:Instant, zona:ZoneId):Instant? {
        val hora=LocalTime.parse(f.getString("horaAgendada"));val modo=f.optString("modoAgendamento","SEMANAL")
        return if(modo=="UNICA") {
            val local=LocalDate.parse(f.getString("dataAgendada")).atTime(hora)
            val offsets=zona.rules.getValidOffsets(local)
            if(offsets.isEmpty()) null else local.toInstant(offsets[0]).takeIf { it.isAfter(agora) }
        } else {
            require(modo=="SEMANAL");val diasRaw=f.getJSONArray("diasAgendamento");val dias=(0 until diasRaw.length()).map { diasRaw.getInt(it) }.toSet()
            val intervalo=f.optInt("intervaloAgendamento",0);val fimTxt=f.optString("horaFimAgendamento","")
            val fim=if(fimTxt.matches(Regex("[0-2][0-9]:[0-5][0-9]"))) LocalTime.parse(fimTxt) else null
            if(intervalo in 1..720 && fim!=null && fim.isAfter(hora)) {
                val slots=mutableListOf<LocalTime>();var t=hora
                while(!t.isAfter(fim)) { slots.add(t);t=t.plusMinutes(intervalo.toLong()) }
                return AgendaSemanal.proximaHorarios(agora,zona,slots,dias)
            }
            return AgendaSemanal.proxima(agora,zona,hora,dias)
        }
    }
    @Synchronized fun replanejar(c:Context) {
        val app=c.applicationContext;val prefs=app.getSharedPreferences(PREF,Context.MODE_PRIVATE)
        val antigos=prefs.getStringSet("ids",emptySet())?.toSet().orEmpty()
        for(id in antigos) alarme(app).cancel(pendente(app,id))
        val ids=mutableSetOf<String>()
        if(permitido(app)) {
            val raw=JSONObject(ArmazenamentoFluxos.listar(app)).getJSONArray("fluxos")
            val configs=LeitorFluxos.ler(app).associateBy { it.fluxo.id }
            for(i in 0 until raw.length()) {
                val f=raw.getJSONObject(i);if(!f.optBoolean("ativo") || f.optString("tipoGatilho")!="HORARIO")continue
                val cfg=configs[f.getString("id")] ?: continue
                val quando=proxima(f,Instant.now(),ZoneId.systemDefault()) ?: continue
                alarme(app).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,quando.toEpochMilli(),pendente(app,cfg.fluxo.id,cfg.revisao,quando.toEpochMilli()))
                ids.add(cfg.fluxo.id)
            }
        }
        check(prefs.edit().putStringSet("ids",ids).commit())
    }
    internal fun valido(c:Context,id:String,rev:String,quando:Long,agora:Long):LeitorFluxos.Config? {
        if(quando<=0 || agora<quando || agora-quando>5*60_000L) return null
        val cfg=LeitorFluxos.ler(c).firstOrNull { it.fluxo.id==id && it.fluxo.ativo && it.fluxo.tipoGatilho==MotorFluxo.TipoEvento.HORARIO && it.textoSomente() && it.revisao==rev } ?: return null
        val arr=JSONObject(ArmazenamentoFluxos.listar(c)).getJSONArray("fluxos")
        val f=(0 until arr.length()).map { arr.getJSONObject(it) }.firstOrNull { it.getString("id")==id } ?: return null
        val expected=proxima(f,Instant.ofEpochMilli(quando-1),ZoneId.systemDefault())?.toEpochMilli()
        return if(expected==quando && cfg.horarioPermite(quando)) cfg else null
    }
}

class AlarmePerfilReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val id=intent.getStringExtra("id") ?: return;val rev=intent.getStringExtra("rev") ?: return;val quando=intent.getLongExtra("quando",0)
        val pending=goAsync();val worker=Executors.newSingleThreadExecutor();worker.execute {
            try { runCatching {
                val cfg=AgendaAndroid.valido(context,id,rev,quando,System.currentTimeMillis())
                AgendaAndroid.replanejar(context)
                if(cfg!=null) ServicoAgenda.iniciar(context,id,rev,quando)
            } } finally { pending.finish();worker.shutdown() }
        }
    }
}
class ReinicioAgendaReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        if(intent.action !in setOf(Intent.ACTION_BOOT_COMPLETED,Intent.ACTION_MY_PACKAGE_REPLACED,Intent.ACTION_TIME_CHANGED,Intent.ACTION_TIMEZONE_CHANGED,AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED))return
        val pending=goAsync();val worker=Executors.newSingleThreadExecutor();worker.execute { try { runCatching { AgendaAndroid.replanejar(context) } } finally { pending.finish();worker.shutdown() } }
    }
}
