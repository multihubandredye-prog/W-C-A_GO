package com.wca.independente.tarefas;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Conversão conservadora do webhook já autenticado; não faz envios nem grava estado. */
public final class InterpretadorEvento {
    private InterpretadorEvento() {}
    public static Optional<MotorFluxo.Evento> ler(JSONObject body) {
        if (body == null) return Optional.empty();
        JSONObject p=body.optJSONObject("Payload");
        if (p==null || !(p.opt("IsFromMe") instanceof Boolean) || !(p.opt("IsGroup") instanceof Boolean)) return Optional.empty();
        if (!(body.opt("Event") instanceof String) || !(body.opt("DeviceID") instanceof String)
            || !(p.opt("Type") instanceof String) || !(p.opt("ChatID") instanceof String)
            || !(p.opt("From") instanceof String) || !(p.opt("ID") instanceof String)) return Optional.empty();
        String evento=body.optString("Event", ""), tipo=p.optString("Type", "");
        MotorFluxo.TipoEvento t;
        if ("message.poll_vote".equals(evento) && "PollResponseMessage".equals(tipo)) t=MotorFluxo.TipoEvento.RESPOSTA_ENQUETE;
        else if ("message".equals(evento)) {
            switch (tipo) {
                case "Message": t=MotorFluxo.TipoEvento.TEXTO; break;
                case "ImageMessage": t=MotorFluxo.TipoEvento.IMAGEM; break;
                case "AudioMessage": t=MotorFluxo.TipoEvento.AUDIO; break;
                case "VideoMessage": t=MotorFluxo.TipoEvento.VIDEO; break;
                case "PollMessage": t=MotorFluxo.TipoEvento.ENQUETE; break;
                default: return Optional.empty();
            }
        } else return Optional.empty();
        String conta=body.optString("DeviceID", "").split("@",2)[0].split(":",2)[0];
        String chat=p.optString("ChatID", ""), autor=p.optString("From", ""), id=p.optString("ID", "");
        boolean grupo=p.optBoolean("IsGroup");
        if (!conta.matches("[0-9]{5,20}") || chat.trim().isEmpty() || autor.trim().isEmpty() || id.trim().isEmpty()) return Optional.empty();
        if (!(autor.endsWith("@s.whatsapp.net") || autor.endsWith("@lid"))) return Optional.empty();
        if (grupo != chat.endsWith("@g.us")) return Optional.empty();
        if (!grupo && !(chat.endsWith("@s.whatsapp.net") || chat.endsWith("@lid"))) return Optional.empty();
        List<String> votos = new ArrayList<>(); String original="";
        if (t==MotorFluxo.TipoEvento.RESPOSTA_ENQUETE) {
            original=p.optString("OriginalMessageID", ""); JSONArray arr=p.optJSONArray("PollVotes");
            if (original.trim().isEmpty() || arr==null || arr.length()==0 || arr.length()>20) return Optional.empty();
            for (int i=0;i<arr.length();i++) { Object v=arr.opt(i); if (!(v instanceof String) || ((String)v).trim().isEmpty()) return Optional.empty(); votos.add((String)v); }
        }
        long instante; try { instante=java.time.Instant.parse(p.optString("Timestamp", "")).toEpochMilli(); } catch(Exception ex) { return Optional.empty(); }
        return Optional.of(new MotorFluxo.Evento(conta, chat, autor, id,
            grupo ? MotorFluxo.Origem.GRUPO : MotorFluxo.Origem.INDIVIDUAL, t, p.optBoolean("IsFromMe"),
            p.optString("Body", ""), votos, original, instante));
    }
}
