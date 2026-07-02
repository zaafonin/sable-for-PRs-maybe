package dev.ryanhcode.sable.mixin.debug_render;

import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.physics.config.PhysicsConfigData;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayMixin {

    @Shadow protected abstract Level getLevel();

    @ModifyVariable(method = "getSystemInformation", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;showOnlyReducedInfo()Z", shift = At.Shift.BEFORE), ordinal = 0)
    public List<String> sable$addDebugInfo(final List<String> value) {
        final SubLevelContainer container = SubLevelContainer.getContainer(Minecraft.getInstance().level);

        value.add("");
        value.add(ChatFormatting.UNDERLINE + "Sable");
        if (container instanceof final ClientSubLevelContainer clientContainer) {
            clientContainer.addDebugInfo(value::add);
        }
        this.sable$addPhysicsDebugInfo(value);
        SubLevelRenderDispatcher.get().addDebugInfo(value::add);

        return value;
    }

    private void sable$addPhysicsDebugInfo(final List<String> value) {
        final Minecraft minecraft = Minecraft.getInstance();
        final MinecraftServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        final ServerLevel serverLevel = server.getLevel(this.getLevel().dimension());
        final SubLevelPhysicsSystem physicsSystem = serverLevel == null ? null : SubLevelPhysicsSystem.get(serverLevel);
        if (physicsSystem == null) {
            return;
        }
        value.add("Physics Backend: " + physicsSystem.getPipeline().getClass().getSimpleName());
    }
}
