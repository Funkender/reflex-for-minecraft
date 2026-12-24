package com.funkelnder.reflex;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;

final class ReflexInstallScreen extends Screen {
    private enum State { READY, LOADING, RESTART, INSTALLED, FAILED }

    // static: a running download survives closing and reopening the screen
    private static volatile State state = State.READY;
    private static volatile String detail = "";

    private final Screen parent;
    private Button action;
    private State shown;

    ReflexInstallScreen(Screen parent) {
        super(text("title", "NVIDIA Reflex"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (FabricLoader.getInstance().isModLoaded("reflex")) state = State.INSTALLED;
        int x = width / 2 - 100;
        action = Button.builder(label(state), button -> press()).bounds(x, height / 2, 200, 20).build();
        shown = null;
        addRenderableWidget(action);
        addRenderableWidget(Button.builder(text("back", "Zurück"), button -> onClose())
                .bounds(x, height / 2 + 24, 200, 20).build());
    }

    private void press() {
        switch (state) {
            case READY, FAILED -> download();
            case RESTART -> minecraft.stop();
            case INSTALLED -> openSettings();
            case LOADING -> { }
        }
    }

    private void download() {
        state = State.LOADING;
        detail = "";
        Path mods = modsDirectory();
        Thread thread = new Thread(() -> {
            try {
                new Installer().install(mods, FabricLoader.getInstance()::isModLoaded, name -> detail = name);
                detail = mods.toString();
                state = State.RESTART;
            } catch (Exception e) {
                e.printStackTrace();
                detail = String.valueOf(e.getMessage() == null ? e : e.getMessage());
                state = State.FAILED;
            }
        }, "reflex-installer");
        thread.setDaemon(true);
        thread.start();
    }

    /** The folder this mod was loaded from, so launcher instances with their own mods folder work too. */
    private static Path modsDirectory() {
        FabricLoader loader = FabricLoader.getInstance();
        try {
            Path own = loader.getModContainer("reflex_installer").orElseThrow().getOrigin().getPaths().get(0);
            if (Files.isRegularFile(own)) return own.getParent();
        } catch (RuntimeException e) {
            e.printStackTrace();
        }
        return loader.getGameDir().resolve("mods");
    }

    private void openSettings() {
        try {
            Screen settings = (Screen) Class.forName("io.tythee.config.ConfigScreen")
                    .getMethod("create", Screen.class).invoke(null, this);
            minecraft.setScreenAndShow(settings);
        } catch (ReflectiveOperationException | LinkageError e) {
            e.printStackTrace();
            detail = "Einstellungen bitte über Mod Menu oder config/reflex.json ändern.";
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreenAndShow(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        State now = state;
        if (now != shown) {
            shown = now;
            action.setMessage(label(now));
            action.active = now != State.LOADING;
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        line(graphics, title, 30, 0xFF76B900);
        line(graphics, switch (now) {
            case READY -> text("ready", "Lädt Reflex AntiLag " + Installer.VERSION + " (von Tythee, GitHub)");
            case LOADING -> text("loading", "Wird heruntergeladen ...");
            case RESTART -> text("restart", "Fertig! Minecraft beenden und neu starten.");
            case INSTALLED -> text("installed", "Reflex-Mod ist geladen. Status im F3-Menü prüfen.");
            case FAILED -> text("failed", "Installation fehlgeschlagen:");
        }, 50, 0xFFFFFFFF);
        line(graphics, Component.literal(detail), 64, 0xFFB0B0B0);
        line(graphics, text("vulkan", "Für echtes Reflex: Grafik-API auf Vulkan stellen (NVIDIA-Karte)."), 80, 0xFFFFD060);
    }

    private void line(GuiGraphicsExtractor graphics, Component message, int y, int color) {
        graphics.centeredText(font, message, width / 2, y, color);
    }

    private static Component label(State state) {
        return switch (state) {
            case READY -> text("button.download", "Reflex herunterladen und installieren");
            case LOADING -> text("button.loading", "Bitte warten ...");
            case RESTART -> text("button.restart", "Minecraft jetzt beenden");
            case INSTALLED -> text("button.settings", "Reflex-Einstellungen");
            case FAILED -> text("button.retry", "Erneut versuchen");
        };
    }

    static Component text(String key, String fallback) {
        return Component.translatableWithFallback("reflex_installer." + key, fallback);
    }
}
