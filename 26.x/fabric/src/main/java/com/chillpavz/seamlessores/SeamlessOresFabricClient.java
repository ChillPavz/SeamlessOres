package com.chillpavz.seamlessores;

import net.fabricmc.api.ClientModInitializer;

/**
 * Empty on purpose: the older bands need a client entrypoint for their render layers and share one
 * {@code fabric.mod.json} with this one, which names it. From 26.1 the layer is derived from the texture's own alpha.
 */
public class SeamlessOresFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
    }
}
