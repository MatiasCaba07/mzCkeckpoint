/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.Map.Entry;

public final class SurrenderSetup {
   public static final int LEFT_ARM = 1;
   public static final int RIGHT_ARM = 2;
   public static final int LEFT_LEG = 4;
   public static final int RIGHT_LEG = 8;
   public static final int MAX_REPEATS = 12;
   public static final SurrenderSetup DEFAULT = builder(0L).build();
   private final long seed;
   private final boolean slim;
   private final boolean leftHanded;
   private final SurrenderSetup.Posture posture;
   private final int broken;
   private final int repeats;
   private final double distance;
   private final double height;
   private final double headroom;
   private final double clearLeft;
   private final double clearRight;
   private final double clearBack;
   private final double strength;
   private final Map<String, Double> params;
   private final SurrenderGround ground;
   private final RagdollTerrain terrain;
   private final SurrenderPose pose;
   private final String events;
   private String encoded;

   private SurrenderSetup(SurrenderSetup.Builder b) {
      this.seed = b.seed;
      this.slim = b.slim;
      this.leftHanded = b.leftHanded;
      this.posture = b.posture == null ? SurrenderSetup.Posture.STAND : b.posture;
      this.broken = b.broken & 15;
      this.repeats = Math.max(1, Math.min(12, b.repeats));
      this.distance = finite(b.distance, 0.5, 0.0, 4.0);
      this.height = finite(b.height, 1.5, -1.0, 4.0);
      this.headroom = finite(b.headroom, 2.0, 0.0, 4.0);
      this.clearLeft = finite(b.clearLeft, 2.0, 0.0, 4.0);
      this.clearRight = finite(b.clearRight, 2.0, 0.0, 4.0);
      this.clearBack = finite(b.clearBack, 2.0, 0.0, 4.0);
      this.strength = finite(b.strength, 1.0, 0.0, 1.0);
      TreeMap<String, Double> copy = new TreeMap<>();

      for (Entry<String, Double> entry : b.params.entrySet()) {
         if (validKey(entry.getKey()) && entry.getValue() != null && Double.isFinite(entry.getValue()) && copy.size() < 24) {
            copy.put(entry.getKey(), Math.max(-1000000.0, Math.min(1000000.0, entry.getValue())));
         }
      }

      this.params = Collections.unmodifiableMap(copy);
      this.terrain = b.terrain;
      this.ground = b.ground == null ? SurrenderGround.FLAT : b.ground;
      this.pose = b.pose;
      this.events = b.events == null ? "" : b.events;
   }

   private static double finite(double value, double fallback, double min, double max) {
      return Double.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
   }

   private static boolean validKey(String key) {
      return key != null && key.matches("[a-z][a-z0-9_]{0,23}");
   }

   public static SurrenderSetup.Builder builder(long seed) {
      return new SurrenderSetup.Builder(seed);
   }

   public SurrenderSetup.Builder toBuilder() {
      SurrenderSetup.Builder b = new SurrenderSetup.Builder(this.seed);
      b.slim = this.slim;
      b.leftHanded = this.leftHanded;
      b.posture = this.posture;
      b.broken = this.broken;
      b.repeats = this.repeats;
      b.distance = this.distance;
      b.height = this.height;
      b.headroom = this.headroom;
      b.clearLeft = this.clearLeft;
      b.clearRight = this.clearRight;
      b.clearBack = this.clearBack;
      b.strength = this.strength;
      b.params.putAll(this.params);
      b.ground = this.ground;
      b.terrain = this.terrain;
      b.pose = this.pose;
      b.events = this.events;
      return b;
   }

   public long seed() {
      return this.seed;
   }

   public boolean slim() {
      return this.slim;
   }

   public boolean leftHanded() {
      return this.leftHanded;
   }

   public SurrenderSetup.Posture posture() {
      return this.posture;
   }

   public int broken() {
      return this.broken;
   }

   public int repeats() {
      return this.repeats;
   }

   public double distance() {
      return this.distance;
   }

   public double height() {
      return this.height;
   }

   public double headroom() {
      return this.headroom;
   }

   public double clearLeft() {
      return this.clearLeft;
   }

   public double clearRight() {
      return this.clearRight;
   }

   public double clearBack() {
      return this.clearBack;
   }

   public double strength() {
      return this.strength;
   }

   public Map<String, Double> params() {
      return this.params;
   }

   public double param(String key, double fallback) {
      Double value = this.params.get(key);
      return value == null ? fallback : value;
   }

   public SurrenderGround ground() {
      return this.ground;
   }

   public RagdollTerrain terrain() {
      return this.terrain;
   }

   public SurrenderPose pose() {
      return this.pose;
   }

   public String events() {
      return this.events;
   }

   public boolean lying() {
      return this.posture == SurrenderSetup.Posture.PRONE || this.posture == SurrenderSetup.Posture.SUPINE;
   }

   public boolean armBroken(boolean left) {
      return (this.broken & (left ? 1 : 2)) != 0;
   }

   public boolean legBroken(boolean left) {
      return (this.broken & (left ? 4 : 8)) != 0;
   }

   public int usableArms() {
      return (this.armBroken(true) ? 0 : 1) + (this.armBroken(false) ? 0 : 1);
   }

   public boolean workingLeft() {
      return this.armBroken(this.leftHanded) != this.armBroken(!this.leftHanded) ? !this.armBroken(true) : this.leftHanded;
   }

   public int workingJoint() {
      return this.workingLeft() ? 1 : 5;
   }

   public int supportJoint() {
      return this.workingLeft() ? 5 : 1;
   }

   public double sideSign() {
      return this.clearLeft >= this.clearRight ? 1.0 : -1.0;
   }

   public double random(int salt) {
      long z = this.seed * -7046029254386353131L + salt * -4658895280553007687L;
      z = (z ^ z >>> 30) * -4658895280553007687L;
      z = (z ^ z >>> 27) * -7723592293110705685L;
      z ^= z >>> 31;
      return (z >>> 11) * 1.110223E-16F;
   }

   public double random(int salt, double min, double max) {
      return min + (max - min) * this.random(salt);
   }

   public String encode() {
      String cached = this.encoded;
      if (cached != null) {
         return cached;
      } else {
         StringBuilder out = new StringBuilder(96);
         out.append(Long.toHexString(this.seed))
            .append(',')
            .append(this.slim ? 1 : 0)
            .append(',')
            .append(this.leftHanded ? 1 : 0)
            .append(',')
            .append(this.posture.ordinal())
            .append(',')
            .append(this.broken)
            .append(',')
            .append(this.repeats)
            .append(',')
            .append(number(this.distance))
            .append(',')
            .append(number(this.height))
            .append(',')
            .append(number(this.headroom))
            .append(',')
            .append(number(this.clearLeft))
            .append(',')
            .append(number(this.clearRight))
            .append(',')
            .append(number(this.clearBack))
            .append(',')
            .append(number(this.strength));

         for (Entry<String, Double> entry : this.params.entrySet()) {
            out.append(',').append(entry.getKey()).append('=').append(number(entry.getValue()));
         }

         if (this.pose != null) {
            out.append(",@").append(pose(this.pose));
         }

         if (!this.events.isEmpty()) {
            out.append(",!").append(this.events);
         }

         if (this.terrain != null) {
            out.append(",^").append(this.terrain.encode());
         } else if (!this.ground.flat()) {
            out.append(",~").append(this.ground.encode());
         }

         this.encoded = out.toString();
         return this.encoded;
      }
   }

   static String pose(SurrenderPose pose) {
      StringBuilder out = new StringBuilder(260);

      for (int i = 0; i < 6; i++) {
         BodyRig.Joint j = pose.joint(i);

         for (double v : new double[]{j.x(), j.y(), j.z(), j.rx(), j.ry(), j.rz()}) {
            out.append(number(v)).append(':');
         }
      }

      SurrenderPose.Root r = pose.root();

      for (double v : new double[]{r.x(), r.y(), r.z(), r.pitch(), r.yaw(), r.roll()}) {
         out.append(number(v)).append(':');
      }

      return out.append(r.ground() ? 1 : 0).toString();
   }

   static SurrenderPose pose(String text) {
      String[] f = text.split(":", -1);
      if (f.length != 43) {
         throw new IllegalArgumentException(text);
      } else {
         BodyRig.Joint[] joints = new BodyRig.Joint[6];

         for (int i = 0; i < 6; i++) {
            double[] v = new double[6];

            for (int k = 0; k < 6; k++) {
               v[k] = bounded(f[i * 6 + k], 64.0);
            }

            joints[i] = new BodyRig.Joint(v[0], v[1], v[2], v[3], v[4], v[5]);
         }

         SurrenderPose.Root root = new SurrenderPose.Root(
            bounded(f[36], 64.0), bounded(f[37], 64.0), bounded(f[38], 64.0), bounded(f[39], 64.0), bounded(f[40], 64.0), bounded(f[41], 64.0), flag(f[42])
         );
         return new SurrenderPose(joints, root);
      }
   }

   private static double bounded(String text, double limit) {
      double value = parse(text);
      if (Math.abs(value) > limit) {
         throw new IllegalArgumentException(text);
      } else {
         return value;
      }
   }

   private static String number(double value) {
      return value == Math.rint(value) && Math.abs(value) < 1.0E9
         ? Long.toString((long)value)
         : String.format(Locale.ROOT, "%.4f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
   }

   public static SurrenderSetup decode(String text) {
      if (text != null && !text.isEmpty() && text.length() <= 24000) {
         String[] fields = text.split(",", -1);
         if (fields.length < 13) {
            return null;
         } else {
            try {
               SurrenderSetup.Builder b = builder(Long.parseUnsignedLong(fields[0], 16));
               b.slim = flag(fields[1]);
               b.leftHanded = flag(fields[2]);
               int posture = Integer.parseInt(fields[3]);
               if (posture >= 0 && posture < SurrenderSetup.Posture.values().length) {
                  b.posture = SurrenderSetup.Posture.values()[posture];
                  b.broken = Integer.parseInt(fields[4]);
                  b.repeats = Integer.parseInt(fields[5]);
                  if (b.broken >= 0 && b.broken <= 15 && b.repeats >= 1 && b.repeats <= 12) {
                     b.distance = parse(fields[6]);
                     b.height = parse(fields[7]);
                     b.headroom = parse(fields[8]);
                     b.clearLeft = parse(fields[9]);
                     b.clearRight = parse(fields[10]);
                     b.clearBack = parse(fields[11]);
                     b.strength = parse(fields[12]);

                     for (int i = 13; i < fields.length; i++) {
                        if (fields[i].startsWith("~")) {
                           SurrenderGround ground = SurrenderGround.decode(fields[i].substring(1));
                           if (ground == null || i != fields.length - 1) {
                              return null;
                           }

                           b.ground = ground;
                        } else if (fields[i].startsWith("!")) {
                           if (b.events != null) {
                              return null;
                           }

                           RagdollEvents.parse(fields[i].substring(1));
                           b.events = fields[i].substring(1);
                        } else if (fields[i].startsWith("@")) {
                           if (b.pose != null) {
                              return null;
                           }

                           b.pose = pose(fields[i].substring(1));
                        } else if (fields[i].startsWith("^")) {
                           RagdollTerrain terrain = RagdollTerrain.decode(fields[i].substring(1));
                           if (terrain == null || i != fields.length - 1) {
                              return null;
                           }

                           b.terrain(terrain);
                        } else {
                           int split = fields[i].indexOf(61);
                           if (split <= 0) {
                              return null;
                           }

                           String key = fields[i].substring(0, split);
                           if (!validKey(key)) {
                              return null;
                           }

                           b.params.put(key, parse(fields[i].substring(split + 1)));
                        }
                     }

                     return b.build();
                  } else {
                     return null;
                  }
               } else {
                  return null;
               }
            } catch (IllegalArgumentException var7) {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   private static boolean flag(String text) {
      if (text.equals("1")) {
         return true;
      } else if (text.equals("0")) {
         return false;
      } else {
         throw new IllegalArgumentException(text);
      }
   }

   private static double parse(String text) {
      double value = Double.parseDouble(text);
      if (!Double.isFinite(value)) {
         throw new IllegalArgumentException(text);
      } else {
         return value;
      }
   }

   @Override
   public boolean equals(Object other) {
      return other instanceof SurrenderSetup setup && setup.encode().equals(this.encode());
   }

   @Override
   public int hashCode() {
      return this.encode().hashCode();
   }

   @Override
   public String toString() {
      return "SurrenderSetup[" + this.encode() + "]";
   }

   public static final class Builder {
      private final long seed;
      private boolean slim;
      private boolean leftHanded;
      private SurrenderSetup.Posture posture = SurrenderSetup.Posture.STAND;
      private int broken;
      private int repeats = 4;
      private double distance = 0.5;
      private double height = 1.5;
      private double headroom = 2.0;
      private double clearLeft = 2.0;
      private double clearRight = 2.0;
      private double clearBack = 2.0;
      private double strength = 1.0;
      private final Map<String, Double> params = new TreeMap<>();
      private SurrenderGround ground = SurrenderGround.FLAT;
      private RagdollTerrain terrain;
      private SurrenderPose pose;
      private String events;

      private Builder(long seed) {
         this.seed = seed;
      }

      public SurrenderSetup.Builder slim(boolean value) {
         this.slim = value;
         return this;
      }

      public SurrenderSetup.Builder leftHanded(boolean value) {
         this.leftHanded = value;
         return this;
      }

      public SurrenderSetup.Builder posture(SurrenderSetup.Posture value) {
         this.posture = value;
         return this;
      }

      public SurrenderSetup.Builder broken(int mask) {
         this.broken = mask;
         return this;
      }

      public SurrenderSetup.Builder repeats(int value) {
         this.repeats = value;
         return this;
      }

      public SurrenderSetup.Builder distance(double value) {
         this.distance = value;
         return this;
      }

      public SurrenderSetup.Builder height(double value) {
         this.height = value;
         return this;
      }

      public SurrenderSetup.Builder headroom(double value) {
         this.headroom = value;
         return this;
      }

      public SurrenderSetup.Builder clear(double left, double right, double back) {
         this.clearLeft = left;
         this.clearRight = right;
         this.clearBack = back;
         return this;
      }

      public SurrenderSetup.Builder strength(double value) {
         this.strength = value;
         return this;
      }

      public SurrenderSetup.Builder param(String key, double value) {
         this.params.put(key, value);
         return this;
      }

      public SurrenderSetup.Builder ground(SurrenderGround value) {
         this.ground = value == null ? SurrenderGround.FLAT : value;
         this.terrain = null;
         return this;
      }

      public SurrenderSetup.Builder terrain(RagdollTerrain value) {
         this.terrain = value;
         if (value != null) {
            this.ground = value.ground();
         }

         return this;
      }

      public SurrenderSetup.Builder events(String value) {
         this.events = value;
         return this;
      }

      public SurrenderSetup.Builder pose(SurrenderPose value) {
         this.pose = value == null ? null : new SurrenderPose(value.joints(), value.root());
         return this;
      }

      public SurrenderSetup build() {
         return new SurrenderSetup(this);
      }
   }

   public static enum Posture {
      STAND,
      KNEEL,
      PRONE,
      SUPINE,
      CLIMB,
      SWIM;
   }
}
