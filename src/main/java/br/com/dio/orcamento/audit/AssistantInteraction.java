package br.com.dio.orcamento.audit;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Registro de auditoria: o que foi pedido à IA, o que ela respondeu e quanto tempo levou. */
@Entity
@Table(name = "assistant_interactions")
public class AssistantInteraction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private InteractionChannel channel;

    @Column(nullable = false, length = 2000)
    private String command;

    @Column(length = 2000)
    private String answer;

    @Column(nullable = false)
    private boolean success;

    @Column(length = 500)
    private String error;

    @Column(nullable = false)
    private long durationMs;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected AssistantInteraction() {
        // exigido pelo JPA
    }

    AssistantInteraction(InteractionChannel channel, String command, String answer,
                         boolean success, String error, long durationMs, Instant createdAt) {
        this.channel = channel;
        this.command = command;
        this.answer = answer;
        this.success = success;
        this.error = error;
        this.durationMs = durationMs;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public InteractionChannel getChannel() { return channel; }
    public String getCommand() { return command; }
    public String getAnswer() { return answer; }
    public boolean isSuccess() { return success; }
    public String getError() { return error; }
    public long getDurationMs() { return durationMs; }
    public Instant getCreatedAt() { return createdAt; }
}
