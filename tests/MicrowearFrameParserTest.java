import nodomain.freeyourgadget.gadgetbridge.devices.microwear.MicrowearFrame;
import nodomain.freeyourgadget.gadgetbridge.devices.microwear.MicrowearFrameParser;

import java.util.List;

public class MicrowearFrameParserTest {
    static void check(boolean c, String m) {
        if (!c) throw new AssertionError(m);
        System.out.println("ok - " + m);
    }

    static byte[] hex(String s) {
        byte[] r = new byte[s.length() / 2];
        for (int i = 0; i < r.length; i++) r[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return r;
    }

    public static void main(String[] a) {
        MicrowearFrameParser p = new MicrowearFrameParser();

        // Dois quadros reais colados numa unica notificacao
        List<MicrowearFrame> r = p.feed(hex("bc3c030352354bd2" + "bc4803054f020f000060"));
        check(r.size() == 2 && r.get(0).cmd == 0x3C && r.get(1).cmd == 0x48, "dois quadros em uma notificacao");

        // Um quadro fragmentado em 3 pedacos
        String fw = "bc3e030c4e4a2d52354b2d312e302e32b3";
        check(p.feed(hex(fw.substring(0, 6))).isEmpty(), "fragmento 1 -> vazio");
        check(p.feed(hex(fw.substring(6, 20))).isEmpty(), "fragmento 2 -> vazio");
        r = p.feed(hex(fw.substring(20)));
        check(r.size() == 1 && new String(r.get(0).payload).equals("NJ-R5K-1.0.2"), "fragmento 3 -> firmware");

        // Lixo antes do quadro e quadro com checksum ruim
        r = p.feed(hex("0102" + "bc3c030352354bff" + "bc3c030352354bd2"));
        check(r.size() == 1 && r.get(0).cmd == 0x3C, "ressincroniza apos lixo/checksum ruim");
    }
}
