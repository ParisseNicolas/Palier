package app.carnet.c9j;
public class BeltCheck {
    static int n = 0;
    static void eq(String name, int[] got, Integer bpm, Integer ct) {
        boolean ok = bpm == null ? got == null : got != null && got[0] == bpm && got[1] == ct;
        System.out.println((ok ? "OK  " : "ECHEC ") + name + (got == null ? " null" : " " + got[0] + "/" + got[1])); if (!ok) n++;
    }
    public static void main(String[] a) {
        eq("8 bits sans contact", Belt.parse(new byte[]{0, 72}), 72, -1);
        eq("16 bits 300", Belt.parse(new byte[]{1, 0x2c, 1}), 300, -1);
        eq("contact detecte", Belt.parse(new byte[]{6, 80}), 80, 1);
        eq("contact non detecte", Belt.parse(new byte[]{4, 80}), 80, 0);
        eq("RR (flag 16)", Belt.parse(new byte[]{16, 65, 0x00, 0x04}), 65, -1);
        eq("trop court", Belt.parse(new byte[]{0}), null, null);
        eq("16 bits tronque", Belt.parse(new byte[]{1, 70}), null, null);
        eq("null", Belt.parse(null), null, null);
        eq("octet signe 200", Belt.parse(new byte[]{0, (byte) 200}), 200, -1);
        System.out.println(n == 0 ? "tous OK" : n + " echecs");
    }
}
