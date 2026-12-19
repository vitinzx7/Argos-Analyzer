package com.resumematch.matcher;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import com.resumematch.dictionary.TextNormalizer;

/**
 * Procura no curriculo a formacao e o idioma que a vaga pede.
 *
 * Sinaliza curso, situacao e nivel declarado para conferencia, fora da nota.
 */
public final class ProfileEvidence {

    private static final Pattern EDUCATION = Pattern.compile(
            "\\b(?:cursando|graduacao|graduad[oa]|bacharelado|bacharel|tecnologo|licenciatura"
                    + "|ensino superior|superior (?:completo|incompleto|em andamento)"
                    + "|universidade|faculdade|centro universitario|ads|analise e desenvolvimento de sistemas)\\b");
    private static final List<String> LANGUAGES = List.of(
            "ingles", "espanhol", "frances", "alemao", "italiano", "mandarim", "japones");

    private static final Pattern COMPUTING = Pattern.compile(
            "\\b(?:ads|analise e desenvolvimento de sistemas|sistemas de informacao|redes de computadores"
                    + "|ciencia da computacao|engenharia (?:da computacao|de software)|tecnologia da informacao|ti)\\b");
    private static final Pattern STUDYING = Pattern.compile(
            "\\b(?:cursando|em andamento|conclusao prevista|[0-9]+[º°o]? (?:semestre|periodo))\\b");
    private static final Pattern COMPLETED = Pattern.compile(
            "\\b(?:graduad[oa]|formad[oa]|concluid[oa]|superior completo|graduacao completa)\\b");
    private static final Pattern LEVEL = Pattern.compile("\\b[a-c][12]\\b");
    private static final Pattern DESCRIPTION = Pattern.compile(
            "\\b(?:basic[oa]|intermediari[oa]|avancad[oa]|fluente)\\b");

    static String note(UnevaluatedItem.Reason reason, String jobText, String evidence) {
        String job = TextNormalizer.normalize(jobText);
        String resume = TextNormalizer.normalize(evidence);
        if (reason == UnevaluatedItem.Reason.EDUCATION) {
            boolean related = COMPUTING.matcher(job).find() && COMPUTING.matcher(resume).find()
                    && (job.contains("correlat") || job.contains("afins") || job.contains("ensino superior em ti"));
            String field = related ? "Possível área correlata em TI. " : "Confirme o curso exigido. ";
            if (STUDYING.matcher(resume).find()) {
                return field + (COMPLETED.matcher(job).find()
                        ? "Curso em andamento. A vaga pede conclusão." : "Curso em andamento.");
            }
            if (COMPLETED.matcher(resume).find()) {
                return field + (STUDYING.matcher(job).find()
                        ? "Curso concluído. Confirme a matrícula atual." : "Conclusão declarada.");
            }
            return field + "Confirme a situação da matrícula.";
        }
        if (LANGUAGES.stream().filter(language -> resume.contains(language)).count() > 1) {
            return "Há vários idiomas no trecho. Confira o nível de cada um.";
        }
        var level = LEVEL.matcher(resume);
        String declared = level.find() ? level.group().toUpperCase(java.util.Locale.ROOT)
                : evidenceLevel(evidence);
        String detail = declared == null ? "Nível a confirmar. " : "Nível declarado " + declared + ". ";
        if (job.contains("tecnic") || job.contains("leitura")) {
            boolean reading = resume.contains("leitura de documentacao") || resume.contains("li documentacao");
            return detail + (reading ? "Há menção a leitura de documentação."
                    : "Confirme a leitura de documentação técnica.");
        }
        return detail + "Confira o nível pedido pela vaga.";
    }

    private static String evidenceLevel(String evidence) {
        var normalized = TextNormalizer.map(evidence);
        var level = DESCRIPTION.matcher(normalized.value());
        return level.find() ? evidence.substring(normalized.originalStart(level.start()),
                normalized.originalEnd(level.end())) : null;
    }

    private ProfileEvidence() {
    }

    public static List<UnevaluatedItem> attach(List<UnevaluatedItem> items, String resumeText,
            List<Sentence> sentences) {
        if (items == null || items.isEmpty() || sentences == null || sentences.isEmpty()) {
            return items == null ? List.of() : items;
        }
        ResumeSections sections = ResumeSections.read(resumeText);
        List<UnevaluatedItem> result = new ArrayList<>();
        for (UnevaluatedItem item : items) {
            Sentence found = switch (item.reason()) {
                case EDUCATION -> best(sentences, sections, ResumeSection.EDUCATION, EDUCATION);
                case LANGUAGE -> best(sentences, sections, ResumeSection.LANGUAGES, languages(item.text()));
                case NO_KNOWN_TERM, NOT_REQUIRED -> null;
            };
            result.add(found == null ? item : item.withResumeEvidence(PersonalData.mask(found.text())));
        }
        return List.copyOf(result);
    }

    /** Idiomas citados no trecho da vaga; se nenhum for citado, qualquer um serve. */
    private static Pattern languages(String jobText) {
        String normalized = TextNormalizer.normalize(jobText);
        List<String> named = LANGUAGES.stream()
                .filter(language -> Pattern.compile("\\b" + language + "\\b").matcher(normalized).find())
                .toList();
        return Pattern.compile("\\b(?:" + String.join("|", named.isEmpty() ? LANGUAGES : named) + ")\\b");
    }

    /** A primeira frase que casa, preferindo a secao propria do assunto. */
    private static Sentence best(List<Sentence> sentences, ResumeSections sections,
            ResumeSection preferred, Pattern pattern) {
        Sentence first = null;
        for (Sentence sentence : sentences) {
            if (!pattern.matcher(TextNormalizer.normalize(sentence.text())).find()) {
                continue;
            }
            if (sections.sectionAt(sentence.start()) == preferred) {
                return sentence;
            }
            if (first == null) {
                first = sentence;
            }
        }
        return first;
    }
}
