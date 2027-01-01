/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class HealingSchedule {
   private int interval;
   private int total;
   private int elapsed;
   private int completed;

   public HealingSchedule(int interval, int total) {
      this.restoreSchedule(interval, total);
   }

   public void restoreSchedule(int interval, int total) {
      this.interval = Math.max(1, interval);
      this.total = Math.max(0, total);
      this.loadProgress(this.elapsed, this.completed);
   }

   public void loadProgress(int elapsed, int completed) {
      this.completed = Math.max(0, Math.min(this.total, completed));
      this.elapsed = this.finished() ? 0 : Math.max(0, Math.min(this.interval - 1, elapsed));
   }

   public boolean tick() {
      if (this.finished()) {
         return false;
      } else if (this.elapsed < this.interval - 1) {
         this.elapsed++;
         return false;
      } else {
         this.elapsed = 0;
         this.completed++;
         return true;
      }
   }

   public boolean finished() {
      return this.completed >= this.total;
   }

   public int interval() {
      return this.interval;
   }

   public int total() {
      return this.total;
   }

   public int elapsed() {
      return this.elapsed;
   }

   public int completed() {
      return this.completed;
   }
}
