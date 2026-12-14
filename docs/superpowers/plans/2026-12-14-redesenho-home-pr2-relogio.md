# Redesenho da Home, PR 2 (relógio, ajuste direto e outro dia): plano de implementação

> Execução na própria sessão (superpowers:executing-plans), com revisão final da branch antes do merge.

**Objetivo:** relógio em dígitos grandes no modal e nas boas-vindas, ajuste de hora no próprio cartão e
marcador de registro em outro dia (C-59).

**Arquitetura:** o que é regra de exibição vira função pura testável na JVM; o desenho novo vai para
arquivos novos em `presentation/components/relogio/`; `RegistrarPontoModal.kt` (955 linhas) e
`HomeRegistroPontoModal.kt` (498) só podem diminuir.

**Spec:** `docs/superpowers/specs/2026-12-13-redesenho-home-design.md` ("Modal de registrar ponto").
Modelos aprovados: `docs/mockups/home/relogio-edicao.png` (ajuste direto), `marcador-dia-anterior.png` e
`relogio-lacunas.png` (2026-12-14).

## Restrições

- Tokens do tema; sem literal novo de cor ou raio (`tools/check_tokens.sh`).
- `tools/check_tamanho_arquivos.sh` verde; quando um arquivo da allowlist diminuir, rodar `--gerar` e versionar.
- Área de toque ≥ 48dp; sem corte a 360dp com fonte 2.0×; texto e comentários em pt-BR.
- Regra de data não muda: passar da meia-noite no ajuste não marca "Do dia seguinte".
- Comprovante, NSR, observação, localização e o rodapé (cancelar/salvando) não mudam.

## Onde a revisão deve olhar

1. Ajuste de hora enquanto GPS ou OCR respondem: nenhum campo do modal pode voltar ao valor antigo.
2. 23:58 +5 e 00:02 −5: a hora dá a volta, o dia do registro não muda.
3. Dia anterior com "Do dia seguinte" marcado: a faixa continua (vale o dia da jornada, não a data real).
4. Ano diferente: faixa, botão e cabeçalho mostram o ano.
5. Ajuste manual depois do OCR: a marca "Lido do comprovante" some e `horaAutoFilled` fica falso.

---

### Tarefa 1: funções puras e captura do "antes" (sem mudar comportamento)

**Arquivos:** criar `presentation/screen/home/RegistroDataHora.kt` e
`app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/home/captura/RegistroPontoCapturaTest.kt`;
alterar `HomeRegistroPontoModal.kt` e `RegistrarPontoModal.kt`.

**Produz:**
`internal fun montarDataHoraRegistro(dataCompetencia: LocalDate, hora: LocalTime, isDiaSeguinte: Boolean): LocalDateTime`
e `internal fun emQualDia(data: LocalDate, hoje: LocalDate): String` (ambas movidas da classe).

- [ ] Mover as duas funções para `RegistroDataHora.kt`; a classe passa `LocalDate.now()` como `hoje`.
- [ ] `RegistrarTimeHeroCard` vira `internal`; capturar o cartão atual (Escuro 1; 360dp em 1.0× e 2.0×) como
      "antes", usando `HomeCapturaConfig`; guardar cópias em `build/antes-depois/`.
- [ ] Rodar `HomeViewModelRegistroPontoCaracterizacaoTest` e `RegistrarPontoModalStateDiaSeguinteTest`: passam.
- [ ] Commit `refactor(home): extrai data e hora do registro de ponto`.

### Tarefa 2: ajuste de hora no estado

**Arquivos:** criar `presentation/screen/home/AjusteHora.kt` e teste `AjusteHoraTest.kt`; alterar
`HomeAction.kt`, `HomeDespachanteDeAcoes.kt`, `HomeRegistroPontoModal.kt`.

**Produz:**
```kotlin
sealed interface AjusteHora { data class Minutos(val delta: Long) : AjusteHora; data object Agora : AjusteHora }
internal fun aplicarAjuste(hora: LocalTime, ajuste: AjusteHora, agora: LocalTime): LocalTime  // trunca ao minuto
HomeAction.AjustarHoraRegistroModal(val ajuste: AjusteHora)
```

- [ ] Testes falhando: `23:58 + 5 = 00:03`; `00:02 − 5 = 23:57`; `Agora` com 17:31:42 = 17:31;
      no ViewModel, ajustar mantém `isDiaSeguinte` e `dataCompetencia`, zera `horaAutoFilled` e preserva
      `latitude`, `nsr` e `observacao` escritos durante a consulta da jornada.
- [ ] Implementar: a hora nova é calculada dentro de `_uiState.update` sobre o estado atual; depois da consulta
      suspensa só `isObservacaoObrigatoria` é gravado. `atualizarHoraRegistroModal` (digitação) passa pelo mesmo
      caminho e fecha o seletor.
- [ ] Testes passam; commit `feat(home): ajuste direto da hora no registro`.

### Tarefa 3: cartão do relógio

**Arquivos:** criar `presentation/components/relogio/RelogioDigitos.kt` e `CartaoHorarioPonto.kt`; apagar
`RegistrarTimeHeroCard` de `RegistrarPontoModal.kt`; ligar `onAjustarHora` em `HomeDialogs.kt`.

**Produz:**
```kotlin
@Composable fun RelogioDigitos(hora: String, style: TextStyle, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null)
@Composable internal fun CartaoHorarioPonto(hora: String, enabled: Boolean, horaAutoFilled: Boolean,
    ocrSucesso: Boolean, confianca: Float, accentColor: Color, onDigitar: () -> Unit, onAjustar: (AjusteHora) -> Unit)
```

- [ ] Teste Compose falhando: os dígitos têm papel de botão e descrição "17 e 31, toque para digitar"; `−`/`+`
      mandam `Minutos(-1)`/`Minutos(1)`; "−5 min", "Agora", "+5 min" mandam o ajuste; desabilitado não dispara.
- [ ] Implementar conforme os modelos: título "Horário do ponto"; `− 17:31 +`; "✦ Lido do comprovante" com
      confiança só quando `horaAutoFilled`; botões "−5 min", "Agora", "+5 min"; "Toque no horário para digitar".
      Com `isVeryLargeFont`, `−`/`+` descem para baixo dos dígitos e "Agora" ocupa uma linha.
- [ ] Testes passam; commit `feat(home): relógio em dígitos grandes com ajuste no cartão`.

### Tarefa 4: marcador de outro dia (C-59)

**Arquivos:** criar `presentation/components/relogio/OutroDia.kt` (função e faixa) e `OutroDiaTest.kt`; alterar
`RegistrarPontoModal.kt` (faixa, cabeçalho, rótulo do botão, cartão "Do dia seguinte"). `hoje` entra como
parâmetro do modal, vindo de `HomeDialogs.kt`.

**Produz:**
```kotlin
internal data class MarcadorOutroDia(val titulo: String, val detalhe: String, val dataCurta: String)
internal fun marcadorOutroDia(dataCompetencia: LocalDate, hoje: LocalDate): MarcadorOutroDia?
internal fun rotuloConfirmar(tipo: String, marcador: MarcadorOutroDia?): String
```

- [ ] Testes falhando, com `hoje = 2026-10-12`: hoje → `null`, rótulo "Confirmar saída"; 2026-10-11 →
      "Registro do dia anterior", "Jornada de domingo, 11/10 · não é de hoje", "Confirmar saída de 11/10";
      2026-10-09 → "Registro de outro dia"; 2025-12-31 → detalhe e botão com o ano.
- [ ] Implementar. Faixa em cor de aviso do tema, acima do cartão. Cabeçalho mostra o dia da jornada por extenso
      ("segunda, 12 de outubro"; outro ano, com o ano). "Do dia seguinte" marcado mostra
      "Data real: segunda, 12/10, 00:40".
- [ ] Testes passam; commit `feat(home): marcador de registro em outro dia (C-59)`.

### Tarefa 5: boas-vindas e remoção das plaquinhas

**Arquivos:** `OnboardingScreen.kt`; apagar `components/painel/SplitFlap.kt`, `res/font/archivo_variable.ttf`,
`uitests/.../ValidacaoFonteGrandeTest.kt`; alterar `theme/Type.kt`, `theme/Color.kt`, `uitests/.../Roteiros.kt`,
`DESIGN.md`, `tools/tokens_allowlist.txt`, `tools/tamanho_allowlist.txt`.

- [ ] Boas-vindas usa `RelogioDigitos` sem `onClick`, mantendo a atualização do minuto; some a animação de virar.
- [ ] `grep -rnE "SplitFlap|PainelBox|Painel[A-Z]|LinhaPontilhada|[Aa]rchivo" app/src uitests/src tools DESIGN.md`:
      remover o que só servia às plaquinhas (`modoPainelHome` é de dois painéis e fica).
- [ ] `DESIGN.md`: trocar a seção do Painel pela do relógio em dígitos, ajuste direto e marcador.
- [ ] `./gradlew :app:compileDebugKotlin :uitests:compileDebugKotlin` passa; catracas verdes (`--gerar` no teto
      que desceu); commit `refactor(tema): remove o relógio de plaquinhas`.

### Tarefa 6: verificação

- [ ] `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, `tools/check_tokens.sh`,
      `tools/check_tamanho_arquivos.sh`: tudo verde.
- [ ] Capturas "depois" (hoje, OCR, dia anterior, dia seguinte, 2.0× a 360dp, boas-vindas) lado a lado com o
      "antes", enviadas ao dono **antes do merge**.
- [ ] Revisão da branch (PR grande em cálculo de data: `/code-review:code-review` e `/pr-review-toolkit:review-pr`).
- [ ] Aparelho com backup e restauração: registrar hoje e em dia anterior, ajustar pelos botões, digitar,
      fonte 2.0×, boas-vindas só por captura JVM. Conferir também o aviso do C-69.
- [ ] Atualizar `docs/PLANEJAMENTO.md` e `plano-correcoes.md` (C-59, C-69).
