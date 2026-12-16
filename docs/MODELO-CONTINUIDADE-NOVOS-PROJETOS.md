# Modelo de continuidade para novos projetos — requisito da CENTRAL DE PROJETOS

Registro: 16/12/2026. Estado: requisito e prompt reutilizável documentados; gerador no aplicativo ainda não implementado. Origem: solicitação do titular de facilitar a criação de projetos independentes, incorporando desde o início documentação permanente e continuidade interativa.

## Experiência desejada no futuro aplicativo
Na funcionalidade de criação de novos projetos, a Central deverá reunir a ideia e os requisitos do titular, o perfil tecnológico, os módulos autorizados e as regras de continuidade em um único prompt inicial, disponível para copiar e exportar em TXT. O prompt deve ser útil inclusive quando a Biblioteca de Infraestrutura Reutilizável ainda não estiver disponível. O usuário poderá reutilizá-lo em outra conversa ou conta autorizada. Nenhuma credencial, configuração privada ou dado real deve ser incorporado ao prompt. Não provisionar serviços, publicar, criar repositórios ou alterar projetos externos a partir da Central.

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
- Tela de criação de projeto com resumo de requisitos, preferências e módulos comprovados; gerar um único prompt com todos os itens obrigatórios, mesmo sem catálogo, sem alterar fontes.
- Copiar prompt completo e exportar TXT local; preservar acentos, nomes exatos, comandos e instruções, usar placeholders para contexto específico e não copiar informações privadas.
- Testes sintéticos: projeto vazio, projeto existente com docs a preservar, catálogo ausente, ausência de acesso GitHub, agente em outra conta, interface com/sem botão, comando de status sem escrita, comando Continue com verificação, orçamento zero e ausência de segredos.
- Em piloto autorizado, conferir estrutura no repositório de destino, documentação e histórico, sem confundir texto gerado com execução efetiva. O gerador não cria o botão dentro do APK; instrui o agente de destino a usar a interface interativa da conversa quando disponível.
- Vincular versão do modelo e evidência de proveniência no prompt/exportação. Atualizações do modelo não alteram automaticamente projetos já criados.

Modelo já disponível: [PROMPT-INICIO-PROJETO.txt](PROMPT-INICIO-PROJETO.txt). Regras de referência da própria Central: [AGENTS.md](../AGENTS.md). Backlog: [PLANEJAMENTO-IMPLEMENTACOES.md](../documentacao/PLANEJAMENTO-IMPLEMENTACOES.md).
