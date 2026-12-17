package br.com.dio.orcamento.assistant;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import br.com.dio.orcamento.audit.InteractionAuditService;
import br.com.dio.orcamento.audit.InteractionChannel;

/**
 * Entende o comando (texto) e responde, chamando as tools quando preciso.
 * Toda interação fica registrada na auditoria, inclusive as que falham.
 */
@Service
public class AssistantService {

    private static final Locale PT_BR = Locale.of("pt", "BR");

    private final ChatClient chatClient;
    private final Clock clock;
    private final InteractionAuditService audit;

    public AssistantService(ChatClient budgetChatClient, Clock clock, InteractionAuditService audit) {
        this.chatClient = budgetChatClient;
        this.clock = clock;
        this.audit = audit;
    }

    public String answer(String command, InteractionChannel channel) {
        if (command == null || command.isBlank()) {
            throw new IllegalArgumentException("O comando está vazio. Não entendi o que foi dito.");
        }
        long startedAt = System.currentTimeMillis();
        try {
            String answer = chatClient.prompt()
                    .system(s -> s.param("today", today()))
                    .user(command.strip())
                    .call()
                    .content();
            audit.recordSuccess(channel, command, answer, System.currentTimeMillis() - startedAt);
            return answer;
        } catch (RuntimeException e) {
            audit.recordFailure(channel, command, e, System.currentTimeMillis() - startedAt);
            throw e;
        }
    }

    /** Ex.: "quarta-feira, 2026-12-17". O dia da semana ajuda com "segunda passada". */
    private String today() {
        LocalDate today = LocalDate.now(clock);
        return today.getDayOfWeek().getDisplayName(TextStyle.FULL, PT_BR) + ", "
                + today.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }
}
