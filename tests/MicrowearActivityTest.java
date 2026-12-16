import nodomain.freeyourgadget.gadgetbridge.devices.microwear.MicrowearActivity;
import nodomain.freeyourgadget.gadgetbridge.devices.microwear.MicrowearFrame;

public class MicrowearActivityTest {
    static void check(boolean c, String m) {
        if (!c) throw new AssertionError(m);
        System.out.println("ok - " + m);
    }

    static MicrowearFrame resp(int cmd, String payloadHex) {
        byte[] r = new byte[payloadHex.length() / 2];
        for (int i = 0; i < r.length; i++) r[i] = (byte) Integer.parseInt(payloadHex.substring(2 * i, 2 * i + 2), 16);
        return new MicrowearFrame(cmd, MicrowearFrame.TYPE_RESPONSE, r);
    }

    public static void main(String[] a) {
        // 0x51 ao vivo (valores reais da captura): 238 passos
        MicrowearActivity x = MicrowearActivity.from(resp(0x51, "ee000000c5030000180000001d000000"));
        check(x != null && x.steps == 238 && x.metricB == 965 && x.metricA == 24 && x.metricC == 29, "0x51 ao vivo");

        // 0x69 (20 B) da sincronizacao: 241 passos
        x = MicrowearActivity.from(resp(0x69, "f100000019000000d50300005400000054000000"));
        check(x != null && x.steps == 241 && x.metricA == 25 && x.metricB == 981 && x.metricC == 84, "0x69 resumo curto");

        // 0x66 (132 B): 241 passos, meta 10000
        StringBuilder sb = new StringBuilder("f100000019000000d50300001e000000" + "10270000");
        while (sb.length() < 132 * 2) sb.append("00");
        x = MicrowearActivity.from(resp(0x66, sb.toString()));
        check(x != null && x.steps == 241 && x.stepGoal == 10000 && x.metricC == 30, "0x66 resumo longo, meta 10000");

        check(MicrowearActivity.from(resp(0x51, "ee00")) == null, "payload curto -> null");
        check(MicrowearActivity.from(resp(0x48, "566d0f0000")) == null, "outro comando -> null");
        check(MicrowearActivity.from(new MicrowearFrame(0x51, MicrowearFrame.TYPE_QUERY, new byte[16])) == null, "so respostas");
    }
}
