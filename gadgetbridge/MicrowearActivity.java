package nodomain.freeyourgadget.gadgetbridge.devices.microwear;

/**
 * Leitura dos pacotes de atividade do Watch Ultra (NJ-R5K-1.0.2). Java puro.
 *
 * Todos os campos sao inteiros de 32 bits little-endian.
 *  - 0x51 (relogio -> app, ao vivo, 16 B):  steps, metricB, metricA, metricC
 *  - 0x69 (resposta a consulta, 20 B):      steps, metricA, metricB, metricC, metricC2
 *  - 0x66 (resposta a consulta, 132 B):     steps, metricA, metricB, metricC, stepGoal, ...
 *
 * CONFIRMADO: "steps" (sobe de 1 em 1 a cada passo) e "stepGoal" (10000 = 0x2710).
 * A CONFIRMAR: o significado de metricA/B/C (distancia? calorias? minutos?). Observado:
 *  metricB cresce ~4-5 por passo (981 com 241 passos), metricA ~1 a cada 10 passos (25),
 *  metricC mudou de 30 para 84 sem passos novos. Compare com o que o MActivePro mostra.
 * Note a ORDEM diferente de metricA/metricB entre 0x51 e 0x66/0x69.
 */
public final class MicrowearActivity {
    public final long steps;
    public final long metricA;
    public final long metricB;
    public final long metricC;
    /** So existe em 0x66; -1 nos demais. */
    public final long stepGoal;

    private MicrowearActivity(long steps, long a, long b, long c, long goal) {
        this.steps = steps;
        this.metricA = a;
        this.metricB = b;
        this.metricC = c;
        this.stepGoal = goal;
    }

    private static long u32(byte[] p, int off) {
        return (p[off] & 0xFFL) | ((p[off + 1] & 0xFFL) << 8)
                | ((p[off + 2] & 0xFFL) << 16) | ((p[off + 3] & 0xFFL) << 24);
    }

    /** @return os dados, ou null se o quadro nao for de atividade ou for curto demais. */
    public static MicrowearActivity from(MicrowearFrame f) {
        if (f == null || f.type != MicrowearFrame.TYPE_RESPONSE) return null;
        final byte[] p = f.payload;
        switch (f.cmd) {
            case MicrowearFrame.CMD_ACTIVITY_LIVE:
                if (p.length < 16) return null;
                return new MicrowearActivity(u32(p, 0), u32(p, 8), u32(p, 4), u32(p, 12), -1);
            case MicrowearFrame.CMD_DAY_SUMMARY_SHORT:
                if (p.length < 16) return null;
                return new MicrowearActivity(u32(p, 0), u32(p, 4), u32(p, 8), u32(p, 12), -1);
            case MicrowearFrame.CMD_DAY_SUMMARY_LONG:
                if (p.length < 20) return null;
                return new MicrowearActivity(u32(p, 0), u32(p, 4), u32(p, 8), u32(p, 12), u32(p, 16));
            default:
                return null;
        }
    }
}
