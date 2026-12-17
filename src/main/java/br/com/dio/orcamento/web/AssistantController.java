package br.com.dio.orcamento.web;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import br.com.dio.orcamento.assistant.AssistantService;
import br.com.dio.orcamento.assistant.VoiceService;
import br.com.dio.orcamento.audit.AssistantInteraction;
import br.com.dio.orcamento.audit.InteractionAuditService;
import br.com.dio.orcamento.audit.InteractionChannel;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final AssistantService assistantService;
    private final VoiceService voiceService;
    private final InteractionAuditService auditService;

    public AssistantController(AssistantService assistantService, VoiceService voiceService,
                               InteractionAuditService auditService) {
        this.assistantService = assistantService;
        this.voiceService = voiceService;
        this.auditService = auditService;
    }

    /** Mesmo fluxo da voz, mas recebendo texto. Útil para testar sem gravar áudio. */
    @PostMapping("/text")
    public AssistantResponse text(@Valid @RequestBody TextCommand request) {
        String answer = assistantService.answer(request.command(), InteractionChannel.TEXT);
        return new AssistantResponse(request.command(), answer);
    }

    /** Fluxo principal: áudio → texto → IA + tools → resposta em JSON. */
    @PostMapping(path = "/voice", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AssistantResponse voice(@RequestParam("audio") MultipartFile audio) {
        String transcription = voiceService.transcribe(audio);
        String answer = assistantService.answer(transcription, InteractionChannel.VOICE);
        return new AssistantResponse(transcription, answer);
    }

    /** Igual ao /voice, mas devolve a resposta falada (MP3). */
    @PostMapping(path = "/voice/speech", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = "audio/mpeg")
    public ResponseEntity<byte[]> voiceToSpeech(@RequestParam("audio") MultipartFile audio) {
        String transcription = voiceService.transcribe(audio);
        String answer = assistantService.answer(transcription, InteractionChannel.VOICE);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/mpeg"))
                .body(voiceService.synthesize(answer));
    }

    /** Auditoria: as últimas 50 interações com a IA. */
    @GetMapping("/interactions")
    public List<AssistantInteraction> interactions() {
        return auditService.latest();
    }

    public record TextCommand(@NotBlank @Size(max = 1000) String command) {
    }

    public record AssistantResponse(String transcription, String answer) {
    }
}
