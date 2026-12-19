package com.resumematch.matcher;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Separa mudancas de contexto sem quebrar listas como "configurei DNS, DHCP e TCP/IP". */
final class EvidenceClauses {
    private static final Pattern CHANGE = Pattern.compile(
            "(?iu)\\b(?:(?<plan>(?:(?:um|meu)\\s+)?plano\\s+(?:(?:de|para)\\s+(?:aprender|estudar|conhecer)|de\\s+estudos)"
                    + "|(?:tenho\\s+)?interesse\\s+em\\s+(?:aprender|estudar|conhecer)"
                    + "|(?:pretendo|quero|planejo|desejo|vou)\\s+(?:aprender|estudar|usar|utilizar|conhecer))"
                    + "|mas|porém|contudo|(?:(?:não|nao)\\s+)?tenho\\s+conhecimentos?|estou\\s+(?:estudando|aprendendo)"
                    + "|(?<action>(?:(?:não|nao|nunca|jamais)\\s+)?(?:" + ActionVerbs.VERBS + ")))\\b");

    private EvidenceClauses() {
    }

    static List<Sentence> split(String text, List<Sentence> sentences) {
        List<Sentence> result = new ArrayList<>();
        for (Sentence sentence : sentences) {
            Matcher change = CHANGE.matcher(text).region(sentence.start(), sentence.end());
            int start = sentence.start();
            boolean planned = false;
            while (change.find()) {
                if (change.group("action") != null && !planned) {
                    continue;
                }
                if (!planned) {
                    add(result, text, start, change.start());
                }
                planned = change.group("plan") != null;
                start = change.start();
            }
            if (!planned) {
                if (start == sentence.start()) {
                    result.add(sentence);
                } else {
                    add(result, text, start, sentence.end());
                }
            }
        }
        return result;
    }

    private static void add(List<Sentence> result, String text, int start, int end) {
        String clause = text.substring(start, end).strip().replaceAll("\\s+", " ");
        if (!clause.isBlank()) {
            result.add(new Sentence(clause, start, end));
        }
    }
}
