import com.mzcheckpoint.worldgen.ProtoPlan;
import java.util.Arrays;

/** Checks the maths only (not Minecraft): each piece column is covered by exactly one chunk slice, and the origin is deterministic. */
public class ProtoPlanTest {
    public static void main(String[] args) {
        for (long seed = -500; seed < 500; seed++) {
            int[] o = ProtoPlan.candidate(seed, 3);
            if (!Arrays.equals(o, ProtoPlan.candidate(seed, 3))) throw new AssertionError("no determinista");
            double d = Math.hypot(o[0], o[1]);
            if (d < 1500 || d > 6000 || (o[0] & 15) != 0 || (o[1] & 15) != 0) throw new AssertionError("origen " + seed);
        }
        int[] o = ProtoPlan.candidate(1, 0);
        for (ProtoPlan.Piece p : ProtoPlan.PIECES) {
            long columns = 0;
            for (int cx = (o[0] >> 4) - 2; cx <= (o[0] >> 4) + 11; cx++)
                for (int cz = (o[1] >> 4) - 2; cz <= (o[1] >> 4) + 10; cz++) {
                    if (!p.touches(o[0], o[1], cx, cz)) continue;
                    int w = Math.min(o[0] + p.x() + p.sx(), (cx << 4) + 16) - Math.max(o[0] + p.x(), cx << 4);
                    int h = Math.min(o[1] + p.z() + p.sz(), (cz << 4) + 16) - Math.max(o[1] + p.z(), cz << 4);
                    columns += (long) w * h;
                }
            if (columns != (long) p.sx() * p.sz()) throw new AssertionError(p.name() + " " + columns);
        }
        if (ProtoPlan.score(new int[] {70, 74}) != 4 || ProtoPlan.score(new int[] {40, 74}) != 1034) throw new AssertionError("score");
        if (ProtoPlan.slope(90, 60, 0) != 90 || ProtoPlan.slope(90, 60, ProtoPlan.SKIRT) != 60 || ProtoPlan.slope(90, 60, 24) != 75) throw new AssertionError("slope");
        System.out.println("ProtoPlanTest OK");
    }
}
