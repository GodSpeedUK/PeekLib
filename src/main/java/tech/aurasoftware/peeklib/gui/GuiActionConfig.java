package tech.aurasoftware.peeklib.gui;

import de.exlll.configlib.Configuration;

import java.util.LinkedHashMap;
import java.util.Map;

/** One entry of an item's {@code actions} list, for config classes. See {@link GuiConfig}. */
@Configuration
public class GuiActionConfig {

    public String type = "close";
    public String value;
    public Double volume;
    public Double pitch;

    public GuiActionConfig() {
    }

    public GuiActionConfig(String type, String value) {
        this.type = type;
        this.value = value;
    }

    Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type);
        if (value != null) map.put("value", value);
        if (volume != null) map.put("volume", volume);
        if (pitch != null) map.put("pitch", pitch);
        return map;
    }
}
