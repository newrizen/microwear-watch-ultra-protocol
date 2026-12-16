#!/usr/bin/env python3
"""
recuperar_log_texto.py - reconstroi um btsnoop_hci.log a partir de uma copia em TEXTO
em que os bytes viraram sequencias "\\XX" (o que acontece ao colar/enviar o log como texto).

Uso:  python3 recuperar_log_texto.py colado.txt saida.log
Depois:  python3 btsnoop_decode.py saida.log --only-data --csv captura.csv

Recupera os registros validos e descarta os trechos corrompidos (informa quantos).
"""
import re
import struct
import sys


def main(src, dst):
    t = open(src, "r", encoding="utf-8", errors="surrogateescape").read().replace("\n", "")
    out = bytearray()
    pos = 0
    for m in re.finditer(r"\\([0-9A-Fa-f]{2})", t):
        out += t[pos:m.start()].encode("utf-8", "surrogateescape")
        out.append(int(m.group(1), 16))
        pos = m.end()
    out += t[pos:].encode("utf-8", "surrogateescape")
    d = bytes(out)
    if d[:8] != b"btsnoop\x00":
        sys.exit("Nao parece um log btsnoop em texto escapado.")

    def plausible(off, prev_ts):
        if off + 24 > len(d):
            return None
        o, i, f, dr, ts = struct.unpack(">IIIIq", d[off:off + 24])
        if not (0 < i <= 1100 and o >= i and f <= 15 and dr < 1000):
            return None
        if prev_ts and not (prev_ts - 10**8 < ts < prev_ts + 10**11):
            return None
        if off + 24 + i > len(d) or d[off + 24] not in (1, 2, 3, 4, 5):
            return None
        return i, ts

    recs, off, prev, skipped = [], 16, None, 0
    while off < len(d):
        r = plausible(off, prev)
        if r:
            nxt = off + 24 + r[0]
            if nxt >= len(d) or plausible(nxt, r[1]):
                recs.append(d[off:nxt])
                prev, off = r[1], nxt
                continue
        off += 1
        skipped += 1
    open(dst, "wb").write(d[:16] + b"".join(recs))
    print(f"{len(recs)} registros recuperados, {skipped} bytes descartados -> {dst}")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
