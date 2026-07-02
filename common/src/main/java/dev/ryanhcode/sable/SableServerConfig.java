package dev.ryanhcode.sable;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class SableServerConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue SUB_LEVEL_SUBSTEPS_PER_TICK;
    public static final ModConfigSpec.IntValue BOX3D_INTERNAL_SUBSTEPS;

    static {
        final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        SUB_LEVEL_SUBSTEPS_PER_TICK = builder
                .comment("How many times the physics simulation is stepped in every second. Higher values will be significantly more performance intensive, but will have higher accuracy.")
                .defineInRange("sub_level_substeps_per_tick", 2, 1, 10);
        BOX3D_INTERNAL_SUBSTEPS = builder
                .comment("How many internal Box3D solver substeps are run for each Sable physics step. Higher values improve tall-stack stability but can significantly increase server tick time. Only used by the Box3D physics backend.")
                .defineInRange("box3d_internal_substeps", 6, 1, 50);

        SPEC = builder.build();
    }
}
