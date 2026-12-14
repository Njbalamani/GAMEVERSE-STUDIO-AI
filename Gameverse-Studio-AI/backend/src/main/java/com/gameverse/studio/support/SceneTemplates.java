package com.gameverse.studio.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class SceneTemplates {

    private final ObjectMapper objectMapper;

    public SceneTemplates(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String defaultScene(String name, String biome, String accent) {
        Map<String, Object> scene = new LinkedHashMap<>();
        scene.put("schema", "gameverse.scene.v1");
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("name", name == null ? "Untitled World" : name);
        meta.put("biome", biome == null ? "unknown" : biome);
        meta.put("generator", "gameverse-template");
        scene.put("meta", meta);

        Map<String, Object> environment = new LinkedHashMap<>();
        environment.put("skyColor", "#050816");
        environment.put("groundColor", accent == null ? "#0ea5e9" : accent);
        environment.put("fogColor", "#070b1a");
        environment.put("fogNear", 18);
        environment.put("fogFar", 90);
        environment.put("starfield", true);
        Map<String, Object> terrain = new LinkedHashMap<>();
        terrain.put("size", 60);
        terrain.put("segments", 96);
        terrain.put("amplitude", 3.2);
        terrain.put("seed", 42);
        terrain.put("color", "#121a33");
        environment.put("terrain", terrain);
        scene.put("environment", environment);

        Map<String, Object> lighting = new LinkedHashMap<>();
        lighting.put("ambientIntensity", 0.55);
        lighting.put("ambientColor", "#7c8bff");
        Map<String, Object> directional = new LinkedHashMap<>();
        directional.put("intensity", 1.6);
        directional.put("color", "#cfe4ff");
        directional.put("position", List.of(12, 18, 8));
        lighting.put("directional", directional);
        scene.put("lighting", lighting);

        Map<String, Object> camera = new LinkedHashMap<>();
        camera.put("position", List.of(14, 12, 18));
        camera.put("target", List.of(0, 2, 0));
        scene.put("camera", camera);

        List<Map<String, Object>> objects = new ArrayList<>();
        objects.add(object(1, "Command Monolith", "box", List.of(0, 2, 0), List.of(0, 0, 0),
                List.of(2, 4, 2), accent == null ? "#7c5cff" : accent));
        objects.add(object(2, "Holo Ring", "torus", List.of(-6, 3, -4), List.of(1.2, 0.4, 0),
                List.of(2.6, 2.6, 2.6), "#22d3ee"));
        objects.add(object(3, "Beacon", "sphere", List.of(7, 1.6, 5), List.of(0, 0, 0),
                List.of(1.4, 1.4, 1.4), "#f472b6"));
        scene.put("objects", objects);
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(scene);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Unable to create default scene template", e);
        }
    }

    private Map<String, Object> object(long id, String name, String type, List<?> position,
                                       List<?> rotation, List<?> scale, String color) {
        Map<String, Object> object = new LinkedHashMap<>();
        object.put("id", id);
        object.put("name", name);
        object.put("type", type);
        object.put("position", position);
        object.put("rotation", rotation);
        object.put("scale", scale);
        object.put("color", color);
        object.put("visible", true);
        return object;
    }
}

