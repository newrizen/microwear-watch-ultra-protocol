# Microwear Watch Ultra — BLE protocol & driver to Gadgetbridge

<p align="center">
  <img src="images/Microwear_watch_9_ultra.jpg" alt="MicroWear Watch 9 Ultra" width="300">
</p>

[English](#english) · [Português](#português)

## English

> Status: Early development. The protocol has been reverse-engineered
> and an initial driver has been integrated into Gadgetbridge.
> Physical-device testing has confirmed device identification
> ("Watch Ultra"), device card creation and battery level reporting.
> Additional features are still under investigation.
>
> Independent project, not affiliated with the manufacturer.

### What is this
Reverse-engineered documentation of the BLE protocol of the smartwatch sold as **Watch Ultra / Microwear 9 Ultra** (firmware `NJ-R5K-1.0.2`, advertises service `FEE7`), plus a basic driver for [Gadgetbridge](https://gadgetbridge.org) so the watch can be used without the proprietary app (MActivePro).

### Status
- Frame format `0xBC | cmd | type | len | payload | sum8(payload)`: derived from two HCI captures; every captured frame matches the checksum.
- Confirmed: model/firmware queries. Derived: time sync (local wall-clock time sent as if it were UTC). Near-confirmed: battery (`0x48`, byte 0; 86→85 discharging, 79→80 charging). Step count is confirmed (`0x51`, `0x69`, `0x66`; goal 10000); distance/calories fields not yet identified.
- Heart rate: a raw sensor stream (`0x7E`, ~25 Hz) exists but is not decoded. Unknown: sleep, notifications, find-my-watch (not in the captures). Watchface upload is partially mapped (`0xC8/C9/CA`).
- The Android driver classes have **not been compiled** against current Gadgetbridge; spots that may differ are marked `VERIFICAR`.

### Test environment

| Component | Version / Details |
|---|---|
| Device | MicroWear Watch Ultra |
| Bluetooth name | Watch Ultra |
| Firmware | NJ-R5K-1.0.2 |
| Companion app | MActivePro |
| Integration | Gadgetbridge |
| Physical testing | Confirmed |

### Layout
`docs/` protocol notes and install guide · `gadgetbridge/` driver sources · `tools/` capture/analysis scripts (Python) · `tests/` pure-Java unit tests.

### Modified Gadgetbridge
- Device: MicroWear Watch Ultra.
- Status: Successfully compiled and tested with the physical device.
- Confirmed: Device recognition, device card creation and battery reporting.
- Download: Modified Gadgetbridge APK.

<p align="center">
  <img src="images/Screenshot_Modified_Gadgetbridge.jpg" alt="Modified Gadgetbridge" width="200">
</p>

### Contributing
Compile/test the driver, share captures (with personal data removed), or test other models. See `docs/PROTOCOLO.md` (Portuguese) for the command table.

Independent project, not affiliated with the manufacturer.

## Português

> **Estado: Desenvolvimento inicial**. O protocolo foi submetido
> a engenharia reversa e um driver inicial foi integrado ao
> Gadgetbridge. Os testes em dispositivo físico confirmaram
> a identificação do relógio ("Watch Ultra"), a criação do
> cartão do dispositivo e a leitura do nível da bateria.
> Outras funcionalidades ainda estão em investigação.
>
> Projeto independente, sem vínculo com o fabricante.

### O que é
Documentação do protocolo Bluetooth Low Energy do smartwatch vendido como **Watch Ultra / Microwear 9 Ultra** (firmware `NJ-R5K-1.0.2`, anuncia o serviço `FEE7`) e um driver básico para o [Gadgetbridge](https://gadgetbridge.org), para usar o relógio sem o app proprietário.

### Estado (2 capturas analisadas)
| Recurso | Estado |
|---|---|
| Formato dos quadros (`0xBC`, checksum soma8) | Confirmado em 100% dos quadros |
| Firmware e modelo | Confirmado |
| Ajuste de hora | Confirmado (hora local enviada como "UTC") |
| Bateria | Quase confirmado (`0x48`, byte 0; consistente em 2 capturas) — falta conferir com a tela |
| Passos | Contagem confirmada (`0x51` ao vivo, `0x69`/`0x66` na sincronização, meta 10000); distância/calorias ainda não identificadas |
| Frequência cardíaca | Provável fluxo bruto de sensor (`0x7E`, ~25 Hz), **não decodificado** |
| Sono, históricos | Desconhecido (respostas vieram quase vazias) |
| Notificações, "achar relógio" | Desconhecido (não estavam nas capturas) |
| Envio de watchface | Parcialmente mapeado (`0xC8/C9/CA`) |

### Conteúdo
- `docs/PROTOCOLO.md` — o protocolo, comandos identificados e o que falta descobrir
- `docs/INSTALAR.md` — como colocar o driver num clone do Gadgetbridge
- `docs/CAPTURAS.md` — como capturar e compartilhar logs sem corromper nem expor dados
- `gadgetbridge/` — driver básico (hora, firmware, bateria; passos só no log)
- `tools/` — captura e análise: `ble_probe.py`, `btsnoop_decode.py`, `recuperar_log_texto.py`
- `tests/` — testes unitários do protocolo (Java puro), usando quadros reais

### Como ajudar
1. **Compilar e testar o driver** num Gadgetbridge atual e reportar erros (veja `docs/INSTALAR.md`).
2. **Enviar capturas** do app original com frequência cardíaca (anotando o valor mostrado), notificações e "achar relógio" (ative o registro HCI do Bluetooth em Opções do desenvolvedor).
3. **Testar outros modelos** com o mesmo firmware ou nome Bluetooth.

> **Privacidade:** logs de captura contêm dados de saúde, notificações e identificadores do dispositivo. Revise e remova dados pessoais antes de publicar. Não envie o log bruto em issues públicas sem conferir.

> **Segurança:** não escreva nas características `6387/6487` nem tente atualizar firmware durante a investigação.

## Licença / License
AGPL-3.0, compatível com o Gadgetbridge. Adicione o arquivo `LICENSE` pelo GitHub (veja `COMO_PUBLICAR.md`). / AGPL-3.0, compatible with Gadgetbridge; add the `LICENSE` file through GitHub.
