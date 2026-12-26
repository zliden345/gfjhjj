package com.junglepatron;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.*;
import net.minecraft.item.equipment.*;
import net.minecraft.registry.*;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import java.util.*;
import java.util.function.Function;

public class JungleMod implements ModInitializer {
    public static final String ID = "junglepatron";

    private static final List<Item> ALL = new ArrayList<>();
    private static final Set<Item> SCALE_TOOLS = new HashSet<>();

    public static Item SCALE, FANG, BLADE, HELMET, CHESTPLATE, LEGGINGS, BOOTS, ALTAR_ITEM;
    public static Block ALTAR;
    public static EntityType<PatronEntity> PATRON;
    public static EntityType<BladeEntity> BLADE_ENTITY;
    public static EntityType<VenomEntity> VENOM;

    public static Identifier id(String path) { return Identifier.of(ID, path); }

    public static Item item(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, id(name));
        Item item = Registry.register(Registries.ITEM, key, factory.apply(settings.registryKey(key)));
        ALL.add(item);
        return item;
    }

    public static <T extends Entity> EntityType<T> entity(String name, EntityType.Builder<T> builder) {
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, id(name));
        return Registry.register(Registries.ENTITY_TYPE, key, builder.build(key));
    }

    @Override
    public void onInitialize() {
        RegistryKey<Block> altarKey = RegistryKey.of(RegistryKeys.BLOCK, id("snake_altar"));
        ALTAR = Registry.register(Registries.BLOCK, altarKey, new AltarBlock(AbstractBlock.Settings.create()
            .registryKey(altarKey).strength(30f, 1200f).requiresTool().nonOpaque()
            .sounds(BlockSoundGroup.STONE)
            .luminance(state -> state.get(AltarBlock.LIT) ? 13 : 0)));
        ALTAR_ITEM = item("snake_altar", s -> new BlockItem(ALTAR, s), new Item.Settings().useBlockPrefixedTranslationKey());

        SCALE = item("scale", Item::new, new Item.Settings().rarity(Rarity.RARE));
        FANG = item("patron_fang", Item::new, new Item.Settings().rarity(Rarity.EPIC));
        BLADE = item("venom_blade", Item::new, new Item.Settings().maxDamage(1561).rarity(Rarity.EPIC));

        TagKey<Item> repair = TagKey.of(RegistryKeys.ITEM, id("repairs_scale"));
        // Прочность, скорость, урон и зачаровываемость как у алмаза.
        ToolMaterial tool = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1561, 8.0f, 3.0f, 10, repair);
        SCALE_TOOLS.add(item("scale_sword", s -> new SwordItem(tool, 3f, -2.4f, s), new Item.Settings()));
        SCALE_TOOLS.add(item("scale_pickaxe", s -> new PickaxeItem(tool, 1f, -2.8f, s), new Item.Settings()));
        SCALE_TOOLS.add(item("scale_axe", s -> new AxeItem(tool, 5f, -3.0f, s), new Item.Settings()));
        SCALE_TOOLS.add(item("scale_shovel", s -> new ShovelItem(tool, 1.5f, -3.0f, s), new Item.Settings()));
        SCALE_TOOLS.add(item("scale_hoe", s -> new HoeItem(tool, -3f, 0f, s), new Item.Settings()));

        Map<EquipmentType, Integer> defense = Map.of(EquipmentType.HELMET, 3, EquipmentType.CHESTPLATE, 8,
            EquipmentType.LEGGINGS, 6, EquipmentType.BOOTS, 3, EquipmentType.BODY, 11);
        ArmorMaterial armor = new ArmorMaterial(33, defense, 10, SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, 2.0f, 0.0f,
            repair, RegistryKey.of(EquipmentAssetKeys.REGISTRY_KEY, id("scale")));
        HELMET = item("scale_helmet", s -> new ArmorItem(armor, EquipmentType.HELMET, s), new Item.Settings());
        CHESTPLATE = item("scale_chestplate", s -> new ArmorItem(armor, EquipmentType.CHESTPLATE, s), new Item.Settings());
        LEGGINGS = item("scale_leggings", s -> new ArmorItem(armor, EquipmentType.LEGGINGS, s), new Item.Settings());
        BOOTS = item("scale_boots", s -> new ArmorItem(armor, EquipmentType.BOOTS, s), new Item.Settings());

        PATRON = entity("jungle_patron", EntityType.Builder.<PatronEntity>create(PatronEntity::new, SpawnGroup.MONSTER)
            .dimensions(2.2f, 3.4f).maxTrackingRange(10));
        FabricDefaultAttributeRegistry.register(PATRON, PatronEntity.attributes());
        BLADE_ENTITY = entity("venom_blade", EntityType.Builder.<BladeEntity>create(BladeEntity::new, SpawnGroup.MISC)
            .dimensions(0.5f, 0.5f).maxTrackingRange(8).trackingTickInterval(1).disableSaving());
        VENOM = entity("venom", EntityType.Builder.<VenomEntity>create(VenomEntity::new, SpawnGroup.MISC)
            .dimensions(0.4f, 0.4f).maxTrackingRange(8).trackingTickInterval(2));

        Registry.register(Registries.ITEM_GROUP, id("main"), FabricItemGroup.builder()
            .displayName(Text.translatable("itemGroup.junglepatron"))
            .icon(() -> new ItemStack(FANG))
            .entries((context, entries) -> ALL.forEach(entries::add))
            .build());

        PayloadTypeRegistry.playC2S().register(ThrowPayload.ID, ThrowPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ThrowPayload.ID,
            (payload, context) -> BladeEntity.tryThrow(context.player()));

        ServerLivingEntityEvents.AFTER_DAMAGE.register((target, source, base, taken, blocked) -> {
            if (blocked || !(source.getAttacker() instanceof LivingEntity attacker) || attacker == target) return;
            // Оружие из чешуи отравляет цель при ударе в ближнем бою.
            if (source.getSource() == attacker && SCALE_TOOLS.contains(attacker.getMainHandStack().getItem()))
                poison(target, attacker, 100);
            // Полный сет брони отравляет того, кто бьёт.
            if (fullSet(target)) poison(attacker, target, 100);
        });

        com.junglepatron.sun.Sun.register();
        Glade.register();
    }

    public static void poison(LivingEntity victim, Entity source, int ticks) {
        victim.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, ticks, 1), source);
    }

    private static boolean fullSet(LivingEntity e) {
        return e.getEquippedStack(EquipmentSlot.HEAD).isOf(HELMET)
            && e.getEquippedStack(EquipmentSlot.CHEST).isOf(CHESTPLATE)
            && e.getEquippedStack(EquipmentSlot.LEGS).isOf(LEGGINGS)
            && e.getEquippedStack(EquipmentSlot.FEET).isOf(BOOTS);
    }
}
