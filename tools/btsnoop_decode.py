#!/usr/bin/env python3
"""
btsnoop_decode.py - decodifica trafego ATT/GATT de um btsnoop_hci.log do Android
e destaca quadros do protocolo WO-SMART (0xAB ...).

Uso:
  python3 btsnoop_decode.py btsnoop_hci.log                 # tudo
  python3 btsnoop_decode.py btsnoop_hci.log --only-data     # so write/notify/read
  python3 btsnoop_decode.py btsnoop_hci.log --csv saida.csv

Sem dependencias externas.
"""
import argparse
import csv
import struct
import sys

ATT_NAMES = {
    0x01: "ERROR", 0x02: "MTU_REQ", 0x03: "MTU_RSP", 0x08: "READ_BY_TYPE_REQ",
    0x09: "READ_BY_TYPE_RSP", 0x0A: "READ_REQ", 0x0B: "READ_RSP", 0x12: "WRITE_REQ",
    0x13: "WRITE_RSP", 0x52: "WRITE_CMD", 0x1B: "NOTIFY", 0x1D: "INDICATE", 0x1E: "CONFIRM",
}
DATA_OPS = {0x0A, 0x0B, 0x12, 0x52, 0x1B, 0x1D}


def crc16_arc(data: bytes) -> int:
    crc = 0
    for b in data:
        crc ^= b
        for _ in range(8):
            crc = (crc >> 1) ^ 0xA001 if crc & 1 else crc >> 1
    return crc & 0xFFFF


def uuid_str(raw: bytes) -> str:
    if len(raw) == 2:
        return f"0x{int.from_bytes(raw, 'little'):04X}"
    h = raw[::-1].hex()
    return f"{h[0:8]}-{h[8:12]}-{h[12:16]}-{h[16:20]}-{h[20:32]}"


BC_NAMES = {
    0x3C: "modelo", 0x3E: "firmware", 0x43: "ajustar-hora", 0x48: "status (bateria%, ?, ...)",
    0x4A: "historico?(96B)", 0x4E: "info-dispositivo", 0x4F: "?", 0x50: "?",
    0x51: "atividade-ao-vivo (passos,...)", 0x52: "config 112B (enviada a cada sync)", 0x53: "config?",
    0x54: "config janela horaria (h,m)", 0x5C: "consulta?", 0x5D: "consulta?", 0x5E: "consulta?",
    0x5F: "historico 48B", 0x60: "historico 48B", 0x66: "resumo-dia (132B)", 0x69: "resumo-dia (20B)",
    0x6B: "historico 96B", 0x7A: "bt-classico", 0x7D: "config?", 0x7E: "fluxo-sensor 25B (~25 Hz)",
    0xC8: "arquivo-inicio", 0xC9: "arquivo-dados", 0xCA: "arquivo-fim",
    0xDA: "sincronizando? (01 inicio / 00 fim)",
}
BC_TYPES = {1: "consulta", 2: "escrita", 3: "resposta"}


def decode_bc(data: bytes) -> str:
    """Quadro do Watch Ultra: BC | cmd | tipo | len | payload | soma8(payload)."""
    if len(data) < 5 or data[0] != 0xBC:
        return ""
    cmd, typ, ln = data[1], data[2], data[3]
    if len(data) < 5 + ln:
        return f"BC cmd={cmd:#04x} FRAGMENTADO ({len(data)}/{5 + ln} bytes)"
    payload = data[4:4 + ln]
    ok = "OK" if (sum(payload) & 0xFF) == data[4 + ln] else "RUIM"
    name = BC_NAMES.get(cmd, "")
    shown = payload[:32].hex() + ("..." if ln > 32 else "")
    if cmd in (0x51, 0x69, 0x66) and typ == 3 and ln >= 16:
        ints = [int.from_bytes(payload[i:i + 4], "little") for i in range(0, min(ln, 20), 4)]
        shown += f"  u32={ints}"
    return (f"BC cmd={cmd:#04x}{'(' + name + ')' if name else ''} "
            f"{BC_TYPES.get(typ, typ)} len={ln} soma={ok} payload={shown}")


def decode_wosmart(data: bytes) -> str:
    if len(data) < 8 or data[0] != 0xAB:
        return ""
    flags = data[1]
    blen = int.from_bytes(data[2:4], "big")
    crc = int.from_bytes(data[4:6], "big")
    seq = int.from_bytes(data[6:8], "big")
    body = data[8:8 + blen]
    ok = "OK" if (len(body) == blen and crc16_arc(body) == crc) else "RUIM/FRAGMENTADO"
    if flags == 0x10 and blen == 0:
        return f"WOSMART ACK seq={seq} crc={ok}"
    s = f"WOSMART flags={flags:#04x} seq={seq} crc={ok}"
    if len(body) >= 5:
        plen = int.from_bytes(body[3:5], "big")
        s += f" group={body[0]:#04x} key={body[2]:#04x} payload[{plen}]={body[5:5 + plen].hex()}"
    return s


def read_records(path):
    with open(path, "rb") as f:
        hdr = f.read(16)
        if hdr[:8] != b"btsnoop\x00":
            sys.exit("Arquivo nao parece ser btsnoop.")
        _ver, dlt = struct.unpack(">II", hdr[8:16])
        if dlt not in (1001, 1002):
            print(f"Aviso: datalink {dlt} inesperado (esperado 1002/H4).", file=sys.stderr)
        n = 0
        while True:
            rh = f.read(24)
            if len(rh) < 24:
                break
            orig, incl, flags, _drops, ts = struct.unpack(">IIIIq", rh)
            data = f.read(incl)
            n += 1
            yield n, ts, flags, dlt, data


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("log")
    ap.add_argument("--only-data", action="store_true")
    ap.add_argument("--csv")
    a = ap.parse_args()

    handle_uuid = {}
    rows = []
    base_ts = None
    for n, ts, flags, dlt, data in read_records(a.log):
        if dlt == 1002:
            if not data or data[0] != 0x02:  # so ACL
                continue
            data = data[1:]
        if len(data) < 4:
            continue
        acl_h, acl_len = struct.unpack("<HH", data[:4])
        conn = acl_h & 0x0FFF
        l2 = data[4:4 + acl_len]
        if len(l2) < 4:
            continue
        l2len, cid = struct.unpack("<HH", l2[:4])
        if cid != 0x0004:
            continue
        att = l2[4:4 + l2len]
        if not att:
            continue
        op = att[0]
        direction = "RX<-watch" if flags & 1 else "TX->watch"
        if base_ts is None:
            base_ts = ts
        t = (ts - base_ts) / 1e6

        # aprende handle -> UUID a partir da descoberta de caracteristicas
        if op == 0x09 and len(att) > 2 and direction == "RX<-watch":
            esz = att[1]
            for i in range(2, len(att) - esz + 1, esz):
                e = att[i:i + esz]
                if esz == 7:
                    vh, u = int.from_bytes(e[3:5], "little"), e[5:7]
                elif esz == 21:
                    vh, u = int.from_bytes(e[3:5], "little"), e[5:21]
                else:
                    continue
                handle_uuid[vh] = uuid_str(u)

        if a.only_data and op not in DATA_OPS:
            continue
        handle = int.from_bytes(att[1:3], "little") if op in (0x0A, 0x12, 0x52, 0x1B, 0x1D) and len(att) >= 3 else None
        value = att[3:] if op in (0x12, 0x52, 0x1B, 0x1D) else (att[1:] if op == 0x0B else b"")
        u = handle_uuid.get(handle, "") if handle is not None else ""
        note = (decode_bc(value) or decode_wosmart(value)) if value else ""
        rows.append([n, f"{t:.3f}", direction, ATT_NAMES.get(op, f"op{op:#04x}"),
                     f"{handle:#06x}" if handle is not None else "", u, value.hex(), note])
        line = f"{n:6d} {t:9.3f}s {direction} {ATT_NAMES.get(op, hex(op)):<9}"
        if handle is not None:
            line += f" h={handle:#06x} {u}"
        if value:
            line += f"\n         {value.hex()}"
        if note:
            line += f"\n         {note}"
        print(line)

    if a.csv:
        with open(a.csv, "w", newline="") as f:
            w = csv.writer(f)
            w.writerow(["n", "t_s", "dir", "op", "handle", "uuid", "hex", "decoded"])
            w.writerows(rows)
        print(f"\nCSV salvo em {a.csv}")
    if not handle_uuid:
        print("\nNota: nenhuma descoberta GATT no log (conexao ja estava em cache). "
              "Mapeie os handles com o nRF Connect, ou limpe o cache Bluetooth e refaca a captura.",
              file=sys.stderr)


if __name__ == "__main__":
    main()
