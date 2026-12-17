package br.com.dio.orcamento.audit;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AssistantInteractionRepository extends JpaRepository<AssistantInteraction, Long> {

    List<AssistantInteraction> findTop50ByOrderByIdDesc();
}
