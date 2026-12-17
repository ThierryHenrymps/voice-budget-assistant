package br.com.dio.orcamento.assistant;

import java.util.Set;

import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Converte áudio em texto (transcrição) e texto em áudio (síntese de voz). */
@Service
public class VoiceService {

    /** Formatos aceitos pela API de transcrição da OpenAI. */
    private static final Set<String> SUPPORTED_EXTENSIONS =
            Set.of("flac", "m4a", "mp3", "mp4", "mpeg", "mpga", "oga", "ogg", "wav", "webm");

    private final TranscriptionModel transcriptionModel;
    private final TextToSpeechModel textToSpeechModel;

    public VoiceService(TranscriptionModel transcriptionModel, TextToSpeechModel textToSpeechModel) {
        this.transcriptionModel = transcriptionModel;
        this.textToSpeechModel = textToSpeechModel;
    }

    public String transcribe(MultipartFile audio) {
        validate(audio);
        // getResource() mantém o nome original do arquivo; a OpenAI usa a extensão para saber o formato.
        return transcriptionModel.transcribe(audio.getResource());
    }

    public byte[] synthesize(String text) {
        return textToSpeechModel.call(text);
    }

    private void validate(MultipartFile audio) {
        if (audio == null || audio.isEmpty()) {
            throw new IllegalArgumentException("Envie um arquivo de áudio no campo 'audio'.");
        }
        String name = audio.getOriginalFilename();
        String extension = name != null && name.contains(".")
                ? name.substring(name.lastIndexOf('.') + 1).toLowerCase()
                : "";
        if (!SUPPORTED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(
                    "Formato de áudio não suportado. Use um destes: " + String.join(", ", SUPPORTED_EXTENSIONS.stream().sorted().toList()) + ".");
        }
    }
}
