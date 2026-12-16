package nodomain.freeyourgadget.gadgetbridge.devices.microwear;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Remonta quadros {@link MicrowearFrame} a partir de notificacoes BLE, que podem chegar
 * fragmentadas (quadro maior que o MTU) ou com mais de um quadro por notificacao.
 * Java puro, sem Android.
 */
public final class MicrowearFrameParser {
    private byte[] buf = new byte[0];

    /** Acrescenta bytes recebidos e devolve todos os quadros validos ja completos. */
    public List<MicrowearFrame> feed(byte[] chunk) {
        List<MicrowearFrame> out = new ArrayList<>();
        byte[] all = new byte[buf.length + chunk.length];
        System.arraycopy(buf, 0, all, 0, buf.length);
        System.arraycopy(chunk, 0, all, buf.length, chunk.length);
        int off = 0;
        while (off < all.length) {
            if ((all[off] & 0xFF) != MicrowearFrame.MAGIC) { // lixo: ressincroniza no proximo 0xBC
                off++;
                continue;
            }
            byte[] rest = Arrays.copyOfRange(all, off, all.length);
            int need = MicrowearFrame.expectedLength(rest);
            if (need < 0 || rest.length < need) break; // incompleto: espera mais bytes
            MicrowearFrame f = MicrowearFrame.decode(Arrays.copyOf(rest, need));
            if (f != null) {
                out.add(f);
                off += need;
            } else {
                off++; // checksum ruim: descarta este 0xBC e procura o proximo
            }
        }
        buf = Arrays.copyOfRange(all, off, all.length);
        if (buf.length > 1024) buf = new byte[0]; // protecao contra acumulo
        return out;
    }

    public void reset() {
        buf = new byte[0];
    }
}
