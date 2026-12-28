import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.AbstractProperty;
import cc.novoline.modules.configurations.property.mapper.PropertyFieldData;
import cc.novoline.modules.configurations.property.mapper.PropertyMapperFactory;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.IntProperty;
import cc.novoline.modules.configurations.property.object.StringProperty;
import cc.novoline.modules.serializers.PropertySerializer;
import com.google.common.reflect.TypeToken;
import ninja.leaping.configurate.ConfigurationOptions;
import ninja.leaping.configurate.commented.SimpleCommentedConfigurationNode;
import ninja.leaping.configurate.objectmapping.ObjectMapper;
import ninja.leaping.configurate.objectmapping.ObjectMappingException;
import ninja.leaping.configurate.objectmapping.Setting;
import ninja.leaping.configurate.objectmapping.serialize.TypeSerializers;

import java.lang.reflect.Field;

/** Standalone regression test for module property discovery and updates. */
public final class PropertyMapperTest {

    private static class Base {
        @Property("inherited") private final StringProperty inherited = StringProperty.of("base");
        @Property("shared") private final IntProperty shadowed = IntProperty.of(1);
        @Property("global") private static final IntProperty global = IntProperty.of(2);
        @Setting("temporary") private transient String temporary = "temporary";
    }

    private static final class Child extends Base {
        @Property("shared") private final IntProperty local = IntProperty.of(3);
        @Setting(value = "name", comment = "Display name") private String name = "child";
        @Property("temporary-property") private transient IntProperty temporaryProperty = IntProperty.of(4);
        @Setting("global-setting") private static String globalSetting = "global";
        @Property("enabled") private final BooleanProperty enabled = BooleanProperty.of(false);
        @Property("nullable") private final StringProperty nullable = StringProperty.of(null);
        @Property("missing") private final StringProperty missing = null;
    }

    private static final class DefaultName {
        @Property private final StringProperty derivedName = StringProperty.of("derived");
    }

    private static final class InvalidSettingPath {
        @Setting("") private final String invalid = "invalid";
    }

    private static final class Failing {
        private final ClassCastException failure = new ClassCastException("setter failure");

        @Property("broken") private final AbstractProperty<String> broken = new AbstractProperty<String>() {
            @Override
            public void setFromConfig(String value) {
                throw failure;
            }
        };
    }

    public static void main(String[] args) throws Exception {
        ConfigurationOptions options = ConfigurationOptions.defaults()
                .setObjectMapperFactory(PropertyMapperFactory.getInstance())
                .setSerializers(TypeSerializers.newCollection().registerType(
                        new TypeToken<cc.novoline.modules.configurations.property.Property<?>>() {},
                        new PropertySerializer()));
        checkFields(options);
        checkDefaultNameAndFieldAccess(options);
        checkFailures(options);
    }

    private static void checkFields(ConfigurationOptions options) throws Exception {
        SimpleCommentedConfigurationNode root = SimpleCommentedConfigurationNode.root(options);
        ObjectMapper<Child> mapper = options.getObjectMapperFactory().getMapper(Child.class);
        Child child = new Child();
        Base base = child;
        mapper.bind(child).serialize(root);
        if (root.getNode("shared").getInt() != 3 || !"base".equals(root.getNode("inherited").getString())
                || !"Display name".equals(root.getNode("name").getComment().orElse(null))) {
            throw new AssertionError("Expected inherited properties, child precedence and setting comments");
        }
        for (String key : new String[]{"global", "temporary", "temporary-property", "global-setting",
                "nullable", "missing"}) {
            if (!root.getNode(key).isVirtual()) throw new AssertionError("Unexpected saved field " + key);
        }

        root.getNode("global").setValue(7);
        root.getNode("temporary").setValue("changed");
        root.getNode("temporary-property").setValue(8);
        root.getNode("global-setting").setValue("changed");
        root.getNode("shared").setValue(5.0);
        root.getNode("name").setValue("changed");
        root.getNode("nullable").setValue("present");
        root.getNode("inherited").setValue(null);
        root.getNode("enabled").setValue("true");
        mapper.bind(child).populate(root);
        if (Base.global.get() != 2 || !"temporary".equals(base.temporary)
                || child.temporaryProperty.get() != 4 || !"global".equals(Child.globalSetting)) {
            throw new AssertionError("Populated a static or transient field");
        }
        if (child.local.get() != 5 || base.shadowed.get() != 1 || !"changed".equals(child.name)
                || !child.enabled.get() || !child.nullable.equals("present")
                || !"base".equals(root.getNode("inherited").getString())) {
            throw new AssertionError("Failed to load mixed settings or restore missing defaults");
        }
    }

    private static void checkFailures(ConfigurationOptions options) throws Exception {
        SimpleCommentedConfigurationNode root = SimpleCommentedConfigurationNode.root(options);
        root.getNode("missing").setValue("value");
        try {
            options.getObjectMapperFactory().getMapper(Child.class).bindToNew().populate(root);
            throw new AssertionError("Expected an error for an uninitialized property");
        } catch (ObjectMappingException expected) {
            if (!expected.getMessage().contains("missing")) throw expected;
        }
        try {
            options.getObjectMapperFactory().getMapper(InvalidSettingPath.class);
            throw new AssertionError("Accepted an empty property path");
        } catch (ObjectMappingException expected) {
            if (!expected.getMessage().contains("invalid")) throw expected;
        }
        Failing failing = new Failing();
        root.getNode("broken").setValue("value");
        try {
            options.getObjectMapperFactory().getMapper(Failing.class).bind(failing).populate(root);
            throw new AssertionError("Swallowed a property setter failure");
        } catch (ObjectMappingException expected) {
            if (expected.getCause() != failing.failure || !expected.getMessage().contains("broken")) throw expected;
        }
    }

    private static void checkDefaultNameAndFieldAccess(ConfigurationOptions options) throws Exception {
        DefaultName value = new DefaultName();
        SimpleCommentedConfigurationNode mapped = SimpleCommentedConfigurationNode.root(options);
        options.getObjectMapperFactory().getMapper(DefaultName.class).bind(value).serialize(mapped);
        if (!"derived".equals(mapped.getNode("derivedName").getString())) {
            throw new AssertionError("Did not derive a property path from the field name");
        }

        Field field = DefaultName.class.getDeclaredField("derivedName");
        SimpleCommentedConfigurationNode direct = SimpleCommentedConfigurationNode.root(options);
        new PropertyFieldData(field, null).serializeTo(value, direct);
        if (!"derived".equals(direct.getString())) {
            throw new AssertionError("PropertyFieldData could not access a private field");
        }
    }
}
