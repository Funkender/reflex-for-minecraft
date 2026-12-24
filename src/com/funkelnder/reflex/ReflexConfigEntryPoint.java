package com.funkelnder.reflex;

import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class ReflexConfigEntryPoint implements ConfigEntryPoint {
    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        var group = builder.createOptionGroup().setName(ReflexInstallScreen.text("group", "Reflex"));
        group.addOption(builder.createBooleanOption(Identifier.fromNamespaceAndPath("reflex_installer", "enabled"))
                .setName(ReflexInstallScreen.text("enabled", "Reflex an/aus"))
                .setTooltip(ReflexInstallScreen.text("enabled.tooltip", "Schaltet Reflex AntiLag ein oder aus. Wirkt erst nach der Installation."))
                .setBinding(ReflexBridge::setEnabled, ReflexBridge::isEnabled)
                .setDefaultValue(Boolean.TRUE)
                .setStorageHandler(() -> { }));
        group.addOption(builder.createBooleanOption(Identifier.fromNamespaceAndPath("reflex_installer", "gsync"))
                .setName(ReflexInstallScreen.text("gsync", "G-Sync-Modus (FPS-Cap)"))
                .setTooltip(ReflexInstallScreen.text("gsync.tooltip", "Begrenzt die FPS knapp unter die Bildwiederholrate. G-Sync im NVIDIA-Treiber und VSync im Spiel aktivieren."))
                .setBinding(ReflexBridge::setGsync, ReflexBridge::isGsync)
                .setDefaultValue(Boolean.FALSE)
                .setStorageHandler(() -> { }));
        group.addOption(builder.createIntegerOption(Identifier.fromNamespaceAndPath("reflex_installer", "fps_limit"))
                .setName(ReflexInstallScreen.text("fps", "FPS-Limit (deine Hz)"))
                .setTooltip(ReflexInstallScreen.text("fps.tooltip", "0 = aus. Für volle 240 den G-Sync-Modus ausschalten, sonst gilt dessen niedrigeres Limit."))
                .setRange(0, 540, 1)
                .setValueFormatter(value -> Component.literal(value == 0 ? "Aus" : value + " FPS"))
                .setBinding(ReflexBridge::setFpsLimit, ReflexBridge::fpsLimit)
                .setDefaultValue(0)
                .setStorageHandler(() -> { }));
        group.addOption(builder.createExternalButtonOption(Identifier.fromNamespaceAndPath("reflex_installer", "install"))
                .setName(ReflexInstallScreen.text("option", "Reflex installieren / einstellen"))
                .setTooltip(ReflexInstallScreen.text("option.tooltip", "Installiert Reflex oder öffnet dessen Einstellungen."))
                .setScreenConsumer(parent -> Minecraft.getInstance().setScreenAndShow(new ReflexInstallScreen(parent))));
        builder.registerOwnModOptions()
                .setColorTheme(builder.createColorTheme().setBaseThemeRGB(0x76B900))
                .addPage(builder.createOptionPage()
                        .setName(ReflexInstallScreen.text("page", "NVIDIA Reflex"))
                        .addOptionGroup(group));
    }
}
