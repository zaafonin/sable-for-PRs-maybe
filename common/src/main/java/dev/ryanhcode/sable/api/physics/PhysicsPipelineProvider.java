package dev.ryanhcode.sable.api.physics;

import dev.ryanhcode.sable.SableServerConfig;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.ServiceLoader;
import java.util.stream.Collectors;

/**
 * A provider of physics pipelines for levels
 */
public interface PhysicsPipelineProvider {

    String BACKEND_PROPERTY = "sable.physics.backend";
    String BACKEND_ENVIRONMENT_VARIABLE = "SABLE_PHYSICS_BACKEND";
    String BACKEND_AUTO = "auto";

    /**
     * @since 1.0.0
     */
    @Retention(RetentionPolicy.RUNTIME)
    @interface LoadPriority {
        /**
         * @return The load priority value. The highest priority available pipeline provider is loaded
         */
        int value() default 1000;
    }

    /**
     * Compatibility entry point for code that still expects a singleton provider.
     * Selection is intentionally delegated so server config can be read when a
     * pipeline is created instead of when this interface is first initialized.
     */
    @Deprecated(forRemoval = true)
    PhysicsPipelineProvider INSTANCE = new PhysicsPipelineProvider() {
        @Override
        public @NotNull String id() {
            return PhysicsPipelineProvider.select().id();
        }

        @Override
        public @NotNull PhysicsPipeline createPipeline(@NotNull final ServerLevel level) {
            return PhysicsPipelineProvider.select().createPipeline(level);
        }
    };

    /**
     * Stable identifier used by {@value BACKEND_PROPERTY} and {@value BACKEND_ENVIRONMENT_VARIABLE}.
     *
     * @return the provider id
     */
    default @NotNull String id() {
        String simpleName = getClass().getSimpleName();
        String suffix = "PhysicsPipelineProvider";
        if (simpleName.endsWith(suffix)) {
            simpleName = simpleName.substring(0, simpleName.length() - suffix.length());
        }
        return normalize(simpleName);
    }

    /**
     * Creates a physics pipeline for a given level
     * @param level the level to create the pipeline for
     * @return the new physics pipeline
     */
    @NotNull
    @Contract(value = "_ -> new", pure = true)
    PhysicsPipeline createPipeline(@NotNull final ServerLevel level);

    static @NotNull PhysicsPipelineProvider select() {
        return loadProvider();
    }

    private static @NotNull PhysicsPipelineProvider loadProvider() {
        List<ServiceLoader.Provider<PhysicsPipelineProvider>> providers = ServiceLoader.load(PhysicsPipelineProvider.class)
                .stream()
                .toList();

        String requestedBackend = requestedBackend();
        if (!requestedBackend.isEmpty()) {
            String requestedId = normalize(requestedBackend);
            return providers.stream()
                    .map(ServiceLoader.Provider::get)
                    .filter(provider -> normalize(provider.id()).equals(requestedId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Requested physics backend '%s' was not found. Available backends: %s"
                            .formatted(requestedBackend, availableBackends(providers))));
        }

        return providers.stream()
                .max(Comparator.comparingInt(PhysicsPipelineProvider::priority))
                .map(ServiceLoader.Provider::get)
                .orElseThrow(() -> new IllegalStateException("Failed to find any physics pipeline providers"));
    }

    private static int priority(@NotNull final ServiceLoader.Provider<PhysicsPipelineProvider> provider) {
        Class<? extends PhysicsPipelineProvider> type = provider.type();
        LoadPriority annotation = type.getAnnotation(LoadPriority.class);
        return annotation != null ? annotation.value() : 1000;
    }

    private static @NotNull String requestedBackend() {
        String requested = System.getProperty(BACKEND_PROPERTY);
        if (requested == null || requested.isBlank()) {
            requested = System.getenv(BACKEND_ENVIRONMENT_VARIABLE);
        }
        if (requested == null || requested.isBlank()) {
            final SableServerConfig.PhysicsBackend configuredBackend = SableServerConfig.PHYSICS_BACKEND.get();
            requested = configuredBackend != null ? configuredBackend.id() : null;
        }
        if (requested == null) {
            return "";
        }

        requested = requested.trim();
        return normalize(requested).equals(BACKEND_AUTO) ? "" : requested;
    }

    private static @NotNull String availableBackends(@NotNull final List<ServiceLoader.Provider<PhysicsPipelineProvider>> providers) {
        return providers.stream()
                .map(ServiceLoader.Provider::get)
                .map(provider -> "%s (%s)".formatted(provider.id(), provider.getClass().getName()))
                .sorted()
                .collect(Collectors.joining(", "));
    }

    private static @NotNull String normalize(@NotNull final String value) {
        return value.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
    }

}
