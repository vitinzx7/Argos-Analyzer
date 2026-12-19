package com.resumematch.matcher;

/**
 * Trecho de uma secao de requisitos que nao entrou no calculo.
 *
 * @param text o trecho como aparece na vaga, sem marcador de lista
 * @param section secao de onde o trecho veio
 * @param reason por que o trecho ficou de fora
 * @param resumeEvidence para formacao e idioma, o trecho do curriculo que
 *        parece responder ao pedido; null quando nao ha ou quando nao se aplica
 */
public record UnevaluatedItem(String text, JobSection section, Reason reason, String resumeEvidence,
        String profileNote) {

    public enum Reason {
        /** Formacao para conferencia. */
        EDUCATION,
        /** Idioma para conferencia. */
        LANGUAGE,
        /** Nenhum termo do dicionario no trecho. */
        NO_KNOWN_TERM,
        /** A vaga informa que o requisito nao e exigido. */
        NOT_REQUIRED
    }

    public UnevaluatedItem(String text, JobSection section, Reason reason) {
        this(text, section, reason, null, null);
    }

    UnevaluatedItem withResumeEvidence(String evidence) {
        return new UnevaluatedItem(text, section, reason, evidence, ProfileEvidence.note(reason, text, evidence));
    }
}
