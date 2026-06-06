# Documento Técnico — Integração do App Mobile Meu Ponto com o Aplicativo Desktop de Chamados

## Projetos envolvidos

```text
Mobile:
Meu Ponto Android
Arquivo de entrada citado:
'/Volumes/Development/apps/MeuPonto/app/src/main/java/br/com/tlmacedo/meuponto/presentation/MainActivity.kt'

Desktop:
Meu Ponto Chamados-Desktop
Arquivo de entrada citado:
'/Volumes/Development/apps/MeuPontoChamados-Desktop/src/main/kotlin/ui/App.kt'
```

## Objetivo deste documento

Orientar a equipe responsável pelo **app mobile Meu Ponto** sobre o que ela deve implementar,
validar e entregar para que o aplicativo consiga se comunicar corretamente com o **aplicativo
desktop da equipe de chamados**, usando pacotes `.zip` offline.

O app mobile é o lado do usuário final. Ele deve abrir chamados, exportar pacotes, importar retornos
da equipe, responder solicitações e controlar o fechamento do chamado conforme a versão instalada do
app.

A regra principal é:

```text
O ZIP é o contrato entre mobile e desktop.
O chamado.json é o envelope universal.
O manifest.json é a ponte de compatibilidade temporária.
O usuário não altera status manualmente.
O status muda como consequência de ações rastreáveis.
```

---

# 1. Responsabilidade do app Mobile

O app mobile Meu Ponto será responsável por:

```text
1. Criar chamados pelo usuário final.
2. Gerar ID único do chamado.
3. Salvar chamado localmente.
4. Registrar histórico desde a criação.
5. Exportar o pacote inicial para envio à equipe.
6. Gerar ZIP no padrão V2 com chamado.json.
7. Manter manifest.json, relato.json e logs.txt durante a fase de compatibilidade.
8. Importar retorno enviado pelo desktop.
9. Validar se o retorno pertence a um chamado local.
10. Validar tokenSync, revisão e versão do protocolo.
11. Atualizar status conforme retorno da equipe.
12. Permitir resposta do usuário quando a equipe solicitar informações.
13. Permitir anexar novas evidências.
14. Gerar complemento do usuário para enviar novamente à equipe.
15. Detectar quando a versão com a correção já está instalada.
16. Permitir fechar como resolvido somente após teste do usuário.
17. Permitir informar “não resolveu” e gerar nova revisão.
18. Bloquear ações indevidas conforme status.
19. Manter histórico completo do ciclo do chamado.
```

O app mobile **não deve**:

```text
1. Permitir que o usuário escolha status manualmente.
2. Importar pacote interno destinado ao desktop.
3. Importar PREENCHIMENTO_RETORNO_CHAMADO.
4. Fechar chamado automaticamente.
5. Marcar como resolvido apenas porque importou retorno.
6. Permitir fechar antes da versão corrigida estar instalada.
7. Aceitar revisão antiga ou duplicada.
8. Aceitar retorno de chamado que não existe localmente.
9. Aceitar retorno com tokenSync divergente.
```

---

# 2. O que o Mobile deve gerar para o Desktop

O app mobile deve gerar dois tipos de pacote:

```text
CHAMADO_USUARIO
COMPLEMENTO_USUARIO
```

---

## 2.1. CHAMADO_USUARIO

É o pacote inicial criado quando o usuário abre um chamado.

Origem:

```text
APP_MOBILE
```

Destino:

```text
APP_DESKTOP
```

Gerado por:

```text
App Meu Ponto
```

Consumido por:

```text
Aplicativo Desktop de Chamados
```

Nome esperado:

```text
CHM-20260602-6826BB56_notificacao_ausencia_nao_aparece.zip
```

Estrutura recomendada:

```text
chamado.json
relato.json
chamado.md
historico.json
app/contexto_app.json
app/logs.txt
dispositivo/contexto_dispositivo.json
anexos/
manifest.json
logs.txt
```

Arquivos obrigatórios V2:

```text
chamado.json
historico.json
app/logs.txt
```

Arquivos de compatibilidade:

```text
manifest.json
relato.json
logs.txt
```

Observação importante:

```text
Durante a transição, o pacote inicial deve gerar V2 e legado juntos.
Assim o desktop novo lê chamado.json, e fluxos antigos ainda conseguem usar manifest.json.
```

---

## 2.2. COMPLEMENTO_USUARIO

É o pacote gerado quando o usuário responde uma solicitação da equipe ou informa que a correção não
resolveu.

Origem:

```text
APP_MOBILE
```

Destino:

```text
APP_DESKTOP
```

Gerado por:

```text
App Meu Ponto
```

Consumido por:

```text
Aplicativo Desktop de Chamados
```

Nome esperado:

```text
CHM-20260602-6826BB56_notificacao_ausencia_nao_aparece_rev03.zip
```

Estrutura recomendada:

```text
chamado.json
resposta_usuario.json
historico.json
app/logs.txt
logs.txt
anexos/
usuario/respostas/
manifest.json
relato.json
```

Uso:

```text
Responder pedido de novos logs.
Responder pedido de novos prints.
Enviar novo relato.
Enviar novas evidências.
Informar que a solução instalada não resolveu.
```

---

# 3. O que o Mobile deve receber do Desktop

O app mobile deve importar apenas pacotes do tipo:

```text
RETORNO_CHAMADO
```

Durante a transição, o mobile também deve aceitar pacotes com:

```text
manifest.json
relato.json
logs.txt
```

desde que representem retorno de suporte válido.

O mobile **não deve importar**:

```text
PREENCHIMENTO_RETORNO_CHAMADO
CHAMADO_USUARIO de outro aparelho
COMPLEMENTO_USUARIO destinado ao desktop
pacotes sem chamado local correspondente
```

---

# 4. Envelope universal: chamado.json

Todo pacote V2 deve conter:

```text
chamado.json
```

Esse arquivo define o contrato do pacote.

## 4.1. Schema base

```json
{
  "schemaVersion": 2,
  "tipoPacote": "RETORNO_CHAMADO",
  "chamadoId": "CHM-20260602-6826BB56",
  "titulo": "notificação de ausência não aparece",
  "slug": "notificacao_ausencia_nao_aparece",
  "packageRevision": 4,
  "geradoEm": "2026-06-03T15:40:00",
  "origem": "APP_DESKTOP",
  "destino": "APP_MOBILE",
  "app": {
    "nome": "Meu Ponto",
    "packageName": "br.com.tlmacedo.meuponto",
    "versaoOrigem": "1.2.16",
    "codigoVersaoOrigem": 16,
    "versaoAlvo": "1.2.17",
    "codigoVersaoAlvo": 17
  },
  "compatibilidade": {
    "mobileManifestV1": true,
    "desktopV2": true
  },
  "payload": {
    "arquivoPrincipal": "retorno_chamado.json",
    "documentoHumano": "documento.md",
    "historico": "historico.json",
    "hashes": "hashes.json"
  }
}
```

## 4.2. Campos obrigatórios para o mobile

```text
schemaVersion
tipoPacote
chamadoId
packageRevision
origem
destino
payload.arquivoPrincipal
```

## 4.3. Tipos de pacote suportados pelo mobile

O mobile deve suportar:

```text
RETORNO_CHAMADO
```

O mobile deve gerar:

```text
CHAMADO_USUARIO
COMPLEMENTO_USUARIO
```

O mobile deve recusar:

```text
PREENCHIMENTO_RETORNO_CHAMADO
```

Mensagem sugerida:

```text
Este pacote é destinado ao aplicativo desktop da equipe técnica e não pode ser importado no Meu Ponto.
```

---

# 5. Nome dos pacotes gerados pelo Mobile

Regra oficial:

```text
{ID_DO_CHAMADO}_{SLUG_DO_TITULO}.zip
{ID_DO_CHAMADO}_{SLUG_DO_TITULO}_revNN.zip
```

Exemplos:

```text
CHM-20260602-6826BB56_notificacao_ausencia_nao_aparece.zip
CHM-20260602-6826BB56_notificacao_ausencia_nao_aparece_rev03.zip
CHM-20260602-6826BB56_notificacao_ausencia_nao_aparece_rev05.zip
```

Não usar:

```text
chamado_CHM-...
retorno_CHM-...
resposta_CHM-...
```

O tipo do pacote fica dentro do `chamado.json`, não no prefixo do arquivo.

---

# 6. Status oficiais do Mobile

O app mobile deve trabalhar com os seguintes status:

```text
ABERTO
PACOTE_EXPORTADO
ENVIADO_PARA_EQUIPE
AGUARDANDO_USUARIO
RESPONDIDO_PELO_USUARIO
RESOLVIDO_AGUARDANDO_VERSAO
SOLUCAO_INSTALADA_AGUARDANDO_TESTE
REABERTO
FECHADO
CANCELADO
```

Status legados temporários aceitos:

```text
CORRIGIDO_AGUARDANDO_RELEASE
RESOLVIDO
```

Mapeamento recomendado:

```text
CORRIGIDO_AGUARDANDO_RELEASE
→ RESOLVIDO_AGUARDANDO_VERSAO

RESOLVIDO vindo de retorno com versão futura
→ RESOLVIDO_AGUARDANDO_VERSAO

RESOLVIDO vindo de retorno cuja versão já está instalada
→ SOLUCAO_INSTALADA_AGUARDANDO_TESTE
```

---

# 7. Ações permitidas por status no Mobile

## 7.1. ABERTO

Ações permitidas:

```text
Exportar pacote do chamado.
Cancelar chamado.
```

Ao exportar:

```text
status = PACOTE_EXPORTADO
histórico = PACOTE_EXPORTADO
```

---

## 7.2. PACOTE_EXPORTADO

Ações permitidas:

```text
Compartilhar pacote.
Marcar como enviado para equipe.
Cancelar chamado.
```

Ao marcar como enviado:

```text
status = ENVIADO_PARA_EQUIPE
histórico = PACOTE_ENVIADO_PARA_EQUIPE
```

---

## 7.3. ENVIADO_PARA_EQUIPE

Ações permitidas:

```text
Importar pacote atualizado da equipe.
Cancelar chamado, se permitido pela regra de negócio.
```

Não permitir:

```text
Responder solicitação inexistente.
Fechar como resolvido.
Informar não resolveu.
```

---

## 7.4. AGUARDANDO_USUARIO

Ações permitidas:

```text
Responder solicitação da equipe.
Adicionar relato complementar.
Anexar evidências.
Exportar nova revisão.
```

Ao exportar complemento:

```text
tipoPacote = COMPLEMENTO_USUARIO
status = RESPONDIDO_PELO_USUARIO
histórico = RESPOSTA_USUARIO_REGISTRADA
```

---

## 7.5. RESPONDIDO_PELO_USUARIO

Ações permitidas:

```text
Compartilhar pacote atualizado.
Importar novo retorno da equipe.
```

Não permitir:

```text
Fechar como resolvido.
Informar não resolveu.
```

---

## 7.6. RESOLVIDO_AGUARDANDO_VERSAO

Ações permitidas:

```text
Abrir Play Store.
Importar novo retorno da equipe.
```

Não permitir:

```text
Fechar como resolvido.
Informar não resolveu.
Reabrir.
```

Mensagem sugerida:

```text
A solução deste chamado está prevista para a versão {versao}.
Sua versão atual ainda não contém essa correção.
Atualize o aplicativo antes de testar.
```

---

## 7.7. SOLUCAO_INSTALADA_AGUARDANDO_TESTE

Ações permitidas:

```text
Fechar como resolvido.
Informar que não resolveu.
```

Ao fechar:

```text
status = FECHADO
histórico = USUARIO_CONFIRMOU_RESOLUCAO
```

Ao informar que não resolveu:

```text
status = REABERTO
histórico = USUARIO_INFORMOU_NAO_RESOLVIDO
```

Depois disso, o app deve permitir:

```text
Adicionar novo relato.
Anexar evidências.
Exportar nova revisão para a equipe.
```

---

## 7.8. REABERTO

Ações permitidas:

```text
Adicionar relato.
Anexar evidências.
Exportar nova revisão.
```

Ao exportar:

```text
tipoPacote = COMPLEMENTO_USUARIO
status = REABERTO
histórico = USUARIO_INFORMOU_NAO_RESOLVIDO
```

O status pode permanecer `REABERTO` até a equipe importar e responder novamente.

---

## 7.9. FECHADO

Ações permitidas:

```text
Visualizar histórico.
Visualizar documentos.
```

Não permitir:

```text
Responder.
Reabrir automaticamente.
Exportar nova revisão.
Alterar status.
```

---

## 7.10. CANCELADO

Ações permitidas:

```text
Visualizar histórico.
```

Não permitir:

```text
Importar retorno.
Responder.
Fechar.
Reabrir sem fluxo específico futuro.
```

---

# 8. Importador do Mobile

O app mobile deve ter um importador de ZIP capaz de:

```text
1. Abrir ZIP.
2. Validar segurança.
3. Procurar chamado.json.
4. Se não encontrar, procurar manifest.json legado.
5. Identificar tipoPacote.
6. Validar destino.
7. Validar chamadoId.
8. Validar tokenSync.
9. Validar revisão.
10. Ler payload principal.
11. Aplicar status conforme retorno.
12. Registrar histórico.
```

## 8.1. Roteamento do importador mobile

```kotlin
when (tipoPacote) {
    "RETORNO_CHAMADO" -> importarRetornoChamado()
    "PREENCHIMENTO_RETORNO_CHAMADO" -> recusarPacoteDesktop()
    "CHAMADO_USUARIO" -> recusarPacoteDeAbertura()
    "COMPLEMENTO_USUARIO" -> recusarPacoteComplemento()
    else -> erroTipoNaoSuportado()
}
```

## 8.2. Fallback legado

Se não existir `chamado.json`, mas existir `manifest.json`, o app deve tentar importar pelo fluxo
antigo.

Arquivos legados esperados:

```text
manifest.json
relato.json
logs.txt
```

Regra:

```text
chamado.json tem prioridade.
manifest.json é fallback.
```

---

# 9. Validações obrigatórias no Mobile

## 9.1. Validação básica

```text
ZIP abre corretamente.
Não contém path traversal.
Não contém arquivo absoluto.
Não excede tamanho máximo.
Tem chamado.json ou manifest.json.
Tipo do pacote é suportado.
Destino é APP_MOBILE ou AMBOS.
chamadoId existe localmente.
packageRevision/sequencia é maior que a local.
```

---

## 9.2. Path traversal

Bloquear entradas como:

```text
../arquivo.txt
../../secrets.txt
/Users/alguem/arquivo.txt
C:\Windows\arquivo.txt
```

Mensagem:

```text
O pacote contém caminhos inválidos e foi bloqueado por segurança.
```

---

## 9.3. Pacote sem chamado local

Se o retorno pertence a um chamado que não existe no aparelho:

```text
Bloquear importação.
```

Mensagem:

```text
Este retorno pertence ao chamado {chamadoId}, mas ele não existe neste aparelho.
```

---

## 9.4. Revisão antiga ou duplicada

Se:

```text
packageRevision <= revisaoLocal
```

ou no legado:

```text
sequencia <= sequenciaSync local
```

Bloquear.

Mensagem:

```text
Este pacote já foi importado ou pertence a uma revisão anterior do chamado.
```

---

## 9.5. Token divergente

Se existir `tokenSync` local e no pacote, ambos devem bater.

Se não bater:

```text
Bloquear importação.
```

Mensagem:

```text
Este pacote não corresponde ao chamado original deste aparelho.
```

---

## 9.6. Tipo destinado ao desktop

Se:

```text
destino = APP_DESKTOP
```

Bloquear.

Mensagem:

```text
Este pacote é destinado à equipe técnica e não pode ser importado no app Meu Ponto.
```

---

# 10. RETORNO_CHAMADO esperado pelo Mobile

O desktop deve enviar para o mobile pacotes com:

```text
tipoPacote = RETORNO_CHAMADO
destino = APP_MOBILE
```

Estrutura esperada:

```text
chamado.json
retorno_chamado.json
documento.md
historico.json
equipe/atendimento.json
manifest.json
relato.json
hashes.json
anexos/
relatorios/
```

O mobile deve ler preferencialmente:

```text
chamado.json
retorno_chamado.json
```

Durante transição, pode usar:

```text
manifest.json
```

---

# 11. Schema do retorno_chamado.json

```json
{
  "chamadoId": "CHM-20260602-6826BB56",
  "packageRevision": 4,
  "supportRevision": 2,
  "supportStatus": "RESOLVIDO_AGUARDANDO_VERSAO",
  "respondidoPor": "Equipe de Soluções",
  "respondidoEm": "2026-06-03T15:40:00",
  "analise": {
    "resumo": "O problema foi confirmado pela equipe.",
    "causaRaiz": "A rotina de reagendamento não estava sendo disparada após alteração da ausência.",
    "notasTecnicas": [
      "Reprodução confirmada.",
      "Correção aplicada no agendador de notificações."
    ]
  },
  "solicitacoes": [],
  "resolucao": {
    "tipo": "APP_VERSION_FIX",
    "fixedInVersionName": "1.2.17",
    "fixedInVersionCode": 17,
    "playStoreRequired": true
  },
  "mensagemUsuario": {
    "titulo": "Chamado resolvido pela equipe",
    "mensagem": "A correção foi implementada na versão 1.2.17 do Meu Ponto.",
    "proximaAcao": "Atualize o app pela Google Play, teste novamente e feche o chamado se estiver tudo certo."
  }
}
```

---

# 12. Aplicação de status no Mobile

## 12.1. Retorno pedindo informações

Se:

```text
supportStatus = AGUARDANDO_USUARIO
```

Aplicar:

```text
status = AGUARDANDO_USUARIO
```

Histórico:

```text
SOLICITACAO_EQUIPE_RECEBIDA
```

---

## 12.2. Retorno corrigido com versão futura

Se:

```text
supportStatus = RESOLVIDO_AGUARDANDO_VERSAO
fixedInVersionCode > BuildConfig.VERSION_CODE
```

Aplicar:

```text
status = RESOLVIDO_AGUARDANDO_VERSAO
```

Histórico:

```text
RESOLUCAO_EQUIPE_RECEBIDA
```

---

## 12.3. Retorno corrigido com versão já instalada

Se:

```text
supportStatus = RESOLVIDO_AGUARDANDO_VERSAO
fixedInVersionCode <= BuildConfig.VERSION_CODE
```

Aplicar:

```text
status = SOLUCAO_INSTALADA_AGUARDANDO_TESTE
```

Histórico:

```text
SOLUCAO_INSTALADA_DETECTADA
```

---

## 12.4. Retorno não reproduzido

Se:

```text
supportStatus = NAO_REPRODUZIDO
```

Aplicar preferencialmente:

```text
status = AGUARDANDO_USUARIO
```

Motivo:

```text
Usuário pode enviar mais evidências.
```

Histórico:

```text
RETORNO_NAO_REPRODUZIDO_RECEBIDO
```

---

## 12.5. Retorno duplicado

Se:

```text
supportStatus = DUPLICADO
```

Aplicar, por enquanto:

```text
status = CANCELADO
```

Ou futuro:

```text
status = DUPLICADO
```

Recomendação para V2 mobile:

```text
Criar status DUPLICADO se a UI precisar mostrar isso claramente.
```

---

# 13. Histórico obrigatório no Mobile

Todo evento importante deve ser salvo no banco local e exportado em `historico.json`.

## 13.1. Eventos mínimos

```text
CHAMADO_CRIADO
PACOTE_EXPORTADO
PACOTE_ENVIADO_PARA_EQUIPE
RETORNO_IMPORTADO_MOBILE
SOLICITACAO_EQUIPE_RECEBIDA
RESPOSTA_USUARIO_REGISTRADA
RESOLUCAO_EQUIPE_RECEBIDA
SOLUCAO_INSTALADA_DETECTADA
USUARIO_CONFIRMOU_RESOLUCAO
USUARIO_INFORMOU_NAO_RESOLVIDO
CHAMADO_REABERTO
CHAMADO_CANCELADO
```

## 13.2. Estrutura sugerida do historico.json

```json
{
  "chamadoId": "CHM-20260602-6826BB56",
  "events": [
    {
      "at": "2026-06-02T21:00:00",
      "origin": "APP_MOBILE",
      "actor": "Usuário",
      "type": "CHAMADO_CRIADO",
      "statusAnterior": null,
      "statusNovo": "ABERTO",
      "packageRevision": 1,
      "message": "Chamado criado pelo usuário."
    }
  ]
}
```

---

# 14. manifest.json legado gerado pelo Mobile

Enquanto o app desktop e o app mobile estiverem em transição, o mobile deve continuar gerando
`manifest.json`.

Exemplo:

```json
{
  "versao": 2,
  "tipo": "CHAMADO_USUARIO",
  "identificador": "CHM-20260602-6826BB56",
  "sequencia": 1,
  "tokenSync": "TOKEN_ORIGINAL_DO_CHAMADO",
  "usuarioEmailHash": "HASH_DO_USUARIO",
  "criadoEm": "2026-06-02T21:00:00",
  "appVersion": "1.2.16",
  "appVersionCode": 16
}
```

Para complemento do usuário:

```json
{
  "versao": 2,
  "tipo": "CHAMADO_RESPOSTA_USUARIO",
  "identificador": "CHM-20260602-6826BB56",
  "sequencia": 3,
  "tokenSync": "TOKEN_ORIGINAL_DO_CHAMADO",
  "usuarioEmailHash": "HASH_DO_USUARIO",
  "criadoEm": "2026-06-03T10:20:00",
  "appVersion": "1.2.17",
  "appVersionCode": 17
}
```

---

# 15. Interface esperada no Mobile

## 15.1. Tela de lista de chamados

Cada card deve exibir:

```text
ID do chamado
Título
Status
Última atualização
Versão de correção, se existir
Indicador de pendência
```

Filtros recomendados:

```text
Todos
Abertos
Aguardando usuário
Respondidos
Aguardando versão
Aguardando teste
Reabertos
Fechados
Cancelados
```

---

## 15.2. Tela de detalhe

A tela de detalhe deve mostrar:

```text
Resumo do chamado
Status atual
Descrição
Anexos
Resposta da equipe
Solicitações da equipe
Versão de correção
Histórico
Ações permitidas
```

Ações devem ser contextuais, nunca um seletor manual de status.

---

# 16. Ações principais da tela de detalhe

## 16.1. Exportar pacote

Disponível quando:

```text
ABERTO
AGUARDANDO_USUARIO
REABERTO
```

Gera:

```text
CHAMADO_USUARIO
```

ou:

```text
COMPLEMENTO_USUARIO
```

conforme o status.

---

## 16.2. Importar pacote atualizado

Disponível quando o chamado não está fechado/cancelado.

Importa:

```text
RETORNO_CHAMADO
```

ou legado:

```text
manifest.json
```

---

## 16.3. Responder solicitação

Disponível quando:

```text
AGUARDANDO_USUARIO
```

Permite:

```text
Adicionar texto.
Anexar arquivos.
Exportar revisão.
```

---

## 16.4. Abrir Play Store

Disponível quando:

```text
RESOLVIDO_AGUARDANDO_VERSAO
```

ou quando o retorno informar versão maior que a instalada.

---

## 16.5. Fechar como resolvido

Disponível somente quando:

```text
SOLUCAO_INSTALADA_AGUARDANDO_TESTE
```

Não mostrar antes disso.

---

## 16.6. Não resolveu

Disponível somente quando:

```text
SOLUCAO_INSTALADA_AGUARDANDO_TESTE
```

Ao acionar:

```text
status = REABERTO
histórico = USUARIO_INFORMOU_NAO_RESOLVIDO
```

Depois liberar:

```text
Adicionar relato.
Anexar evidências.
Exportar nova revisão.
```

---

# 17. Segurança do ZIP no Mobile

O importador mobile deve:

```text
1. Limitar tamanho máximo do ZIP.
2. Bloquear path traversal.
3. Bloquear arquivos absolutos.
4. Evitar sobrescrever arquivos locais.
5. Ler apenas arquivos esperados.
6. Ignorar anexos desconhecidos sem quebrar o pacote.
7. Mostrar erro claro se o arquivo principal estiver ausente.
```

---

# 18. Mensagens de erro padrão no Mobile

## ZIP inválido

```text
Este arquivo não é um pacote de chamado válido.
```

## Sem chamado.json e sem manifest.json

```text
Não foi encontrado chamado.json nem manifest.json no pacote.
```

## Tipo não suportado

```text
Este pacote é do tipo {tipoPacote}, mas o Meu Ponto não consegue processá-lo.
```

## Destinado ao desktop

```text
Este pacote é destinado à equipe técnica e não pode ser importado no app Meu Ponto.
```

## Chamado não encontrado

```text
Este retorno pertence ao chamado {chamadoId}, mas ele não existe neste aparelho.
```

## Revisão antiga

```text
Este pacote já foi importado ou pertence a uma revisão anterior do chamado.
```

## Token divergente

```text
Este pacote não corresponde ao chamado original deste aparelho.
```

## Versão ainda não instalada

```text
A solução deste chamado está prevista para a versão {versao}.
Atualize o aplicativo antes de testar a correção.
```

---

# 19. Testes obrigatórios no Mobile

A equipe mobile deve criar testes para:

```text
gera CHAMADO_USUARIO com chamado.json
gera CHAMADO_USUARIO com manifest.json legado
gera COMPLEMENTO_USUARIO com revisão correta
nome do ZIP segue CHM-ID_slug_revNN.zip
importa RETORNO_CHAMADO válido
importa manifest.json legado válido
recusa PREENCHIMENTO_RETORNO_CHAMADO
recusa pacote destinado ao desktop
recusa chamadoId inexistente
recusa revisão antiga
recusa token inválido
RESOLVIDO_AGUARDANDO_VERSAO não permite fechar
SOLUCAO_INSTALADA_AGUARDANDO_TESTE permite fechar
SOLUCAO_INSTALADA_AGUARDANDO_TESTE permite não resolveu
REABERTO permite exportar complemento
FECHADO não permite responder
```

---

# 20. Entregáveis da equipe Mobile

A equipe do app mobile deve entregar:

```text
1. Geração de chamado.json em todo ZIP exportado.
2. Manutenção de manifest.json, relato.json e logs.txt durante transição.
3. Nome de ZIP no padrão CHM-ID_slug_revNN.zip.
4. Importador V2 com fallback legado.
5. Validador de tipoPacote.
6. Validador de revisão.
7. Validador de tokenSync.
8. Bloqueio de pacotes destinados ao desktop.
9. Aplicação correta dos status.
10. Detecção de versão corrigida instalada.
11. Ação “Fechar como resolvido”.
12. Ação “Não resolveu”.
13. Geração de COMPLEMENTO_USUARIO.
14. Histórico completo por evento.
15. Testes unitários do protocolo.
16. Pacotes ZIP de exemplo para integração com o desktop.
```

---

# 21. Primeira etapa recomendada no Mobile

Como ponto inicial no projeto:

```text
'/Volumes/Development/apps/MeuPonto/app/src/main/java/br/com/tlmacedo/meuponto/presentation/MainActivity.kt'
```

A primeira entrega deve ser:

```text
1. Garantir que qualquer ZIP recebido pelo Android Intent seja encaminhado ao importador de chamados.
2. O importador deve localizar chamado.json.
3. Se não tiver chamado.json, usar manifest.json legado.
4. Se tiver chamado.json, ler tipoPacote.
5. Se tipoPacote != RETORNO_CHAMADO, recusar com mensagem clara.
6. Se for RETORNO_CHAMADO, validar chamadoId, revisão e token.
7. Aplicar status conforme retorno.
```

Essa etapa não precisa resolver todos os detalhes visuais. Primeiro o app precisa entender
corretamente o que está entrando pela porta. Depois a gente arruma a sala.

---

# 22. Critérios de aceite do Mobile

A implementação mobile estará correta quando:

```text
1. Todo ZIP exportado pelo mobile tiver chamado.json.
2. Todo ZIP exportado pelo mobile mantiver manifest.json legado.
3. O mobile importar RETORNO_CHAMADO do desktop.
4. O mobile recusar PREENCHIMENTO_RETORNO_CHAMADO.
5. O mobile recusar pacote destinado ao desktop.
6. O mobile bloquear revisão antiga.
7. O mobile bloquear chamadoId inexistente.
8. O mobile bloquear token divergente.
9. Retorno pedindo informação virar AGUARDANDO_USUARIO.
10. Retorno corrigido com versão futura virar RESOLVIDO_AGUARDANDO_VERSAO.
11. Retorno corrigido com versão já instalada virar SOLUCAO_INSTALADA_AGUARDANDO_TESTE.
12. Usuário só conseguir fechar quando status for SOLUCAO_INSTALADA_AGUARDANDO_TESTE.
13. Usuário conseguir informar “não resolveu” e gerar nova revisão.
14. FECHADO não permitir resposta.
15. Histórico registrar todas as transições importantes.
```

---

# 23. Resumo para a equipe Mobile

```text
O app mobile é o lado do usuário final.
Ele abre chamado, exporta evidências, importa retorno, responde solicitações e fecha após teste.
Ele não faz análise técnica.
Ele não importa pacote interno da equipe.
Ele não deixa o usuário mudar status manualmente.
Ele só fecha chamado depois que a versão corrigida está instalada e o usuário confirma.
Ele gera complemento quando precisa responder ou reabrir.
Ele mantém compatibilidade com manifest.json enquanto a V2 não estiver totalmente consolidada.
```

No fim, o mobile precisa ser simples para o usuário e rígido no protocolo. O usuário toca em ações
claras; o app cuida do status, revisão, histórico e segurança nos bastidores.
