import cc.novoline.modules.configurations.property.Property;
import cc.novoline.modules.configurations.property.exception.UnacceptableValueException;
import cc.novoline.modules.configurations.property.mapper.PropertyMapperFactory;
import cc.novoline.modules.configurations.property.object.ListProperty;
import cc.novoline.modules.serializers.PropertySerializer;
import com.google.common.reflect.TypeToken;
import ninja.leaping.configurate.ConfigurationNode;
import ninja.leaping.configurate.ConfigurationOptions;
import ninja.leaping.configurate.SimpleConfigurationNode;
import ninja.leaping.configurate.hocon.HoconConfigurationLoader;
import ninja.leaping.configurate.objectmapping.ObjectMapper;
import ninja.leaping.configurate.objectmapping.serialize.TypeSerializers;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.Arrays;
import java.util.Collections;

/** Standalone regression test for the serializer and the module field mapper. */
public final class SelectboxSerializationTest {

    @cc.novoline.modules.configurations.annotation.Property("effects")
    private final ListProperty<String> effects = ListProperty.of("Blindness")
            .acceptableValues("Night Vision", "Blindness", "Nausea");

    public static void main(String[] args) throws Exception {
        ConfigurationOptions options = ConfigurationOptions.defaults()
                .setObjectMapperFactory(PropertyMapperFactory.getInstance())
                .setSerializers(TypeSerializers.newCollection().registerType(
                        new TypeToken<Property<?>>() {}, new PropertySerializer()));
        ObjectMapper<SelectboxSerializationTest> mapper = options.getObjectMapperFactory()
                .getMapper(SelectboxSerializationTest.class);
        roundTrip(options, mapper, "Nausea", "Night Vision");
        roundTrip(options, mapper, "Night Vision");
        roundTrip(options, mapper);
        checkConfigUpdates(SimpleConfigurationNode.root(options), mapper);
    }

    private static void roundTrip(ConfigurationOptions options, ObjectMapper<SelectboxSerializationTest> mapper,
                                  String... selected) throws Exception {
        StringWriter text = new StringWriter();
        HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .setSink(() -> new BufferedWriter(text))
                .setSource(() -> new BufferedReader(new StringReader(text.toString())))
                .build();

        SelectboxSerializationTest source = new SelectboxSerializationTest();
        source.effects.remove("Blindness");
        for (String option : selected) {
            source.effects.add(option);
        }

        ConfigurationNode root = loader.createEmptyNode(options);
        mapper.bind(source).serialize(root);
        loader.save(root);

        ConfigurationNode loaded = loader.load(options);
        ConfigurationNode node = loaded.getNode("effects");
        ListProperty<String> direct = node.getValue(new TypeToken<ListProperty<String>>() {});
        if (direct == null || !direct.get().equals(Arrays.asList(selected))) {
            throw new AssertionError("Expected plain option strings in " + text);
        }

        SelectboxSerializationTest target = new SelectboxSerializationTest();
        ListProperty<String> gui = target.effects;
        mapper.bind(target).populate(loaded);
        if (target.effects != gui || !gui.get().equals(Arrays.asList(selected))) {
            throw new AssertionError("Failed to restore the selection on the original property");
        }
        if (!gui.add("Blindness")) {
            throw new AssertionError("Cannot edit the restored selection");
        }
    }

    private static void checkConfigUpdates(ConfigurationNode loaded, ObjectMapper<SelectboxSerializationTest> mapper)
            throws Exception {
        SelectboxSerializationTest target = new SelectboxSerializationTest();
        ListProperty<String> gui = target.effects;
        ConfigurationNode node = loaded.getNode("effects");

        node.setValue(Arrays.asList("Nausea", "Obsolete", "Night Vision", "Nausea"));
        mapper.bind(target).populate(loaded);
        if (!gui.get().equals(Arrays.asList("Nausea", "Night Vision", "Nausea"))) {
            throw new AssertionError("Expected only current selections in saved order");
        }

        node.setValue(Collections.singletonList("Obsolete"));
        mapper.bind(target).populate(loaded);
        if (!gui.isEmpty() || !gui.add("Blindness") || gui.add("Obsolete")) {
            throw new AssertionError("Expected an editable empty selection with the original choices");
        }

        node.setValue("Night Vision");
        mapper.bind(target).populate(loaded);
        if (!gui.get().equals(Collections.singletonList("Night Vision"))) {
            throw new AssertionError("Failed to restore a legacy scalar");
        }
        node.setValue("Obsolete");
        mapper.bind(target).populate(loaded);
        if (!gui.isEmpty()) throw new AssertionError("Kept an obsolete legacy scalar");

        try {
            gui.set(Arrays.asList("Blindness", "Obsolete"));
            throw new AssertionError("Direct updates should still reject obsolete options");
        } catch (UnacceptableValueException expected) {
            if (!gui.isEmpty()) throw new AssertionError("Invalid update changed the selection");
        }
    }
}
