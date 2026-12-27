package com.mzcheckpoint.greed;

public final class GreedRulesSim {
    static int ok, bad;
    static void check(String what, boolean v) { if (v) ok++; else { bad++; System.out.println("FALLA: " + what); } }

    public static void main(String[] args) {
        int[] n = new int[3];
        for (int i = 0; i < 100; i++) n[GreedRules.variant(i)]++;
        check("pesos 30/65/5", n[0] == 30 && n[1] == 65 && n[2] == 5);
        check("cada corazon suma un periodo", GreedRules.duration(100, 0) == 100 && GreedRules.duration(100, 3) == 400);
        check("tension 4 a 20", GreedRules.burnout(0, 100) == 4 && GreedRules.burnout(100, 100) == 20 && GreedRules.burnout(900, 100) == 20);
        check("reparto", GreedRules.share(12, 3) == 4 && GreedRules.share(5, 0) == 5);
        System.out.println(ok + " OK, " + bad + " fallas");
        if (bad > 0) System.exit(1);
    }
}
