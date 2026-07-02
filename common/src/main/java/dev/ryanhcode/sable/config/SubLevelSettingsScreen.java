package dev.ryanhcode.sable.config;

import dev.ryanhcode.sable.SableServerConfig;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.physics.config.PhysicsConfigData;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public class SubLevelSettingsScreen extends OptionsSubScreen {
    public static final Component TITLE = Component.translatable("options.sable_menu");

    public SubLevelSettingsScreen(final Screen optionsScreen, final Options options, final Component component) {
        super(optionsScreen, options, component);
    }

    @Override
    protected void addOptions() {
        final IntegratedServer singleplayerServer = this.minecraft.getSingleplayerServer();

        this.list.addBig(new OptionInstance<>(
                "options.physics_backend",
                OptionInstance.cachedConstantTooltip(Component.translatable("options.physics_backend.tooltip")),
                OptionInstance.forOptionEnum(),
                new OptionInstance.Enum<>(List.of(SableServerConfig.PhysicsBackend.values()), SableServerConfig.PhysicsBackend.CODEC),
                SableServerConfig.PHYSICS_BACKEND.get(),
                backend -> {
                    SableServerConfig.PHYSICS_BACKEND.set(backend);
                    SableServerConfig.SPEC.save();
                }
        ));

        final ModConfigSpec.Range<?> range = SableServerConfig.SUB_LEVEL_SUBSTEPS_PER_TICK.getSpec().getRange();
        this.list.addBig(new OptionInstance<>(
                "options.physics_steps",
                OptionInstance.cachedConstantTooltip(Component.translatable("options.physics_steps.tooltip")),
                (component, substeps) -> Options.genericValueLabel(component, Component.translatable("options.physics_steps_template", substeps * 20)),
                new OptionInstance.IntRange((Integer) range.getMin(), (Integer) range.getMax(), false),
                SubLevelContainer.getContainer(singleplayerServer.overworld()).physicsSystem().getConfig().substepsPerTick,
                steps -> {
                    SableServerConfig.SUB_LEVEL_SUBSTEPS_PER_TICK.set(steps);
                    SableServerConfig.SPEC.save();
                    for (final ServerLevel level : singleplayerServer.getAllLevels()) {
                        final SubLevelPhysicsSystem physicsSystem = SubLevelContainer.getContainer(level).physicsSystem();
                        final PhysicsConfigData config = physicsSystem.getConfig();
                        config.updateFromConfig();
                        physicsSystem.getPipeline().updateConfigFrom(config);
                    }
                }
        ));

        final ModConfigSpec.Range<?> box3dRange = SableServerConfig.BOX3D_INTERNAL_SUBSTEPS.getSpec().getRange();
        this.list.addBig(new OptionInstance<>(
                "options.box3d_internal_substeps",
                OptionInstance.cachedConstantTooltip(Component.translatable("options.box3d_internal_substeps.tooltip")),
                (component, substeps) -> Options.genericValueLabel(component, Component.translatable("options.box3d_internal_substeps_template", substeps)),
                new OptionInstance.IntRange((Integer) box3dRange.getMin(), (Integer) box3dRange.getMax(), false),
                SubLevelContainer.getContainer(singleplayerServer.overworld()).physicsSystem().getConfig().box3dInternalSubsteps,
                steps -> {
                    SableServerConfig.BOX3D_INTERNAL_SUBSTEPS.set(steps);
                    SableServerConfig.SPEC.save();
                    for (final ServerLevel level : singleplayerServer.getAllLevels()) {
                        final SubLevelPhysicsSystem physicsSystem = SubLevelContainer.getContainer(level).physicsSystem();
                        final PhysicsConfigData config = physicsSystem.getConfig();
                        config.updateFromConfig();
                        physicsSystem.getPipeline().updateConfigFrom(config);
                    }
                }
        ));
    }
}
