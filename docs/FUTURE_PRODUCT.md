# Visão do produto futuro

Ideias registradas, **não implementadas** nesta POC. A ordem abaixo é uma
possibilidade, não um compromisso.

## Melhorar a evidência

- **Sugestões baseadas em evidências.** A aplicação já identifica algumas
  seções do currículo e prioriza evidências de experiência e projetos. Poderia
  usar essa informação para sugerir onde esclarecer experiências existentes.
  As sugestões devem continuar condicionais: o sistema não sabe o que a pessoa
  viveu.
- **Calibração dos pesos.** A aplicação já diferencia requisitos obrigatórios e
  diferenciais. Os pesos atuais são ponto de partida e precisam de avaliação.
- **Confiança por classificação.** Uma medida de confiança poderia ajudar a
  distinguir evidências fortes de casos que precisam de revisão.
- **Semantic matching por embeddings.** "Criação de serviços HTTP" e "APIs REST"
  descrevem a mesma experiência com palavras diferentes. Um modelo de embeddings
  capturaria isso sem depender de aliases cadastrados à mão.

## Melhorar o produto

- **Análise de ATS.** Estrutura, seções, legibilidade e formatação do PDF, sem
  prometer que um ATS específico vai ler o documento da mesma forma.
- **Um currículo contra N vagas.** Comparar o mesmo currículo com várias vagas e
  ranquear as que mais combinam.
- **Banco de dados.** A ordem de dor é: primeiro o dicionário de aliases vira
  arquivo JSON/CSV externo, editável sem recompilar; depois, se houver usuários,
  H2 para aprender e MySQL para valer.

## Privacidade e LGPD

O processamento de currículos pode envolver dados pessoais mesmo sem salvar o
arquivo. A aplicação da LGPD depende do contexto de uso. Finalidade, base legal,
retenção, exclusão e segurança devem ser avaliadas antes de uso com dados reais.

## Princípio

> Não apenas diga o quanto o currículo combina com a vaga. Mostre por quê.
