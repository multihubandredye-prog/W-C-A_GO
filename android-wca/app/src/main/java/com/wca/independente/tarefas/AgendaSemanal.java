package com.wca.independente.tarefas;

import java.time.*;
import java.time.zone.ZoneRules;
import java.util.*;

/** Planeja a próxima ocorrência civil. Não cria alarmes nem envia mensagens. */
public final class AgendaSemanal {
    private AgendaSemanal() {}
    /** Dias de 1 (segunda) a 7 (domingo); lista vazia representa todos os dias.
     * Um horário inexistente por mudança de fuso é pulado; em hora repetida usa a primeira ocorrência.
     * O retorno é estritamente posterior ao instante informado. */
    public static Instant proxima(Instant depois, ZoneId zona, LocalTime horario, Set<Integer> dias) {
        Objects.requireNonNull(depois);Objects.requireNonNull(zona);Objects.requireNonNull(horario);Objects.requireNonNull(dias);
        if (dias.stream().anyMatch(d -> d==null || d<1 || d>7) || horario.getSecond()!=0 || horario.getNano()!=0)
            throw new IllegalArgumentException("Agenda inválida");
        LocalDate hoje=depois.atZone(zona).toLocalDate();ZoneRules regras=zona.getRules();
        for (int i=0;i<15;i++) {
            LocalDate data=hoje.plusDays(i);
            if(!dias.isEmpty()&&!dias.contains(data.getDayOfWeek().getValue()))continue;
            LocalDateTime local=data.atTime(horario);List<ZoneOffset> offsets=regras.getValidOffsets(local);
            if(offsets.isEmpty())continue;
            Instant instante=local.toInstant(offsets.get(0));
            if(instante.isAfter(depois))return instante;
        }
        throw new IllegalStateException("Nenhuma ocorrência encontrada");
    }
}
