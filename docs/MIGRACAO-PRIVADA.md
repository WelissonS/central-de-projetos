# Migração segura para repositório privado e APK
Estado: preparação iniciada; NÃO é autorização para interromper o site atual, nem migração concluída.

## Inventário verificado
- main estável: 9c073e0d31856c152036ecdac62a1708f5913a99, v1.3.1 build 03.
- Ramificação de preservação: preservacao-v1.3.1-build03, criada no mesmo commit. Não é cópia externa nem backup do usuário.
- Experimental antes desta etapa: f34e0e9e2ebfdc79836c0b08bf03ec84662f3abc, v1.4.0 build 14. CI 49417546364 concluída com sucesso, incluindo testes sintéticos e WebCrypto.
- Repositório público; permissão administrativa confirmada, mas conector atual não fornece operação de mudança de visibilidade.
- GitHub Pages atual e armazenamento IndexedDB vinculados à origem. Novo host/APK não herda dados, permissões de pasta ou sessão. CORS do sync existente exige revisão separada para nova origem; não liberar curingas nem desabilitar proteção.
- Não excluir ou desinstalar PWA nem limpar dados/cache. O cache offline não substitui backup.

## Preparação técnica
scripts/exportar-shell.mjs exporta nove arquivos estáticos exclusivamente do commit especificado, com manifesto de integridade SHA-256, fora do repositório, sem ler dados locais do usuário. Usar Node 22 e Git; executar a partir de clone que contenha o commit. Exemplo:
node scripts/exportar-shell.mjs /caminho/novo/central-estavel 9c073e0d31856c152036ecdac62a1708f5913a99
O diretório pai deve existir e a saída não pode existir. Esta exportação é somente shell, não APK, backup de dados, histórico completo ou publicação. Conferir hashes e testar em ambiente isolado. Não publicar docs, testes, backups, dados privados ou arquivos de ambiente.
CI experimental executa teste de exportação do próprio HEAD (sem publicar, sem artefato persistente). A versão estável deverá também ser exportada e testada a partir do commit preservado.

## Portões antes de privatizar
1. Validar backup criptografado e ZIP local da PWA com restauração isolada, contagem/identidade/revisão e arquivos manuais. Senha mestra permanece com titular; não transferir backup ao chat. Não usar cofre real em testes automatizados.
2. Escolher destino: APK principal; site complementar somente quando necessário. Avaliar Cloudflare Pages/Workers estáticos com acesso privado e login Google conforme planejamento, sem implantar sem verificação de custo/permissão. Não usar rota alternativa para contornar bloqueios de ferramenta. Não presumir que repositório privado torne site privado.
3. Testar novo ambiente com dados fictícios e recuperação. Somente depois migrar dados reais com autorização e preservar origem para reversão; verificar CORS e autenticação quando aplicáveis. APK separado até migração validada.
4. Conferir plano e consumo real da conta GitHub, orçamento/bloqueio de excedentes. GitHub Free: referência atual de Actions para privados, US$12 de computação incluída por mês (equivalente a 2.000 min Linux padrão a US$0,006/min) e 500 MB de artefatos; verificar painel antes de ativar builds privados, inclusive compartilhamento com outros repositórios. Não habilitar gasto.
5. Alterar visibilidade somente após acesso alternativo e restauração comprovados. GitHub Free despublica Pages público ao tornar repo privado. Admin do repositório não implica operação disponível pelo conector. Se necessário, titular realiza mudança em Settings > General > Danger Zone > Change repository visibility após os portões. Nunca fazer agora.
6. Confirmar privacidade por leitura de metadados, acessos autorizados, CI e continuidade. Só então incorporar documentação privada aprovada; nunca adicionar tokens mesmo em repo privado. Dados já públicos não se tornam retroativamente secretos. Não reverter para público após material privado.

## Desenvolvimento paralelo
Libris prossegue sem aguardar Central. Cada projeto testa seu primeiro APK funcional; não sincronizar cada alteração. Alinhar somente quando houver mudança incompatível do contrato CP, permissões ou segurança. Primeiro intercâmbio local sintético após os dois APKs validados; Drive real e acesso de leitura depois de autorização específica. Não alterar aplicativos de origem.
Referências:
https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/managing-repository-settings/setting-repository-visibility
https://docs.github.com/en/billing/concepts/product-billing/github-actions
https://developer.mozilla.org/en-US/docs/Web/API/IndexedDB_API/Basic_Terminology

## Atualização
CI 49418629969 concluída com sucesso para a exportação experimental. Preparar também verificação da base estável preservada no CI; exportação de código não equivale a restauração de dados. Laboratório Android separado documentado em ANDROID-LAB.md. Manter privacidade pública apenas até portões de migração comprovados.

## Verificação de compatibilidade adicional
A suíte experimental inclui teste de ZIP e envelope produzidos pelo código original da versão estável preservada, com dados sintéticos e WebCrypto real. A nova verificação é necessária, mas não substitui o ensaio de restauração isolado em navegador/dispositivo nem autoriza a privatização. Nenhum dado real utilizado.
