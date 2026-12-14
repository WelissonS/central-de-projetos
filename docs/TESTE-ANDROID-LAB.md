# Roteiro do primeiro teste Android — laboratório 0.0.1
Status: preparado para execução somente após build e assinatura confirmados. Não é APK funcional da CENTRAL DE PROJETOS.

## Pré-condições
- Usar artefato do workflow oficial do próprio repositório, no commit aprovado. Conferir SHA-256 e apksigner no log. Artefato debug, não release, nome do pacote app.centralprojetos.lab. Não instalar arquivo de origem desconhecida.
- Preservar a PWA atual e seus backups. Não desinstalar, limpar dados ou migrar o cofre real.
- Não digitar senhas, logins, chaves, dados pessoais ou importar ZIP real no laboratório. Não conceder permissões além do necessário para instalar APK próprio; não desabilitar proteções do dispositivo. O laboratório não solicita acesso a arquivos, internet ou outros aplicativos.

## Teste em dispositivo
1. Instalar o APK debug verificado. Confirmar que é a aplicação separada CENTRAL DE PROJETOS — Laboratório.
2. Abrir e clicar Executar diagnóstico local. Esperar terminar. Registrar os três resultados principais: Contexto seguro, Criptografia, Banco IndexedDB. APIs adicionais têm status informativo; presença não prova funcionamento.
3. Fechar o aplicativo e reabrir (sem limpar dados). Executar novamente; IndexedDB deve informar "Registro anterior encontrado". Repetir após reiniciar o aparelho, se possível.
4. Testar modo avião e repetir o diagnóstico. Verificar que não depende de internet.
5. Testar retrato/paisagem e legibilidade, botões e barras do sistema. Se houver outro dispositivo, repetir; cada instalação tem banco separado.
6. Se houver falha, preservar a mensagem exata e indicar modelo/versão Android e versão do WebView quando disponíveis. Não compartilhar segredos ou dados pessoais. Não considerar falhas de API nativa como motivo para conceder permissões amplas.

## Resultado
Registrar commit, ID do workflow, hash APK, Android/WebView, aparelho (nome genérico), data, resultado de cada teste. Classificar compilação, assinatura, execução, persistência e offline separadamente. Só avançar a migração do shell quando a compatibilidade estiver demonstrada; seleção de pasta, backup, restauração, criptografia de dados reais, Google e Drive serão testes posteriores independentes.
