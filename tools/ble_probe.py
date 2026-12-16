#!/usr/bin/env python3
"""
ble_probe.py - sonda BLE para o Watch Ultra (firmware NJ-R5K-1.0.2).

Requisitos:  pip install bleak      (rodar num PC com Bluetooth, NAO no celular)
Uso:
  python3 ble_probe.py scan                 # lista dispositivos
  python3 ble_probe.py info   <MAC>         # pede modelo, firmware e info; escuta 60 s (inclui bateria 0x48)
  python3 ble_probe.py time   <MAC>         # ajusta a hora do relogio (comando 0x43) e le de volta

Antes: feche o MActivePro (forcar parada) e desconecte o relogio do celular.

Protocolo (deduzido da captura HCI do MActivePro):
  0xBC | cmd | tipo | len | payload | soma8(payload)
  tipo 1 = consulta, 2 = escrita, 3 = resposta/notificacao (FF03)

SEGURANCA: este script so escreve em FF02 e so envia as consultas de leitura
e o ajuste de hora vistos na captura. Nunca toca em 6387/6487/FFD*/FFF* (arquivos/OTA).
"""
import asyncio
import sys
import time

from bleak import BleakClient, BleakScanner

CH_WRITE = "0000ff02-0000-1000-8000-00805f9b34fb"
CH_NOTIFY = "0000ff03-0000-1000-8000-00805f9b34fb"
CH_BATT = "00002a19-0000-1000-8000-00805f9b34fb"

NAMES = {0x3C: "modelo", 0x3E: "firmware", 0x43: "hora", 0x48: "status/bateria?", 0x4E: "info", 0x7A: "bt-classico"}


def frame(cmd: int, typ: int, payload: bytes = b"\x00") -> bytes:
    return bytes([0xBC, cmd, typ, len(payload)]) + payload + bytes([sum(payload) & 0xFF])


def parse(data: bytes):
    if len(data) < 5 or data[0] != 0xBC or len(data) < 5 + data[3]:
        return None
    p = data[4:4 + data[3]]
    return data[1], data[2], p, (sum(p) & 0xFF) == data[4 + data[3]]


def on_notify(_, data: bytearray):
    d = bytes(data)
    r = parse(d)
    if not r:
        print(f"[FF03] {d.hex()}")
        return
    cmd, typ, p, ok = r
    extra = ""
    if cmd in (0x3C, 0x3E):
        extra = f' = "{p.decode("ascii", "replace")}"'
    elif cmd == 0x48 and p:
        extra = f"  (byte0={p[0]} -> bateria {p[0]}%?)"
    elif cmd == 0x4E and len(p) >= 4:
        extra = f"  (hora do relogio: {time.strftime('%Y-%m-%d %H:%M:%S', time.gmtime(int.from_bytes(p[:4], 'little')))} UTC)"
    print(f"[FF03] cmd=0x{cmd:02x} {NAMES.get(cmd, '?')} tipo={typ} soma={'OK' if ok else 'RUIM'} {p.hex()}{extra}")


async def write(client: BleakClient, data: bytes):
    print(f"-> FF02 {data.hex()}")
    await client.write_gatt_char(CH_WRITE, data, response=False)
    await asyncio.sleep(0.15)


async def open_client(mac: str) -> BleakClient:
    client = BleakClient(mac)
    await client.connect()
    await client.start_notify(CH_NOTIFY, on_notify)
    try:
        print(f"[Battery Service 0x2A19] {(await client.read_gatt_char(CH_BATT))[0]}%")
    except Exception as e:  # noqa: BLE001
        print("0x2A19 indisponivel:", e)
    return client


async def scan():
    for d in await BleakScanner.discover(timeout=8.0):
        print(d.address, d.name)


async def info(mac: str):
    c = await open_client(mac)
    try:
        for cmd in (0x3E, 0x3C, 0x4E, 0x79, 0x66):  # consultas vistas na inicializacao do app
            await write(c, frame(cmd, 1))
        print("Escutando 60 s (o 0x48 chega a cada ~60 s)...")
        await asyncio.sleep(60)
    finally:
        await c.disconnect()


async def set_time(mac: str):
    c = await open_client(mac)
    try:
        # Na captura, o app enviou a HORA LOCAL (relogio de parede) como se fosse UTC:
        # 15:24 locais -> 0x6b215b9e = 2026-12-15 15:24:14 "UTC". Replicamos isso.
        now = int(time.time()) + time.localtime().tm_gmtoff
        await write(c, frame(0x43, 2, now.to_bytes(4, "little")))
        await write(c, frame(0x4E, 1))
        await asyncio.sleep(3)
    finally:
        await c.disconnect()


def main():
    if len(sys.argv) < 2 or sys.argv[1] not in ("scan", "info", "time"):
        print(__doc__)
        sys.exit(1)
    if sys.argv[1] == "scan":
        asyncio.run(scan())
    elif len(sys.argv) < 3:
        print("Informe o MAC/UUID do relogio.")
        sys.exit(1)
    else:
        asyncio.run({"info": info, "time": set_time}[sys.argv[1]](sys.argv[2]))


if __name__ == "__main__":
    main()
