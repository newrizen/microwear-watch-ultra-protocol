# Microwear Watch Ultra — protocolo BLE e driver para Gadgetbridge

> **Experimental.** Engenharia reversa feita a partir de uma única captura HCI do app MActivePro. O driver **ainda não foi compilado nem testado no relógio**. Projeto independente, sem vínculo com o fabricante.

[Português](#português) · [English](#english)

## Português

### O que é
Documentação do protocolo Bluetooth Low Energy do smartwatch vendido como **Watch Ultra / Microwear 9 Ultra** (firmware `NJ-R5K-1.0.2`, anuncia o serviço `FEE7`) e um driver básico para o [Gadgetbridge](https://gadgetbridge.org), para usar o relógio sem o app proprietário.

### Estado
| Recurso | Estado |
|---|---|
| Formato dos quadros (`0xBC`, checksum soma8) | Deduzido, 3816/3816 quadros conferem |
| Firmware e modelo | Confirmado |
| Ajuste de hora | Deduzido (hora local enviada como "UTC") |
| Bateria | **Provável** (comando `0x48`, byte 0) — falta confirmar |
| Passos, frequência cardíaca, sono | Desconhecido (a captura não tinha dados) |
| Notificações, "achar relógio" | Desconhecido (não estavam na captura) |
| Envio de watchface | Parcialmente mapeado (`0xC8/C9/CA`) |

### Conteúdo
- `docs/PROTOCOLO.md` — o protocolo, comandos identificados e o que falta descobrir
- `docs/INSTALAR.md` — como colocar o driver num clone do Gadgetbridge
- `gadgetbridge/` — driver básico (hora, firmware, bateria)
- `tools/` — captura e análise: `ble_probe.py`, `btsnoop_decode.py`, `recuperar_log_texto.py`
- `tests/` — testes unitários do protocolo (Java puro), usando quadros reais

### Como ajudar
1. **Compilar e testar o driver** num Gadgetbridge atual e reportar erros (veja `docs/INSTALAR.md`).
2. **Enviar capturas** do app original com passos, frequência cardíaca, notificações e "achar relógio" (ative o registro HCI do Bluetooth em Opções do desenvolvedor).
3. **Testar outros modelos** com o mesmo firmware ou nome Bluetooth.

> **Privacidade:** logs de captura contêm dados de saúde, notificações e identificadores do dispositivo. Revise e remova dados pessoais antes de publicar. Não envie o log bruto em issues públicas sem conferir.

> **Segurança:** não escreva nas características `6387/6487` nem tente atualizar firmware durante a investigação.

## English

### What is this
Reverse-engineered documentation of the BLE protocol of the smartwatch sold as **Watch Ultra / Microwear 9 Ultra** (firmware `NJ-R5K-1.0.2`, advertises service `FEE7`), plus a basic driver for [Gadgetbridge](https://gadgetbridge.org) so the watch can be used without the proprietary app (MActivePro).

### Status
- Frame format `0xBC | cmd | type | len | payload | sum8(payload)`: derived from one HCI capture; all 3816 captured frames match the checksum.
- Confirmed: model/firmware queries. Derived: time sync (local wall-clock time sent as if it were UTC). **Probable**: battery (`0x48`, byte 0).
- Unknown: steps, heart rate, sleep, notifications, find-my-watch (not present in the capture). Watchface upload is partially mapped (`0xC8/C9/CA`).
- The Android driver classes have **not been compiled** against current Gadgetbridge; spots that may differ are marked `VERIFICAR`.

### Layout
`docs/` protocol notes and install guide · `gadgetbridge/` driver sources · `tools/` capture/analysis scripts (Python) · `tests/` pure-Java unit tests.

### Contributing
Compile/test the driver, share captures (with personal data removed), or test other models. See `docs/PROTOCOLO.md` (Portuguese) for the command table.

Independent project, not affiliated with the manufacturer.

## Licença / License
AGPL-3.0, compatível com o Gadgetbridge. Adicione o arquivo `LICENSE` pelo GitHub (veja `COMO_PUBLICAR.md`). / AGPL-3.0, compatible with Gadgetbridge; add the `LICENSE` file through GitHub.
