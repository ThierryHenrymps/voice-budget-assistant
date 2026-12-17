package br.com.dio.orcamento;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Sobe a aplicação inteira (sem chamar a OpenAI) para conferir se tudo se conecta. */
@SpringBootTest
class OrcamentoVozApplicationTests {

    @Autowired
    ChatClient budgetChatClient;

    @Test
    void contextLoads() {
        assertThat(budgetChatClient).isNotNull();
    }
}
