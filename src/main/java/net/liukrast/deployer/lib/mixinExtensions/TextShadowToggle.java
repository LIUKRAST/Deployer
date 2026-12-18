package net.liukrast.deployer.lib.mixinExtensions;

import net.minecraft.client.gui.components.EditBox;

/** {@code EditBox#setTextShadow} for 1.20.1, where vanilla does not have it yet */
public interface TextShadowToggle {
    void deployer$setTextShadow(boolean textShadow);

    static void set(EditBox box, boolean textShadow) {
        ((TextShadowToggle) box).deployer$setTextShadow(textShadow);
    }
}
