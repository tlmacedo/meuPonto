package br.com.tlmacedo.meuponto.data.local.seed

import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoEntity

object ChamadoSeedData {

    val chamados: List<ChamadoEntity> = listOf(

        // ── Thiago Leiros Macedo ─── 07:45–08:10 ─────────────────────────────

        ChamadoEntity(
            identificador = "CHM-20260521-BG000001",
            titulo = "Quebra de layout / Sobreposição na listagem de empregos",
            descricao = "Na tela de \"Gerenciar Empregos\", os botões de ação (\"Arquivar\" e \"Editar\") estão renderizados por cima do nome da empresa e do status do emprego, impedindo a leitura e gerando um comportamento visual inesperado.",
            passosParaReproduzir = "1. Abrir o app.\n2. Ir para a tela \"Gerenciar Empregos\".\n3. Observar o card do emprego ativo.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "ALTA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T07:45:00",
            atualizadoEm = "2026-05-21T07:45:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000002",
            titulo = "Texto cortado no card de metas (palavra \"Meta\" quebrada)",
            descricao = "Na tela de \"Histórico\", dentro do resumo do período, o terceiro card (que mostra a porcentagem de 32,78% atingido) apresenta um erro de layout. A palavra \"Meta\" sofreu uma quebra de linha inadequada por falta de espaço no container, sendo exibida como \"Me\" em uma linha e \"ta\" na linha de baixo.",
            passosParaReproduzir = "1. Abrir o app.\n2. Ir para a tela \"Histórico\".\n3. Observar o terceiro card do topo (\"Resumo do Período\").",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "MEDIA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T07:45:00",
            atualizadoEm = "2026-05-21T07:45:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000003",
            titulo = "Botão flutuante sobrepondo último card na tela de Feriados",
            descricao = "Na tela de \"Feriados\", o botão flutuante \"+ Novo Feriado\" (FAB) está posicionado diretamente em cima do último item da lista (\"Nossa Senhora Aparecida\"). Isso obstrui a visualização do texto inferior do card e cobre parcialmente o botão de menu de três pontos, impedindo a interação correta com o elemento.",
            passosParaReproduzir = "1. Abrir o app.\n2. Ir para a tela \"Feriados\".\n3. Rolar a lista até o final.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "MEDIA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T07:45:00",
            atualizadoEm = "2026-05-21T07:45:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000004",
            titulo = "Contador de feriados invertido (mostra mais quando há menos itens visíveis)",
            descricao = "Ao clicar para ativar/desativar filtros, o contador abaixo dos botões muda de \"13 feriado(s)\" para \"17 feriado(s)\". Contudo, quando o filtro exibe 17 itens, a lista visível na tela encolhe e passa a mostrar muito menos feriados. O contador está invertido: mostrando um número maior quando há menos itens na tela, e vice-versa.",
            passosParaReproduzir = "1. Abrir o app.\n2. Ir para a tela \"Feriados\".\n3. Clicar nos botões de filtro para ativar/desativar.\n4. Observar o contador de feriados e a quantidade de itens na lista.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "ALTA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T07:45:00",
            atualizadoEm = "2026-05-21T07:45:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000005",
            titulo = "Filtro fantasma: \"Limpar filtros\" não reseta o estado corretamente",
            descricao = "O botão vermelho \"Limpar filtros\" está visível. Quando ele é clicado, o botão some (o que é correto), mas o comportamento da lista não reseta para o estado padrão esperado, mantendo uma contagem e ordenação confusas entre as interações seguintes de clique nos anos (2026 / 2027).",
            passosParaReproduzir = "1. Abrir a tela de Feriados e aplicar algum filtro.\n2. Clicar no botão \"Limpar filtros\".\n3. Clicar alternadamente nos botões de ano 2026 e 2027.\n4. Observar o comportamento da lista e do contador.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "ALTA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T07:45:00",
            atualizadoEm = "2026-05-21T07:45:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000006",
            titulo = "Sem feedback visual nos botões de ano (2026/2027)",
            descricao = "Durante o uso, o usuário clica alternadamente nos botões de ano \"2026\" e \"2027\". No entanto, não há nenhuma mudança de estado visual neles (como uma cor de fundo diferente ou borda destacada) para indicar qual dos dois anos está ativamente selecionado. O usuário fica sem saber qual critério de ano está aplicado na listagem.",
            passosParaReproduzir = "1. Abrir a tela de Feriados.\n2. Clicar no botão \"2026\" e depois em \"2027\".\n3. Observar se há indicação visual de qual botão está selecionado.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "MEDIA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T07:45:00",
            atualizadoEm = "2026-05-21T07:45:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000007",
            titulo = "Texto sobreposto e ilegível no card \"No banco\" (Período Aquisitivo)",
            descricao = "No canto inferior direito, dentro do bloco de Período Aquisitivo (PA), as datas e a contagem de dias no card \"No banco\" sofreram um erro crítico de quebra de linha e truncamento de texto. As strings estão encavaladas umas sobre as outras (ex: \"04/0\" sobrepondo a data), tornando a informação completamente incompreensível.",
            passosParaReproduzir = "1. Abrir o app.\n2. Navegar até a tela que exibe o Período Aquisitivo.\n3. Observar o card \"No banco\" no canto inferior direito.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "ALTA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T07:46:00",
            atualizadoEm = "2026-05-21T07:46:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000008",
            titulo = "Campos duplicados e desalinhados no seletor de \"Período\"",
            descricao = "Dentro do bloco \"Período\", a interface apresenta uma bagunça de componentes sobrepostos e redundantes. Há um input escrito \"Data fim\" solto ao lado de um campo \"Qtd. dias\". Logo abaixo deles, surgem outros dois botões grandes de data chamados \"Data de Início\" e \"Data fim\". Os elementos estão visivelmente empilhados sem espaçamento correto ou critério de fluxo de preenchimento.",
            passosParaReproduzir = "1. Abrir o app e navegar até a tela de férias ou período aquisitivo.\n2. Localizar o bloco \"Período\".\n3. Observar a disposição dos campos de data.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "ALTA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T07:46:00",
            atualizadoEm = "2026-05-21T07:46:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000009",
            titulo = "Erro de layout: texto \"Feito\" truncado nos cards de meta",
            descricao = "A falha observada com a palavra \"Meta\" se repete em outros períodos (como março/abril), mas há um agravante: o texto \"Feito\" também sofreu truncamento por falta de espaço no container do gráfico. Ele foi renderizado de maneira bizarra: a letra \"Fe\" ficou posicionada na primeira linha e as letras \"to\" caíram para a linha de baixo.",
            passosParaReproduzir = "1. Abrir o app e ir para o Histórico.\n2. Navegar até o período de março/abril.\n3. Observar os cards de meta no resumo do período.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "MEDIA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T07:46:00",
            atualizadoEm = "2026-05-21T07:46:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000010",
            titulo = "Inconsistência no cálculo do Banco de Horas (saldo mensal vs. tolerância diária)",
            descricao = "No período de 11/03/2026 a 10/04/2026, a soma dos saldos parece fechar matematicamente (-02h54min + -11h08min = -14h02min), mas o card \"Atingido\" indica 169h16min de meta de 180h24min, com diferença de -11h08min. Porém, a UI lista 4 dias Incompletos e 9 Problemas de saldo diário negativo. O aplicativo está abatendo ou calculando o saldo mensal sem refletir as regras de tolerância exibidas nos cards diários.",
            passosParaReproduzir = "1. Abrir o app e ir para o Histórico.\n2. Navegar até o período 11/03/2026 a 10/04/2026.\n3. Comparar o Saldo do Período com a contagem de dias Incompletos e Problemas de saldo negativo.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "CRITICA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T07:46:00",
            atualizadoEm = "2026-05-21T07:46:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000011",
            titulo = "Falta de espaçamento inferior na listagem de problemas diários (scroll cortado)",
            descricao = "Ao expandir e rolar a lista de dias para verificar as inconsistências, os cards de dias com erro (ex: \"Saldo do dia está negativo\") não possuem um espaçamento inferior adequado na listagem expandida. O fim da área de scroll corta abruptamente o último elemento.",
            passosParaReproduzir = "1. Abrir o Histórico.\n2. Clicar no badge de \"Problemas\" para expandir a lista.\n3. Rolar até o final da lista expandida.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "BAIXA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T07:46:00",
            atualizadoEm = "2026-05-21T07:46:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000012",
            titulo = "Crash ao clicar na opção \"Ajuda\" (tela Configurações > Sobre)",
            descricao = "Na tela de \"Configurações\", ao expandir a seção \"Sobre\" e clicar na opção \"Ajuda\" (Suporte técnico e tutoriais), o aplicativo fecha inesperadamente (crash) e interrompe a execução.",
            passosParaReproduzir = "1. Abrir o app e navegar até a tela de Configurações.\n2. Rolar até a seção \"Sobre\" e tocá-la para expandir as opções.\n3. Clicar em \"Ajuda\".\n4. Observar o fechamento forçado do aplicativo.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "CRITICA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T07:46:00",
            atualizadoEm = "2026-05-21T07:46:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-FT000001",
            titulo = "Lupa de busca para localizar opções de configuração",
            descricao = "Adicionar uma barra de pesquisa (lupa) na tela de Configurações para facilitar a localização de opções específicas sem precisar rolar toda a tela.",
            passosParaReproduzir = null,
            categoria = "SUGESTAO",
            status = "ABERTO",
            prioridade = "MEDIA",
            usuarioNome = "Thiago Leiros Macedo",
            usuarioEmail = "tl.macedo@hotmail.com",
            criadoEm = "2026-05-21T08:10:00",
            atualizadoEm = "2026-05-21T08:10:00"
        ),

        // ── Jose Diogo Bezerra De Souza ─── 11:58–13:02 ──────────────────────

        ChamadoEntity(
            identificador = "CHM-20260521-BG000013",
            titulo = "Crash ao clicar no botão \"Lixeira\" em Configurações > Backup e Dados",
            descricao = "Ao acessar a tela de Configurações, Backup e Dados, e tentar clicar na opção de Lixeira, o app é fechado inesperadamente.",
            passosParaReproduzir = "1. Abrir o app e navegar até Configurações.\n2. Acessar a seção \"Backup e Dados\".\n3. Tocar no ícone/opção de Lixeira.\n4. Observar o fechamento forçado do app.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "CRITICA",
            usuarioNome = "Jose Diogo Bezerra De Souza",
            usuarioEmail = "jose.diogo@meuponto.app",
            criadoEm = "2026-05-21T11:58:00",
            atualizadoEm = "2026-05-21T11:58:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-FT000002",
            titulo = "Notificação de lembrete da Tolerância do Intervalo",
            descricao = "Sugestão: criar uma notificação de lembrete para avisar o usuário sobre a tolerância do intervalo de almoço, para que ele não perca o prazo de retorno.",
            passosParaReproduzir = null,
            categoria = "SUGESTAO",
            status = "ABERTO",
            prioridade = "MEDIA",
            usuarioNome = "Jose Diogo Bezerra De Souza",
            usuarioEmail = "jose.diogo@meuponto.app",
            criadoEm = "2026-05-21T12:14:00",
            atualizadoEm = "2026-05-21T12:14:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000014",
            titulo = "Nenhuma notificação do app sendo recebida",
            descricao = "O app não está enviando nenhuma notificação para o dispositivo, mesmo com as permissões concedidas e as notificações habilitadas nas configurações do app.",
            passosParaReproduzir = "1. Garantir que as permissões de notificação estejam concedidas ao app.\n2. Habilitar as notificações nas configurações do app.\n3. Aguardar os horários configurados para os lembretes.\n4. Verificar que nenhuma notificação é recebida.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "ALTA",
            usuarioNome = "Jose Diogo Bezerra De Souza",
            usuarioEmail = "jose.diogo@meuponto.app",
            criadoEm = "2026-05-21T13:02:00",
            atualizadoEm = "2026-05-21T13:02:00"
        ),

        // ── Wendell Pinheiro Abreu Marques ─── 12:16–19:03 ───────────────────

        ChamadoEntity(
            identificador = "CHM-20260521-FT000003",
            titulo = "Inconsistência de termos: \"Registrar\" vs \"Lançar\" na tela principal",
            descricao = "Há uma falta de padronização nos termos utilizados para ações similares na mesma tela. O botão principal de ponto utiliza o termo \"Registrar Entrada\", enquanto as opções do menu flutuante expandido utilizam o termo \"Lançar\" (\"Lançar ausência\" e \"Lançar feriado\"). Para manter a consistência da linguagem do aplicativo, o ideal seria unificar os verbos — sugestão: alterar os textos do menu flutuante para \"Registrar ausência\" e \"Registrar feriado\".",
            passosParaReproduzir = "1. Abrir o app na tela principal.\n2. Observar o botão principal \"Registrar Entrada\".\n3. Expandir o menu flutuante e observar as opções \"Lançar ausência\" e \"Lançar feriado\".",
            categoria = "SUGESTAO",
            status = "ABERTO",
            prioridade = "BAIXA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T12:16:00",
            atualizadoEm = "2026-05-21T12:16:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000015",
            titulo = "Dia corrente marcado como \"Problema\" antes do fim do expediente",
            descricao = "Na tela de \"Histórico\", ao aplicar o filtro de \"Problemas\", o aplicativo lista o dia atual (21/05/2026) como uma inconsistência sob a justificativa de \"Saldo do dia está negativo\". Como o dia ainda está em curso (o print foi tirado às 12:18 e consta apenas o primeiro turno realizado), o saldo obviamente estará incompleto. O app não deveria validar a jornada diária como \"Problema\" ou \"Incompleto\" até que o horário limite do expediente do dia corrente tenha sido atingido.",
            passosParaReproduzir = "1. Abrir o app e navegar até o Histórico.\n2. No período atual, clicar no badge de Problemas para filtrar as inconsistências.\n3. Observar que o dia de hoje aparece na lista com a tag amarela de erro.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "ALTA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T12:20:00",
            atualizadoEm = "2026-05-21T12:20:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-FT000004",
            titulo = "Substituição do ícone de \"Histórico\" por símbolo mais intuitivo",
            descricao = "O ícone atual de Histórico (folha/card com seta circular) não transmite a ideia de \"passado\" de forma imediata, podendo ser confundido com atualização ou sincronização. Sugestão: substituir por um ícone de relógio com seta no sentido anti-horário (padrão universal para histórico), um calendário com lupa/relógio, ou uma lista com relógio.",
            passosParaReproduzir = null,
            categoria = "SUGESTAO",
            status = "ABERTO",
            prioridade = "BAIXA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T12:23:00",
            atualizadoEm = "2026-05-21T12:23:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000016",
            titulo = "Falha na captura automática da geolocalização ao abrir modal de registro",
            descricao = "Embora as permissões do sistema e as configurações do aplicativo estejam corretas para buscar a localização de forma automática, o app falha em carregar as coordenadas quando a tela \"Registrar Entrada\" é aberta. O campo exibe \"Localização não capturada\", forçando o usuário a interagir manualmente.",
            passosParaReproduzir = "1. Garantir que o GPS do aparelho e as permissões do app estejam ativos.\n2. Na tela inicial, clicar no botão principal para Registrar Entrada.\n3. Notar que o modal abre, mas o bloco de Localização permanece estático em \"Localização não capturada\", sem disparar a busca automática.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "ALTA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T12:29:00",
            atualizadoEm = "2026-05-21T12:29:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000017",
            titulo = "Ícones de ação sobrepondo a foto do comprovante",
            descricao = "Na tela de \"Registrar Entrada\", os ícones de ação da foto (Câmera/Capturar e Rotacionar) estão renderizados diretamente em cima da imagem do comprovante, no canto superior direito. Além de obstruir a visualização do arquivo capturado, essa sobreposição reduz a área de clique útil e deixa o layout poluído, com o ícone de lixeira espremido logo ao lado fora do container da imagem.",
            passosParaReproduzir = "1. Abrir o modal de Registrar Entrada.\n2. Capturar ou carregar uma imagem para o campo \"Foto do Comprovante\".\n3. Observar o posicionamento inadequado dos botões redondos sobre a foto.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "MEDIA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T12:31:00",
            atualizadoEm = "2026-05-21T12:31:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000018",
            titulo = "Coordenadas brutas exibidas em vez de endereço legível (geocodificação reversa ausente)",
            descricao = "Na tela de confirmação de registro, após a geolocalização ser capturada com sucesso, o aplicativo exibe apenas as coordenadas brutas (ex: Lat: -3.0..., Long: -60.0...). O componente deveria realizar geocodificação reversa para traduzir essas coordenadas em um endereço legível (Rua, Número, Bairro/Cidade).",
            passosParaReproduzir = "1. Abrir o modal de Registrar Entrada.\n2. Aguardar a captura bem-sucedida da geolocalização.\n3. Observar o texto exibido no bloco de localização.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "MEDIA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T12:33:00",
            atualizadoEm = "2026-05-21T12:33:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000019",
            titulo = "Crash crítico: pop-up de erro do Google Play Services ao abrir localização",
            descricao = "Ao tentar visualizar os detalhes de uma localização já registrada (como na tela \"Localização - Saída\"), o aplicativo falha em renderizar o mapa ou processar o endereço por extenso. Em vez disso, o sistema dispara um pop-up nativo de erro com a mensagem \"Something went wrong - Check that Google Play is enabled on your device...\". Isso aponta para uma falha crítica de integração, quebra de chave de API ou incompatibilidade com a biblioteca do Google Play Services/Google Maps SDK.",
            passosParaReproduzir = "1. No painel principal ou histórico, clicar no ícone de localização de um ponto batido.\n2. No modal \"Localização\", observar que o endereço por extenso não é exibido (mostra apenas latitude/longitude).\n3. Tentar carregar o mapa ou interagir com o fluxo de localização.\n4. Observar a interrupção do fluxo com a tela cinza e o pop-up de erro do Google Play.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "CRITICA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T12:38:00",
            atualizadoEm = "2026-05-21T12:38:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000020",
            titulo = "Ausência de Splash Screen nativa (white flash no cold start)",
            descricao = "Ao realizar a abertura do app, é exibida uma janela em branco (branca/vazia por completo) sem qualquer identidade visual, logo ou indicador de carregamento. A interface principal do dashboard surge abruptamente, causando um efeito de \"piscada\" técnica desagradável ao usuário final (white flash glitch). O app deveria implementar a biblioteca androidx.core:core-splashscreen para uma transição suave.",
            passosParaReproduzir = "1. Fechar completamente o app (cold start).\n2. Tocar no ícone do app na gaveta do sistema.\n3. Observar a tela branca antes do dashboard aparecer.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "MEDIA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T12:49:00",
            atualizadoEm = "2026-05-21T12:49:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000021",
            titulo = "Sobreposição de textos no Eixo Y do gráfico",
            descricao = "No canto inferior esquerdo do gráfico, os rótulos de texto com os horários do eixo Y estão encavalados e sofrendo sobreposição crítica. O valor \"05:06\" está renderizado diretamente em cima da data inicial \"11/02\", tornando ambos os dados completamente ilegíveis.",
            passosParaReproduzir = "1. Abrir o app e navegar até a tela de gráfico de jornada.\n2. Observar o canto inferior esquerdo do gráfico.\n3. Verificar a sobreposição dos rótulos do Eixo Y com as datas.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "MEDIA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T12:56:00",
            atualizadoEm = "2026-05-21T12:56:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000022",
            titulo = "Falta de padronização nos intervalos do Eixo Y do gráfico",
            descricao = "Os valores de marcação vertical do eixo Y não seguem uma escala linear ou intervalos padronizados (como de 1 em 1 hora ou de 2 em 2 horas). A UI exibe horários aleatórios e quebrados: 05:06, 06:51, 10:22 e 12:08. Isso dificulta a leitura analítica do gráfico por parte do usuário.",
            passosParaReproduzir = "1. Abrir o app e navegar até a tela de gráfico de jornada.\n2. Observar os valores de marcação do Eixo Y.\n3. Verificar que os intervalos são irregulares.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "BAIXA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T12:56:00",
            atualizadoEm = "2026-05-21T12:56:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000023",
            titulo = "Inconsistência visual entre limites do gráfico e rodapé informacional",
            descricao = "No rodapé do card, o aplicativo indica que o ponto mínimo (Mín.) ocorreu em 13/03/2026 às 06:02. No entanto, olhando o eixo Y do gráfico, a menor marcação textual explícita na linha de base é 05:06, gerando confusão sobre qual é o real limite inferior plotado na área do gráfico.",
            passosParaReproduzir = "1. Abrir o app e navegar até a tela de gráfico de jornada.\n2. Comparar o valor \"Mín.\" exibido no rodapé com o menor valor no Eixo Y do gráfico.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "BAIXA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T12:56:00",
            atualizadoEm = "2026-05-21T12:56:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000024",
            titulo = "Desalinhamento e quebra de simetria nos campos de Data",
            descricao = "Os campos \"Data de Início\" e \"Data de Término\" estão posicionados lado a lado, mas possuem alturas e alinhamentos totalmente diferentes. O campo \"Data de Término\" é verticalmente maior, fazendo com que o texto de placeholder sofra uma quebra de linha inadequada (\"Data de / Término\") enquanto o seletor da esquerda mantém o texto em linha única.",
            passosParaReproduzir = "1. Abrir o app e navegar até a tela de edição de emprego ou ausência.\n2. Localizar os campos de Data de Início e Data de Término lado a lado.\n3. Observar a diferença de altura e alinhamento entre os dois campos.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "MEDIA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T13:02:00",
            atualizadoEm = "2026-05-21T13:02:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000025",
            titulo = "Falha de contraste no campo \"Endereço\" (acessibilidade WCAG)",
            descricao = "O campo de input \"Endereço\" possui um contraste extremamente baixo entre a cor do texto do placeholder (cinza escuro) e o fundo do container. Isso prejudica a acessibilidade (WCAG) e dificulta para o usuário identificar visualmente se o campo é editável, se já está preenchido ou se está desabilitado.",
            passosParaReproduzir = "1. Abrir o app e navegar até a tela de edição de emprego.\n2. Localizar o campo \"Endereço\".\n3. Observar o baixo contraste do placeholder em relação ao fundo.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "BAIXA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T13:02:00",
            atualizadoEm = "2026-05-21T13:02:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000026",
            titulo = "Margem inconsistente entre blocos expansíveis (Opções de Registro)",
            descricao = "O espaçamento vertical (margin-top) entre o bloco de \"Informações Básicas\" e o primeiro card expansível (\"Opções de Registro\") está visivelmente menor do que o espaçamento padrão adotado entre os cards de baixo (\"Jornadas Versionadas\" e \"Histórico de Cargos\"), quebrando a consistência visual da tela.",
            passosParaReproduzir = "1. Abrir o app e navegar até a tela de edição/visualização de emprego.\n2. Observar o espaçamento entre o bloco \"Informações Básicas\" e o card \"Opções de Registro\".\n3. Comparar com o espaçamento entre os demais cards.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "BAIXA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T13:02:00",
            atualizadoEm = "2026-05-21T13:02:00"
        ),

        ChamadoEntity(
            identificador = "CHM-20260521-BG000027",
            titulo = "Loop infinito de carregamento ao cancelar autenticação do OneDrive",
            descricao = "Ao tentar realizar a integração com a conta do OneDrive na seção de \"Backups e Dados\", o aplicativo redireciona corretamente para o fluxo de autenticação externa. Contudo, se o usuário cancela a operação ou retorna ao aplicativo após abrir a página do OneDrive, a aplicação entra em um estado de loop infinito de carregamento (tela bloqueada com indicador de loading), impossibilitando qualquer interação subsequente. O usuário é obrigado a matar o processo do app no sistema para conseguir utilizá-lo novamente.",
            passosParaReproduzir = "1. Abrir o menu lateral do aplicativo e expandir a seção \"Backups e Dados\".\n2. Tocar na opção para conectar/vincular a conta do OneDrive.\n3. Aguardar a abertura da tela externa de autenticação da Microsoft.\n4. Pressionar o botão físico/gesto de \"Voltar\" do sistema Android para retornar imediatamente ao aplicativo.\n5. Observar o comportamento da interface.",
            categoria = "BUG",
            status = "ABERTO",
            prioridade = "CRITICA",
            usuarioNome = "Wendell Pinheiro Abreu Marques",
            usuarioEmail = "wendell@meuponto.app",
            criadoEm = "2026-05-21T19:03:00",
            atualizadoEm = "2026-05-21T19:03:00"
        )
    )
}
