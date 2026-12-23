# Aninha OS

**Um "sistema operacional" calmo e offline para crianças pequenas, feito sobre um tablet Android antigo.**
Botões grandes, joguinhos para 2 a 4 anos, atividades de alfabetização com vozes de verdade, hora de
dormir, limite de tempo de uso e uma Área dos pais protegida por PIN. Sem anúncios, sem contas, sem
permissão de internet.

[English](README.md) (versão principal)

![Aninha OS em 15 segundos](docs/media/aninha-os-demo.gif)

▶️ **[Vídeo de 45 segundos com som](docs/media/aninha-os-45s.mp4)**, gravado no tablet de verdade.
🌐 **Página do projeto:** [mateus-l.github.io/aninha-os](https://mateus-l.github.io/aninha-os/)

> **Projeto pessoal, compartilhado como está, gratuito e sem fins lucrativos.** Foi feito por um pai
> para a filha e é testado todo dia em **um** aparelho: Samsung Galaxy Tab 3 Lite (SM-T111M) com
> **Android 4.2.2 (API 17)** de fábrica. Outros aparelhos não foram testados. Leia a
> [compatibilidade](docs/compatibility.md) antes de instalar.

---

## Sumário

- [O que ele faz](#o-que-ele-faz)
- [Como funciona (em um minuto)](#como-funciona-em-um-minuto)
- [Passo a passo: colocando o Aninha OS no seu tablet](#passo-a-passo-colocando-o-aninha-os-no-seu-tablet)
- [Fazendo com o Claude (recomendado)](#fazendo-com-o-claude-recomendado)
- [Personalizando para a sua família](#personalizando-para-a-sua-família)
- [Atualizar, fazer backup e remover](#atualizar-fazer-backup-e-remover)
- [Privacidade e segurança](#privacidade-e-segurança)
- [Documentação](#documentação)
- [Licença e créditos](#licença-e-créditos)

## O que ele faz

| | |
|---|---|
| **Tela inicial** | Substitui a tela inicial do Android. Três botões grandes: Jogos, Hora de dormir, Fotos e filmes. Cada botão tem ícone e nome. |
| **Abertura** | A cada vez que o tablet liga, um céu estrelado espera o sistema terminar de carregar e então a animação de abertura roda inteira (sol, letras, gatinha, balões). |
| **Jogos (do sistema)** | Bolhas, Memória (só fica mais difícil depois de 3 vitórias em cada tamanho), Pintar, Xilofone, Caminho, Gatinha (bichinho virtual: comida, banho, sono), Blocos (encaixe de formas), Ferramentas (painel de brinquedos), Carrinho e **Letras**. Tudo desenhado em código, tudo offline. |
| **Letras (alfabetização)** | Quatro cantinhos: **Letras** (o alfabeto inteiro, de A a Z, com uma figura para cada letra: "A, de avião!"), **Meu nome** (palavras da família), **Balões** (estourar as sílabas para formar a palavra) e **Sons** (o *som* de cada letra com uma cena que faz esse som: Z = o "zzz" da abelha, V = o "vvv" do ventilador). Tocar na letra diz o nome **e** o som. |
| **Seus jogos** | Os pais podem mostrar até 20 apps instalados na tela de Jogos. |
| **Fotos e filmes** | Toca desenhos e vídeos de uma pasta `Aninha` no cartão SD ([guia](docs/sd-media.md)). Todo vídeo começa do início. |
| **Tempo de uso** | Limite por sessão, com avisos de voz amigáveis aos 10 e aos 5 minutos e depois uma tela de descanso até um adulto digitar o PIN. A tela apaga sozinha no tempo normal do tablet. |
| **Hora de dormir** | No horário configurado, só fica disponível uma tela calma com a gatinha dormindo. |
| **Área dos pais** | Segurar o cadeado no canto de cima à esquerda por 2 s → PIN → idioma, jogos, tempo de uso, hora de dormir, Wi-Fi, limite de volume, brilho, resumo semanal de uso, registro de atividades. |
| **Idiomas** | Português (padrão) e inglês, escolhidos na Área dos pais. Na primeira vez, um aviso nos dois idiomas mostra como chegar lá. |

Os limites honestos estão em [controles dos pais](docs/parental-controls.md): é um ambiente feito para
criança, **não** um produto de segurança.

## Como funciona (em um minuto)

- **Um único app Android** (`br.aninhaos.app`) que você define como a tela inicial do tablet. Não é uma
  ROM: nada do Android é trocado, e sempre dá para voltar.
- **Java, sem bibliotecas, sem Gradle.** Um script pequeno compila para o Android 4.2 (API 17) e gera
  um APK assinado. A interface inteira (ícones, jogos, ilustrações) é desenhada com `Canvas`, em código.
- **Sons e vozes são arquivos dentro do APK** (`res/raw/*.ogg`): efeitos CC0, músicas e instrumentos
  sintetizados pelos scripts do projeto e falas geradas no ElevenLabs.
- **Sem permissão de internet.** Os dados de uso nunca saem do aparelho.
- A lógica pura (regras dos jogos, do tempo de uso, do conteúdo de alfabetização) fica em classes sem
  Android, cobertas por cerca de 270 testes na JVM (`bash scripts/test.sh`).

Mais detalhes em [arquitetura](docs/architecture.md) (em inglês).

## Passo a passo: colocando o Aninha OS no seu tablet

Tempo: cerca de uma hora na primeira vez. Você precisa de um tablet Android (ele foi pensado para o
4.2 a 4.4), o cabo USB dele e um computador com **Linux, macOS ou Windows com WSL** (as ferramentas de
build usadas aqui são programas de Linux).

### 1. Preparar o tablet

1. Carregue o tablet e, se der, restaure as configurações de fábrica (um começo limpo evita surpresas).
2. Ative as **Opções do desenvolvedor**: *Configurações → Sobre o dispositivo* → toque 7 vezes em **Número da versão**.
3. Em *Opções do desenvolvedor*, ligue a **Depuração USB**. Deixe **Permanecer ativo** *desligado*
   (senão a tela nunca apaga enquanto carrega).
4. Ligue o tablet no computador e aceite, no tablet, o aviso **"Permitir depuração USB?"**.

### 2. Preparar o computador

1. Instale o **JDK 17 ou mais novo** (`javac`, `jarsigner`, `keytool`), o **Python 3** e o **git**.
2. Instale as [ferramentas de linha de comando do Android SDK](https://developer.android.com/studio#command-line-tools-only)
   e depois:
   ```bash
   sdkmanager "platform-tools" "platforms;android-17" "build-tools;34.0.0"
   ```
3. Coloque as três ferramentas de build numa pasta (por padrão `~/tools`):
   ```bash
   mkdir -p ~/tools
   cp "$ANDROID_HOME/build-tools/34.0.0/aapt2"            ~/tools/aapt2_64
   cp "$ANDROID_HOME/platforms/android-17/android.jar"    ~/tools/a17.jar
   cp "$ANDROID_HOME/build-tools/34.0.0/lib/d8.jar"       ~/tools/r8.jar
   ```
4. Confira se o tablet aparece: `adb devices` precisa listar o aparelho como `device`.

### 3. Baixar o código e gerar o app

```bash
git clone https://github.com/Mateus-L/aninha-os.git && cd aninha-os
bash scripts/test.sh                              # testes da lógica pura, só precisa do JDK
TOOLS_DIR=~/tools bash scripts/check_compile.sh   # conferência rápida da compilação para a API 17
TOOLS_DIR=~/tools bash scripts/build.sh           # -> build/AninhaOS.apk
```

O primeiro build cria a **sua** chave de assinatura em `keystore/` (fora do git). **Faça backup dela
agora**: sem ela, as próximas atualizações exigem desinstalar, o que apaga o progresso e o PIN.

### 4. Instalar e definir como tela inicial

```bash
adb install -r build/AninhaOS.apk
```

Aperte o botão Home do tablet e escolha **Aninha OS → Sempre**.

### 5. Primeira vez

1. A abertura toca (nas próximas vezes que ligar, ela espera o tablet terminar de carregar).
2. Um aviso em português e inglês mostra como abrir a Área dos pais: **segure o cadeado no canto de
   cima à esquerda por 2 segundos**.
3. Crie um PIN de 4 dígitos (evite 1234/0000), escolha o idioma e configure jogos, tempo de uso e hora de dormir.

### 6. Extras opcionais

- **Desenhos no cartão SD:** uma pasta `Aninha` com uma subpasta por categoria, em MP4/H.264
  ([guia](docs/sd-media.md)).
- **Mostrar jogos instalados:** pela Área dos pais ou pelo computador:
  `adb shell content insert --uri content://br.aninhaos.app.admin/jogos --bind pkg:s:com.exemplo.jogo`
  (outras chaves do adb em [instalação](docs/installation.md)).
- **Tirar distrações:** desligue Bluetooth, localização e dados móveis; deixe o Wi-Fi só se precisar.
  Esconder a barra do Android, remover apps do sistema ou trocar a ROM dependem do aparelho e podem
  inutilizar o tablet: isso **não** faz parte destas instruções.

## Fazendo com o Claude (recomendado)

Este projeto foi pensado, programado, testado e documentado junto com o
[Claude](https://claude.ai) (o assistente de IA da Anthropic), trabalhando num terminal com o tablet
ligado por USB. Esse também é o jeito mais fácil de adaptá-lo ao **seu** tablet: o Claude lê esta
documentação e o código, roda o `adb` e o build, lê os erros e ajusta o código para o tamanho da sua
tela ou a sua versão do Android, enquanto você decide cada passo.

Sugestão: abra um terminal **na pasta do repositório** com o tablet conectado, inicie o
[Claude Code](https://code.claude.com/docs/en/overview) (`claude`) e peça uma coisa de cada vez. O
repositório tem um [`CLAUDE.md`](CLAUDE.md) com os comandos e as regras do projeto, que o Claude Code
lê sozinho:

```text
1. "Leia o README.md e a pasta docs/. Meu tablet é <modelo, versão do Android>. Ele é compatível?
    O que pode dar errado? Não mude nada ainda."
2. "Confira meu computador: JDK, Python, adb e os três arquivos em ~/tools. Diga o que falta
    e como instalar."
3. "Rode os testes e gere o APK. Se algo falhar, explique o porquê antes de corrigir."
4. "Instale no tablet (o adb devices mostra ele) e me diga como deixar como tela inicial."
5. "Me ajude a colocar o nome da minha filha numa camada privada (docs/customization.md), fora do git."
6. "A tela ficou estranha no meu tablet de 10 polegadas: tire um print pelo adb e proponha uma correção."
```

Bons hábitos (com qualquer assistente):

- **Peça um plano primeiro** e aprove cada passo. Leia os comandos que mexem no aparelho antes de rodarem.
- **Faça backup** da pasta `keystore/` e do que for importante no tablet antes de mudanças grandes.
- **Nunca compartilhe** o PIN, as senhas da chave de assinatura ou chaves de API numa conversa.
- Deixe o que tiver o nome, fotos ou a voz da criança **fora do git** (a camada `private/` é ignorada
  de propósito) e nunca publique imagens que mostrem uma criança.
- Cuidado redobrado com qualquer coisa que precise de root, modo de recuperação ou gravação de ROM:
  peça os riscos e um jeito de voltar *antes* de fazer.

## Personalizando para a sua família

A versão pública é neutra (sem nome de criança, "Área dos pais", palavras universais como MAMÃE e
PAPAI). Uma camada privada acrescenta o nome da criança, palavras próprias para o jogo de Letras,
falas gravadas por vocês e um nome para a Área dos pais. Ela é juntada na hora do build e nunca
precisa ser publicada: [personalização](docs/customization.md). `ANINHA_PUBLIC=1` gera o app sem ela.

## Atualizar, fazer backup e remover

- **Atualizar:** baixe o código novo, gere de novo com a **mesma** `keystore/` e rode
  `adb install -r build/AninhaOS.apk`. Progresso, PIN e configurações continuam.
- **Backup:** a pasta `keystore/` (chave de assinatura) e, se usar, a `private/`.
- **Remover:** Configurações do Android → Aplicativos → Aninha OS → *Limpar padrões* (para escolher outra
  tela inicial), ou `adb uninstall br.aninhaos.app` (apaga os dados do app).

## Privacidade e segurança

- Sem permissão de `INTERNET`: o app não consegue mandar nada para lugar nenhum.
- As estatísticas de uso (minutos de tela por dia) ficam no aparelho e são apagadas depois de 8 semanas.
- A "porta de administração" pelo adb só responde ao shell do adb (depuração USB com confirmação RSA) ou ao root.
- A câmera não aparece na tela inicial; se você ativar, as fotos ficam no armazenamento privado do app.
- O app não tem função de gravar a tela nem de tirar print. Os vídeos de demonstração deste repositório
  nunca mostram uma criança.
- Veja o [SECURITY.md](SECURITY.md) para relatar um problema.

### Permissões e por quê

| Permissão | Por quê |
|---|---|
| `CAMERA`, `WRITE_EXTERNAL_STORAGE` (≤ API 18) | Câmera opcional, fora da tela inicial; as fotos ficam na pasta do próprio app. |
| `READ_EXTERNAL_STORAGE` | Desenhos e fotos da pasta `Aninha` do cartão SD. |
| `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE` | Botão de Wi-Fi na Área dos pais (desliga sozinho depois de 30 min). |
| `DISABLE_KEYGUARD`, `RECEIVE_BOOT_COMPLETED` | Tela de bloqueio infantil e abrir depois de reiniciar (só sem senha do Android). |
| `SYSTEM_ALERT_WINDOW` | O balão "faltam poucos minutinhos" por cima dos jogos instalados. |
| `WRITE_SETTINGS` | Brilho da tela na Área dos pais. |
| `WAKE_LOCK` | A música da Hora de dormir continua com a tela apagada (só o processador). |
| `GET_TASKS`, `REORDER_TASKS` | Resumo semanal (qual tela está na frente) e trazer a criança de volta da lista de apps recentes. |
| `KILL_BACKGROUND_PROCESSES` | Fechar jogos esquecidos em segundo plano (nunca o que está em uso). |

Sem `INTERNET`, sem contas, sem análise de uso externa, sem gravação de tela nem prints.

## Documentação

A documentação detalhada está em inglês:

- [Arquitetura](docs/architecture.md) · [Desenvolvimento](docs/development.md) (build, áudio, testes)
- [Instalação](docs/installation.md) · [Compatibilidade](docs/compatibility.md) · [Problemas comuns](docs/troubleshooting.md)
- [Controles dos pais e seus limites](docs/parental-controls.md) · [Vídeos no cartão SD](docs/sd-media.md)
- [Personalização](docs/customization.md) · [Animação de boot](docs/boot-animation.md)
- [Notas de alfabetização](docs/early-literacy.md) · [Créditos dos sons](docs/sound-credits.pt-BR.md) (em português)
- [Como contribuir](CONTRIBUTING.md) · [Histórico de versões](CHANGELOG.md)

## Licença e créditos

- **Código:** [Apache-2.0](LICENSE).
- **Efeitos sonoros:** CC0 (Freesound, BigSoundBank), lista em [créditos dos sons](docs/sound-credits.pt-BR.md).
- **Músicas e instrumentos:** sintetizados pelos próprios scripts do projeto (melodias em domínio
  público ou composições originais), mesma licença do código.
- **Vozes: geradas no [ElevenLabs](https://elevenlabs.io)** (plano gratuito: uso não comercial, com
  atribuição; as falas **não** estão sob a Apache-2.0). Para uso comercial, troque as falas, por
  exemplo com `scripts/make_letter_voices.py` (vozes Kokoro, offline) ou gravações próprias. Veja o [NOTICE](NOTICE).
- Criado por [Mateus Leal](https://github.com/Mateus-L), com a ajuda do [Claude](https://claude.ai), da Anthropic.
