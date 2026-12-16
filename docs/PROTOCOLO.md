# Protocolo do Watch Ultra (NJ-R5K-1.0.2) — deduzido da captura HCI do MActivePro

Captura analisada: ~19 min, 14.678 pacotes recuperados (o arquivo chegou como texto escapado; ~7 KB perdidos em 22 pontos). Tudo abaixo vem dessa captura; o que é suposição está marcado **(provável)** ou **(?)**.

## Conclusão principal
O relógio **não** usa o formato `AB…` do Prixton/WO-SMART. Só compartilha os UUIDs. O protocolo real é outro, mais simples.

## Canais
| Função | UUID |
|---|---|
| Comandos (app → relógio, WriteNoResponse) | `0000ff02-…` no serviço `000001ff-3c17-d293-8e48-14fe2e4da212` |
| Respostas/notificações (relógio → app) | `0000ff03-…` (ativar CCCD com `01 00` antes) |
| Canal secundário (transferência grande, criptografado?) | serviço `00006287-…`, chars `6387` (write) e `6487` (write+notify) |

## Quadro
```
0xBC | cmd | tipo | len | payload[len] | checksum
tipo:     1 = consulta   2 = escrita/configuração   3 = resposta/notificação
checksum: soma dos bytes do payload, mod 256   (confere em 3816 de 3816 quadros)
```
Uma escrita pode carregar um quadro por vez; respostas grandes chegam em quadros de até 240 bytes (MTU negociado).

## Comandos identificados
| cmd | O que faz | Evidência |
|---|---|---|
| `0x3C` | Modelo. Resposta: `"R5K"` | texto ASCII |
| `0x3E` | Firmware. Resposta: `"NJ-R5K-1.0.2"` (depois `…1.0.9`) | texto ASCII |
| `0x43` | **Ajustar hora**: 4 bytes little-endian. O app enviou a hora *local* como se fosse UTC (15:24 locais → `2026-12-15 15:24:14`) | bateu com o relógio do celular |
| `0x4E` | Info do dispositivo (100 B). Começa com a hora do relógio (LE, mesmo formato do 0x43) | valor muda a cada consulta |
| `0x48` | Notificação periódica (~60 s). **byte0 = bateria % (provável)**: 79 → 76 → 80 ao longo da captura | variação suave; confirmar com a tela do relógio |
| `0x7A` | MAC Bluetooth clássico (6 B) + `"Watch Call"` | texto ASCII |
| `0x5F 0x60 0x6B 0x4A 0x69` | Consultas de dados de saúde/atividade (respostas de 20–96 B) | **vieram todas zeradas** (relógio sem dados nessa sessão) → passos/sono/FC **(?)** |
| `0x66` | Consulta com resposta de 132 B | ?
| `0x5A`, `0x56/0x57`, `0x6E`, `0x70`, `0x7B`, `0x7E`, `0xDA` | Configurações ajustadas no app (alarme/lembretes/etc.) | função exata **(?)** |
| `0xC8` / `0xC9` / `0xCA` | **Envio de arquivo (watchface)**: `C8` início `[tipo=01, tamanho(3B LE), 00, nº de blocos(2B LE)]`; `C9` dados em blocos de 232 B (primeiro bloco contém o nome `BCSDIAL…`); `CA` fim | 8 arquivos enviados, ~3,4 mil blocos |

Sequência de inicialização do app (na ordem): `0x83` nome de usuário ("Visitante"), `0x41`, `0x49`, `0x3E`/`0x3C`/`0x46` consultas, `0x43` hora, `0x65`, `0x89`, `0x96`, `0xDA`, depois `0x4F 0x79 0x4E 0x66 0x8E`. Não há handshake de autenticação visível no canal FF02 — o `0x41` carrega um identificador de 6 bytes (parece o endereço do relógio) e pode ser um "bind".

## O que NÃO está na captura (precisa de nova captura)
- Passos, distância, calorias (respostas vieram zeradas)
- Frequência cardíaca / SpO₂ / sono
- Notificações do celular (nenhuma enviada)
- Achar relógio, música, clima, alarme

## Próxima captura (5–10 min, mesmo método)
Com registro HCI ativo e Bluetooth religado, no MActivePro: (1) **caminhe ~100 passos ou balance o braço bastante** e sincronize; (2) **meça a frequência cardíaca** pelo app (e SpO₂ se houver); (3) mande uma **notificação de teste** (WhatsApp/SMS) pelo recurso de notificações do app; (4) use **"Achar relógio"**; (5) anote a hora de cada ação. Se o app tiver "sono", sincronize de manhã.
Para enviar sem corromper: **compacte em .zip** ou envie o relatório de erros inteiro.

## Ferramentas (pasta `tools/` e `gadgetbridge/`)
| Arquivo | Uso |
|---|---|
| `recuperar_log_texto.py` | Reconstrói o `btsnoop_hci.log` a partir de uma cópia colada como texto (`\XX`) |
| `btsnoop_decode.py` | Lista a conversa GATT e decodifica quadros `BC` (com checagem do checksum) |
| `ble_probe.py` | PC com Bluetooth: consulta modelo/firmware/info, escuta o `0x48`, ajusta a hora |
| `MicrowearFrame.java` + teste | Codec do quadro em Java puro (testes usam quadros reais da captura) |

## Plano do driver no Gadgetbridge
1. `MicrowearCoordinator` (detecta por nome `Watch Ultra` + serviço `000001ff-…`) e `MicrowearDeviceSupport`.
2. Conexão → ativar notificações em FF03 → enviar a sequência de inicialização → `0x43` hora.
3. Bateria via `0x48` (e/ou serviço padrão `0x2A19`).
4. Passos/FC/sono depois da segunda captura.
5. Watchface (`0xC8/C9/CA`) por último; precisa do formato do arquivo `BCSDIAL`.

Não escreva em `6387/6487` nem tente atualizar firmware.
