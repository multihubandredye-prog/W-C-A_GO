package com.wca.independente.tarefas

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Diário privado: uma ação marcada como iniciada nunca é repetida após resultado incerto. */
class BancoTarefas(c: Context): SQLiteOpenHelper(c.applicationContext,"atendimentos-wca.db",null,1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE eventos (conta TEXT NOT NULL, conversa TEXT NOT NULL, autor TEXT NOT NULL, evento TEXT NOT NULL, recebido INTEGER NOT NULL, PRIMARY KEY(conta,conversa,autor,evento))")
        db.execSQL("CREATE TABLE sessoes (conta TEXT NOT NULL, conversa TEXT NOT NULL, autor TEXT NOT NULL, fluxo TEXT NOT NULL, revisao TEXT NOT NULL, etapa TEXT NOT NULL, enquete TEXT NOT NULL, estado TEXT NOT NULL, atualizado INTEGER NOT NULL, PRIMARY KEY(conta,conversa,autor))")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) { error("Migração de atendimentos não implementada; dados preservados.") }
    data class Sessao(val fluxo: String,val revisao: String,val etapa: String,val enquete: String,val estado: String,val atualizado: Long)
    fun sessao(db: SQLiteDatabase,e: MotorFluxo.Evento): Sessao? {
        db.rawQuery("SELECT fluxo,revisao,etapa,enquete,estado,atualizado FROM sessoes WHERE conta=? AND conversa=? AND autor=?", arrayOf(e.conta,e.conversa,e.remetente)).use { c ->
            return if(c.moveToFirst()) Sessao(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getLong(5)) else null
        }
    }
    fun registrarEvento(db: SQLiteDatabase,e: MotorFluxo.Evento,agora: Long): Boolean {
        val v=ContentValues().apply { put("conta",e.conta);put("conversa",e.conversa);put("autor",e.remetente);put("evento",e.id);put("recebido",agora) }
        return db.insertWithOnConflict("eventos",null,v,SQLiteDatabase.CONFLICT_IGNORE)!=-1L
    }
    fun guardar(db: SQLiteDatabase,e: MotorFluxo.Evento,fluxo: String,revisao: String,etapa: String,enquete: String,estado: String) {
        val v=ContentValues().apply { put("conta",e.conta);put("conversa",e.conversa);put("autor",e.remetente);put("fluxo",fluxo);put("revisao",revisao);put("etapa",etapa);put("enquete",enquete);put("estado",estado);put("atualizado",System.currentTimeMillis()) }
        db.insertWithOnConflict("sessoes",null,v,SQLiteDatabase.CONFLICT_REPLACE).also { check(it!=-1L) }
    }
    fun remover(db: SQLiteDatabase,e: MotorFluxo.Evento) { db.delete("sessoes","conta=? AND conversa=? AND autor=?",arrayOf(e.conta,e.conversa,e.remetente)) }
    fun recuperarInterrompidos() { writableDatabase.execSQL("UPDATE sessoes SET estado='BLOQUEADO' WHERE estado='EXECUTANDO'") }
    fun bloquear(e: MotorFluxo.Evento) { writableDatabase.execSQL("UPDATE sessoes SET estado='BLOQUEADO', atualizado=? WHERE conta=? AND conversa=? AND autor=?", arrayOf(System.currentTimeMillis(),e.conta,e.conversa,e.remetente)) }
    fun totalBloqueadas(): Long = android.database.DatabaseUtils.longForQuery(readableDatabase,"SELECT count(*) FROM sessoes WHERE estado='BLOQUEADO'",null)
    /** Exclusivamente sob confirmação do usuário; não afeta eventos, histórico ou mensagens. */
    fun zerarSessoes() { writableDatabase.delete("sessoes",null,null) }
}
