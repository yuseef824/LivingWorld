package io.github.yuseef824.livingworld;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LivingWorldMod implements ModInitializer {
    public static final String MOD_ID = "livingworld";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LivingWorldEntities.initialize();
        LivingWorldItems.initialize();
        LOGGER.info("Living World is starting!");
        LOGGER.info("The living world foundation is ready.");
    }
}
