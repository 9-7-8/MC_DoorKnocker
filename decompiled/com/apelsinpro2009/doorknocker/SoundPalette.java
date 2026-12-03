package com.apelsinpro2009.doorknocker;

import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

final class SoundPalette {
   private static final List<String> KNOCKS = List.of("knock1", "knock2", "knock3", "knock4", "knock5");
   private static final List<String> DOOR_OPENS = List.of("door_open1", "door_open2", "door_open3", "door_open4", "door_open5", "door_open6");
   private static final List<String> TRAPDOOR_OPENS = List.of("trapdoor_open1", "trapdoor_open2", "trapdoor_open3");
   private static final List<String> ALL = Stream.of(KNOCKS, DOOR_OPENS, TRAPDOOR_OPENS).flatMap(Collection::stream).toList();

   static String choose(boolean opening, boolean trapdoor, Random random) {
      List<String> pool = opening ? (trapdoor ? TRAPDOOR_OPENS : DOOR_OPENS) : KNOCKS;
      return pool.get(random.nextInt(pool.size()));
   }

   static List<String> allNames() {
      return ALL;
   }

   static float pitch(Random random) {
      return pitchFor(random.nextFloat());
   }

   static float pitchFor(float fraction) {
      if (Float.isFinite(fraction) && !(fraction < 0.0F) && !(fraction > 1.0F)) {
         return 0.8F + 0.2F * fraction;
      } else {
         throw new IllegalArgumentException("Expected a finite fraction in [0, 1]");
      }
   }

   private SoundPalette() {
   }
}
