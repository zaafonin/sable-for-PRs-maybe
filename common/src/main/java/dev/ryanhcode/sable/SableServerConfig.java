package dev.ryanhcode.sable;

import com.electronwill.nightconfig.core.EnumGetMethod;
import com.mojang.serialization.Codec;
import net.minecraft.util.OptionEnum;
import net.minecraft.util.StringRepresentable;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.NotNull;

public final class SableServerConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.EnumValue<PhysicsBackend> PHYSICS_BACKEND;
    public static final ModConfigSpec.IntValue SUB_LEVEL_SUBSTEPS_PER_TICK;
    public static final ModConfigSpec.IntValue BOX3D_INTERNAL_SUBSTEPS;

    static {
        final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        PHYSICS_BACKEND = builder
                .comment("Physics backend to use for new server physics pipelines. Use 'auto' to select the highest-priority available backend, or set a backend id such as 'rapier' or 'box3d'. The JVM property sable.physics.backend and SABLE_PHYSICS_BACKEND environment variable override this value.")
                .worldRestart()
                .defineEnum("physics_backend", PhysicsBackend.AUTO, EnumGetMethod.NAME_IGNORECASE);

        SUB_LEVEL_SUBSTEPS_PER_TICK = builder
                .comment("How many times the physics simulation is stepped in every second. Higher values will be significantly more performance intensive, but will have higher accuracy.")
                .defineInRange("sub_level_substeps_per_tick", 2, 1, 10);
        BOX3D_INTERNAL_SUBSTEPS = builder
                .comment("How many internal Box3D solver substeps are run for each Sable physics step. Higher values improve tall-stack stability but can significantly increase server tick time. Only used by the Box3D physics backend.")
                .defineInRange("box3d_internal_substeps", 6, 1, 50);

        SPEC = builder.build();
    }

    public enum PhysicsBackend implements StringRepresentable, OptionEnum {
        AUTO("auto"),
        RAPIER("rapier"),
        BOX3D("box3d");

        public static final Codec<PhysicsBackend> CODEC = StringRepresentable.fromEnum(PhysicsBackend::values);

        private final String id;

        PhysicsBackend(final String id) {
            this.id = id;
        }

        public @NotNull String id() {
            return this.id;
        }

        @Override
        public @NotNull String getSerializedName() {
            return this.id;
        }

        @Override
        public int getId() {
            return this.ordinal();
        }

        @Override
        public @NotNull String getKey() {
            return "options.physics_backend." + this.id;
        }
    }
}
