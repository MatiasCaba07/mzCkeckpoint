/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SurrenderArmorClip implements SurrenderClip {
   public static final String PREFIX = "armor:";
   static final double REWIND = 1.0;
   private final SurrenderClip base;

   SurrenderArmorClip(SurrenderClip base) {
      this.base = base;
   }

   public SurrenderClip base() {
      return this.base;
   }

   public static String id(String base) {
      return "armor:" + base;
   }

   static int lead(SurrenderSetup setup) {
      return SurrenderArmor.ticks(setup);
   }

   @Override
   public String id() {
      return "armor:" + this.base.id();
   }

   @Override
   public int duration(SurrenderSetup setup) {
      return lead(setup) + this.base.duration(setup);
   }

   @Override
   public int noReturn(SurrenderSetup setup) {
      return lead(setup) + this.base.noReturn(setup);
   }

   @Override
   public int deathTick(SurrenderSetup setup) {
      return lead(setup) + this.base.deathTick(setup);
   }

   @Override
   public double fallStart(SurrenderSetup setup) {
      return lead(setup) + this.base.fallStart(setup);
   }

   SurrenderPose start(SurrenderSetup setup) {
      return this.base.sample(0.0, setup);
   }

   @Override
   public SurrenderPose sample(double tick, SurrenderSetup setup) {
      int lead = lead(setup);
      return tick < lead ? SurrenderArmor.pose(this.start(setup), setup, tick) : this.base.sample(tick - lead, setup);
   }

   @Override
   public List<SurrenderEvent> events(SurrenderSetup setup) {
      int lead = lead(setup);
      List<SurrenderEvent> out = new ArrayList<>(SurrenderArmor.events(setup));

      for (SurrenderEvent e : this.base.events(setup)) {
         out.add(new SurrenderEvent(e.tick() + lead, e.type(), e.part(), e.strength(), e.hand(), e.key()));
      }

      Collections.sort(out);
      return out;
   }

   @Override
   public SurrenderPose rest(SurrenderSetup setup) {
      return this.base.rest(setup);
   }

   @Override
   public int recoverTicks(double from, SurrenderSetup setup) {
      int lead = lead(setup);
      return from < lead ? Math.max(1, (int)Math.ceil(from / 1.0)) : this.base.recoverTicks(from - lead, setup) + lead;
   }

   @Override
   public SurrenderPose recover(double from, double elapsed, SurrenderSetup setup) {
      int lead = lead(setup);
      double e = Math.max(0.0, elapsed);
      if (from < lead) {
         return SurrenderArmor.pose(this.start(setup), setup, Math.max(0.0, from - e * 1.0));
      } else {
         int ticks = this.base.recoverTicks(from - lead, setup);
         if (e < ticks) {
            return this.base.recover(from - lead, e, setup);
         } else {
            SurrenderPose settled = this.base.recover(from - lead, ticks, setup);
            double back = e - ticks;
            return back >= lead ? settled : SurrenderArmor.pose(settled, setup, lead - back);
         }
      }
   }

   @Override
   public double carryLimit(double from, SurrenderSetup setup) {
      int lead = lead(setup);
      return from < lead ? from : this.base.carryLimit(from - lead, setup) + lead;
   }

   @Override
   public int collapseTicks(double from, SurrenderSetup setup) {
      int lead = lead(setup);
      return from < lead ? SurrenderClip.super.collapseTicks(from, setup) : this.base.collapseTicks(from - lead, setup);
   }

   @Override
   public SurrenderPose collapse(double from, double elapsed, SurrenderSetup setup, boolean faceDown) {
      int lead = lead(setup);
      return from < lead ? SurrenderClip.super.collapse(from, elapsed, setup, faceDown) : this.base.collapse(from - lead, elapsed, setup, faceDown);
   }

   @Override
   public int deathTicks(double from, SurrenderSetup setup) {
      int lead = lead(setup);
      return from < lead ? SurrenderClip.super.deathTicks(from, setup) : this.base.deathTicks(from - lead, setup);
   }

   @Override
   public SurrenderPose death(double from, double elapsed, SurrenderSetup setup) {
      int lead = lead(setup);
      return from < lead ? SurrenderClip.super.death(from, elapsed, setup) : this.base.death(from - lead, elapsed, setup);
   }
}
