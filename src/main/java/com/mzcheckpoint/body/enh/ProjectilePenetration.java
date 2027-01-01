/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public final class ProjectilePenetration {
   private static final double EPSILON = 1.0E-10;
   public static final double BULLET_ENERGY = 100.0;
   public static final double HEAD_TISSUE = 0.4;

   private ProjectilePenetration() {
   }

   public static ProjectilePenetration.Result plan(
      BodyMesh mesh,
      BodyMesh.Point start,
      BodyMesh.Point direction,
      double damageBudget,
      ProjectilePenetration.Profile profile,
      ProjectilePenetration.Resistance resistance
   ) {
      Objects.requireNonNull(mesh, "mesh");
      finite(start);
      finite(direction);
      double length = length(direction);
      if (!(length > 1.0E-10)) {
         throw new IllegalArgumentException("Nonzero direction required");
      } else {
         BodyMesh.Point unit = direction.scale(1.0 / length);
         double distance = 0.0;

         for (BodyMesh.Box box : mesh.boxes()) {
            for (BodyMesh.Point vertex : box.vertices()) {
               finite(vertex);
               BodyMesh.Point offset = vertex.subtract(start);
               distance = Math.max(distance, offset.x() * unit.x() + offset.y() * unit.y() + offset.z() * unit.z());
            }
         }

         return trace(mesh, start, start.add(unit.scale(distance + 1.0E-6)), damageBudget, profile, resistance);
      }
   }

   public static List<ProjectilePenetration.Crossing> intersections(BodyMesh mesh, BodyMesh.Point start, BodyMesh.Point end) {
      Objects.requireNonNull(mesh, "mesh");
      finite(start);
      finite(end);
      if (length(end.subtract(start)) <= 1.0E-10) {
         return List.of();
      } else {
         List<ProjectilePenetration.Crossing> contacts = new ArrayList<>();

         for (BodyMesh.Box box : mesh.boxes()) {
            if (box.part() < 0 || box.part() >= 8) {
               throw new IllegalArgumentException("part: 0..7");
            }

            ProjectilePenetration.Crossing contact = crossing(mesh, box, start, end);
            if (contact != null) {
               contacts.add(contact);
            }
         }

         contacts.sort(Comparator.comparingDouble(ProjectilePenetration.Crossing::entryFraction).thenComparingInt(ProjectilePenetration.Crossing::part));
         return List.copyOf(contacts);
      }
   }

   public static ProjectilePenetration.Result trace(
      BodyMesh mesh,
      BodyMesh.Point start,
      BodyMesh.Point end,
      double damageBudget,
      ProjectilePenetration.Profile profile,
      ProjectilePenetration.Resistance resistance
   ) {
      nonnegative(damageBudget, "damageBudget");
      Objects.requireNonNull(profile, "profile");
      Objects.requireNonNull(resistance, "resistance");
      List<ProjectilePenetration.Crossing> contacts = intersections(mesh, start, end);
      BodyMesh.Point delta = end.subtract(start);
      double segmentLength = length(delta);
      double energy = profile.initialEnergy();
      double armorLoss = 0.0;
      double tissueLoss = 0.0;
      double coveredUntil = 0.0;
      List<ProjectilePenetration.Hit> hits = new ArrayList<>();
      HashSet<Integer> seen = new HashSet<>();
      boolean stopped = energy <= 0.0;
      boolean limited = false;

      for (ProjectilePenetration.Crossing contact : contacts) {
         if (stopped) {
            break;
         }

         double entry = Math.max(contact.entryFraction(), coveredUntil);
         double exit = contact.exitFraction();
         if (!(exit - entry <= 1.0E-10) && seen.add(contact.part())) {
            if (hits.size() >= profile.maxParts()) {
               limited = true;
               break;
            }

            ProjectilePenetration.Layer layer = Objects.requireNonNull(resistance.at(contact.part(), energy), "layer");
            double incoming = energy;
            boolean entered = contact.entered();
            double armor = entered ? Math.min(energy, layer.entryEnergyCost()) : 0.0;
            if (entered && layer.stopsProjectile()) {
               armor = energy;
            }

            energy -= armor;
            armorLoss += armor;
            double deposit = 0.0;
            double actualExit = entry;
            if (energy > 0.0) {
               double skin = entered ? Math.min(energy, profile.entryCost()) : 0.0;
               energy -= skin;
               deposit += skin;
               double rate = profile.tissueResistance() * layer.tissueMultiplier();
               double depth = (exit - entry) * segmentLength;
               if (energy <= profile.minimumEnergy()) {
                  deposit += energy;
                  energy = 0.0;
               } else if (rate > 0.0 && energy - rate * depth <= profile.minimumEnergy()) {
                  double traversed = Math.max(0.0, (energy - profile.minimumEnergy()) / rate);
                  actualExit = Math.min(exit, entry + traversed / segmentLength);
                  deposit += energy;
                  energy = 0.0;
               } else {
                  double loss = Math.min(energy, rate * depth);
                  energy -= loss;
                  deposit += loss;
                  actualExit = exit;
               }
            }

            stopped = energy <= 0.0;
            tissueLoss += deposit;
            double share = profile.initialEnergy() > 0.0 ? Math.min(1.0, deposit / profile.initialEnergy()) : 0.0;
            hits.add(
               new ProjectilePenetration.Hit(
                  contact.part(),
                  lerp(start, delta, entry),
                  lerp(start, delta, actualExit),
                  entry,
                  actualExit,
                  incoming,
                  energy,
                  deposit,
                  damageBudget * share,
                  share,
                  !stopped && contact.exited() && actualExit >= exit
               )
            );
            coveredUntil = exit;
         }
      }

      return new ProjectilePenetration.Result(hits, profile.initialEnergy(), energy, armorLoss, tissueLoss, stopped, limited);
   }

   private static ProjectilePenetration.Crossing crossing(BodyMesh mesh, BodyMesh.Box box, BodyMesh.Point start, BodyMesh.Point end) {
      BodyMesh.Point a = box.frame().inverse(start);
      BodyMesh.Point b = box.frame().inverse(end);
      if (isFinite(a) && isFinite(b)) {
         double[] from = new double[]{a.x(), a.y(), a.z()};
         double[] to = new double[]{b.x(), b.y(), b.z()};
         double[] low = new double[]{box.min().x(), box.min().y(), box.min().z()};
         double[] high = new double[]{box.max().x(), box.max().y(), box.max().z()};
         double near = Double.NEGATIVE_INFINITY;
         double far = Double.POSITIVE_INFINITY;

         for (int axis = 0; axis < 3; axis++) {
            if (!Double.isFinite(low[axis]) || !Double.isFinite(high[axis]) || low[axis] >= high[axis]) {
               return null;
            }

            double d = to[axis] - from[axis];
            if (Math.abs(d) <= 1.0E-10) {
               if (from[axis] < low[axis] - 1.0E-10 || from[axis] > high[axis] + 1.0E-10) {
                  return null;
               }

               if (from[axis] <= low[axis] + 1.0E-10 && !interiorFace(mesh, box, axis, false)) {
                  return null;
               }

               if (from[axis] >= high[axis] - 1.0E-10 && !interiorFace(mesh, box, axis, true)) {
                  return null;
               }
            } else {
               double first = (low[axis] - from[axis]) / d;
               double last = (high[axis] - from[axis]) / d;
               near = Math.max(near, Math.min(first, last));
               far = Math.min(far, Math.max(first, last));
            }
         }

         double entry = Math.max(0.0, near);
         double exit = Math.min(1.0, far);
         if (exit - entry <= 1.0E-10) {
            return null;
         } else {
            BodyMesh.Point delta = end.subtract(start);
            return new ProjectilePenetration.Crossing(
               box.part(), entry, exit, lerp(start, delta, entry), lerp(start, delta, exit), near >= -1.0E-10, far <= 1.0000000001
            );
         }
      } else {
         return null;
      }
   }

   private static boolean interiorFace(BodyMesh mesh, BodyMesh.Box box, int axis, boolean highFace) {
      double[] low = new double[]{box.min().x(), box.min().y(), box.min().z()};
      double[] high = new double[]{box.max().x(), box.max().y(), box.max().z()};
      double face = highFace ? high[axis] : low[axis];
      double offset = highFace ? 1.0E-7 : -1.0E-7;
      double[] center = new double[]{(low[0] + high[0]) / 2.0, (low[1] + high[1]) / 2.0, (low[2] + high[2]) / 2.0};
      center[axis] = face + offset;
      BodyMesh.Point outwardCenter = box.frame().apply(new BodyMesh.Point(center[0], center[1], center[2]));

      for (BodyMesh.Box neighbor : mesh.boxes()) {
         if (neighbor != box && contains(neighbor, outwardCenter, -1.0E-10)) {
            boolean covered = true;

            for (int corner = 0; corner < 4; corner++) {
               double[] point = new double[3];
               int bit = 0;

               for (int coordinate = 0; coordinate < 3; coordinate++) {
                  point[coordinate] = coordinate == axis ? face + offset : ((corner & 1 << bit++) == 0 ? low[coordinate] : high[coordinate]);
               }

               if (!contains(neighbor, box.frame().apply(new BodyMesh.Point(point[0], point[1], point[2])), 1.0E-10)) {
                  covered = false;
                  break;
               }
            }

            if (covered) {
               return true;
            }
         }
      }

      return false;
   }

   private static boolean contains(BodyMesh.Box box, BodyMesh.Point point, double margin) {
      BodyMesh.Point local = box.frame().inverse(point);
      return isFinite(local)
         && local.x() >= box.min().x() - margin
         && local.x() <= box.max().x() + margin
         && local.y() >= box.min().y() - margin
         && local.y() <= box.max().y() + margin
         && local.z() >= box.min().z() - margin
         && local.z() <= box.max().z() + margin;
   }

   private static BodyMesh.Point lerp(BodyMesh.Point start, BodyMesh.Point delta, double fraction) {
      return start.add(delta.scale(fraction));
   }

   private static double length(BodyMesh.Point p) {
      return Math.hypot(Math.hypot(p.x(), p.y()), p.z());
   }

   public static BodyMesh.Point perforation(
      BodyMesh mesh, BodyMesh.Point start, BodyMesh.Point direction, ProjectilePenetration.Profile profile, ProjectilePenetration.Hit hit
   ) {
      if (hit == null) {
         return null;
      } else if (hit.exited()) {
         return hit.exit();
      } else if (mesh != null && profile != null && hit.part() == 0 && start != null && direction != null && length(direction) > 1.0E-10) {
         BodyMesh.Point unit = direction.scale(1.0 / length(direction));
         double reach = 0.0;

         for (BodyMesh.Box box : mesh.boxes()) {
            for (BodyMesh.Point vertex : box.vertices()) {
               BodyMesh.Point offset = vertex.subtract(start);
               reach = Math.max(reach, offset.x() * unit.x() + offset.y() * unit.y() + offset.z() * unit.z());
            }
         }

         for (ProjectilePenetration.Crossing crossing : intersections(mesh, start, start.add(unit.scale(reach + 1.0E-6)))) {
            if (crossing.part() == 0 && crossing.exited()) {
               double depth = length(crossing.exit().subtract(hit.entry()));
               double left = hit.depositedEnergy() + hit.outgoingEnergy() - profile.entryCost() - profile.tissueResistance() * depth * 0.4;
               return left > profile.minimumEnergy() ? crossing.exit() : null;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static boolean isFinite(BodyMesh.Point p) {
      return p != null && Double.isFinite(p.x()) && Double.isFinite(p.y()) && Double.isFinite(p.z());
   }

   private static void finite(BodyMesh.Point p) {
      if (!isFinite(p)) {
         throw new IllegalArgumentException("Finite point required");
      }
   }

   private static void nonnegative(double value, String name) {
      if (!Double.isFinite(value) || value < 0.0) {
         throw new IllegalArgumentException(name + " must be finite and nonnegative");
      }
   }

   public record Crossing(int part, double entryFraction, double exitFraction, BodyMesh.Point entry, BodyMesh.Point exit, boolean entered, boolean exited) {
   }

   public record Hit(
      int part,
      BodyMesh.Point entry,
      BodyMesh.Point exit,
      double entryFraction,
      double exitFraction,
      double incomingEnergy,
      double outgoingEnergy,
      double depositedEnergy,
      double damage,
      double damageFraction,
      boolean exited
   ) {
   }

   public record Layer(double entryEnergyCost, double tissueMultiplier, boolean stopsProjectile) {
      public static final ProjectilePenetration.Layer NONE = new ProjectilePenetration.Layer(0.0, 1.0, false);

      public Layer(double entryEnergyCost, double tissueMultiplier, boolean stopsProjectile) {
         ProjectilePenetration.nonnegative(entryEnergyCost, "entryEnergyCost");
         ProjectilePenetration.nonnegative(tissueMultiplier, "tissueMultiplier");
         this.entryEnergyCost = entryEnergyCost;
         this.tissueMultiplier = tissueMultiplier;
         this.stopsProjectile = stopsProjectile;
      }
   }

   public record Profile(double initialEnergy, double tissueResistance, double entryCost, double minimumEnergy, int maxParts) {
      public static final double ARROW_TISSUE = 40.0;
      public static final double PIERCING = 0.35;

      public Profile(double initialEnergy, double tissueResistance, double entryCost, double minimumEnergy, int maxParts) {
         ProjectilePenetration.nonnegative(initialEnergy, "initialEnergy");
         ProjectilePenetration.nonnegative(tissueResistance, "tissueResistance");
         ProjectilePenetration.nonnegative(entryCost, "entryCost");
         ProjectilePenetration.nonnegative(minimumEnergy, "minimumEnergy");
         if (maxParts >= 1 && maxParts <= 8) {
            this.initialEnergy = initialEnergy;
            this.tissueResistance = tissueResistance;
            this.entryCost = entryCost;
            this.minimumEnergy = minimumEnergy;
            this.maxParts = maxParts;
         } else {
            throw new IllegalArgumentException("maxParts: 1..8");
         }
      }

      public static ProjectilePenetration.Profile arrow(double speedSquared, int piercingLevel) {
         double efficiency = 1.0 + 0.35 * Math.max(0, Math.min(4, piercingLevel));
         return new ProjectilePenetration.Profile(speedSquared, 40.0 / efficiency, 0.35 / efficiency, 0.08, 8);
      }

      public static ProjectilePenetration.Profile bullet(double speedSquared) {
         double speed = Double.isFinite(speedSquared) ? Math.sqrt(Math.max(0.0, speedSquared)) * 20.0 : 0.0;
         double perBlock = Math.max(1.0, Math.min(4.0, 3.0 * Math.sqrt(150.0 / Math.max(50.0, speed))));
         return new ProjectilePenetration.Profile(100.0, 100.0 * perBlock, 2.0, 0.08, 8);
      }
   }

   @FunctionalInterface
   public interface Resistance {
      ProjectilePenetration.Layer at(int var1, double var2);
   }

   public record Result(
      List<ProjectilePenetration.Hit> hits,
      double initialEnergy,
      double remainingEnergy,
      double armorEnergyLoss,
      double tissueEnergyLoss,
      boolean stopped,
      boolean limited
   ) {
      public Result(
         List<ProjectilePenetration.Hit> hits,
         double initialEnergy,
         double remainingEnergy,
         double armorEnergyLoss,
         double tissueEnergyLoss,
         boolean stopped,
         boolean limited
      ) {
         hits = List.copyOf(hits);
         this.hits = hits;
         this.initialEnergy = initialEnergy;
         this.remainingEnergy = remainingEnergy;
         this.armorEnergyLoss = armorEnergyLoss;
         this.tissueEnergyLoss = tissueEnergyLoss;
         this.stopped = stopped;
         this.limited = limited;
      }

      public double totalDamage() {
         double total = 0.0;

         for (ProjectilePenetration.Hit hit : this.hits) {
            total += hit.damage();
         }

         return total;
      }

      public double velocityScale() {
         return !this.stopped && !(this.initialEnergy <= 0.0) ? Math.sqrt(Math.min(1.0, this.remainingEnergy / this.initialEnergy)) : 0.0;
      }
   }
}
