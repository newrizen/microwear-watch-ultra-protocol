# Protocolo do Watch Ultra (NJ-R5K-1.0.2) — deduzido de capturas HCI do MActivePro

Baseado em **duas capturas** (A: ~19 min, 14.678 pacotes; B: ~11 min, 98.340 pacotes, dos quais 5.612 de dados GATT). Ambas chegaram como texto escapado (`\XX`) e foram reconstruídas com `tools/recuperar_log_texto.py`, com pequenas perdas (7 KB e 11 KB). Legenda: **[confirmado]** conferido em dados reais; **[provável]** consistente mas não validado contra a tela; **[?]** hipótese ou desconhecido.

## Conclusão principal
O relógio **não** usa o formato `AB…` do Prixton/WO-SMART. Só compartilha os UUIDs. O protocolo real é outro, mais simples.

## Canais
| Função | UUID |
|---|---|
| Comandos (app → relógio, WriteNoResponse) | `0000ff02-…` no serviço `000001ff-3c17-d293-8e48-14fe2e4da212` |
| Respostas/notificações (relógio → app) | `0000ff03-…` (ativar CCCD com `01 00` antes) |
| Canal de transferência grande (não visto nas capturas) | serviço `00006287-…`, chars `6387` e `6487` |

Nas duas capturas só houve tráfego em FF02 e FF03.

## Quadro
```
0xBC | cmd | tipo | len | payload[len] | checksum
tipo:     1 = consulta   2 = escrita/configuração   3 = resposta/notificação
checksum: soma dos bytes do payload, mod 256   [confirmado: 100% dos quadros nas duas capturas]
```
Um quadro por escrita; respostas grandes (até 132 bytes de payload) chegam em uma notificação ou fragmentadas. O app costuma mandar vários quadros colados em sequência.

## Comandos
### Identificação e hora
| cmd | Função | Estado |
|---|---|---|
| `0x3C` | Modelo. Resposta `"R5K"` | [confirmado] |
| `0x3E` | Firmware. Resposta `"NJ-R5K-1.0.2"` | [confirmado] |
| `0x43` | **Ajustar hora**: 4 bytes LE. O app envia a hora *local* como se fosse UTC (15:24 locais → `2026-12-15 15:24:14`) | [confirmado] |
| `0x4E` | Info do dispositivo (100 B), começa com a hora do relógio | [confirmado] |
| `0x7A` | MAC Bluetooth clássico (6 B) + `"Watch Call"` | [confirmado] |

### Bateria e status — `0x48`
O relógio envia sozinho a cada ~59 s, payload de 5 bytes: `[bateria, ?, 15, 0, 0]`.
- **byte0 = bateria %** [provável, forte]: captura A foi 79→76→77→…→80 (carregando); captura B foi 86→85 (descarregando). Falta só conferir com a tela do relógio.
- **byte1** varia: captura A entre 0 e 38 (com um 254); captura B entre 103 e 136. [?] Hipótese: frequência cardíaca atual (bpm) ou medida de movimento. Não usar ainda.
- byte2 = 15 quase sempre (14 uma vez) [?].

### Passos / atividade
Valores de 32 bits little-endian.
| cmd | Direção | Conteúdo | Estado |
|---|---|---|---|
| `0x51` | relógio → app, ao vivo (16 B) | `[passos, B, A, C]`. Chegou a cada passo dado (238→239→240→241) | **passos [confirmado]**; A/B/C [?] |
| `0x69` | resposta, consulta com arg `00` (20 B) | `[passos, A, B, C, C']` (ex.: 241, 25, 981, 84, 84) | passos [confirmado] |
| `0x66` | resposta, consulta com arg `00` (132 B) | `[passos, A, B, C, meta=10000, …]` | passos e **meta de passos 10000 (`0x2710`)** [confirmado] |

Observações sobre A/B/C (para identificar comparando com o que o MActivePro mostra):
- B cresce ~4–5 por passo (981 com 241 passos) → pode ser distância ou calorias em unidade pequena.
- A cresce ~1 a cada 10 passos (25 com 241 passos).
- C mudou de 30 para 84 **sem passos novos** entre uma consulta e outra → parece depender de tempo (minutos ativos?).
- A **ordem** de A e B é diferente entre `0x51` e `0x66/0x69`.

### Históricos (consulta devolve vetores; vieram quase zerados)
`0x4A` (96 B), `0x5F` e `0x60` (48 B, consultados com arg `00` e `07`), `0x6B` (96 B, args `00` e `07`), `0x4F`, `0x50` (1 B), `0x5C/5D/5E` (sem payload). Em todas as capturas as respostas tinham poucos bytes não nulos (ex.: `0x5F`/`0x60` com um valor ~100 no byte 14; `0x4A` com `1F 00 02 00 D2 00 17 00` a partir do byte 24). Provavelmente histórico por hora de passos, sono e batimentos, mas **sem dados reais não dá para decodificar** [?].

### Sincronização (o app repete este bloco a cada "sincronizar")
Em ~0,1 s o app envia, em sequência: `0x60` (args `00` e `07`), `0x5E`, `0x6B` (`00` e `07`), `0x5D`, `0x4F` (`03`), `0x50`, `0x4A`, `0x5F` (`00` e `07`), `0x5C`, `0x69` (consultas), `0x53` (`01 16`), `0x52` (112 B de configuração, **idêntica** a cada sync) e `0x7D` (`2C 00 00 00`). Antes de tudo manda `0xDA 01` e, ~14 s depois (ou ao terminar), `0xDA 00`: parece o aviso "sincronizando" que o relógio mostra [provável].

### Configurações
| cmd | Observado |
|---|---|
| `0x54` | 5 bytes: `01 00 00 17 3b` → `01 00 05 17 3b` → `01 00 05 16 00`. Os bytes 3–4 parecem **hora:minuto final** (23:59 → 22:00); o byte 2 mudou de 0 para 5. Parece uma janela horária ajustada por slider no app; qual recurso e o papel exato de cada byte: [?] |
| `0x52` | 112 B enviados a cada sync (parece lista de lembretes/alarmes/rotinas) [?] |
| `0x7E` | 1 byte de modo (`00`, `01`, `02`), enviado aos pares (`01`+`02`) [?] |
| `0xDA` | `01`/`00`: sincronização em andamento [provável] |
| `0x83`, `0x41`, `0x49`, `0x46`, `0x65`, `0x89`, `0x96`, `0x5A`, `0x56/57`, `0x6E`, `0x70`, `0x7B`, `0x8E`, `0x4F`, `0x79` | Vistos na inicialização/ajustes da captura A, função [?]. O `0x41` carrega um identificador de 6 bytes (não publicado aqui) e pode ser um "bind". |

### Fluxo de sensor — `0x7E`
O relógio envia **~25 pacotes por segundo** (a cada ~40 ms), cada um de 25 bytes de payload, `03 xx xx …`. Na captura B foram 5.108 pacotes, em três trechos (0–112 s, ~160–175 s, ~180–273 s). O conteúdo (inteiros de 16 bits com ruído e tendência) lembra **forma de onda do sensor óptico de batimentos (PPG)** ou acelerômetro, **mas o formato não foi decodificado** [?]. É o principal candidato para a frequência cardíaca em tempo real.

### Envio de arquivo (watchface) — `0xC8/C9/CA` (captura A)
`C8` início `[tipo=01, tamanho(3B LE), 00, nº de blocos(2B LE)]`; `C9` dados em blocos de 232 B (o primeiro contém o nome `BCSDIAL…`); `CA` fim. Não houve envio na captura B.

## O que ainda NÃO está nas capturas
- **Notificações do celular** e **"achar relógio"**: nenhum comando desse tipo foi enviado.
- **Frequência cardíaca com valor explícito**, SpO₂ e **sono**.
- Históricos com dados reais (todos quase vazios).
- Significado de A/B/C dos passos e do byte1 do `0x48`.

## Como fechar essas lacunas
1. Anotar o que o **MActivePro mostrou** na hora (passos, distância, calorias, batimentos) e comparar com os campos acima. É a forma mais barata de confirmar A/B/C e o byte1 do `0x48`.
2. Nova captura **curta e com roteiro**: (a) medir frequência cardíaca no app e anotar o valor mostrado; (b) enviar notificação de teste (WhatsApp/SMS); (c) "achar relógio"; (d) sincronizar depois de uma noite de sono. Anotar a hora de cada ação.
3. Enviar o log **compactado em .zip** (em texto ele se corrompe; ver `docs/CAPTURAS.md`).

## Ferramentas (`tools/` e `gadgetbridge/`)
| Arquivo | Uso |
|---|---|
| `tools/recuperar_log_texto.py` | Reconstrói o `btsnoop_hci.log` a partir de cópia em texto (`\XX`) |
| `tools/btsnoop_decode.py` | Lista a conversa GATT e decodifica quadros `BC` (checa o checksum, resume `0x51/0x66/0x69`) |
| `tools/ble_probe.py` | PC com Bluetooth: consulta modelo/firmware/info, escuta o `0x48`, ajusta a hora |
| `gadgetbridge/MicrowearFrame.java`, `MicrowearFrameParser.java`, `MicrowearActivity.java` | Codec, remontagem de fragmentos e leitura de passos (Java puro) |

## Plano do driver no Gadgetbridge
1. `MicrowearCoordinator` (detecta por nome `Watch Ultra`) e `MicrowearDeviceSupport`. **[escritos, não compilados]**
2. Conexão → notificações em FF03 → consultas iniciais → `0x43` hora. **[escrito]**
3. Bateria via `0x48`. **[escrito]**
4. Passos: leitura pronta (`MicrowearActivity`), falta gravar no banco e confirmar A/B/C.
5. Frequência cardíaca, sono, notificações: aguardam novas capturas.
6. Watchface por último; precisa do formato do arquivo `BCSDIAL`.

Não escreva em `6387/6487` nem tente atualizar firmware.
