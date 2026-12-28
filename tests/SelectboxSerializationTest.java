import cc.novoline.modules.configurations.property.Property;
import cc.novoline.modules.configurations.property.exception.UnacceptableValueException;
import cc.novoline.modules.configurations.property.mapper.PropertyMapperFactory;
import cc.novoline.modules.configurations.property.object.ListProperty;
import cc.novoline.modules.serializers.PropertySerializer;
import com.google.common.reflect.TypeToken;
import ninja.leaping.configurate.ConfigurationNode;
import ninja.leaping.configurate.ConfigurationOptions;
import ninja.leaping.configurate.hocon.HoconConfigurationLoader;
import ninja.leaping.configurate.objectmapping.ObjectMapper;
import ninja.leaping.configurate.objectmapping.ObjectMappingException;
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
        roundTrip("Nausea", "Night Vision");
        roundTrip("Night Vision");
        roundTrip();
    }

    private static void roundTrip(String... selected) throws Exception {
        ConfigurationOptions options = ConfigurationOptions.defaults()
                .setObjectMapperFactory(PropertyMapperFactory.getInstance())
                .setSerializers(TypeSerializers.newCollection().registerType(
                        new TypeToken<Property<?>>() {}, new PropertySerializer()));
        ObjectMapper<SelectboxSerializationTest> mapper = options.getObjectMapperFactory()
                .getMapper(SelectboxSerializationTest.class);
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

        node.setValue(Collections.singletonList("Obsolete"));
        try {
            mapper.bind(target).populate(loaded);
            throw new AssertionError("Accepted an obsolete option");
        } catch (ObjectMappingException expected) {
            if (!(expected.getCause() instanceof UnacceptableValueException)) throw expected;
        }
    }
}
