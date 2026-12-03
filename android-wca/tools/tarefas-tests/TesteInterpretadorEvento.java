import com.wca.independente.tarefas.*;
import org.json.*;
public class TesteInterpretadorEvento {
 static void ok(boolean b) {if(!b)throw new AssertionError();}
 public static void main(String[] args) {
  JSONObject p=new JSONObject().put("Timestamp","2026-09-16T12:00:00Z").put("Type","PollResponseMessage").put("ID","v1").put("IsFromMe",false).put("IsGroup",false).put("ChatID","123@s.whatsapp.net").put("From","123@s.whatsapp.net").put("OriginalMessageID","poll-1").put("PollOptions",new JSONArray().put("A").put("B")).put("PollVotes",new JSONArray().put("B"));
  JSONObject b=new JSONObject().put("Event","message.poll_vote").put("DeviceID","5511999999999@s.whatsapp.net").put("Payload",p);
  MotorFluxo.Evento e=InterpretadorEvento.ler(b).orElseThrow();
  ok(e.escolhasEnquete.size()==1 && e.escolhasEnquete.get(0).equals("B"));ok(e.enqueteOriginal.equals("poll-1"));ok(e.conta.equals("5511999999999"));
  p.remove("PollVotes");ok(InterpretadorEvento.ler(b).isEmpty());p.put("PollVotes",new JSONArray().put("B"));
  p.remove("IsFromMe");ok(InterpretadorEvento.ler(b).isEmpty());p.put("IsFromMe",true);ok(InterpretadorEvento.ler(b).orElseThrow().enviadoPorMim);p.put("IsFromMe",false);
  p.put("IsGroup",true);ok(InterpretadorEvento.ler(b).isEmpty());p.put("ChatID","123@g.us");ok(InterpretadorEvento.ler(b).isPresent());
  b.put("Event","message.reaction");ok(InterpretadorEvento.ler(b).isEmpty());
  JSONObject m=new JSONObject().put("Timestamp","2026-09-16T12:00:00Z").put("IsFromMe",false).put("IsGroup",false).put("ChatID","123@s.whatsapp.net").put("From","123@s.whatsapp.net");
  JSONObject w=new JSONObject().put("Event","message").put("DeviceID","5511999999999@s.whatsapp.net").put("Payload",m);
  m.put("Type","LinkMessage").put("ID","l1").put("Body","veja isto");MotorFluxo.Evento lm=InterpretadorEvento.ler(w).orElseThrow();ok(lm.tipo==MotorFluxo.TipoEvento.LINK);ok(lm.texto.contains("veja isto"));
  JSONObject lk=new JSONObject().put("Timestamp","2026-09-16T12:00:00Z").put("Type","LinkMessage").put("ID","l2").put("Body","https://exemplo.com/x").put("IsFromMe",false).put("IsGroup",false).put("ChatID","123@s.whatsapp.net").put("From","123@s.whatsapp.net");JSONObject wl=new JSONObject().put("Event","message").put("DeviceID","5511999999999@s.whatsapp.net").put("Payload",lk);ok(InterpretadorEvento.ler(wl).orElseThrow().tipo==MotorFluxo.TipoEvento.LINK);
  JSONObject lg=new JSONObject().put("Timestamp","2026-09-16T12:00:00Z").put("Type","LinkMessage").put("ID","l3").put("Body","https://exemplo.com/g").put("IsFromMe",false).put("IsGroup",true).put("ChatID","999@g.us").put("From","5511888888888@s.whatsapp.net");JSONObject wg=new JSONObject().put("Event","link_message_group").put("DeviceID","5511999999999@s.whatsapp.net").put("Payload",lg);ok(InterpretadorEvento.ler(wg).orElseThrow().tipo==MotorFluxo.TipoEvento.LINK);
  m.put("Type","VideoNoteMessage").put("ID","v2").put("Extension",".mp4");MotorFluxo.Evento vn=InterpretadorEvento.ler(w).orElseThrow();ok(vn.tipo==MotorFluxo.TipoEvento.VIDEO&&vn.extensaoConfiavel&&vn.extensao.equals(".mp4"));
  m.put("Type","DocumentMessage").put("ID","d1").put("Extension",".PDF");MotorFluxo.Evento doc=InterpretadorEvento.ler(w).orElseThrow();ok(doc.tipo==MotorFluxo.TipoEvento.DOCUMENTO&&doc.extensaoConfiavel&&doc.extensao.equals(".pdf"));
  m.put("Extension","");ok(InterpretadorEvento.ler(w).orElseThrow().extensaoConfiavel==false);
  m.put("Type","StickerMessage").put("ID","s1").put("Extension",".webp");ok(InterpretadorEvento.ler(w).orElseThrow().tipo==MotorFluxo.TipoEvento.FIGURINHA);
  m.put("Type","ImageMessage").put("ID","i1").put("Extension",".jpg");ok(InterpretadorEvento.ler(w).orElseThrow().extensaoConfiavel==false);
  m.put("Extension",".jpeg");MotorFluxo.Evento jpg=InterpretadorEvento.ler(w).orElseThrow();ok(jpg.extensaoConfiavel&&jpg.extensao.equals(".jpg"));
  m.put("Extension",".png");ok(InterpretadorEvento.ler(w).orElseThrow().extensaoConfiavel);
  m.put("Type","AudioMessage").put("ID","a1").put("Extension",".enc");ok(InterpretadorEvento.ler(w).orElseThrow().extensaoConfiavel==false);
  m.put("Extension",".ogg");ok(InterpretadorEvento.ler(w).orElseThrow().extensaoConfiavel);
  m.put("Type","QuoteMessage").put("ID","q1").put("Body","resposta").put("Image",new JSONObject().put("URL","u"));m.remove("Extension");ok(InterpretadorEvento.ler(w).orElseThrow().tipo==MotorFluxo.TipoEvento.IMAGEM);
  m.remove("Image");ok(InterpretadorEvento.ler(w).orElseThrow().tipo==MotorFluxo.TipoEvento.TEXTO);
  m.put("Type","ContactMessage").put("ID","c1");ok(InterpretadorEvento.ler(w).isEmpty());
  System.out.println("Webhook: votos, identidade da enquete e validação de origem OK");
 }
}
