package exe.gurbaksh.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

class PluginDescriptorTest {
    private static Map<String, Object> descriptor;

    @BeforeAll
    @SuppressWarnings("unchecked")
    static void load() throws Exception {
        try (InputStream in = PluginDescriptorTest.class.getClassLoader().getResourceAsStream("plugin.yml")) {
            assertNotNull(in, "plugin.yml missing from classpath");
            descriptor = (Map<String, Object>)new Yaml().load(in);
        }
    }

    @Test
    void mainClassExists() throws Exception {
        assertEquals("exe.gurbaksh.core.CoreManaged", descriptor.get("main"));
        Class.forName((String)descriptor.get("main"), false, getClass().getClassLoader());
    }

    @Test
    @SuppressWarnings("unchecked")
    void everyCommandIsAMapWithDescription() {
        Map<String, Object> commands = (Map<String, Object>)descriptor.get("commands");
        assertNotNull(commands);
        assertTrue(commands.size() > 0);
        for (Map.Entry<String, Object> e : commands.entrySet()) {
            assertTrue(e.getValue() instanceof Map, "command " + e.getKey() + " must be a map, not null");
            assertNotNull(((Map<String, Object>)e.getValue()).get("description"), "command " + e.getKey() + " needs a description");
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void commandPermissionsAreDeclared() {
        Map<String, Object> commands = (Map<String, Object>)descriptor.get("commands");
        Set<String> declared = new HashSet<String>(((Map<String, Object>)descriptor.get("permissions")).keySet());
        for (Map.Entry<String, Object> e : commands.entrySet()) {
            Object perm = ((Map<String, Object>)e.getValue()).get("permission");
            if (perm == null) continue;
            assertTrue(declared.contains(perm), "command " + e.getKey() + " uses undeclared permission " + perm);
        }
    }
}
