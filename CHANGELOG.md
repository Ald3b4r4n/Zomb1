# Changelog

## [1.0.7]

- Corrige o "Fatal error in GC — Collecting from unknown thread" ao abrir o jogo com os cheats ligados. Agora que a DLL entra logo na abertura, ela chamava o runtime do Unity antes de ele estar pronto e de uma thread não registrada. Ela agora espera o runtime iniciar e a janela do jogo aparecer, e registra a própria thread antes de qualquer outra chamada.

## [1.0.6]

- Cheats: a DLL não chegava a carregar dentro do jogo (a injeção por thread remota não funciona de forma confiável no Wine + Box64). Agora ela vai na pasta do jogo como `version.dll`, que o próprio Unity carrega ao abrir, e repassa as funções reais ao sistema.
- O gancho dos cheats só altera o código do jogo com a thread principal parada fora dele, para não derrubar o jogo.
- Tela cheia na proporção do celular agora roda numa janela sem bordas, sem trocar o modo de vídeo (a tela cheia exclusiva em 1568 × 720 fechava o jogo). Se ainda assim o jogo fechar, o app volta sozinho para 16:9 e avisa. O padrão volta a ser "Original 16:9".

## [1.0.5]

- Cheats refeitos: a DLL agora entra na thread principal do jogo por um gancho no início de `GameManager.Update`, acha os gerenciadores sozinha e aplica moedas, DNA, zumbis de um tiro, disparo automático e chuva de itens. Adicionar itens, moedas, DNA e prestígio e as ações (habilidades, salvar) também passam por esse caminho.
- Novo cheat: DNA infinito, e DNA na lista de itens para adicionar.
- Painel de cheats redesenhado: cores de alto contraste, cada opção com explicação, abas "Ligar/desligar", "Adicionar", "Ações" e "Atalhos", e uma faixa que diz se o jogo está conectado.
- Toques no HUD do jogo: o novo "Toque direto" (ligado por padrão) clica onde o dedo toca, e o clique dura o bastante para o jogo registrar. A aba "Atalhos" do painel envia V (Melhorar), C (Inventário) e Esc.
- Tamanho da tela: "Tela cheia" (padrão) usa a proporção do celular sem faixas pretas, "Original 16:9" mantém as faixas e "Esticar 16:9" estica a imagem. A qualidade passa a ser escolhida pela altura (480p a 1080p).

## [1.0.4]

- Corrige o jogo parado em "Iniciando…": o sistema do Winlator traz o caminho `/data/data/com.winlator` gravado nos binários. Com outro nome de pacote, o Box64 nem chegava a rodar (`error=2`). Agora, antes de abrir o jogo, o Zomb1 troca esse caminho pelo do próprio pacote, que tem o mesmo tamanho, e cria links para o sistema.
- A primeira abertura depois da atualização demora um pouco mais, porque é quando o app corrige os arquivos; as seguintes leem só o que mudou.
- O diagnóstico registra a correção de caminhos, e o logcat fica restrito a avisos e erros do jogo.

## [1.0.3]

- O aviso de abertura lenta agora fica por cima da janela "Iniciando…" do Winlator, e o botão Sair funciona.
- "Continuar esperando" esconde o aviso por 1 minuto em vez de para sempre.
- Diagnóstico mais completo: aos 40 s e aos 2 min sem o jogo abrir, registra onde o Winlator parou, os processos do Box64/Wine, um teste de execução do Box64 e o logcat do app.

## [1.0.2]

- Diagnóstico: registro do Wine, do Box64, do loader e do Unity, enviado por Ajustes › Diagnóstico › Enviar registro.
- Aviso na tela do jogo quando a abertura demora, com opção de sair.
- O preset padrão do Box64 passa a ser "Equilibrado", bem mais rápido que "Estabilidade" para abrir jogos Unity.

## [1.0.1]

- Corrige o preparo, que ficava parado em "Iniciando…": o serviço de instalação não estava registrado com o nome certo.
- Se o preparo não conseguir começar, o app agora mostra o erro em vez de ficar esperando.

## [1.0.0]

- Primeira versão: Shred Dead para Windows rodando no Android com Wine + Box64 (Winlator), a partir da cópia do jogador.
- Preparo automático no aparelho: sistema, ambiente Windows e importação do jogo por pasta ou `.zip`.
- Painel de cheats no launcher e por cima do jogo: zumbis de um golpe, fogo automático, chuva de itens, moedas infinitas, liberar habilidades e adicionar itens, moedas e prestígio.
- Ajustes de resolução, Direct3D 11/12, driver Vulkan, Box64 e FPS.
- Atualização automática pelo GitHub Releases com SHA-256 e assinatura conferidos.
- Tela Sobre, tema escuro/claro e interface responsiva.
