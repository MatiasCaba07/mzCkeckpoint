package com.mzcheckpoint.client.anim;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.animation.AnimationChannel.Interpolations;
import net.minecraft.client.animation.AnimationChannel.Targets;
import net.minecraft.client.animation.AnimationDefinition.Builder;

/** Keyframes from hahueuh 2.6.3 by NoiiLive, used with the author's permission. */
public final class YinSealAnimations {
   public static final AnimationDefinition IDLE = Builder.withLength(10.0F)
      .looping()
      .addAnimation(
         "bone",
         new AnimationChannel(
            Targets.ROTATION,
            new Keyframe[]{
               new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), Interpolations.LINEAR),
               new Keyframe(10.0F, KeyframeAnimations.degreeVec(-360.0F, -360.0F, 360.0F), Interpolations.LINEAR)
            }
         )
      )
      .addAnimation(
         "bone",
         new AnimationChannel(
            Targets.POSITION,
            new Keyframe[]{
               new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), Interpolations.LINEAR),
               new Keyframe(10.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), Interpolations.LINEAR)
            }
         )
      )
      .addAnimation(
         "bone",
         new AnimationChannel(
            Targets.SCALE,
            new Keyframe[]{
               new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0, 1.0, 1.0), Interpolations.LINEAR),
               new Keyframe(5.0F, KeyframeAnimations.scaleVec(1.5, 1.5, 1.5), Interpolations.LINEAR),
               new Keyframe(10.0F, KeyframeAnimations.scaleVec(1.0, 1.0, 1.0), Interpolations.LINEAR)
            }
         )
      )
      .build();

   private YinSealAnimations() {
   }
}
