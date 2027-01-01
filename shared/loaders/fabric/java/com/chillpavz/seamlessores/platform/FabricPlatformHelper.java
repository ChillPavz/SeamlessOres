package com.chillpavz.seamlessores.platform;

import com.chillpavz.seamlessores.platform.services.IPlatformHelper;
import net.fabricmc.loader.api.FabricLoader;

public class FabricPlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {

        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean modHasFile(String modId, String path) {

        return FabricLoader.getInstance().getModContainer(modId).flatMap(mod -> mod.findPath(path)).isPresent();
    }

    @Override
    public boolean isDevelopmentEnvironment() {

        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }
}
