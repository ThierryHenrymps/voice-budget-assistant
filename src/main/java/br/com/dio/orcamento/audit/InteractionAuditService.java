package br.com.dio.orcamento.audit;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InteractionAuditService {

    private final AssistantInteractionRepository repository;
    private final Clock clock;

    public InteractionAuditService(AssistantInteractionRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public void recordSuccess(InteractionChannel channel, String command, String answer, long durationMs) {
        repository.save(new AssistantInteraction(channel, cut(command, 2000), cut(answer, 2000),
                true, null, durationMs, Instant.now(clock)));
    }

    @Transactional
    public void recordFailure(InteractionChannel channel, String command, Exception error, long durationMs) {
        // Erros da OpenAI podem trazer parte da chave na mensagem: guardamos só o tipo do erro.
        String message = error instanceof com.openai.errors.OpenAIException
                ? error.getClass().getSimpleName()
                : error.getClass().getSimpleName() + ": " + error.getMessage();
        repository.save(new AssistantInteraction(channel, cut(command, 2000), null,
                false, cut(message, 500), durationMs, Instant.now(clock)));
    }

    @Transactional(readOnly = true)
    public List<AssistantInteraction> latest() {
        return repository.findTop50ByOrderByIdDesc();
    }

    private static String cut(String text, int max) {
        if (text == null) {
            return null;
        }
        return text.length() <= max ? text : text.substring(0, max);
    }
}
