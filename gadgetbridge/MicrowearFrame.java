package nodomain.freeyourgadget.gadgetbridge.devices.microwear;

import java.util.Arrays;

/**
 * Quadro do protocolo do Watch Ultra (firmware NJ-R5K-1.0.2), servico 000001ff-...,
 * escrita em FF02 e notificacoes em FF03. Formato deduzido de uma captura HCI do MActivePro:
 *
 *   0xBC | cmd | type | len | payload[len] | checksum
 *
 *   type: 1 = consulta (app -> relogio), 2 = escrita/configuracao (app -> relogio),
 *         3 = resposta ou notificacao (relogio -> app)
 *   checksum = soma dos bytes do payload (mod 256)   [confere em 3816/3816 quadros capturados]
 *
 * Classe Java pura (sem Android) para poder ser testada isoladamente.
 */
public final class MicrowearFrame {
    public static final int MAGIC = 0xBC;

    public static final int TYPE_QUERY = 1;
    public static final int TYPE_SET = 2;
    public static final int TYPE_RESPONSE = 3;

    // Comandos observados (significado marcado "provavel" ainda nao foi validado)
    public static final int CMD_DEVICE_MODEL = 0x3C;      // resp: "R5K"
    public static final int CMD_FIRMWARE = 0x3E;          // resp: "NJ-R5K-1.0.2"
    public static final int CMD_SET_TIME = 0x43;          // set: unix time, 4 bytes little-endian
    public static final int CMD_STATUS = 0x48;            // notificacao a cada ~59 s; byte0 = bateria % (consistente em 2 capturas)
    public static final int CMD_DEVICE_INFO = 0x4E;       // resp 100 bytes; inicia com hora do relogio (LE)
    public static final int CMD_ACTIVITY_LIVE = 0x51;     // relogio -> app, ao vivo: passos etc. (16 B)
    public static final int CMD_DAY_SUMMARY_LONG = 0x66;  // resp 132 B: passos, ..., meta de passos
    public static final int CMD_DAY_SUMMARY_SHORT = 0x69; // resp 20 B: passos, ...
    public static final int CMD_SYNC_FLAG = 0xDA;         // app -> relogio: 01 ao iniciar sync, 00 ao terminar (provavel)
    public static final int CMD_SENSOR_STREAM = 0x7E;     // relogio -> app: ~25 pacotes/s de 25 B (formato desconhecido)
    public static final int CMD_BT_CLASSIC_INFO = 0x7A;   // resp: MAC BT classico (6) + "Watch Call"
    public static final int CMD_FILE_START = 0xC8;        // transferencia de arquivo (watchface)
    public static final int CMD_FILE_DATA = 0xC9;
    public static final int CMD_FILE_END = 0xCA;

    public final int cmd;
    public final int type;
    public final byte[] payload;

    public MicrowearFrame(int cmd, int type, byte[] payload) {
        this.cmd = cmd & 0xFF;
        this.type = type & 0xFF;
        this.payload = payload == null ? new byte[0] : payload;
    }

    public static int checksum(byte[] payload) {
        int s = 0;
        for (byte b : payload) s += b & 0xFF;
        return s & 0xFF;
    }

    public byte[] encode() {
        if (payload.length > 0xFF) throw new IllegalArgumentException("payload > 255 bytes");
        byte[] out = new byte[5 + payload.length];
        out[0] = (byte) MAGIC;
        out[1] = (byte) cmd;
        out[2] = (byte) type;
        out[3] = (byte) payload.length;
        System.arraycopy(payload, 0, out, 4, payload.length);
        out[out.length - 1] = (byte) checksum(payload);
        return out;
    }

    /** Tamanho total do quadro a partir dos 4 primeiros bytes (para remontar fragmentos), ou -1. */
    public static int expectedLength(byte[] buf) {
        if (buf == null || buf.length < 4 || (buf[0] & 0xFF) != MAGIC) return -1;
        return 5 + (buf[3] & 0xFF);
    }

    /** @return o quadro, ou null se invalido, incompleto ou com checksum errado. */
    public static MicrowearFrame decode(byte[] d) {
        int need = expectedLength(d);
        if (need < 0 || d.length < need) return null;
        byte[] p = Arrays.copyOfRange(d, 4, need - 1);
        if (checksum(p) != (d[need - 1] & 0xFF)) return null;
        return new MicrowearFrame(d[1], d[2], p);
    }

    /**
     * Payload do comando CMD_SET_TIME: 4 bytes little-endian. ATENCAO: na captura o MActivePro
     * enviou a hora LOCAL de parede como se fosse UTC (15:24 locais -> 2026-12-15 15:24:14 "UTC").
     * Ou seja, passe (epochSegundos + offsetDoFusoEmSegundos).
     */
    public static byte[] timePayload(long unixSeconds) {
        return new byte[]{
            (byte) unixSeconds, (byte) (unixSeconds >> 8),
            (byte) (unixSeconds >> 16), (byte) (unixSeconds >> 24)
        };
    }

    public static MicrowearFrame query(int cmd) {
        return new MicrowearFrame(cmd, TYPE_QUERY, new byte[]{0});
    }

    public static MicrowearFrame setTime(long unixSeconds) {
        return new MicrowearFrame(CMD_SET_TIME, TYPE_SET, timePayload(unixSeconds));
    }
}
