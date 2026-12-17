package br.com.dio.orcamento.assistant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import br.com.dio.orcamento.audit.InteractionAuditService;
import br.com.dio.orcamento.audit.InteractionChannel;
import br.com.dio.orcamento.web.AssistantController;

/** Testa só a camada HTTP: a IA e a voz são substituídas por mocks. */
@WebMvcTest(AssistantController.class)
class AssistantControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    AssistantService assistantService;

    @MockitoBean
    VoiceService voiceService;

    @MockitoBean
    InteractionAuditService auditService;

    @Test
    void textCommandReturnsTheAnswer() throws Exception {
        when(assistantService.answer("gastei 10 no café", InteractionChannel.TEXT))
                .thenReturn("Registrei R$ 10,00 em alimentação.");

        mvc.perform(post("/api/assistant/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"command\":\"gastei 10 no café\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Registrei R$ 10,00 em alimentação."));
    }

    @Test
    void blankTextCommandIsRejectedBeforeCallingTheAi() throws Exception {
        mvc.perform(post("/api/assistant/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"command\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.startsWith("command:")));

        verifyNoInteractions(assistantService);
    }

    @Test
    void voiceCommandIsTranscribedAndAnswered() throws Exception {
        MockMultipartFile audio = new MockMultipartFile("audio", "comando.mp3", "audio/mpeg", new byte[]{1, 2, 3});
        when(voiceService.transcribe(any())).thenReturn("quanto eu gastei este mês?");
        when(assistantService.answer(eq("quanto eu gastei este mês?"), eq(InteractionChannel.VOICE)))
                .thenReturn("Você gastou R$ 1.200,00 este mês.");

        mvc.perform(multipart("/api/assistant/voice").file(audio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transcription").value("quanto eu gastei este mês?"))
                .andExpect(jsonPath("$.answer").value("Você gastou R$ 1.200,00 este mês."));
    }

    @Test
    void invalidAudioReturnsBadRequestWithMessage() throws Exception {
        MockMultipartFile audio = new MockMultipartFile("audio", "nota.txt", "text/plain", new byte[]{1});
        when(voiceService.transcribe(any())).thenThrow(new IllegalArgumentException("Formato de áudio não suportado."));

        mvc.perform(multipart("/api/assistant/voice").file(audio))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Formato de áudio não suportado."));
    }
}
