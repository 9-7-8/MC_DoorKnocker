package com.apelsinpro2009.doorknocker;

import java.util.Random;

record TargetSettings(boolean enabled, int minTicks, int maxTicks, int minDistance, int maxDistance, double openChance, boolean requireLineOfSight) {
   TargetSettings(boolean enabled, int minTicks, int maxTicks, int minDistance, int maxDistance, double openChance, boolean requireLineOfSight) {
      if (minTicks >= 1 && maxTicks >= 1 && minDistance >= 0 && maxDistance >= 0 && Double.isFinite(openChance) && !(openChance < 0.0) && !(openChance > 1.0)) {
         int low = Math.min(minTicks, maxTicks);
         int high = Math.max(minTicks, maxTicks);
         int var13 = Math.min(minDistance, maxDistance);
         int var14 = Math.max(minDistance, maxDistance);
         this.enabled = enabled;
         this.minTicks = low;
         this.maxTicks = high;
         this.minDistance = var13;
         this.maxDistance = var14;
         this.openChance = openChance;
         this.requireLineOfSight = requireLineOfSight;
      } else {
         throw new IllegalArgumentException("Invalid event settings");
      }
   }

   int nextDelay(Random random) {
      return DelayRange.next(random, this.minTicks, this.maxTicks);
   }

   boolean containsDistanceSquared(double squared) {
      return squared >= (double)this.minDistance * this.minDistance && squared <= (double)this.maxDistance * this.maxDistance;
   }

   boolean canOpen(boolean closed, boolean looking, double roll) {
      return this.enabled && closed && !looking && roll < this.openChance;
   }
}
