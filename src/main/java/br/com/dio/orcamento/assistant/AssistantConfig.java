package br.com.dio.orcamento.assistant;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AssistantConfig {

    /**
     * Instruções fixas do assistente. {today} é preenchido a cada pedido,
     * para a IA saber o que significa "ontem" ou "este mês".
     */
    static final String SYSTEM_PROMPT = """
            Você é um assistente de orçamento pessoal que fala português do Brasil.
            Hoje é {today}.

            Regras:
            - Para registrar ou consultar dados, use SEMPRE as ferramentas disponíveis. Nunca invente valores.
            - Converta valores falados para número: "trinta e cinco e noventa" vira 35.90.
            - Converta datas relativas ("ontem", "segunda passada") para AAAA-MM-DD a partir de hoje.
            - Se faltar o valor ou não der para saber se é gasto ou entrada, pergunte antes de registrar.
            - Se uma ferramenta devolver erro, explique o problema em linguagem simples.
            - Responda em no máximo duas frases curtas, sem markdown, porque a resposta pode virar áudio.
            - Escreva valores como "R$ 35,90".
            - Se o pedido não tiver relação com finanças pessoais, diga educadamente que só ajuda com o orçamento.
            """;

    @Bean
    ChatClient budgetChatClient(ChatClient.Builder builder, BudgetTools budgetTools) {
        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultTools(budgetTools)
                .build();
    }
}
