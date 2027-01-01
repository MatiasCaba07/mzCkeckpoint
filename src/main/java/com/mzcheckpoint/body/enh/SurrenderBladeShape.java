/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public enum SurrenderBladeShape {
   SWORD(SurrenderBladeShape.Display.HANDHELD, 16, false, uv(1.2, 14.8), uv(15.0, 1.0), uv(15.0, 1.0), uv(14.0, 0.0)),
   KNIFE(SurrenderBladeShape.Display.HANDHELD, 16, false, uv(2.6, 13.3), uv(13.2, 2.6), uv(13.2, 2.6), uv(14.2, 3.6)),
   AXE(SurrenderBladeShape.Display.HANDHELD, 16, false, uv(2.5, 14.5), uv(12.0, 6.0), uv(7.6, 2.2), uv(6.9, 1.45)),
   PICKAXE(SurrenderBladeShape.Display.HANDHELD, 16, false, uv(2.5, 14.5), uv(11.5, 5.0), uv(5.4, 2.6), uv(4.4, 2.1)),
   SHOVEL(SurrenderBladeShape.Display.HANDHELD, 16, false, uv(2.5, 13.5), uv(13.0, 3.0), uv(13.2, 2.8), uv(14.5, 4.0)),
   HOE(SurrenderBladeShape.Display.HANDHELD, 16, false, uv(2.5, 14.5), uv(12.5, 4.5), uv(6.8, 2.2), uv(5.8, 1.8)),
   MACE(SurrenderBladeShape.Display.MACE, 16, false, uv(1.2, 14.8), uv(11.0, 4.5), uv(11.5, 2.2), uv(10.0, 1.5)),
   CLUB(SurrenderBladeShape.Display.HANDHELD, 16, false, uv(1.5, 14.5), uv(12.5, 3.5), uv(13.0, 3.0), uv(11.0, 2.0)),
   SHEARS(SurrenderBladeShape.Display.GENERATED, 16, false, uv(3.4, 11.4), uv(13.6, 2.4), uv(13.6, 2.4), uv(12.0, 1.5)),
   ARROW(SurrenderBladeShape.Display.GENERATED, 16, false, uv(3.0, 12.6), uv(13.6, 2.4), uv(13.6, 2.4), uv(12.0, 1.5)),
   SHARD(SurrenderBladeShape.Display.GENERATED, 16, false, uv(7.0, 13.5), uv(9.0, 2.2), uv(9.0, 2.2), uv(8.0, 1.5)),
   SPEAR(SurrenderBladeShape.Display.SPEAR, 32, false, uv(30.6, 30.6), uv(1.2, 1.2), uv(1.2, 1.2), uv(0.0, 4.0)),
   TRIDENT(
      SurrenderBladeShape.Display.TRIDENT,
      0,
      true,
      new SurrenderBladeRig.V(0.0, 27.0, 0.0),
      new SurrenderBladeRig.V(0.0, -4.0, 0.0),
      new SurrenderBladeRig.V(0.0, -4.0, 0.0),
      new SurrenderBladeRig.V(1.0, -3.0, 0.0)
   );

   public final SurrenderBladeShape.Display display;
   private final SurrenderBladeRig.V butt;
   private final SurrenderBladeRig.V tip;
   private final SurrenderBladeRig.V business;
   private final SurrenderBladeRig.V edge;
   private final boolean flip;

   private SurrenderBladeShape(
      SurrenderBladeShape.Display display,
      int texture,
      boolean flip,
      SurrenderBladeRig.V butt,
      SurrenderBladeRig.V tip,
      SurrenderBladeRig.V business,
      SurrenderBladeRig.V edge
   ) {
      this.display = display;
      this.flip = flip;
      this.butt = this.local(model(butt, texture));
      this.tip = this.local(model(tip, texture));
      this.business = this.local(model(business, texture));
      SurrenderBladeRig.V edgeLocal = this.local(model(edge, texture)).sub(this.business);
      SurrenderBladeRig.V axis = this.tip.sub(this.butt).unit();
      SurrenderBladeRig.V side = edgeLocal.reject(axis);
      this.edge = side.length() < 1.0E-6 ? SurrenderBladeRig.orthogonal(axis) : side.unit();
   }

   private static SurrenderBladeRig.V uv(double u, double v) {
      return new SurrenderBladeRig.V(u, v, Double.NaN);
   }

   private static SurrenderBladeRig.V model(SurrenderBladeRig.V raw, int texture) {
      if (texture != 0 && Double.isNaN(raw.z())) {
         double k = 16.0 / texture;
         return new SurrenderBladeRig.V(raw.x() * k, 16.0 - raw.y() * k, 8.0);
      } else {
         return Double.isNaN(raw.z()) ? new SurrenderBladeRig.V(raw.x(), raw.y(), 0.0) : raw;
      }
   }

   public SurrenderBladeRig.V local(SurrenderBladeRig.V model) {
      SurrenderBladeRig.V p = this.flip ? new SurrenderBladeRig.V(model.x(), -model.y(), -model.z()) : model;
      return p.sub(new SurrenderBladeRig.V(8.0, 8.0, 8.0)).mul(this.display.scale);
   }

   public SurrenderBladeRig.V point(double fraction) {
      return this.butt.lerp(this.tip, fraction);
   }

   public SurrenderBladeRig.V business() {
      return this.business;
   }

   public SurrenderBladeRig.V axis() {
      return this.tip.sub(this.butt).unit();
   }

   public SurrenderBladeRig.V edge() {
      return this.edge;
   }

   public double length() {
      return this.tip.sub(this.butt).length();
   }

   public double along(SurrenderBladeRig.V local) {
      return local.sub(this.butt).dot(this.axis()) / this.length();
   }

   public SurrenderBladeRig.Q orientation(SurrenderBladeRig.V direction, double roll, SurrenderBladeRig.Q space) {
      return this.orientation(direction, roll, space, null);
   }

   public SurrenderBladeRig.Q orientation(SurrenderBladeRig.V direction, double roll, SurrenderBladeRig.Q space, SurrenderBladeRig.V hinge) {
      SurrenderBladeRig.V d = direction.unit();
      SurrenderBladeRig.V reference = hinge == null ? SurrenderBladeRig.V.ZERO : space.apply(hinge).cross(d);
      if (reference.length() < 0.1) {
         reference = space.apply(SurrenderBladeRig.V.Y).reject(d);
         if (reference.length() < 0.2) {
            reference = space.apply(new SurrenderBladeRig.V(0.0, 0.0, -1.0)).reject(d);
         }
      }

      reference = reference.unit();
      SurrenderBladeRig.V e = SurrenderBladeRig.Q.axis(d, roll).apply(reference).unit();
      SurrenderBladeRig.Q target = SurrenderBladeRig.Q.basis(d, e, d.cross(e));
      SurrenderBladeRig.V a = this.axis();
      SurrenderBladeRig.V b = this.edge;
      SurrenderBladeRig.Q source = SurrenderBladeRig.Q.basis(a, b, a.cross(b));
      return target.mul(source.conj());
   }

   public static SurrenderBladeRig.X hand(boolean left) {
      SurrenderBladeRig.Q r = SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.X, -Math.PI / 2).mul(SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Y, Math.PI));
      return new SurrenderBladeRig.X(SurrenderBladeRig.V.ZERO, r).mul(SurrenderBladeRig.X.at(new SurrenderBladeRig.V(left ? -1.0 : 1.0, 2.0, -10.0)));
   }

   public SurrenderBladeRig.X vanilla(SurrenderBladeRig.X arm, boolean left, boolean slim) {
      SurrenderBladeRig.X shifted = slim ? SurrenderBladeRig.X.at(new SurrenderBladeRig.V(left ? -0.5 : 0.5, 0.0, 0.0)).mul(arm) : arm;
      return shifted.mul(hand(left)).mul(this.display.transform(left));
   }

   static SurrenderBladeRig.X grip(SurrenderPose.Grip g) {
      return new SurrenderBladeRig.X(new SurrenderBladeRig.V(g.x(), g.y(), g.z()), SurrenderBladeRig.Q.zyx(g.rx(), g.ry(), g.rz()));
   }

   public SurrenderPose.Grip slide(SurrenderPose.Grip a, SurrenderPose.Grip b, double w, boolean left) {
      if (a == null || b == null || !a.visible() || !b.visible() || w <= 0.0) {
         return w < 0.5 ? a : b;
      } else if (w >= 1.0) {
         return b;
      } else {
         SurrenderBladeRig.X held = hand(left).mul(this.display.transform(left));
         SurrenderBladeRig.X ia = grip(a).mul(held);
         SurrenderBladeRig.X ib = grip(b).mul(held);
         SurrenderBladeRig.V pivot = new SurrenderBladeRig.V(left ? 1.0 : -1.0, 10.0, -2.0);
         double fa = Math.max(0.0, Math.min(1.0, this.along(ia.inverse().apply(pivot))));
         double fb = Math.max(0.0, Math.min(1.0, this.along(ib.inverse().apply(pivot))));
         SurrenderBladeRig.V oa = pivot.sub(ia.apply(this.point(fa)));
         SurrenderBladeRig.V ob = pivot.sub(ib.apply(this.point(fb)));
         SurrenderBladeRig.Q q = ia.r().slerp(ib.r(), w);
         double f = fa + (fb - fa) * w;
         SurrenderBladeRig.V t = pivot.sub(oa.lerp(ob, w)).sub(q.apply(this.point(f)));
         SurrenderBladeRig.X g = new SurrenderBladeRig.X(t, q).mul(held.inverse());
         double[] e = g.r().euler(a.rx() + (b.rx() - a.rx()) * w, a.ry() + (b.ry() - a.ry()) * w, a.rz() + (b.rz() - a.rz()) * w);
         return new SurrenderPose.Grip(true, g.t().x(), g.t().y(), g.t().z(), e[0], e[1], e[2]);
      }
   }

   public SurrenderBladeRig.Grip grip(SurrenderBladeRig.X arm, SurrenderBladeRig.X item, boolean left, boolean slim) {
      SurrenderBladeRig.X shifted = slim ? SurrenderBladeRig.X.at(new SurrenderBladeRig.V(left ? -0.5 : 0.5, 0.0, 0.0)).mul(arm) : arm;
      SurrenderBladeRig.X g = shifted.inverse().mul(item).mul(this.display.transform(left).inverse()).mul(hand(left).inverse());
      double[] euler = g.r().euler(0.0, 0.0, 0.0);
      return new SurrenderBladeRig.Grip(true, g.t(), g.r(), euler);
   }

   public static enum Display {
      HANDHELD(
         new SurrenderBladeRig.V(0.0, 4.0, 0.5),
         new SurrenderBladeRig.V(0.0, -90.0, 55.0),
         new SurrenderBladeRig.V(0.0, 4.0, 0.5),
         new SurrenderBladeRig.V(0.0, -90.0, 55.0),
         new SurrenderBladeRig.V(0.85, 0.85, 0.85)
      ),
      MACE(
         new SurrenderBladeRig.V(0.0, 4.0, 1.0),
         new SurrenderBladeRig.V(0.0, -90.0, 55.0),
         new SurrenderBladeRig.V(0.0, 4.0, 1.0),
         new SurrenderBladeRig.V(0.0, -90.0, 55.0),
         new SurrenderBladeRig.V(1.0, 1.0, 1.0)
      ),
      GENERATED(
         new SurrenderBladeRig.V(0.0, 3.0, 1.0),
         SurrenderBladeRig.V.ZERO,
         new SurrenderBladeRig.V(0.0, 3.0, 1.0),
         SurrenderBladeRig.V.ZERO,
         new SurrenderBladeRig.V(0.55, 0.55, 0.55)
      ),
      SPEAR(
         new SurrenderBladeRig.V(0.0, 2.0, 2.0),
         new SurrenderBladeRig.V(5.0, 270.0, -40.0),
         new SurrenderBladeRig.V(0.0, 2.0, 2.0),
         new SurrenderBladeRig.V(5.0, 270.0, -40.0),
         new SurrenderBladeRig.V(1.7, 1.7, 0.85)
      ),
      TRIDENT(
         new SurrenderBladeRig.V(11.0, 17.0, -2.0),
         new SurrenderBladeRig.V(0.0, 60.0, 0.0),
         new SurrenderBladeRig.V(-3.0, 17.0, 12.0),
         new SurrenderBladeRig.V(0.0, -60.0, 0.0),
         new SurrenderBladeRig.V(1.0, 1.0, 1.0)
      );

      final SurrenderBladeRig.V rightTranslation;
      final SurrenderBladeRig.V rightRotation;
      final SurrenderBladeRig.V leftTranslation;
      final SurrenderBladeRig.V leftRotation;
      final SurrenderBladeRig.V scale;

      private Display(
         SurrenderBladeRig.V rightTranslation,
         SurrenderBladeRig.V rightRotation,
         SurrenderBladeRig.V leftTranslation,
         SurrenderBladeRig.V leftRotation,
         SurrenderBladeRig.V scale
      ) {
         this.rightTranslation = rightTranslation;
         this.rightRotation = rightRotation;
         this.leftTranslation = leftTranslation;
         this.leftRotation = leftRotation;
         this.scale = scale;
      }

      public SurrenderBladeRig.X transform(boolean left) {
         SurrenderBladeRig.V r = left ? this.leftRotation : this.rightRotation;
         double d = Math.PI / 180.0;
         return new SurrenderBladeRig.X(left ? this.leftTranslation : this.rightTranslation, SurrenderBladeRig.Q.xyz(r.x() * d, r.y() * d, r.z() * d));
      }
   }
}
