# Validação da versão experimental 1.4.0 — build 14

Não publicar na instalação em produção antes da validação. Não usar o cofre real no primeiro ensaio. Nenhum arquivo pessoal ou segredo deve ser versionado.

## Testes locais (Node 22+, sem conectores)

- `node tests/ui-smoke.test.mjs`: interface simulada; não equivale a navegador.
- `node tests/quota-policy.test.mjs`: limites, projeção e avaliação preventiva.
- `node tests/cloud-package.test.mjs`: WebCrypto real, ZIP, recuperação, senha errada e adulteração.

- `node tests/recovery-guard.test.mjs`: segurança de recuperação simulada.

A validação automática é limitada à ramificação experimental, sem implantação ou segredos. O resultado de CI deve ser conferido antes de considerar os testes aprovados.

## Ensaio em navegador isolado

Usar uma origem HTTPS de teste ou localhost, perfil separado e dados exclusivamente fictícios. Não registrar a versão experimental na origem da versão estável; não reutilizar caixa de entrada, pasta ou senha reais. Verificar:

- Instalação inicial, desbloqueio, bloqueio, atualização e operação offline.
- Migração de um backup sintético 1.3.1, preservação de IDs, campos e histórico, nova revisão somente quando necessário.
- Importação de contas, vínculos e inventário; repetição sem duplicação; relatório pendente bloqueia avanço do cursor.
- Permissão temporária de pasta; falhas de gravação e conferência; preservação das cópias antigas.
- Backup completo criptografado, restauração em instalação vazia e recuperação de arquivo ausente sem sobrescrever o existente.
- Layout em retrato/paisagem, teclado, toque e abas, sem cortes.
- Métricas ausentes como “Não medido”, separação dos limites administrativos e dados observados.

## Critérios de publicação

Testes reais de navegador e recuperação aprovados; revisão de segurança e compatibilidade; backup atual confirmado; plano de reversão revisado. Nenhum cron, credencial ou envio R2 ativado até autorização e validação da infraestrutura. Não enviar mensagens de novos tipos à caixa de entrada usada pela versão 1.3.1.
