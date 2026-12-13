<p align="center"><img src="docs/icone.png" width="160" alt="Ícone do Zomb1"></p>

<h1 align="center">Zomb1</h1>

<p align="center">
  <b>Shred Dead no Android</b>, a partir da <b>sua</b> cópia do jogo para Windows.<br>
  Launcher em Kotlin + Compose sobre Wine + Box64 (Winlator), com painel de cheats.
</p>

<p align="center">
  <a href="https://github.com/Ald3b4r4n/Zomb1/releases/latest"><b>⬇ Baixar a última versão</b></a>
</p>

## Como jogar

1. Instale o **APK** (Android 8+, arm64) da [última release](https://github.com/Ald3b4r4n/Zomb1/releases/latest).
2. Copie a pasta do jogo para Windows (a que tem o `ShredDead.exe`) para o celular, ou compacte-a em `.zip`.
3. No app, toque em **Escolher a pasta do jogo** (ou **Escolher um .zip**). O Zomb1 instala o Wine e o Box64,
   cria o ambiente Windows e copia o jogo para a memória do app, tudo no aparelho e sem computador.
4. **Jogar**.

Nenhum arquivo do jogo está neste repositório nem nos pacotes: o jogo vem da cópia de cada jogador e fica só no aparelho dele.

## Recursos

- **Launcher bonito e responsivo**: barra inferior no celular em pé, trilho lateral em telas médias e barra lateral
  completa em tablets; tema escuro, claro ou do sistema.
- **Preparo automático** em 3 etapas (sistema, ambiente Windows, jogo), em segundo plano e com progresso.
- **Painel de cheats** no launcher e **por cima do jogo** (botão flutuante arrastável):
  zumbis de um golpe, fogo e granadas automáticos, chuva de itens, moedas infinitas, liberar a árvore de
  habilidades e **adicionar itens de qualquer raridade, moedas e pontos de prestígio**, com busca e quantidade.
  O Shred Dead não tem vida nem munição do jogador (os defensores atiram sozinhos), então os cheats agem
  sobre o que o jogo realmente tem.
- **Ajustes**: resolução, Direct3D 11 (DXVK) ou 12 (VKD3D), driver Vulkan (Turnip para Adreno, Vortek para os
  demais), preset do Box64, contador de FPS.
- **Atualização automática** pelo GitHub Releases, com SHA-256, pacote e assinatura do APK conferidos.
- Tela **Sobre** com o desenvolvedor, links e licenças.

## Como funciona

```
Launcher (Kotlin/Compose) ──► GameActivity (Winlator: X11 + Wine + Box64 + DXVK/VKD3D + Turnip/Vortek)
                                   │
                                   └─► C:\Games\ShredDead\zomb1.exe ──► ShredDead.exe
                                              (injeta zomb1_cheats.dll)
Painel de cheats ──► C:\zomb1\cmd.txt ──► zomb1_cheats.dll (API IL2CPP do jogo) ──► C:\zomb1\status.txt
```

- O jogo é Unity 6 (IL2CPP, x86-64). O Box64 traduz o código x86-64 para ARM64 e o Wine fornece as APIs do Windows.
- O `zomb1.exe` (loader) inicia o jogo com os argumentos escolhidos no launcher e carrega a `zomb1_cheats.dll`.
- A DLL usa a API pública do IL2CPP exportada pelo `GameAssembly.dll` para achar as classes do jogo pelo nome e
  aplicar os cheats na thread principal do Unity.

## Estrutura

```
app/             App Android: launcher (Compose), preparo, ponte de cheats e GameActivity
cheats/          Loader e DLL de cheats (C, Windows x64, sem CRT), compilados na build
engine/winlator/ Winlator (submódulo, intocado), compilado como parte do app
art/             Ícone e o script que gera todas as variações
scripts/         Build, limpeza e publicação
```

## Compilar

Requisitos: JDK 17+, Android SDK com NDK 28.2 e CMake 3.22.1 (`ANDROID_HOME` ou `local.properties` com `sdk.dir`)
e o Visual Studio Build Tools com as ferramentas C++ x64 (para o loader e a DLL que rodam dentro do Wine).

```powershell
git clone --recursive https://github.com/Ald3b4r4n/Zomb1
.\scripts\build.ps1
```

Sem Android Studio e sem emulador: tudo é feito pelo Gradle. O script deixa em `dist\` só o APK atual com o
`SHA256SUMS.txt` e apaga todos os resíduos de build. Para publicar: `.\scripts\release.ps1`.

O submódulo do Winlator fica intocado: a build copia o código para `app/build/generated` e troca apenas a
autoridade do FileProvider (para conviver com o Winlator instalado) e os rótulos `case R.id.*` (o AGP 9 não gera
mais ids finais).

### Assinatura

Todas as builds são assinadas com a mesma chave, guardada **fora do git** em `keystore/zomb1-release.jks`
com as senhas em `keystore.properties`. Faça backup dos dois: sem eles o updater não consegue instalar por cima.

## Licença

Código do Zomb1 sob a licença MIT. O Winlator e os componentes que ele traz (Wine, Box64, Mesa, DXVK, VKD3D...)
mantêm as próprias licenças: veja [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Shred Dead é marca da Weird Penguin Games. Este projeto não tem vínculo com a Weird Penguin Games.

## Autor

**Antônio Rafael**: desenvolvedor Android e Desktop (Kotlin e Flutter no Android; C++, C# e Python no desktop).
[antoniorafael.com.br](https://antoniorafael.com.br) · [GitHub](https://github.com/Ald3b4r4n)
