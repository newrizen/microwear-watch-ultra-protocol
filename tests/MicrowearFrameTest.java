import nodomain.freeyourgadget.gadgetbridge.devices.microwear.MicrowearFrame;

public class MicrowearFrameTest {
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
        // Quadros reais da captura
        MicrowearFrame f = MicrowearFrame.decode(hex("bc3c030352354bd2"));
        check(f != null && f.cmd == 0x3C && new String(f.payload).equals("R5K"), "modelo R5K");

        f = MicrowearFrame.decode(hex("bc3e030c4e4a2d52354b2d312e302e32b3"));
        check(f != null && new String(f.payload).equals("NJ-R5K-1.0.2"), "firmware NJ-R5K-1.0.2");

        f = MicrowearFrame.decode(hex("bc4803054f020f000060"));
        check(f != null && f.cmd == 0x48 && (f.payload[0] & 0xFF) == 0x4F, "status 0x48");

        // Consulta e hora: encode bate byte a byte com o app original
        check(java.util.Arrays.equals(MicrowearFrame.query(0x3E).encode(), hex("bc3e01010000")), "encode consulta 0x3E");
        check(java.util.Arrays.equals(MicrowearFrame.decode(hex("bc4302049e5b216b85")).payload, hex("9e5b216b")), "decode set-time");
        check(java.util.Arrays.equals(MicrowearFrame.setTime(0x6b215b9eL).encode(), hex("bc4302049e5b216b85")), "encode set-time == captura");

        byte[] bad = hex("bc3c030352354bd2");
        bad[7] ^= 1;
        check(MicrowearFrame.decode(bad) == null, "checksum invalido rejeitado");
        check(MicrowearFrame.decode(hex("bc3e030c4e4a2d")) == null, "quadro incompleto -> null");
        check(MicrowearFrame.expectedLength(hex("bc3e030c")) == 17, "expectedLength");
    }
}
