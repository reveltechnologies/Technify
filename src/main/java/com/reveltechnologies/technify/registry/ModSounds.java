package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.media.SoundEventSettings;
import com.reveltechnologies.technify.TechnifyMod;

public final class ModSounds {
    public static final ResourceId SCANNER_HUM = ResourceId.of(TechnifyMod.MOD_ID, "scanner_hum");
    public static final ResourceId SCANNER_ALERT = ResourceId.of(TechnifyMod.MOD_ID, "scanner_alert");

    private ModSounds() {
    }

    public static void register() {
        RegistryService.INSTANCE.registerSound(
                SCANNER_HUM,
                SoundEventSettings.builder()
                        .subtitleKey("subtitles.technify.scanner_hum")
                        .build()
        );
        RegistryService.INSTANCE.registerSound(
                SCANNER_ALERT,
                SoundEventSettings.builder()
                        .subtitleKey("subtitles.technify.scanner_alert")
                        .build()
        );
    }
}
