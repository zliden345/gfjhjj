package com.junglepatron.sun;

import com.junglepatron.JungleMod;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;
import java.util.*;

/** Всё «солнечное»: предметы, мобы, добыча из сундуков, свечение и бонусы аксессуаров. */
public final class Sun {
    public static Item PARTICLE, CHARM, STAFF, SWORD, AMULET, HOPPER_ITEM;
    public static EntityType<SunGhoulEntity> GHOUL;
    public static EntityType<SunKnightEntity> KNIGHT;
    public static EntityType<SunHopperEntity> HOPPER;

    private static final Map<UUID, Light> LIGHTS = new HashMap<>();
    private static final Map<UUID, Integer> SENT = new HashMap<>();
    private record Light(ServerWorld world, BlockPos pos) {}

    public static void register() {
        PARTICLE = JungleMod.item("sun_particle", Item::new, new Item.Settings().rarity(Rarity.UNCOMMON));
        CHARM = JungleMod.item("sun_charm", SunCharmItem::new, new Item.Settings().maxCount(1).rarity(Rarity.EPIC));
        STAFF = JungleMod.item("golden_staff", SunStaffItem::new, new Item.Settings().maxDamage(250).rarity(Rarity.RARE));
        TagKey<Item> repair = TagKey.of(RegistryKeys.ITEM, JungleMod.id("repairs_sun"));
        ToolMaterial material = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1200, 7.0f, 2.0f, 14, repair);
        SWORD = JungleMod.item("sun_sword", s -> new SwordItem(material, 3f, -2.4f, s), new Item.Settings().rarity(Rarity.RARE));
        AMULET = JungleMod.item("solar_amulet", s -> new AccessoryItem(Accessories.BODY, s),
            new Item.Settings().maxCount(1).rarity(Rarity.RARE));
        HOPPER_ITEM = JungleMod.item("hopper_charm", s -> new AccessoryItem(Accessories.FEET, s),
            new Item.Settings().maxCount(1).rarity(Rarity.RARE));

        GHOUL = JungleMod.entity("sun_ghoul", EntityType.Builder.<SunGhoulEntity>create(SunGhoulEntity::new,
            SpawnGroup.MONSTER).dimensions(0.6f, 1.95f).maxTrackingRange(8));
        KNIGHT = JungleMod.entity("sun_knight", EntityType.Builder.<SunKnightEntity>create(SunKnightEntity::new,
            SpawnGroup.MONSTER).dimensions(0.6f, 1.95f).maxTrackingRange(8));
        HOPPER = JungleMod.entity("sun_hopper", EntityType.Builder.<SunHopperEntity>create(SunHopperEntity::new,
            SpawnGroup.MONSTER).dimensions(0.7f, 1.3f).maxTrackingRange(8));
        FabricDefaultAttributeRegistry.register(GHOUL, SunGhoulEntity.attributes());
        FabricDefaultAttributeRegistry.register(KNIGHT, SunKnightEntity.attributes());
        FabricDefaultAttributeRegistry.register(HOPPER, SunHopperEntity.attributes());

        chestLoot();
        PayloadTypeRegistry.playS2C().register(SunPackets.Heat.ID, SunPackets.Heat.CODEC);
        PayloadTypeRegistry.playS2C().register(SunPackets.Worn.ID, SunPackets.Worn.CODEC);
        Heatwave.register();

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 4 != 0) return;
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                bonuses(p);
                light(p);
                sync(p, server.getTicks() % 40 == 0);
            }
        });
        // Аксессуары переносятся после смерти при keepInventory и при возвращении из Края.
        ServerPlayerEvents.COPY_FROM.register((old, fresh, alive) -> {
            if (alive || old.getServerWorld().getGameRules().getBoolean(GameRules.KEEP_INVENTORY))
                for (int i = 0; i < 4; i++)
                    Accessories.of(fresh).setStack(i, Accessories.of(old).getStack(i).copy());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            clearLight(handler.player.getUuid());
            SENT.remove(handler.player.getUuid());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            new ArrayList<>(LIGHTS.keySet()).forEach(Sun::clearLight);
            SENT.clear();
        });
    }

    private static void chestLoot() {
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            String path = key.getValue().getPath();
            if (!source.isBuiltin() || !key.getValue().getNamespace().equals("minecraft")) return;
            float chance = path.startsWith("chests/bastion_") || path.equals("chests/nether_bridge")
                || path.equals("chests/desert_pyramid") ? 0.2f : path.startsWith("chests/village/") ? 0.02f : 0f;
            if (chance > 0) table.pool(LootPool.builder()
                .conditionally(RandomChanceLootCondition.builder(chance))
                .with(ItemEntry.builder(CHARM)));
        });
    }

    private static void bonuses(ServerPlayerEntity p) {
        boolean amulet = Accessories.of(p).getStack(Accessories.BODY).isOf(AMULET);
        boolean hopper = Accessories.of(p).getStack(Accessories.FEET).isOf(HOPPER_ITEM);
        modifier(p, EntityAttributes.MOVEMENT_SPEED, "amulet_speed", 0.15,
            EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, amulet);
        modifier(p, EntityAttributes.JUMP_STRENGTH, "hopper_jump", 0.22,
            EntityAttributeModifier.Operation.ADD_VALUE, hopper);
        modifier(p, EntityAttributes.SAFE_FALL_DISTANCE, "hopper_fall", 5,
            EntityAttributeModifier.Operation.ADD_VALUE, hopper);
    }

    private static void modifier(ServerPlayerEntity p, RegistryEntry<EntityAttribute> attribute, String name,
                                 double value, EntityAttributeModifier.Operation op, boolean on) {
        EntityAttributeInstance instance = p.getAttributeInstance(attribute);
        if (instance == null) return;
        if (!on) instance.removeModifier(JungleMod.id(name));
        else if (!instance.hasModifier(JungleMod.id(name)))
            instance.addTemporaryModifier(new EntityAttributeModifier(JungleMod.id(name), value, op));
    }

    /** Свечение: невидимый блок света следует за игроком с солнечным мечом или амулетом. */
    private static void light(ServerPlayerEntity p) {
        boolean shines = p.isAlive() && !p.isSpectator() && (p.getEquippedStack(EquipmentSlot.MAINHAND).isOf(SWORD)
            || p.getEquippedStack(EquipmentSlot.OFFHAND).isOf(SWORD)
            || Accessories.of(p).getStack(Accessories.BODY).isOf(AMULET));
        ServerWorld world = p.getServerWorld();
        BlockPos pos = BlockPos.ofFloored(p.getX(), p.getEyeY(), p.getZ());
        Light old = LIGHTS.get(p.getUuid());
        if (shines && old != null && old.world == world && old.pos.equals(pos)) return;
        clearLight(p.getUuid());
        if (shines && world.getBlockState(pos).isAir()) {
            world.setBlockState(pos, Blocks.LIGHT.getDefaultState(), 2);
            LIGHTS.put(p.getUuid(), new Light(world, pos));
        }
    }

    private static void clearLight(UUID player) {
        Light light = LIGHTS.remove(player);
        if (light != null && light.world.getBlockState(light.pos).isOf(Blocks.LIGHT))
            light.world.setBlockState(light.pos, Blocks.AIR.getDefaultState(), 2);
    }

    /** Сообщает всем клиентам, какие аксессуары надеты на игроке. */
    private static void sync(ServerPlayerEntity p, boolean force) {
        int mask = 0;
        if (Accessories.of(p).getStack(Accessories.BODY).isOf(AMULET)) mask |= 1;
        if (Accessories.of(p).getStack(Accessories.FEET).isOf(HOPPER_ITEM)) mask |= 2;
        Integer last = SENT.put(p.getUuid(), mask);
        if (!force && last != null && last == mask) return;
        for (ServerPlayerEntity viewer : p.getServer().getPlayerManager().getPlayerList())
            ServerPlayNetworking.send(viewer, new SunPackets.Worn(p.getId(), mask));
    }
}
