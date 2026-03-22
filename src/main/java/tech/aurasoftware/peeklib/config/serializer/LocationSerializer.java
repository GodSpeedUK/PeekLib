package tech.aurasoftware.peeklib.config.serializer;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.LinkedHashMap;
import java.util.Map;

public class LocationSerializer {

    private LocationSerializer() {
    }

    public static Map<String, Object> serialize(Location location) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (location.getWorld() != null) {
            map.put("world", location.getWorld().getName());
        }
        map.put("x", location.getX());
        map.put("y", location.getY());
        map.put("z", location.getZ());
        map.put("yaw", location.getYaw());
        map.put("pitch", location.getPitch());
        return map;
    }

    public static Location deserialize(Map<String, Object> map) {
        String worldName = (String) map.get("world");
        World world = worldName != null ? Bukkit.getWorld(worldName) : null;
        double x = ((Number) map.get("x")).doubleValue();
        double y = ((Number) map.get("y")).doubleValue();
        double z = ((Number) map.get("z")).doubleValue();
        float yaw = map.containsKey("yaw") ? ((Number) map.get("yaw")).floatValue() : 0f;
        float pitch = map.containsKey("pitch") ? ((Number) map.get("pitch")).floatValue() : 0f;
        return new Location(world, x, y, z, yaw, pitch);
    }
}
