package com.morescript;

import com.morescript.i18n.I18n;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MoreScript implements ModInitializer {

    public static final String MOD_ID = "morescript";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info(I18n.get("app.loaded"));
    }
}
