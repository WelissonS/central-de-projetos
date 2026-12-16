# Projeto 00 — Central de Projetos | v1.1.0

> **Continuidade oficial do desenvolvimento — 2026-12-16.** Este README contém instruções históricas da PWA 1.1.0 preservadas abaixo. A PWA estável é 1.3.1 build 03; o desenvolvimento web é 1.4.0 build 14 e a prévia Android offline 0.2.0 é um ensaio separado. Consulte sempre o status atual, não use o cabeçalho histórico como versão instalada. Não publicar/implantar ou alterar dados sem autorização específica.

## Documentação e protocolo permanente

A fonte central de continuidade é este repositório. A branch de trabalho atual é [v1.4.0-dev](https://github.com/WelissonS/central-de-projetos/tree/v1.4.0-dev); main continua estável. Se acessar por outra conversa/conta autorizada, selecionar a branch de desenvolvimento e ler primeiro:

- [AGENTS.md — regras obrigatórias](AGENTS.md)
- [STATUS-IMPLEMENTADO.md — situação verificada, testes e limites](documentacao/STATUS-IMPLEMENTADO.md)
- [PONTO-DE-CONTINUIDADE.md — onde paramos e próxima etapa](documentacao/PONTO-DE-CONTINUIDADE.md)
- [PLANEJAMENTO-IMPLEMENTACOES.md — backlog e critérios](documentacao/PLANEJAMENTO-IMPLEMENTACOES.md)
- [CONTINUIDADE.md — histórico permanente](documentacao/CONTINUIDADE.md)

**“Verifique o status do projeto”**: consultar documentos, código, commits e CI, relatar situação real, somente leitura. **“Continue” / “Continue com o projeto”**: verificar os mesmos dados e executar a próxima implementação segura, corrigindo falhas primeiro, atualizando os quatro documentos e preservando o histórico e trabalhos concorrentes. Nenhuma autorização automática para publicação, despesas, credenciais ou exclusão de dados. O protocolo vale para qualquer agente autorizado que o consulte; não é execução automática nem concede acesso.

---


Aplicativo web local-first, instalável (PWA). Data: 08/12/2026. Código estático sem serviços de terceiros. O pacote de distribuição é ZIP; a organização de dados no dispositivo NÃO depende de descompactar todos os projetos a cada uso.

## Publicação (GitHub Pages)
1. Crie um repositório exclusivo, por exemplo `central-de-projetos`, na conta GitHub de sua escolha. O código pode ser público; **não coloque dados, tokens, backups nem credenciais no repositório**.
2. Extraia este ZIP e envie os arquivos da raiz para o repositório. Inclua `.nojekyll`, `manifest.webmanifest`, `sw.js` e todos os scripts e ícones.
3. Em Settings > Pages, escolha Deploy from a branch, `main`, `/ (root)` e Save. Abra o endereço HTTPS informado pelo GitHub após a publicação. No Chrome Android, use o menu para instalar o aplicativo ou adicionar à tela inicial.
4. Não use o arquivo HTML isolado: ele depende dos outros arquivos e de HTTPS/localhost. O serviço offline usa cache versionado. Reabra o aplicativo após uma atualização; o novo código exige novo backup.

## Primeiro acesso (TESTE COM DADOS FICTÍCIOS)
1. Crie senha mestra de pelo menos 12 caracteres. Guarde-a separadamente; não há recuperação de senha.
2. Selecione a pasta que você já criou: `00 - Central de Projetos`. Autorize leitura e gravação. A pasta deve ser exclusiva e não conter outra central. O acesso depende do Chrome e das permissões do Android.
3. Aguarde a gravação e a conferência. Se ocorrer erro, o painel fica bloqueado; autorize novamente, tente salvar ou ajuste o orçamento. Não desinstale nem apague dados do navegador enquanto o backup estiver pendente.
4. O projeto 00 é a própria Central; os demais começam em 01. Crie um projeto fictício, altere um token fictício três vezes, confira as pastas, os históricos e os ZIPs. Teste a aba Armazenamento. Simule apagar um documento gerenciado (não o original real) e reabra o aplicativo; ele deve exigir backup para recriá-lo. Use o recurso de recuperação de arquivos ausentes para recuperar arquivos de um ZIP validado. Teste a recuperação inicial em outro perfil/dispositivo antes de registrar dados reais.

## Estrutura
A raiz é a pasta escolhida. Nela, `central-identidade.json` identifica a Central e a revisão; não contém senhas. `00 - Central de Projetos/` contém informações, histórico, configurações, arquivos originais, backups gerais, contas, credenciais e backup individual. Cada projeto recebe pasta numerada, e categorias de informações, contas, tokens, histórico, arquivos, planejamento e backup individual. Os nomes das pastas ficam estáveis mesmo quando o nome do projeto muda. Não renomeie pastas gerenciadas diretamente; a aplicação rejeita números duplicados detectados.

`CP-Atual.enc` é o documento criptografado de cada categoria; `Histórico/CP-hist-r....enc` guarda até 2 versões anteriores após backups bem-sucedidos. `CP-Projeto.enc` é a cópia individual com anexos. `CP-Resumo.txt` e `CP-Resumo.png` são resumos sem valores de credenciais. O PNG contém apenas ID, contagem e data de atualização das credenciais. Exportação de continuidade TXT/JSON exige confirmação; revise texto livre antes de compartilhar. Anexos cadastrados são protegidos em `.enc` e podem ser baixados pelo editor; arquivos originais inseridos manualmente na pasta são preservados como estão (NÃO são criptografados automaticamente). Nomes de pastas, status e versão nos resumos e nomes de anexos podem revelar metadados: não inclua segredos neles. O prefixo `CP-` e os nomes de arquivos internos são reservados ao aplicativo.

## Backups
- ZIP geral reúne arquivos da pasta (inclusive manuais), exclui a pasta de backups gerais para evitar recursão e inclui `__central_estado.enc` para restaurar o cadastro. ZIP atual e anterior são preservados, com opção de cópia permanente. Os ZIPs contêm cópias intencionais de dados e arquivos; os documentos gerenciados permanecem criptografados.
- Gravação e verificação CRC32 de todas as entradas antes de rotacionar ZIPs, e conferência do estado criptografado. Documentos individuais são conferidos por SHA-256. O marcador da pasta registra a revisão verificada. Falhas mantêm o bloqueio do painel; gravações intermediárias podem existir, mas não são confirmadas. O ZIP anterior válido é preservado até a verificação do novo. O backup pode conter o histórico imediatamente anterior à limpeza das versões excedentes.
- Em uma nova instalação, informe a senha e use “Recuperar a partir da pasta principal” ou “Restaurar backup ZIP ou ENC”. Em uma instalação existente, “Restauração e exportação” permite recuperar um projeto a partir de ZIP ou cópia individual da mesma chave e recuperar arquivos ausentes do ZIP da mesma Central. Não sobrescreve arquivos existentes na recuperação de arquivos. Se um documento gerenciado estiver corrompido, preserve-o com outro nome fora da estrutura reservada antes de recuperar a cópia correta.
- Quando não houver API de pasta disponível, use ZIP manual, salve e selecione o arquivo para conferência. Nesse modo não há criação automática de subpastas, rotação externa de históricos ou medição real da pasta. A localização não pode ser verificada. É possível extrair o ZIP pelo gerenciador de arquivos; o estado criptografado permite a restauração inicial. A pasta de uma central extraída manualmente sem marcador não é tratada como pasta já vinculada; restaure o ZIP e selecione uma pasta nova.
- Backups no mesmo aparelho não protegem contra perda, furto ou formatação. Copie periodicamente o ZIP e guarde a senha separadamente.

## Armazenamento
Orçamento inicial de 10 GB decimais, ajustável. Mede os tamanhos reais na pasta autorizada, por projeto, categoria, e lista os 20 maiores arquivos. Alertas de uso e estimativa de espaço temporário antes de criar ZIP; ultrapassar orçamento exige confirmação, não apaga arquivos. Não equivale a espaço físico reservado no Android. Duplicatas verificadas por SHA-256 em grupos de tamanho igual, até 64 MiB por arquivo, excluindo backups e históricos. Não remove arquivos duplicados automaticamente. Sugestões de compactação são informativas.

**Limites desta versão:** anexos até 20 MiB por arquivo e 40 MiB por projeto (herdados da versão anterior); ZIP direto por fluxo no formato ZIP32 sem compressão, até aproximadamente 3,75 GiB por arquivo/arquivo ZIP, 65 mil entradas; modo manual em memória limitado a 128 MiB. O orçamento de 10 GB é gerencial, não é o limite por ZIP. Não há ZIP64, compactação automática, monitoramento externo, Cloudflare Access ou sincronização em segundo plano. Os documentos criptografados podem aumentar de tamanho por codificação Base64. Não é um cofre auditado; faça os testes antes de cadastrar segredos reais.

## Segurança
AES-256-GCM com IV aleatório, PBKDF2-SHA256 (600.000 iterações, salt aleatório); IndexedDB e arquivos gerenciados criptografados; bloqueio por inatividade em 10 minutos. Nenhum envio de dados a servidor, salvo a carga do próprio aplicativo estático. O GitHub Pages é público e quem puder modificar o código publicado pode comprometer dados após desbloqueio. Proteja a conta GitHub com 2FA e revise atualizações; Cloudflare Access e credenciais de leitura das integrações são trabalhos futuros. Não publique backups nem use segredos verdadeiros até testar a recuperação e a segurança.

## Testes realizados no desenvolvimento
- `node --check` dos três scripts.
- Testes Node com WebCrypto real e simulador de FileSystemDirectoryHandle: geração e verificação de ZIP, quatro alterações de credenciais e retenção de duas versões anteriores, retenção de dois ZIPs, detecção e recriação de arquivo principal ausente, descriptografia e recuperação do estado de ZIP manual. Nenhum token fictício em texto aberto no ZIP.
- `zipfile.testzip()` do Python: ZIP gerado pelo código passou sem erro.
- Chromium do ambiente abriu, mas bloqueou navegação localhost com ERR_BLOCKED_BY_ADMINISTRATOR. Não foi possível validar interface, service worker, seleção nativa do Android nem PNG real neste ambiente. O teste Android é obrigatório antes de usar dados reais.

## Próximas versões
1.2.0: conexões de leitura GitHub/Render/Cloudflare, avaliação de permissões, monitoramento e divergências. 1.3.0: análise semântica e recomendações. Não foram habilitadas integrações externas nesta versão.


## Planejamento mestre (ramificação experimental)
A evolução da Central, incluindo gestão de plataformas, cofre global, controle financeiro e Biblioteca de Infraestrutura Reutilizável, está documentada em [Planejamento mestre](docs/PLANEJAMENTO-MESTRE.md). Trata-se de arquitetura proposta, não de funcionalidades já implantadas.

## Continuidade interativa das respostas
Após cada etapa de desenvolvimento, o agente deve encerrar o relatório, a situação dos testes e a próxima etapa com o botão **Continuar desenvolvimento**, que envia exatamente `Continue` quando pressionado, se a interface suportar essa interação. Alternativamente, digitar `Continue` normalmente. Consulte a seção 8 de [AGENTS.md](AGENTS.md). Essa regra se aplica à conversa de desenvolvimento, não à interface do aplicativo.

## Modelo inicial de novos projetos
O [prompt universal v0.4](docs/PROMPT-INICIO-PROJETO.txt) incorpora desde o início os quatro arquivos de continuidade, AGENTS.md, README, comandos padronizados e botão **Continuar desenvolvimento**. O [requisito do futuro gerador](docs/MODELO-CONTINUIDADE-NOVOS-PROJETOS.md) registra a inclusão dessas regras em um único prompt copiável/exportável; a funcionalidade no aplicativo permanece planejada.

## Fluxo do prompt padrão v0.5
Copie o [prompt universal atualizado](docs/PROMPT-INICIO-PROJETO.txt) antes de descrever a ideia. Ao receber o prompt, o agente pergunta qual projeto deseja criar; após a descrição, pesquisa ferramentas e propõe arquitetura adequada às preferências e ao orçamento zero. Não exige formulário prévio. O gerador copiável/exportável na Central ainda é requisito futuro.

## Modelo de criação de projetos v0.6
O [prompt universal](docs/PROMPT-INICIO-PROJETO.txt) agora inclui organização habitual APK + site, pasta exclusiva de projeto sob "Central de Projetos" no Drive, recursos tecnológicos declarados e regra de evolução a partir do catálogo de APIs/módulos observado. O [perfil](docs/PERFIL-TECNOLOGICO.md) e [requisitos do gerador](docs/MODELO-CONTINUIDADE-NOVOS-PROJETOS.md) descrevem o futuro prompt dinâmico, sanitizado e versionado. Ainda é modelo textual; integração automática do catálogo e UI não estão implementadas.
