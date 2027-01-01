/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public record UnconsciousRecord(
   long id,
   int gen,
   boolean slim,
   double yaw,
   SurrenderPose before,
   SurrenderPose begin,
   SurrenderSetup setup,
   long tick,
   double originX,
   double originY,
   double originZ,
   String state,
   long wake,
   UnconsciousRecord.Wake kind,
   SurrenderPose wakePose,
   double wakeY,
   int style
) {
   public static final String PREFIX = "U2";
   static final char FIELD = '\u001f';
   static final double POSITION = 10000.0;
   static final double ANGLE = 10000.0;
   static final double PIXEL = 1000.0;

   public UnconsciousRecord(
      long id,
      int gen,
      boolean slim,
      double yaw,
      SurrenderPose before,
      SurrenderPose begin,
      SurrenderSetup setup,
      long tick,
      double originX,
      double originY,
      double originZ,
      String state,
      long wake,
      UnconsciousRecord.Wake kind,
      SurrenderPose wakePose,
      double wakeY,
      int style
   ) {
      if (kind == null) {
         kind = UnconsciousRecord.Wake.NONE;
      }

      if (setup == null) {
         setup = SurrenderSetup.DEFAULT;
      }

      if (state == null) {
         state = "";
      }

      this.id = id;
      this.gen = gen;
      this.slim = slim;
      this.yaw = yaw;
      this.before = before;
      this.begin = begin;
      this.setup = setup;
      this.tick = tick;
      this.originX = originX;
      this.originY = originY;
      this.originZ = originZ;
      this.state = state;
      this.wake = wake;
      this.kind = kind;
      this.wakePose = wakePose;
      this.wakeY = wakeY;
      this.style = style;
   }

   public long start() {
      return this.tick;
   }

   public boolean waking() {
      return this.kind != UnconsciousRecord.Wake.NONE && this.wake >= 0L && this.wakePose != null;
   }

   public float degrees() {
      return (float)Math.toDegrees(this.yaw);
   }

   public static double quantYaw(double radians) {
      return Math.toRadians(Math.rint(Math.toDegrees(radians) * 10.0) / 10.0);
   }

   public static UnconsciousRecord faint(
      long id, long tick, boolean slim, double yaw, SurrenderPose before, SurrenderPose begin, SurrenderSetup setup, double x, double y, double z, String state
   ) {
      return new UnconsciousRecord(id, 0, slim, yaw, before, begin, setup, tick, x, y, z, state, -1L, UnconsciousRecord.Wake.NONE, null, 0.0, 0).normal();
   }

   public UnconsciousRecord keyframe(long at, String value, SurrenderSetup terrain, double x, double y, double z) {
      return new UnconsciousRecord(
            this.id,
            this.gen + 1,
            this.slim,
            this.yaw,
            this.before,
            this.begin,
            terrain == null ? this.setup : terrain,
            at,
            x,
            y,
            z,
            value,
            -1L,
            UnconsciousRecord.Wake.NONE,
            null,
            0.0,
            0
         )
         .normal();
   }

   public UnconsciousRecord woken(long at, UnconsciousRecord.Wake value, SurrenderPose pose) {
      return this.woken(at, value, pose, 0);
   }

   public UnconsciousRecord woken(long at, UnconsciousRecord.Wake value, SurrenderPose pose, int manner) {
      return new UnconsciousRecord(
            this.id,
            this.gen + 1,
            this.slim,
            this.yaw,
            this.before,
            this.begin,
            this.setup,
            this.tick,
            this.originX,
            this.originY,
            this.originZ,
            this.state,
            at,
            value,
            pose,
            this.originY,
            manner
         )
         .normal();
   }

   public UnconsciousWake.Style manner() {
      return UnconsciousWake.Style.unpack(this.id * 31L + this.wake, this.style);
   }

   UnconsciousRecord normal() {
      UnconsciousRecord decoded = decode(this.encode());
      return decoded == null ? this : decoded;
   }

   static String q(double value, double scale) {
      return !Double.isFinite(value) ? "0" : Long.toString(Math.round(value * scale), 36);
   }

   static double d(String text, double scale) {
      return Long.parseLong(text, 36) / scale;
   }

   static String pose(SurrenderPose pose) {
      if (pose == null) {
         return "";
      } else {
         StringBuilder out = new StringBuilder(460);

         for (int i = 0; i < 6; i++) {
            BodyRig.Joint j = pose.joint(i);
            out.append(q(j.x(), 1000.0))
               .append(',')
               .append(q(j.y(), 1000.0))
               .append(',')
               .append(q(j.z(), 1000.0))
               .append(',')
               .append(q(j.rx(), 10000.0))
               .append(',')
               .append(q(j.ry(), 10000.0))
               .append(',')
               .append(q(j.rz(), 10000.0))
               .append(',');
         }

         SurrenderPose.Root r = pose.root();
         out.append(q(r.x(), 10000.0))
            .append(',')
            .append(q(r.y(), 10000.0))
            .append(',')
            .append(q(r.z(), 10000.0))
            .append(',')
            .append(q(r.pitch(), 10000.0))
            .append(',')
            .append(q(r.yaw(), 10000.0))
            .append(',')
            .append(q(r.roll(), 10000.0))
            .append(',')
            .append((char)(r.ground() ? '1' : '0'));
         return out.toString();
      }
   }

   static SurrenderPose pose(String text) {
      if (text.isEmpty()) {
         return null;
      } else {
         String[] f = text.split(",", -1);
         if (f.length != 43) {
            throw new IllegalArgumentException("pose");
         } else {
            BodyRig.Joint[] joints = new BodyRig.Joint[6];

            for (int i = 0; i < 6; i++) {
               joints[i] = new BodyRig.Joint(
                  d(f[i * 6], 1000.0),
                  d(f[i * 6 + 1], 1000.0),
                  d(f[i * 6 + 2], 1000.0),
                  d(f[i * 6 + 3], 10000.0),
                  d(f[i * 6 + 4], 10000.0),
                  d(f[i * 6 + 5], 10000.0)
               );
            }

            SurrenderPose.Root root = new SurrenderPose.Root(
               d(f[36], 10000.0), d(f[37], 10000.0), d(f[38], 10000.0), d(f[39], 10000.0), d(f[40], 10000.0), d(f[41], 10000.0), f[42].equals("1")
            );
            return new SurrenderPose(joints, root);
         }
      }
   }

   public String encode() {
      StringBuilder out = new StringBuilder(3200);
      out.append("U2")
         .append('\u001f')
         .append(Long.toString(this.id, 36))
         .append('\u001f')
         .append(this.gen)
         .append('\u001f')
         .append((char)(this.slim ? '1' : '0'))
         .append('\u001f')
         .append(q(this.yaw, 10000.0))
         .append('\u001f')
         .append(pose(this.before))
         .append('\u001f')
         .append(pose(this.begin))
         .append('\u001f')
         .append(this.setup.encode())
         .append('\u001f')
         .append(Long.toString(this.tick, 36))
         .append('\u001f')
         .append(q(this.originX, 10000.0))
         .append('\u001f')
         .append(q(this.originY, 10000.0))
         .append('\u001f')
         .append(q(this.originZ, 10000.0))
         .append('\u001f')
         .append(this.state)
         .append('\u001f')
         .append(Long.toString(this.wake, 36))
         .append('\u001f')
         .append(this.kind.ordinal())
         .append('\u001f')
         .append(pose(this.wakePose))
         .append('\u001f')
         .append(q(this.wakeY, 10000.0))
         .append('\u001f')
         .append(Integer.toString(this.style, 36));
      return out.toString();
   }

   public static UnconsciousRecord decode(String text) {
      if (text != null && text.startsWith("U2\u001f")) {
         try {
            String[] f = text.split(String.valueOf('\u001f'), -1);
            if (f.length != 18) {
               return null;
            } else {
               SurrenderPose before = pose(f[5]);
               SurrenderPose begin = pose(f[6]);
               SurrenderSetup setup = SurrenderSetup.decode(f[7]);
               if (before != null && begin != null && setup != null) {
                  int kind = Integer.parseInt(f[14]);
                  return kind >= 0 && kind < UnconsciousRecord.Wake.values().length
                     ? new UnconsciousRecord(
                        Long.parseLong(f[1], 36),
                        Integer.parseInt(f[2]),
                        f[3].equals("1"),
                        d(f[4], 10000.0),
                        before,
                        begin,
                        setup,
                        Long.parseLong(f[8], 36),
                        d(f[9], 10000.0),
                        d(f[10], 10000.0),
                        d(f[11], 10000.0),
                        f[12],
                        Long.parseLong(f[13], 36),
                        UnconsciousRecord.Wake.values()[kind],
                        pose(f[15]),
                        d(f[16], 10000.0),
                        Integer.parseInt(f[17], 36)
                     )
                     : null;
               } else {
                  return null;
               }
            }
         } catch (RuntimeException var6) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static enum Wake {
      NONE,
      RISE,
      CRAWL;
   }
}
