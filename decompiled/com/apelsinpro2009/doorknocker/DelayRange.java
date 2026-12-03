package com.apelsinpro2009.doorknocker;

import java.util.Random;

final class DelayRange {
   private DelayRange() {
   }

   static int next(Random random, int first, int second) {
      if (first >= 1 && second >= 1) {
         int minimum = Math.min(first, second);
         return minimum + random.nextInt(Math.abs(second - first) + 1);
      } else {
         throw new IllegalArgumentException("Delays must be positive");
      }
   }
}
