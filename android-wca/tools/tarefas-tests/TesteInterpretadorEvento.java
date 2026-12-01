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
  System.out.println("Webhook: votos, identidade da enquete e validação de origem OK");
 }
}
