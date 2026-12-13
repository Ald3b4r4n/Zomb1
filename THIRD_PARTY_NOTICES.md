# Componentes de terceiros

| Componente | Uso no Zomb1 | Licença |
|---|---|---|
| [Winlator](https://github.com/brunodev85/winlator) (winlator-app) | Servidor X11, ambiente Linux, integração Android; compilado a partir do código-fonte (submódulo `engine/winlator`) | LGPL-2.1 |
| [Wine](https://www.winehq.org/) | Camada de compatibilidade Windows (dentro do rootfs do Winlator) | LGPL-2.1 |
| [Box64](https://github.com/ptitSeb/box64) | Tradução de código x86-64 para ARM64 | MIT |
| [Mesa](https://www.mesa3d.org) (Turnip, Zink, VirGL) | Drivers de vídeo | MIT |
| [DXVK](https://github.com/doitsujin/dxvk) | Direct3D 9/10/11 sobre Vulkan | zlib |
| [VKD3D](https://gitlab.winehq.org/wine/vkd3d) | Direct3D 12 sobre Vulkan | LGPL-2.1 |
| [GLIBC patches (Termux Pacman)](https://github.com/termux-pacman/glibc-packages) | Bibliotecas do sistema | LGPL-2.1 |
| [zstd-jni](https://github.com/luben/zstd-jni) | Descompactação do rootfs | BSD-2-Clause |
| [XZ for Java](https://tukaani.org/xz/java.html) | Descompactação | Domínio público |
| [Apache Commons Compress](https://commons.apache.org/proper/commons-compress/) | Arquivos tar | Apache-2.0 |
| Kotlin, Jetpack Compose, AndroidX, Material Components | Launcher | Apache-2.0 |

O código-fonte completo do Winlator usado no app está no submódulo `engine/winlator`, no commit indicado pelo
repositório, como pede a LGPL-2.1. Os binários pré-compilados que o Winlator traz (rootfs, Box64, drivers) são
os mesmos publicados por ele.
