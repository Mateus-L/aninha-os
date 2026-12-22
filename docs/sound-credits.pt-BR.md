# Créditos dos sons

## Bolhas: emojis e bichinhos (v0.4.2)
Todos são **CC0** (equivalente a domínio público); o crédito não é obrigatório e fica registrado aqui por transparência. Os originais **não** ficam no repositório. Recorte, montagem e volume: `scripts/prepare_sounds.py` e `scripts/audio_to_ogg.py`.
- BigSoundBank (Joseph Sardin): `https://bigsoundbank.com/UPLOAD/ogg/<id>.ogg`
- Freesound: `https://freesound.org/s/<id>/`, prévia HQ

| Arquivo (`res/raw`) | Bolha | Original | Status |
|---|---|---|---|
| `emo_amor` | olhos de coração | BigSoundBank 0178 "Kisses #1" (3 beijinhos em sequência) | ✅ aprovado |
| `emo_boing` | piscadinha | BigSoundBank 2284 "Boing Cartoon #8" | ✅ aprovado |
| `emo_surpresa` | surpresa | BigSoundBank 3534 "Surprise Exclamation" | ✅ aprovado |
| `emo_brilho` | olhos de estrela | BigSoundBank 2087 "Chimes 'butterfly' #1" | ✅ aprovado |
| `emo_risada` | rindo | Freesound 19260 "cute giggles" (martian) | novo |
| `emo_beijo` | beijinho | Freesound 444493 "Cartoon Smooch" (Breviceps) | novo |
| `emo_festa` | festa | Freesound 323703 "funny yay" (Reitanna) | novo |
| `bicho_gato` | gato | Freesound 448084 "Cute Kitten Meow" (Breviceps) | novo |
| `bicho_cachorro` | cachorro | Freesound 427167 "Perrito Guau Tierno" (Caap) | novo |
| `bicho_cabra` | cabra | Freesound 171152 "sheep 1" (esperar), "mée" imitado por uma mulher | novo |
| `bicho_vaca` | vaca | Freesound 275154 "Moo" (Bird_man) | novo |
| `bicho_porco` | porco | Freesound 442906 "Pig Oink" (qubodup; remix do CC0 352698) | novo |
| `bicho_pato` | pato | Freesound 445960 "Cartoon - Duck Quack" (Breviceps) | novo (o pato voltou) |
| `bicho_galinha` | galinha | Freesound 607245 "Chicken" (D4XX), só os "có-có" iniciais | novo |

## Gatinha (v0.5.0)
Todos **CC0** do Freesound (`https://freesound.org/s/<id>/`, prévia HQ), recortados por `scripts/prepare_pet_sounds.py` e nivelados por `scripts/audio_to_ogg.py sons`. Os loops são emendados com crossfade (sem clique ao repetir). Escolhidos por medição (altura, limpeza, duração), **ainda sem aprovação do responsável**: se algum ficar ruim, trocar no `prepare_pet_sounds.py`.

| Arquivo (`res/raw`) | Uso | Original |
|---|---|---|
| `pet_miau1`…`pet_miau5` | miados (sorteados) | Freesound 686775 "meow-1"; 196251 "Kitten Meowing" (2 miados); 440697 "Kitten miaowing"; 385892 "cat-meow1" |
| `pet_ronrom` (loop) | carinho e sabonete | Freesound 848680 "Noisy Cat Purring Loop" |
| `pet_bocejo` | sono no cantinho do carinho | Freesound 854551 "Yawning Kitty" |
| `pet_crocante`, `pet_nham`, `pet_mastiga` | comendo | Freesound 496279 "Cat, eating granules"; 816237 "Crunch"; 816236 "Chew Sound" |
| `pet_esfrega`, `pet_plim` | sabonete fazendo espuma | Freesound 361214 "hand scrub soap squishy"; 878245 "UI Bubble Pop" |
| `pet_pop` | bolhinha solta estourando | Freesound 882269 "Cartoon Bubble Pop" |
| `pet_chuveiro` (loop) | água do chuveiro | Freesound 384411 "Shower water running" |
| `pet_sacode` | sacudida no fim do banho | Freesound 559961 "Dog Shaking Off Water" |
| `pet_pinga` | respingo (reserva) | Freesound 841834 "Small Puddle Splash" |
| `pet_bola` | quique da bola e patada | Freesound 878410 "Balloon hit" (macio) |
| `emo_brilho` | gatinha limpinha | o mesmo das bolhas (aprovado) |

## Blocos (v0.6.0)
CC0 do Freesound, recortados por `scripts/prepare_block_sounds.py`. A Hora de dormir reaproveita as notas da caixinha (baixinho) e o `pet_ronrom`.

| Arquivo | Uso | Original |
|---|---|---|
| `bloco_toc` | peça encaixando / bloco pousando | Freesound 822567 "Small Wood Piece Sound" |
| `bloco_toc2` | pegar, girar, devolver | Freesound 878238 "UI Click Wooden" |
| `bloco_cai` | derrubar a torre | Freesound 245919 "Wooden blocks falling" |
| `bloco_buzina` | carro e trem andando | Freesound 882290 "Clown Horn Honk Honk" |
| `bloco_fuu` | foguete voando | Freesound 423799 "Little Whoosh 2" |
| `bloco_sino` | barco e peixe | Freesound 536554 "Bicycle Bell C6" |

### Ferramentas (v0.6.5)

Gerados por `scripts/prepare_tool_sounds.py` (prévias HQ do Freesound, todas CC0) e nivelados por `scripts/audio_to_ogg.py sons`.

| Arquivo | Uso | Fonte (CC0) |
|---|---|---|
| `fer_botao` / `fer_botao_sol` | botões de fliperama: apertar / soltar | Freesound 869751 "Classic Arcade Button with Cherry Game Switch" |
| `fer_luz_liga` / `fer_luz_desl` | interruptor | Freesound 257958 "Light Switch ON / OFF" (FillSoko) |
| `fer_plastico1..3` | plástico-bolha (sorteia um) | Freesound 164473 "Snapcracklepop (bubble wrap)" |
| `fer_campainha` | campainha ding-dong | Freesound 442280 "DoorBell Shortened" (jwheeler91) |
| `fer_clique` | dente da catraca | Freesound 376195 "toy ratchet" (monotraum) |
| `fer_spinner` | zumbido do spinner (loop 2 s, volume/velocidade pela rotação) | Freesound 400685 "Fidget spinner1" (supersnd) |
| `fer_ziper` | zíper (loop 0,8 s, toca no ritmo do dedo) | Freesound 51176 "Zipper Unzip 3 (Slow)" (RutgerMuller) |
| `emo_boing` | mola (reaproveitado) | já listado acima |

### Pintar (v0.6.2)

| Arquivo | Uso | Fonte (CC0) |
|---|---|---|
| `pintar_rabisco` | loop de 2,75 s de lápis no papel; volume e velocidade seguem a rapidez do dedo | Freesound 455253 "PENCIL ON PAPER - 1" (SamuelGremaud), trecho 6,65–9,65 s, mono 22 kHz, passa-alta 180 Hz, emenda com crossfade de 0,25 s |

## Volume
Todos os sons do app são nivelados em **-20 LUFS** (volume percebido, ITU-R BS.1770), com pico máximo de -3 dB, por `scripts/audio_to_ogg.py`. Antes a diferença chegava a 15 dB; agora todos ficam a menos de 0,6 dB do alvo. A música ainda toca a 30% por baixo de tudo.

## Voz sintética: só nos avisos (decisão de 2026-11-27)
O responsável não gostou da voz computadorizada nas bolhas e no xilofone, e ela saiu desses lugares: o xilofone mostra os nomes das notas só escritos, e trocar de instrumento toca uma notinha de amostra. **Ela continua nos avisos do tempo de uso** (`voz_10min`, `voz_5min`, `voz_descansar`) **e no jogo Letras**. Desde a v0.9.2 todas as falas são geradas com o **ElevenLabs** (elevenlabs.io), modelo eleven_v4, vozes "Yasmin Alves" (pt-BR) e "Anna - Children's Book Narrator" (en-US), no plano gratuito: uso não comercial e atribuição obrigatória ao ElevenLabs (as falas não estão sob a Apache-2.0; ver NOTICE). Alternativa offline e livre: `scripts/make_letter_voices.py` (Kokoro-82M, Apache-2.0).
A família pode gravar a própria voz para os avisos: arquivos `.ogg` em `Android/data/br.aninhaos.app/files/sons/` com os mesmos nomes têm prioridade sobre o embutido.

## Outros sons
Música, cliques, notas e instrumentos: sintetizados no próprio projeto (`scripts/make_music.py`, `scripts/make_instruments.py`).
