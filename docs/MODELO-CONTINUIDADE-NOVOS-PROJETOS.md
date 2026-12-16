# Modelo de continuidade para novos projetos — requisito da CENTRAL DE PROJETOS

Registro: 16/12/2026. Estado: requisito e prompt reutilizável documentados; gerador no aplicativo ainda não implementado. Origem: solicitação do titular de facilitar a criação de projetos independentes, incorporando desde o início documentação permanente e continuidade interativa.

## Experiência desejada no futuro aplicativo
Na funcionalidade de criação de novos projetos, a Central deverá disponibilizar um prompt padrão único, reutilizável, independente da ideia específica, contendo metodologia, perfil tecnológico, opções de recursos e módulos autorizados e regras de continuidade, disponível para copiar e exportar em TXT. O usuário não precisa descrever a ideia dentro da Central para gerar esse prompt. Ao recebê-lo em uma nova conversa, o agente primeiro pede que o titular descreva livremente a ideia do projeto e aguarda a resposta; só depois analisa requisitos, pesquisa ferramentas pertinentes e propõe a arquitetura. O prompt deve ser útil inclusive quando a Biblioteca de Infraestrutura Reutilizável ainda não estiver disponível. O usuário poderá reutilizá-lo em outra conversa ou conta autorizada. Nenhuma credencial, configuração privada ou dado real deve ser incorporado ao prompt. Não provisionar serviços, publicar, criar repositórios ou alterar projetos externos a partir da Central.

## Conteúdo obrigatório do prompt inicial
O agente do projeto de destino, com acesso de escrita especificamente autorizado ao repositório oficial daquele projeto, deverá:
1. Identificar o repositório e a branch de trabalho; conferir conteúdo existente, permissões, código, commits e CI. Se não existir repositório autorizado, preparar a estrutura local e indicar o impedimento, sem criar/publicar automaticamente.
2. Desde a primeira etapa de desenvolvimento, criar na raiz uma única pasta `documentacao/` com quatro arquivos:
   - `STATUS-IMPLEMENTADO.md`: código, versões, funcionalidades, testes, problemas e limitações reais.
   - `PONTO-DE-CONTINUIDADE.md`: estado preciso, evidências, próximo trabalho e bloqueios.
   - `PLANEJAMENTO-IMPLEMENTACOES.md`: requisitos, prioridades, ideias, dependências e critérios de aceitação.
   - `CONTINUIDADE.md`: histórico cronológico append-only de mudanças, decisões, correções, testes e pendências.
3. Criar `AGENTS.md` na raiz, com as regras permanentes adaptadas ao projeto de destino, e adicionar links no `README.md` sem apagar conteúdo anterior. Se arquivos já existirem, ler, conciliar e completar sem sobrescrever histórico.
4. Definir os comandos: “Verifique o status do projeto” = consulta somente leitura de docs, código, commits, CI e evidências; “Continue” ou “Continue com o projeto” = mesma verificação, corrigir falhas relevantes e executar próxima etapa segura, com testes.
5. Atualizar os quatro documentos a cada mudança significativa, preferencialmente no mesmo commit; preservar histórico, conferir HEAD antes de escrever, usar atualização fast-forward com verificação de SHA esperado, reler após gravar, registrar testes aprovados/pendentes e nunca inventar resultados.
6. Em cada encerramento de etapa, apresentar relatório, situação real dos testes, limitações e próxima etapa; em último lugar, botão interativo **Continuar desenvolvimento** que envie exatamente `Continue` mediante clique. Se indisponível, permitir digitar `Continue`. Não simular botão inoperante nem continuar sem comando explícito.
7. Garantir que outro agente autorizado possa retomar pelo repositório, sem depender do chat original. Preservar dados e versões estáveis, não publicar, gerar despesas, alterar credenciais ou excluir dados sem autorização específica.

## Rótulo do botão
Manter **Continuar desenvolvimento** como padrão: descreve a retomada do trabalho, não somente uma passagem de tela. “Continuar projeto” e “Próxima etapa” são alternativas de nomenclatura discutíveis, não substituições aprovadas. O comando subjacente continua `Continue`, independentemente de eventual rótulo futuro expressamente aprovado.

## Critérios para implementar o gerador posteriormente
- Tela de criação de projeto com acesso ao prompt padrão pronto para copiar/exportar, sem exigir a ideia previamente; incluir metodologia, preferências, capacidades conhecidas e evidências de módulos, mesmo sem catálogo, sem alterar fontes. A última parte do prompt deve pedir a descrição livre da ideia e aguardar resposta antes de pesquisar e planejar.
- Copiar prompt completo e exportar TXT local; preservar acentos, nomes exatos, comandos e instruções, usar placeholders para contexto específico e não copiar informações privadas.
- Testes sintéticos: projeto vazio, projeto existente com docs a preservar, catálogo ausente, ausência de acesso GitHub, agente em outra conta, interface com/sem botão, comando de status sem escrita, comando Continue com verificação, orçamento zero e ausência de segredos.
- Em piloto autorizado, conferir estrutura no repositório de destino, documentação e histórico, sem confundir texto gerado com execução efetiva. O gerador não cria o botão dentro do APK; instrui o agente de destino a usar a interface interativa da conversa quando disponível.
- Vincular versão do modelo e evidência de proveniência no prompt/exportação. Atualizações do modelo não alteram automaticamente projetos já criados.

Modelo já disponível: [PROMPT-INICIO-PROJETO.txt](PROMPT-INICIO-PROJETO.txt). Regras de referência da própria Central: [AGENTS.md](../AGENTS.md). Backlog: [PLANEJAMENTO-IMPLEMENTACOES.md](../documentacao/PLANEJAMENTO-IMPLEMENTACOES.md).

## Fluxo padrão e pesquisa de ferramentas — esclarecimento do titular (16/12/2026)
O modelo v0.5 é fixo quanto à metodologia, não quanto ao projeto. Não é um formulário a preencher na Central: copiar/exportar o prompt, colar na nova conversa, receber a pergunta final sobre a ideia, descrevê-la livremente e só então iniciar análise e pesquisa. O agente deve conhecer as opções de APK/web, login Google, Drive, GitHub, Cloudflare Workers/D1/R2/Pages/Access, Render, IA e demais padrões do perfil, sem tratá-las como obrigatórias nem como acesso confirmado. Pesquisar ferramentas novas e especializadas conforme a finalidade, comparar documentação oficial atual, alternativas gratuitas/open source, licença, manutenção, segurança, privacidade, integração, desempenho, quotas e custos. Distinguir recursos realmente disponíveis/autorizados de candidatos que exigem confirmação. Apresentar recomendações justificadas e referências antes de implementar. Sem cobrança, publicação ou provisionamento automático. Testar que a geração funciona sem descrição do projeto e sem catálogo, que a pergunta final é a última parte e que nenhuma arquitetura é presumida antes da resposta. Testar também ausência de acesso a pesquisa e de credenciais; não inventar disponibilidade. Modelo atualizado em PROMPT-INICIO-PROJETO.txt; UI do gerador ainda pendente.
