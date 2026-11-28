package com.hbm_m.datagen;
import static com.hbm_m.block.ModBlocks.ENABLED_INGOT_BLOCKS;
import static com.hbm_m.block.ModBlocks.getIngotBlock;

//? if forge {
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.lib.RefStrings;

import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.data.LanguageProvider;

public class ModLanguageProvider extends LanguageProvider {
    // 1. Создаем НАШЕ СОБСТВЕННОЕ поле для хранения языка
    private final String locale;

    public ModLanguageProvider(PackOutput output, String locale) {
        super(output, RefStrings.MODID, locale);
        // 2. Сохраняем язык в наше поле при создании объекта
        this.locale = locale;
    }

    private void addIngotPowderTranslations(Set<ResourceLocation> translatedPowders) {
        for (ModIngots ingot : ModIngots.values()) {
            if (ModItems.getPowder(ingot) != null) {
                var powder = ModItems.getPowder(ingot);
                if (!translatedPowders.contains(powder.getId())) {
                    add(powder.get(), buildPowderName(ingot, false));
                }
            }
            ModItems.getTinyPowder(ingot).ifPresent(tiny ->
                    add(tiny.get(), buildPowderName(ingot, true)));
        }

        if ("ru_ru".equals(this.locale)) {
            add(ModItems.DUST.get(), "Пыль");
            add(ModItems.DUST_TINY.get(), "Малая кучка пыли");
            add(ModItems.FALLOUT.get(), "Куча радиоактивных осадков");
        } else {
            add(ModItems.DUST.get(), "Dust");
            add(ModItems.DUST_TINY.get(), "Tiny Dust");
            add(ModItems.FALLOUT.get(), "Pile of Fallout");
        }
    }

    private String buildPowderName(ModIngots ingot, boolean tiny) {
        String base = ingot.getTranslation(this.locale);
        if (base == null || base.isBlank()) {
            base = formatName(ingot.getName());
        }

        String result = base;
        if ("ru_ru".equals(this.locale)) {
            String replaced = result.replace("Слиток", "Порошок").replace("слиток", "порошок");
            if (replaced.equals(result)) {
                replaced = "Порошок " + result;
            }
            result = replaced.trim();
            if (tiny) {
                result = "Малая кучка " + result;
            }
        } else {
            String replaced = result.replace("Ingot", "Powder").replace("ingot", "powder");
            if (replaced.equals(result)) {
                replaced = result + " Powder";
            }
            result = replaced.trim();
            if (tiny) {
                result = "Tiny Pile of " + result;
            }
        }

        return result;
    }

    private void addAcceleratorTranslations(boolean ru) {
        add("entity.hbm_m.entity_mob_mask_man", ru ? "Человек в маске" : "The Mask Man");
        add("entity.hbm_m.entity_cyber_crab", ru ? "Киберкраб" : "Cyber Crab");
        add("entity.hbm_m.natural_meteor", ru ? "Метеор" : "Natural Meteor");
        add("subtitles.hbm_m.natural_meteor_fall", ru ? "Метеор падает" : "Meteor falls");
        add("subtitles.hbm_m.corrupted_broadcast", ru ? "Искажённое вещание" : "Corrupted signal crackles");
        add("subtitles.hbm_m.creeper_pin_pull", ru ? "Запал крипера извлечён" : "Creeper fuse pulled");
        add("death.attack.broadcast", ru ? "%1$s погиб от искажённого сигнала" : "%1$s succumbed to a corrupted broadcast");
        add("death.attack.meteorite", ru ? "%1$s погиб от падения метеорита" : "%1$s was struck by a meteor");
        add("subtitles.hbm_m.cyber_crab", ru ? "Киберкраб трещит" : "Cyber Crab crackles");
        add("subtitles.hbm_m.cyber_crab_shot", ru ? "Киберкраб стреляет" : "Cyber Crab fires");
        add("entity.hbm_m.boss_shot", ru ? "Снаряд босса" : "Boss Projectile");
        add("entity.hbm_m.entity_balls_o_tron_prime", "Balls-O-Tron Prime");
        add("message.hbm_m.worm_summon_failed", ru ? "Нужно больше места и уровень сложности выше мирного." : "Balls-O-Tron Prime needs open space and a non-Peaceful difficulty.");
        add("subtitles.hbm_m.worm_laser", ru ? "Лазер Баллс-О-Трона" : "Balls-O-Tron Prime fires a laser");
        add("message.hbm_m.mask_man.approach", ru ? "Человек в маске приближается." : "The Mask Man draws near.");
        add("message.hbm_m.mask_man.arrived", ru ? "Человек в маске пришёл за новой жертвой." : "The Mask Man is about to claim another victim.");
        add("message.hbm_m.mask_man.failed", ru ? "Человек в маске сегодня не смог прийти." : "The Mask Man could not find room to appear.");
        add("subtitles.hbm_m.mask_man_burst", ru ? "Человек в маске стреляет очередью" : "The Mask Man fires a burst");
        add("subtitles.hbm_m.mask_man_orb", ru ? "Человек в маске выпускает сферу" : "The Mask Man launches an orb");
        add("subtitles.hbm_m.mask_man_rocket", ru ? "Человек в маске запускает ракету" : "The Mask Man fires a rocket");
        add("advancements.hbm_m.mask_man.title", ru ? "Кто за маской?" : "The Mask Man");
        add("advancements.hbm_m.mask_man.description", ru ? "Победите человека в маске." : "Defeat the Mask Man.");
        add(ModItems.SINGULARITY_COUNTER_RESONANT.get(), ru ? "Контррезонансная сингулярность" : "Counter-Resonant Singularity");
        add(ModItems.SINGULARITY_SUPER_HEATED.get(), ru ? "Перегретая сингулярность" : "Superheated Singularity");
        add(ModItems.SINGULARITY_SPARK.get(), ru ? "Искра сингулярности" : "Singularity Spark");
        add("jei.hbm_m.accelerator.antischrabidium", ru
                ? "При импульсе 400 столкните две капсулы антиматерии и соберите продукт в пустую капсулу. Настройте жидкостный бак на антишрабидий. Поместите капсулу в слот слива, а пустую стальную ячейку — в слот заполнения. Переносится ровно 1000 мВ."
                : "Collide two Antimatter Capsules at 400 momentum and collect the result in an empty particle capsule. Set an HBM Fluid Tank to Antischrabidium. Put the filled capsule in the drain slot and an empty steel cell in the filling slot. The transfer uses exactly 1,000 mB.");
        add(ModItems.WIRE_DENSE_NIOBIUM.get(), ru ? "Толстый ниобиевый провод" : "Dense Niobium Wire");
        add(ModItems.PA_COIL_GOLD.get(), ru ? "Золотая катушка ускорителя" : "Gold Accelerator Coil");
        add(ModItems.PA_COIL_NIOBIUM.get(), ru ? "Ниобиевая катушка ускорителя" : "Niobium Accelerator Coil");
        add(ModItems.PA_COIL_BSCCO.get(), ru ? "Катушка БСКМО" : "BSCCO Accelerator Coil");
        add(ModItems.PA_COIL_CHLOROPHYTE.get(), ru ? "Хлорофитовая катушка ускорителя" : "Chlorophyte Accelerator Coil");
        String[][] lines = {
                {"stop", "Disable source", "Выключить"},
                {"start", "Enable source", "Включить"},
                {"route_0", "Low: %s", "Низ.: %s"}, {"route_1", "High: %s", "Выс.: %s"},
                {"route_2", "RS: %s", "КС: %s"},
                {"direction.north", "N", "С"}, {"direction.east", "E", "В"},
                {"direction.south", "S", "Ю"}, {"direction.west", "W", "З"},
                {"power", "Power: %s / %s HE", "Энергия: %s / %s HE"},
                {"coolant", "PFM: %s cold / %s warm", "ПФМ: %s хол. / %s тёпл."},
                {"temperature", "Temperature: %s K", "Температура: %s К"},
                {"beam", "Momentum %s  |  Spread %s", "Импульс %s  |  Разброс %s"},
                {"threshold", "Route threshold: %s", "Порог маршрута: %s"},
                {"feed", "Feedstock", "Сырьё"}, {"shells", "Empty capsules", "Капсулы"},
                {"output", "Output", "Выход"}, {"coil", "Magnet coil", "Катушка"},
                {"state.idle", "Ready for input", "Ожидание сырья"},
                {"state.disabled", "Disabled", "Выключен"},
                {"state.in_flight", "Beam in flight", "Пучок в пути"},
                {"state.waiting_chunk", "Waiting for the line to load", "Ожидание загрузки линии"},
                {"state.gap", "Gap in the beamline", "Разрыв в линии"},
                {"state.wrong_direction", "Check module facings", "Проверьте ориентацию"},
                {"state.failed", "Beam failed", "Пучок потерян"},
                {"state.waiting_output", "Waiting for detector", "Ожидание детектора"},
                {"state.success", "Collision collected", "Продукт получен"},
                {"state.step_limit", "Beam travel limit reached", "Достигнут предел пути"},
                {"reason.no_cooling", "Cool to 123 K first", "Охладите до 123 К"},
                {"reason.no_power", "Insufficient power", "Недостаточно энергии"},
                {"reason.no_coil", "Install a magnet coil", "Вставьте катушку"},
                {"reason.overspeed", "Coil momentum limit", "Превышен предел катушки"},
                {"reason.defocused", "Focus the beam first", "Сфокусируйте пучок"},
                {"reason.unknown_recipe", "Unsupported collision", "Неизвестное столкновение"},
                {"reason.underspeed", "Insufficient momentum", "Недостаточный импульс"},
                {"reason.no_container", "Load empty capsules", "Нужны пустые капсулы"},
                {"reason.output_blocked", "Clear the output slots", "Освободите выходные слоты"}
        };
        for (String[] line : lines) add("gui.hbm_m.accelerator." + line[0], line[ru ? 2 : 1]);
    }

    private String formatName(String name) {
        return Arrays.stream(name.replace('.', '_').split("_"))
                .filter(part -> !part.isEmpty())
                .map(part -> Character.toUpperCase(part.charAt(0)) + part.substring(1))
                .collect(Collectors.joining(" "));
    }
    private void addIngotBlockTranslations(Set<ResourceLocation> translatedBlocks) {
        for (ModIngots ingot : ModIngots.values()) {
            if (ENABLED_INGOT_BLOCKS.contains(ingot.getName())) {
                RegistrySupplier<Block> block = getIngotBlock(ingot);
                if (block != null && !translatedBlocks.contains(block.getId())) {
                    add(block.get(), buildBlockName(ingot));
                }
            }
        }
        // Можно добавить перевод для русской локали по умолчанию для общих блоков, если нужно
    }

    // Метод формирования имени блока с переводом
    private String buildBlockName(ModIngots ingot) {
        String base = ingot.getTranslation(this.locale);
        if (base == null || base.isBlank()) {
            base = formatName(ingot.getName());
        }

        if ("ru_ru".equals(this.locale)) {
            // Для русского языка заменяем "слиток" на "блок", либо добавляем приставку "Блок"
            String replaced = base.replace("Слиток", "Блок").replace("слиток", "блок");
            if (replaced.equals(base)) {
                replaced = "Блок " + base;
            }
            return replaced.trim();
        } else {
            // Для английского - добавляем приставку "Block" или заменяем "Ingot" на "Block"
            String replaced = base.replace("Ingot", "Block").replace("ingot", "block");
            if (replaced.equals(base)) {
                replaced = base + " Block";
            }
            return replaced.trim();
        }
    }

    /** Тултипы меню конфигурации (ConfigScreen) — единый блок для обеих локалей.
     *  Базовые config.hbm_m.* ключи (title/tab.client/.../restart.*) уже добавляются
     *  ниже в switch по локали — здесь только недостающие .tooltip-строки. */
    private void addConfigTranslations() {
        addSolidFuelHeaterConfigTranslations();
        if ("ru_ru".equals(this.locale)) {
            add("config.hbm_m.tab.client.tooltip", "Клиентские настройки — хранятся локально в client.json");
            add("config.hbm_m.tab.server.tooltip", "Серверные настройки. Доступны в одиночной игре или с правами оператора.");
            add("config.hbm_m.category.general.tooltip", "Общие тумблеры мода (радиация, MOTD).");
            add("config.hbm_m.category.world_effects.tooltip", "Эффекты мира (радиоактивный туман, следы порчи).");
            add("config.hbm_m.category.weapons.tooltip", "Поведение оружия и падение предметов.");
            add("config.hbm_m.category.player.tooltip", "Пороги радиации игрока.");
            add("config.hbm_m.category.chunk.tooltip", "Движок радиации чанков.");
            add("config.hbm_m.category.machines.tooltip", "Настройка механизмов и мультиблоков.");
            add("config.hbm_m.category.nukes.tooltip", "Радиусы взрывов ядерных устройств.");
            add("config.hbm_m.category.explosions.tooltip", "Движок взрывов и радиоактивные осадки.");
            add("config.hbm_m.category.missile_track.tooltip", "Сетевое отслеживание ракет.");
            add("config.hbm_m.category.debug.tooltip", "Отладочный рендер и логирование.");
            add("config.hbm_m.category.rendering.tooltip", "Клиентские опции рендеринга.");
            add("config.hbm_m.category.overlay.tooltip", "Экранные оверлеи (пиксельный эффект, подсветка).");
        } else {
            add("config.hbm_m.tab.client.tooltip", "Client-side settings, stored locally in client.json");
            add("config.hbm_m.tab.server.tooltip", "Server-side settings. Editable in singleplayer or as operator.");
            add("config.hbm_m.category.general.tooltip", "Common mod toggles (radiation, MOTD).");
            add("config.hbm_m.category.world_effects.tooltip", "World-side effects (rad fog, taint trails).");
            add("config.hbm_m.category.weapons.tooltip", "Weapon behaviour and item drops.");
            add("config.hbm_m.category.player.tooltip", "Player radiation thresholds.");
            add("config.hbm_m.category.chunk.tooltip", "Chunk radiation engine.");
            add("config.hbm_m.category.machines.tooltip", "Machine and multiblock tuning.");
            add("config.hbm_m.category.nukes.tooltip", "Explosive radii of nuclear devices.");
            add("config.hbm_m.category.explosions.tooltip", "Explosion engine and fallout.");
            add("config.hbm_m.category.missile_track.tooltip", "Network missile tracking.");
            add("config.hbm_m.category.debug.tooltip", "Debug rendering and logging.");
            add("config.hbm_m.category.rendering.tooltip", "Client rendering options.");
            add("config.hbm_m.category.overlay.tooltip", "Screen overlays (pixel effect, highlight).");
        }
    }

    private void addWatzTranslations(boolean ru){
        add("subtitles.hbm_m.rbmk_explosion",ru?"Взрыв реактора":"Reactor explodes");
        add("block.hbm_m.watz_end",ru?"Корпус WATZ":"WATZ Casing");
        add("block.hbm_m.watz_mud",ru?"Токсичные отходы WATZ":"Toxic WATZ Mud");
        add("item.hbm_m.watz_mud_bucket",ru?"Ведро отходов WATZ":"WATZ Mud Bucket");
        add("tooltip.hbm_m.watz.mud",ru?"Токсичный промышленный разлив. Рекомендуется полный защитный костюм. Собирается пустым ведром.":"Toxic industrial spill. Full hazmat protection recommended. Recover with an empty bucket.");
        add("item.hbm_m.bolt_dura",ru?"Дюрастальной болт":"Durasteel Bolt");
        add("item.hbm_m.ingot_hes",ru?"Слиток высокообогащённого шрабидия":"Highly Enriched Schrabidium Ingot");
        add("item.hbm_m.ingot_les",ru?"Слиток низкообогащённого шрабидия":"Low-Enriched Schrabidium Ingot");
        add("gui.hbm_m.watz.heat",ru?"Тепло: %s TU":"Heat: %s TU");
        add("gui.hbm_m.watz.flux",ru?"Нейтронный поток: %s":"Neutron flux: %s");
        add("gui.hbm_m.watz.lock",ru?"Запомнить типы таблеток для ввода/вывода. Это не выключатель реактора.":"Lock pellet kinds for IO. This does not shut down the reactor.");
        add("gui.hbm_m.watz.unlock",ru?"Разблокировать фильтры типов таблеток.":"Unlock pellet-kind IO filters.");
        add("tooltip.hbm_m.watz.physical_assembly",ru?"Соберите сердечник, 36 элементов, 26 охладителей и 48 стянутых корпусов.":"Form from one core, 36 reaction elements, 26 coolers and 48 bolted casings.");
        add("tooltip.hbm_m.watz.unsafe_dismantle",ru?"Перед разборкой выключите насос и охладите всю колонну. Разрушение горячего реактора опасно.":"Switch off the pump and cool the entire stack before dismantling. Breaking a hot reactor is unsafe.");
        add("gui.hbm_m.watz.pump_on",ru?"Насос включён сигналом красного камня.":"Pump enabled by physical redstone power.");
        add("gui.hbm_m.watz.pump_off",ru?"Насос выключен. Для извлечения свежих таблеток нужно охладить всю колонну.":"Pump off. Cool the entire stack before recovering fresh pellets.");
        add("message.hbm_m.watz.assembled",ru?"Сегмент WATZ собран.":"WATZ segment assembled.");
        add("message.hbm_m.watz.incomplete",ru?"Нужны 36 реакционных элементов, 26 охладителей, 48 стянутых корпусов и сердечник.":"Requires 36 reaction elements, 26 coolers, 48 bolted casings and one core.");
        add("tooltip.hbm_m.watz.kind",ru?"Тип WATZ: %s":"WATZ kind: %s");
        add("tooltip.hbm_m.watz.remaining",ru?"Остаток: %s / %s реакций":"Remaining: %s / %s reaction units");
        add("tooltip.hbm_m.watz.passive",ru?"Начальный нейтронный поток: %s":"Base fission rate: %s");
        add("tooltip.hbm_m.watz.heat",ru?"Тепло на единицу потока: %s TU":"Heat per flux: %s TU");
        add("tooltip.hbm_m.watz.recovery",ru?"Отработавшая таблетка сохраняет тип. Используйте доступный рецепт PUREX.":"Spent pellet retains its kind. Use its available PUREX reprocessing recipe.");
        add("tooltip.hbm_m.watz.optional_foreign_source",ru?"NQD/NQR требуют дополнительного внешнего источника; в мире только с HBM добыча пока не определена.":"NQD/NQR require an optional external material source; no HBM-only bootstrap is currently defined.");
        add("jei.hbm_m.watz",ru?"Таблетки реактора WATZ":"WATZ Reactor Pellets");
        add("jei.hbm_m.watz.yield",ru?"Запас: %s реакций":"Yield: %s reaction units");
        add("jei.hbm_m.watz.passive",ru?"Начальный поток: %s":"Base flux: %s");
        add("jei.hbm_m.watz.heat",ru?"Тепло на поток: %s TU":"Heat per flux: %s TU");
        add("jei.hbm_m.watz.no_fe",ru?"Прямой HE нет: отводите горячий теплоноситель.":"No direct HE: use the hot-coolant loop.");
        add("jei.hbm_m.watz.structure",ru?"Один сегмент 7×7×3: 36 реакционных элементов, 26 охладителей, 48 стянутых корпусов и сердечник. Каждый корпус требует 4 дюрастальных болта и болтовёрт. Сегменты ставятся через 3 блока по высоте. Насос над верхним сердечником +3; красный камень +5. Выключите насос и охладите всю колонну перед разборкой.":"One rounded 7×7×3 segment: 36 reaction elements, 26 coolers, 48 bolted casings and one core. Bolt each casing with 4 durasteel bolts and the boltgun. Stack cores 3 blocks apart. Pump at top core +3; redstone at top core +5. Switch off and cool the whole stack before dismantling.");
        add("jei.hbm_m.watz.power",ru?"WATZ вырабатывает горячий теплоноситель, не HE. Используйте теплообменник, котёл и турбину. Блокировка типов таблеток не выключает реактор.":"WATZ produces hot coolant, not HE. Use a heat exchanger, boiler and turbine. Pellet-kind IO locking is not a shutdown control.");
        for(var kind:com.hbm_m.item.industrial.WatzFuelDefinition.values())for(var state:com.hbm_m.item.industrial.WatzPelletItem.State.values()){
            String code=kind.name();String path=com.hbm_m.item.industrial.WatzPellets.path(kind,state);
            add("item.hbm_m."+path,(state==com.hbm_m.item.industrial.WatzPelletItem.State.DEPLETED?(ru?"Отработавшая таблетка WATZ ":"Spent WATZ Pellet "):(ru?"Таблетка WATZ ":"WATZ Pellet "))+code);
        }
        if(ru){add(ModBlocks.STRUCT_WATZ_CORE.get(),"Сердечник реактора WATZ");add(ModBlocks.WATZ_COOLER.get(),"Охладитель WATZ");add(ModBlocks.WATZ_ELEMENT.get(),"Реакционный элемент WATZ");}
    }

    private void addStorageDrumTranslations(boolean ru) {
        add("container.hbm_m.large_turbine", ru ? "Большая паровая турбина" : "Large Steam Turbine");
        add("jei.hbm_m.solar.heat", ru ? "%s тепла на 1 мБ воды" : "%s heat per 1 mB water");
        add("jei.hbm_m.solar.mirrors", ru ? "%s зеркал при полном солнце" : "%s aimed mirrors at full sun");
        add("jei.hbm_m.solar.sunlight", ru ? "Прямое солнце; без HE" : "Direct sunlight; no HE input");
        add("gui.hbm_m.solar.heat", ru ? "Тепло: %s; активных зеркал: %s" : "Heat: %s; active mirrors: %s");
        add("gui.hbm_m.solar.mirror_heat", ru ? "Отраженное тепло: %s" : "Reflected heat: %s");
        add("gui.hbm_m.solar.target", ru ? "Цель: %s, %s, %s" : "Target: %s, %s, %s");
        add("message.hbm_m.solar_tool.selected", ru ? "Солнечный котёл выбран." : "Solar boiler selected.");
        add("message.hbm_m.solar_tool.linked", ru ? "Зеркало направлено на котёл." : "Mirror aimed at the selected boiler.");
        add("message.hbm_m.solar_tool.cleared", ru ? "Наведение зеркала сброшено." : "Mirror target cleared.");
        add("message.hbm_m.solar_tool.select_first", ru ? "Сначала выберите котёл инструментом настройки." : "Select a boiler with the adjustment tool first.");
        add("message.hbm_m.solar_tool.wrong_dimension", ru ? "Котёл находится в другом измерении." : "The selected boiler is in another dimension.");
        add("message.hbm_m.solar_tool.unreachable", ru ? "Цель выше зеркала, в пределах 100 блоков и 45° от вертикали." : "Target must be above, within 100 blocks and 45 degrees of vertical.");
        add("message.hbm_m.solar_tool.invalid_target", ru ? "Выбранный котёл не найден в загруженном чанке." : "The selected boiler is not present in a loaded chunk.");
        add("tooltip.hbm_m.mirror_tool.instructions", ru ? "Выберите котёл ПКМ, затем направьте зеркала ПКМ. Shift+ПКМ по зеркалу сбрасывает цель." : "Right-click a boiler, then right-click mirrors to aim them. Shift-right-click a mirror to clear its target.");
        add("tooltip.hbm_m.mirror_tool.range", ru ? "Дальность 100 блоков; цель сверху, в 45° от вертикали. Нужен прямой солнечный свет." : "Range 100 blocks; target above and within 45 degrees of vertical. Mirrors require direct sunlight.");
        add("tooltip.hbm_m.mirror_tool.target", ru ? "Цель: %s, %s, %s (%s)" : "Target: %s, %s, %s (%s)");
        if (ru) { add(ModBlocks.MACHINE_LARGE_TURBINE.get(), "Большая паровая турбина"); add(ModItems.MIRROR_TOOL.get(), "Инструмент настройки зеркал"); }
        add("gui.hbm_m.turbine.invalid_fluid", ru ? "Нет подходящего выхода охлаждения" : "No compatible cooling output");
        add("gui.hbm_m.chemical_heating.batch", ru ? "Электронагрев: не менее %s HE за цикл." : "Electrical heating: at least %s HE per batch.");
        add("gui.hbm_m.chemical_heating.speed", ru ? "Ускорение повышает минимальную мощность." : "SPEED upgrades raise the minimum power draw.");
        add("gui.hbm_m.chemical_heating.power", ru ? "Экономия энергии не обходит этот минимум." : "POWER upgrades cannot bypass this minimum.");
        add("item.hbm_m.condenser_powered_unlubricated", ru ? "Электроконденсатор без смазки" : "Unlubricated Powered Condenser Assembly");
        add("tooltip.hbm_m.condenser_unlubricated", ru ? "Перед установкой добавьте 4000 мБ смазки на химическом заводе." : "Finish with 4000 mB lubricant in a chemical plant before placement.");
        add("gui.hbm_m.steam_facility.energy", ru ? "Энергия: %s / %s HE" : "Energy: %s / %s HE");
        add("gui.hbm_m.steam_facility.flywheel", ru ? "Маховик: %s / %s HE" : "Flywheel: %s / %s HE");
        add("gui.hbm_m.steam_facility.fluid", ru ? "%s: %s / %s мБ" : "%s: %s / %s mB");
        add("jei.hbm_m.steam_facility", ru ? "Паровые турбины и конденсаторы" : "Steam Turbines and Condensers");
        add("jei.hbm_m.steam_facility.generates", ru ? "Выработка: %s HE" : "Generated: %s HE");
        add("jei.hbm_m.steam_facility.consumes", ru ? "Затраты: %s HE" : "Consumed: %s HE");
        add("jei.hbm_m.steam_facility.operation", ru ? "За одну полную операцию" : "Per complete operation");
        add("container.hbm_m.storage_drum", ru ? "Хранилище ядерных отходов" : "Nuclear Waste Storage Drum");
        add("jei.hbm_m.storage_drum_decay", ru ? "Выдержка ядерных отходов" : "Nuclear Waste Aging");
        add("gui.hbm_m.storage_drum.progress", ru ? "Выдержка: %s / %s тактов" : "Aging: %s / %s ticks");
        add("gui.hbm_m.storage_drum.products", ru ? "Продукты: %s мБ жидкости и %s мБ газа" : "Products: %s mB waste fluid and %s mB waste gas");
        add("jei.hbm_m.storage_drum.info", ru ? "24 отсека по одному предмету. Выдержка сохраняет исходный изотоп и оба жидкостных продукта. Заполненный выход останавливает завершение; переполнения и сброса нет. Готовые предметы и жидкости доступны автоматизации."
                : "24 single-item slots. Aging preserves the source isotope and both fluid coproducts. A blocked output pauses completion without overflow or venting. Completed items and both output fluids support automation.");
        add("text.autoconfig.hbm_m.option.storageDrumLongDecayTicks", ru ? "Выдержка долгоживущих отходов (такты)" : "Long-lived waste aging (ticks)");
        add("text.autoconfig.hbm_m.option.storageDrumLongDecayTicks.@Tooltip", ru ? "Активные такты выдержки полных долгоживущих отходов. Малые фрагменты требуют 1/10 времени. Применяется на сервере без перезапуска."
                : "Loaded aging ticks for one full long-lived waste item. Tiny pieces take one tenth of this duration. Applies live on the server.");
        add("text.autoconfig.hbm_m.option.storageDrumShortDecayTicks", ru ? "Выдержка короткоживущих отходов (такты)" : "Short-lived waste aging (ticks)");
        add("text.autoconfig.hbm_m.option.storageDrumShortDecayTicks.@Tooltip", ru ? "Активные такты выдержки полных короткоживущих отходов; малые фрагменты требуют 1/10, отдельные изотопы — исходные множители. Применяется на сервере без перезапуска."
                : "Loaded aging ticks for one full short-lived waste item. Tiny pieces take one tenth; individual isotopes use their original multipliers. Applies live on the server.");
        if (ru) add(ModBlocks.MACHINE_STORAGE_DRUM.get(), "Барабан для ядерных отходов");
    }

    private void addLaserTranslations(boolean ruResearch) {
        add("tooltip.hbm_m.air_intake.operation", ruResearch ? "Пустой бак: 100 HE -> 1000 мБ воздуха." : "Empty tank: 100 HE -> 1000 mB compressed air.");
        add("tooltip.hbm_m.air_intake.ports", ruResearch ? "Питание и жидкость: восемь боковых портов. Без GUI." : "Power and fluid: eight horizontal ports. No GUI.");
        add("jei.hbm_m.air_intake", ruResearch ? "Воздухозаборник получает воздух из атмосферы. Пустой бак превращает 100 HE в 1000 мБ воздуха; энергия и жидкости подключаются к восьми боковым портам. Полный или частично опустошённый бак не тратит энергию. Воздух перерабатывается в кислород на химическом заводе."
                : "The Air Intake is the atmospheric source for compressed air. An empty tank converts 100 HE into 1000 mB AIR; connect power and fluid handling to its eight horizontal ports. A full or partially drained tank does not spend power. The Chemical Plant separates AIR into oxygen.");
        add("gui.hbm_m.chemical_plant.selection_blocked", ruResearch ? "Верните несовместимые жидкости перед сменой рецепта."
                : "Recover incompatible stored fluids before changing the recipe.");
        add("tooltip.hbm_m.laser_crystal.wavelength", ruResearch ? "%s: %s HE за такт работы лазера" : "%s: %s HE per operating laser tick");
        add("tooltip.hbm_m.laser_crystal.use", ruResearch ? "Установите один кристалл в лазер на свободных электронах." : "Install one crystal in a Free Electron Laser.");
        add("tooltip.hbm_m.laser_crystal.speed", ruResearch ? "Более высокая частота ускоряет совместимое разделение SILEX." : "Higher wavelengths speed up compatible SILEX separation.");
        add("container.hbm_m.silex", ruResearch ? "Лазерное разделение SILEX" : "SILEX Laser Separation");
        add("container.hbm_m.fel", ruResearch ? "Лазер на свободных электронах" : "Free Electron Laser");
        add("subtitles.hbm_m.fel", ruResearch ? "Гул лазера на свободных электронах" : "Free Electron Laser hums");
        add("wavelengths.name.ir", ruResearch ? "ИК" : "IR");
        add("wavelengths.name.visible", ruResearch ? "Видимый" : "Visible");
        add("wavelengths.name.uv", ruResearch ? "УФ" : "UV");
        add("wavelengths.name.gamma", ruResearch ? "Гамма" : "Gamma");
        add("wavelengths.name.drx", ruResearch ? "Дигамма" : "Digamma");
        add("wavelengths.name.null", ruResearch ? "Нет луча" : "No beam");
        add("jei.hbm_m.silex.weight", ruResearch ? "Вес результата: %s/%s. Только один результат за цикл." : "Outcome weight: %s/%s. Only one result per draw.");
        add("jei.hbm_m.silex.solution", ruResearch ? "Раствор: %s мБ/ед." : "Solution: %s mB/feed");
        add("jei.hbm_m.silex.draw", ruResearch ? "%s мБ / %s тактов за цикл" : "%s mB / %s ticks per draw");
        add("jei.hbm_m.silex.laser", ruResearch ? "%s ЛСЭ: %s HE/т" : "%s FEL: %s HE/t");
        add("jei.hbm_m.silex.alternative", ruResearch ? "Один взвешенный результат" : "One weighted result per draw");
        add("gui.hbm_m.fel.off", "OFF");
        add("gui.hbm_m.fel.error", "ERR.");
        add("gui.hbm_m.fel.live", "LIVE");
        add("gui.hbm_m.fel.toggle", ruResearch ? "Переключить лазер на свободных электронах" : "Toggle free-electron laser");
        add("gui.hbm_m.silex.recovery_info", ruResearch ? "Остановить загрузку и разделение. Жидкости можно вернуть баком; растворённый материал сохраняется."
                : "Pause loading and separation. Compatible tanks can recover raw fluid; dissolved material remains safely stored. Resume to continue.");
        add("gui.hbm_m.silex.no_solution", ruResearch ? "Нет растворённого материала" : "No dissolved material");
        add("gui.hbm_m.silex.short_title", "SILEX");
        add("gui.hbm_m.silex.recipe_changed", ruResearch ? "Рецепт изменён. Раствор сохранён; восстановите исходный рецепт для продолжения."
                : "Recipe changed. Solution is retained; restore the original recipe definition to resume.");
        add("gui.hbm_m.silex.paused", ruResearch ? "Разделение остановлено; раствор сохранён" : "Separation paused; dissolved material retained");
        add("gui.hbm_m.silex.external_laser", ruResearch ? "Требуется внешний лазер на свободных электронах" : "Requires an external free-electron laser");
        add("tooltip.hbm_m.typed_waste_source", ruResearch ? "Исходное топливо: %s" : "Source fuel: %s");
        add("tooltip.hbm_m.typed_waste_aged", ruResearch ? "Продукты распада; состав отличается от свежих отходов." : "Decayed products; composition differs from fresh waste.");
        add("tooltip.hbm_m.typed_waste_fresh", ruResearch ? "Продукты деления с известным исходным топливом." : "Fission products with a known fuel source.");
        add("tooltip.hbm_m.typed_waste_silex", ruResearch ? "Изотопное разделение: SILEX с перекисью и внешним лазером." : "Isotope separation: SILEX with peroxide and an external laser.");
        add("tooltip.hbm_m.rbmk_recycling_stage", ruResearch ? "Топливо %s, стадия выгорания %s/4; для переработки в SILEX." : "%s fuel, burnup stage %s/4; recycle in SILEX.");
        add("tooltip.hbm_m.rbmk_recycling_xenon", ruResearch ? "Высокое отравление ксеноном; дополнительный продукт разделения." : "High xenon poisoning; additional separation outcome.");
        add("text.autoconfig.hbm_m.option.enableSimpleCentrifugeByproducts", ruResearch ? "Висмут в простых рецептах центрифуги" : "Simple centrifuge bismuth byproducts");
        add("text.autoconfig.hbm_m.option.enableSimpleCentrifugeByproducts.@Tooltip", ruResearch ? "Исходные рецепты LBSM для золотой и свинцовой руды с получением висмута. Требуется перезапуск сервера."
                : "Use original default LBSM gold/lead ore separation, including bismuth. Disabling preserves standard ore outputs. Requires server restart.");
        add("jei.hbm_m.rbmk_fuel_cycle", ruResearch ? "Топливный цикл РБМК" : "RBMK Fuel Cycle");
        add("jei.hbm_m.rbmk_cycle.assembly", ruResearch ? "8 исходных брикетов; состав v1" : "8 original billets; source v1");
        add("jei.hbm_m.rbmk_cycle.shards", ruResearch ? "8 осколков яйца Гибельного Пламени" : "8 Balefire Egg Shards");
        add("jei.hbm_m.rbmk_cycle.upgrade", ruResearch ? "Нужен новый, остывший стержень" : "Use a fresh, cold Balefire rod");
        add("jei.hbm_m.rbmk_cycle.compatibility", ruResearch ? "Совместимость старых предметов" : "Legacy inventory compatibility");
        add("jei.hbm_m.rbmk_cycle.recovery", ruResearch ? "Только подтверждённый состав" : "Proven original fuel only");
        add("jei.hbm_m.rbmk_cycle.cold", ruResearch ? "Охладить сердечник/оболочку <50 C" : "Cool core and hull below 50 C");
        add("jei.hbm_m.rbmk_cycle.burn", ruResearch ? "Выгорание от 1%; степень и Xe важны" : "At least 1% burned; burnup/Xe matter");
        add("jei.hbm_m.rbmk_cycle.state", ruResearch ? "Выгорание/Xe задают продукты" : "Burnup/Xe determine the pellets");
        ModItems.TYPED_NUCLEAR_WASTE.values().forEach(supplier -> {
            var waste = (com.hbm_m.item.industrial.TypedNuclearWaste.WasteItem) supplier.get();
            var definition = waste.definition;
            String isotope = switch (definition.isotope()) {
                case U235 -> "U-235"; case U233 -> "U-233"; case NP237 -> "Np-237"; case PU239 -> "Pu-239";
                case PU240 -> "Pu-240"; case PU241 -> "Pu-241"; case AM242 -> "Am-242"; case TH232 -> "Th-232"; case SCHRABIDIUM -> "Schrabidium";
            };
            String family = definition.family() == com.hbm_m.item.industrial.TypedNuclearWaste.Family.SHORT
                    ? (ruResearch ? "короткоживущие" : "Short-Lived") : (ruResearch ? "долгоживущие" : "Long-Lived");
            add(waste, ruResearch ? (definition.tiny() ? "Малая порция: " : "") + (definition.depleted() ? "Распавшиеся " : "") + family + " отходы " + isotope
                    : (definition.tiny() ? "Tiny " : "") + (definition.depleted() ? "Decayed " : "") + family + " " + isotope + " Waste");
        });
        ModItems.SPENT_RBMK_PELLETS.values().forEach(supplier -> {
            var pellet = (com.hbm_m.item.rbmk.RBMKFuelCycle.SpentPellet) supplier.get();
            add(pellet, (ruResearch ? "Отработавшая таблетка РБМК " : "Spent RBMK Pellet ") + pellet.kind.name()
                    + " [" + pellet.stage + "/4]" + (pellet.xenon ? " +Xe" : ""));
        });
    }

    private void addOreProcessingTranslations(boolean ruResearch) {
        addCompressorTranslations(ruResearch);
        add("gui.hbm_m.slopper.short_title",ruResearch?"Шлаппер":"Slopper");
        add("container.hbm_m.rotary_furnace",ruResearch?"Вращающаяся печь":"Rotary Furnace");
        add("gui.hbm_m.slopper.recover",ruResearch?"Вернуть воду (пауза)":"Recover water (pause)");
        add("gui.hbm_m.slopper.resume",ruResearch?"Продолжить обработку":"Resume processing");
        add("gui.hbm_m.slopper.recovery_info",ruResearch?"Пауза сохраняет оплаченную работу и дробные доли. Позволяет вернуть оставшуюся воду; шлам не удаляется.":"Pause preserves paid work and fractional ores. Recover retained water; slop is not voided.");
        add("gui.hbm_m.slopper.energy",ruResearch?"%s / %s HE; расход %s HE/т":"%s / %s HE; draw %s HE/t");
        add("gui.hbm_m.slopper.progress",ruResearch?"Обработка: %s / %s тактов":"Processing: %s / %s ticks");
        add("gui.hbm_m.slopper.blades_warning",ruResearch?"Опасно: работающие ножи причиняют тяжёлые травмы. Не вставайте в измельчитель.":"Danger: operating cutters cause severe injury. Keep clear of the shredder.");
        add("death.attack.hbm_m.slopper_blades",ruResearch?"%s попал в ножи рудопромывочной установки":"%s was caught in an Ore Slopper's cutters");
        add("death.attack.hbm_m.slopper_blades.player",ruResearch?"%s попал в ножи рудопромывочной установки, спасаясь от %s":"%s was caught in an Ore Slopper's cutters while escaping %s");
        add("text.autoconfig.hbm_m.option.enableSlopperBladeDamage",ruResearch?"Повреждения от ножей рудопромывочной установки":"Ore Slopper cutter damage");
        add("text.autoconfig.hbm_m.option.enableSlopperBladeDamage.@Tooltip",ruResearch?"Только видимые ножи работающей установки. Применяется на сервере без перезапуска.":"Only the visible cutters of an actively processing machine. Applies live on the server.");
        add("jei.hbm_m.crucible_smelting",ruResearch?"Плавка материалов в тигле":"Crucible Material Smelting");
        add("jei.hbm_m.crucible_smelting.batch",ruResearch?"Точное соотношение: %s → %s мБ":"Exact batch: %s → %s mB");
        add("jei.hbm_m.crucible_smelting.fractions",ruResearch?"Один предмет за цикл; дробные доли сохраняются.":"One item per cycle; fractions saved.");
        add("tooltip.hbm_m.bedrock_ore.invalid",ruResearch?"Нет корректного состава. Получите образец из залежи большой буровой установкой.":"Missing valid composition. Mine a deposit with the large mining drill.");
        add("tooltip.hbm_m.bedrock_ore.density",ruResearch?"%s: %s на образец":"%s: %s per sample");
        add("tooltip.hbm_m.bedrock_fragment.mass",ruResearch?"Сохраняет исходный материал. Выход соответствует исходным квантам вещества.":"Retains its material identity and original material-quanta yield.");
        add("tooltip.hbm_m.bedrock_fragment.melt",ruResearch?"Плавьте в тигле; точное соотношение показано в JEI. Дробный выход сохраняется.":"Smelt in a crucible; see the exact JEI batch. Fractional molten yield is preserved.");
        add("tooltip.hbm_m.bedrock_fragment.recover",ruResearch?"Нет расплава: используйте указанный рецепт восстановления с питанием.":"No molten form: use its documented powered recovery recipe.");
        add("item.hbm_m.powder_bauxite",ruResearch?"Бокситовая пыль":"Bauxite Dust");
        add("item.hbm_m.powder_fire",ruResearch?"Красный фосфор":"Red Phosphorus");
        add("item.hbm_m.ingot_borax",ruResearch?"Слиток буры":"Borax Ingot");
        add("item.hbm_m.ingot_redstone",ruResearch?"Редстоуновый слиток":"Redstone Ingot");
        String[] fragmentRussian={"Железо","Медь","Титан","Боксит","Криолит","Хлорокальцит","Литий","Натрий","Вольфрам","Свинец","Золото","Бериллий","Висмут","Тантал","Кобальт","Редкоземельная руда","Бор","Лантан","Ниобий","Неодим","Стронций","Цирконий","Уран","Торий","Радий","Полоний","Технеций","Уран-238","Уголь","Сера","Бурый уголь","Селитра","Флюорит","Фосфор","Кремний","Редстоун","Киноварь","Содалит","Асбест","Алмаз","Изумруд","Бура","Молизит"};
        for(var kind:com.hbm_m.item.industrial.BedrockOreFragments.Kind.values()){
            String english=switch(kind){case RAREEARTH->"Rare Earth";case TANTALIUM->"Tantalum";case LANTHANIUM->"Lanthanum";case KNO->"Saltpeter";case U238->"Uranium-238";default->kind.id().substring(0,1).toUpperCase(java.util.Locale.ROOT)+kind.id().substring(1);};
            add("item.hbm_m.bedrock_ore_fragment_"+kind.id(),ruResearch?"Фрагмент бедроковой руды: "+fragmentRussian[kind.ordinal()]:"Bedrock Fragment: "+english);
        }
        add("jei.hbm_m.slopper.example",ruResearch?"Пример: выход зависит от NBT.":"Example: NBT-dependent yields.");
        add("jei.hbm_m.slopper.source",ruResearch?"Источник — большая буровая.":"Mine deposits with the large drill.");
        add("jei.hbm_m.slopper.fractions",ruResearch?"Дробные доли сохраняются.":"Fractions persist between cycles.");
        add("jei.hbm_m.slopper.power",ruResearch?"База: 600 т; 200 HE/т":"Base: 600 ticks; 200 HE/t");
        add("jei.hbm_m.slopper.fluid",ruResearch?"1000 мБ воды → 1000 мБ шлама":"1000 mB water → 1000 mB slop");
        add("jei.hbm_m.slopper.upgrades",ruResearch?"Улучшения: скорость и выход.":"Upgrades: speed and yield.");
        if(ruResearch){
            add(ModItems.BEDROCK_ORE_BASE.get(),"Неразделённая бедроковая руда");
            add("item.hbm_m.bedrock_ore.grade.base.name","Бедроковая руда: %s");
            String[] types={"Лёгкие металлы","Тяжёлые металлы","Редкоземельные элементы","Актиниды","Неметаллы","Кристаллы"};
            for(var type:com.hbm_m.worldgen.BedrockOreDensity.Type.values()){
                add("item.hbm_m.bedrock_ore.type."+type.key()+".name",types[type.ordinal()]);
                add(com.hbm_m.item.industrial.ItemBedrockOreBase.outputItem(type),"Бедроковая руда: "+types[type.ordinal()]);
            }
        }
        add("jei.hbm_m.crucible_casting",ruResearch?"Литьё в литейной ёмкости":"Foundry Basin Casting");
        add("gui.hbm_m.rotary.molten",ruResearch?"Расплав %s: %s / %s мБ":"Molten %s: %s / %s mB");
        add("gui.hbm_m.rotary.empty",ruResearch?"пусто":"empty");
        add("gui.hbm_m.rotary.selection_blocked",ruResearch?"Сначала верните оставшуюся технологическую жидкость.":"Recover the retained process fluid before changing its type.");
        add("gui.hbm_m.rotary.fuel",ruResearch?"Топливо: %s / %s тактов обработки":"Fuel: %s / %s processing ticks");
        add("jei.hbm_m.rotary.molten",ruResearch?"Расплав: %s":"Molten: %s");
        add("jei.hbm_m.rotary.steam",ruResearch?"%s мБ пара/т; %s тактов":"%s mB steam/t; %s ticks");
        add("jei.hbm_m.rotary.fuel",ruResearch?"Твёрдое топливо; без HE":"Solid fuel required; no HE");
        add("jei.hbm_m.rotary.cast",ruResearch?"Отлейте в литейной ёмкости. Форма сохраняется.":"Cast in a foundry basin. Mold is reusable.");
    }

    private void addCompressorTranslations(boolean ru){
        addFusionTranslations(ru);
        add("container.hbm_m.compressor",ru?"Компрессор":"Compressor");
        add("gui.hbm_m.compressor.short_title",ru?"Компрессор":"Compressor");
        add("gui.hbm_m.compressor.recover",ru?"Вернуть жидкость (пауза)":"Recover fluid (pause)");
        add("gui.hbm_m.compressor.resume",ru?"Продолжить сжатие":"Resume compression");
        add("gui.hbm_m.compressor.recovery_info",ru?"Пауза сохраняет работу. Жидкость под давлением возвращается только через совместимые трубы HBM.":"Pause preserves paid work. Pressurized contents can be recovered only through pressure-aware HBM pipes.");
        add("gui.hbm_m.compressor.pressure",ru?"Давление: %s PU":"Pressure: %s PU");
        add("gui.hbm_m.compressor.actual_stage","%s → %s PU");
        add("gui.hbm_m.compressor.stage",ru?"Вход %s PU; обычный выход %s PU":"Input %s PU; generic output %s PU");
        add("gui.hbm_m.compressor.energy",ru?"%s / %s HE; расход %s HE/т":"%s / %s HE; draw %s HE/t");
        add("gui.hbm_m.compressor.progress",ru?"Сжатие: %s / %s тактов":"Compression: %s / %s ticks");
        add("jei.hbm_m.compressor.fluid",ru?"%s при %s PU":"%s at %s PU");
        add("jei.hbm_m.compressor.cost",ru?"База: %s т; %s HE/т":"Base: %s ticks; %s HE/t");
        add("jei.hbm_m.compressor.generic",ru?"Обычный режим: 1000 мБ, P → P+1.":"Generic: 1000 mB, P → P+1.");
        add("jei.hbm_m.compressor.native",ru?"Давление сохраняют трубы HBM.":"Pressurized fluid needs HBM pipes.");
        add("jei.hbm_m.compressor.upgrades",ru?"Улучшения: скорость, энергия, разгон.":"Upgrades: speed, power, overdrive.");
        add("subtitles.hbm_m.compressor_stroke",ru?"Ход поршня компрессора":"Compressor piston strikes");
    }

    private void addDarkFusionTranslations(boolean ru) {
        if (ru) {
            add(ModBlocks.DFC_CORE.get(), "Ядро тёмного синтеза");
            add(ModBlocks.DFC_EMITTER.get(), "Излучатель тёмного синтеза");
            add(ModBlocks.DFC_INJECTOR.get(), "Инжектор тёмного синтеза");
            add(ModBlocks.DFC_RECEIVER.get(), "Приёмник тёмного синтеза");
            add(ModBlocks.DFC_STABILIZER.get(), "Стабилизатор тёмного синтеза");
        }
        add("death.attack.ams", ru ? "%1$s попал под выброс тёмного синтеза" : "%1$s was caught in a dark fusion pulse");
        add("death.attack.ams_core", ru ? "%1$s попал в луч тёмного синтеза" : "%1$s stepped into a dark fusion beam");
        add("gui.hbm_m.dfc.apply_setting", ru ? "Применить настройку луча" : "Apply beam setting");
        add("gui.hbm_m.dfc.arm", ru ? "Пуск" : "Arm");
        add("gui.hbm_m.dfc.balance", ru ? "Запуск: %s. Расход: %s. Пик: %s." : "Startup: %s. Sustain: %s. Peak gross: %s.");
        add("gui.hbm_m.dfc.beam", ru ? "Длина луча: %s блок." : "Beam length: %s blocks");
        add("gui.hbm_m.dfc.charge", ru ? "Буфер: %s / %s" : "Buffer: %s / %s");
        add("gui.hbm_m.dfc.core_toggle_help", ru ? "Запустить или остановить реактор. Для зажигания нужны топливо, охлаждение, поле и полный пусковой заряд." : "Arm or stop the reactor. Ignition waits for fuel, cooling, containment, and the full startup charge.");
        add("gui.hbm_m.dfc.detail.coolant", ru ? "Перед пуском подайте криогель в излучатель и приёмник." : "Feed cryogel to the emitter and receiver before firing.");
        add("gui.hbm_m.dfc.detail.fuel", ru ? "Подайте оба вида топлива через инжектор." : "Supply both fuel tanks through the injector.");
        add("gui.hbm_m.dfc.detail.inserts", ru ? "Установите два катализатора и сердечник, а в стабилизатор — линзу." : "Fit two reaction catalysts and a core insert. Fit a lens in the stabilizer.");
        add("gui.hbm_m.dfc.detail.offline", ru ? "Включите ядро и излучатель." : "Arm the core and its emitter to begin.");
        add("gui.hbm_m.dfc.detail.output_full", ru ? "Подключите кабель к приёмнику, чтобы отводить энергию." : "Connect an energy cable to a receiver face to draw its output.");
        add("gui.hbm_m.dfc.detail.running", ru ? "Стабилизированная реакция питает приёмник." : "The stabilized reaction is delivering power to the receiver.");
        add("gui.hbm_m.dfc.detail.setup", ru ? "Расположите излучатель и приёмник по разные стороны ядра. Направьте инжектор и стабилизатор на ядро. Освободите путь лучей." : "Align the emitter and receiver across the core. Aim an injector and stabilizer at the core. Keep every beam path clear.");
        add("gui.hbm_m.dfc.detail.startup_energy", ru ? "Зарядите излучатель и стабилизатор. Пуск требует 400T FE." : "Charge the emitter and stabilizer. Startup uses 400T FE in total.");
        add("gui.hbm_m.dfc.detail.sustain_energy", ru ? "Подайте на излучатель и стабилизатор суммарно 100T FE/т." : "Sustain the emitter and stabilizer with 100T FE/t in total.");
        add("gui.hbm_m.dfc.detail.unstable", ru ? "Снизьте мощность излучателя, восстановите стабилизатор или остановите реакцию." : "Reduce emitter strength, restore the stabilizer, or stop firing.");
        add("gui.hbm_m.dfc.emitter_armed", ru ? "Излучатель готов" : "Emitter armed");
        add("gui.hbm_m.dfc.emitter_offline", ru ? "Излучатель выключен" : "Emitter off");
        add("gui.hbm_m.dfc.emitter_toggle_help", ru ? "Включить или выключить излучатель" : "Switch the emitter on or off");
        add("gui.hbm_m.dfc.empty_tank", ru ? "Пустой бак" : "Empty tank");
        add("gui.hbm_m.dfc.field", ru ? "Поле: %s%%" : "Field: %s%%");
        add("gui.hbm_m.dfc.fuel_beam", ru ? "Луч топлива: %s блок." : "Fuel beam: %s blocks");
        add("gui.hbm_m.dfc.gross", ru ? "Выработка: %s" : "Gross output: %s");
        add("gui.hbm_m.dfc.heat", ru ? "Нагрев: %s%%" : "Heat: %s%%");
        add("gui.hbm_m.dfc.purge_a", ru ? "Слить топл. А" : "Purge fuel A");
        add("gui.hbm_m.dfc.purge_b", ru ? "Слить топл. Б" : "Purge fuel B");
        add("gui.hbm_m.dfc.purge_confirm", ru ? "Подтвердить" : "Confirm purge");
        add("gui.hbm_m.dfc.purge_help", ru ? "Слить содержимое бака инжектора. Нажмите дважды для подтверждения." : "Discard this injector tank’s contents. Click twice to confirm.");
        add("gui.hbm_m.dfc.purge_core_help", ru ? "Остановите реактор перед сливом топлива. Нажмите дважды для подтверждения." : "Stop the reactor before discarding this fuel. Click twice to confirm.");
        add("gui.hbm_m.dfc.purge_short_a", ru ? "Слив А" : "Purge A");
        add("gui.hbm_m.dfc.purge_short_b", ru ? "Слив Б" : "Purge B");
        add("gui.hbm_m.dfc.purge_short_confirm", ru ? "Слить" : "Confirm");
        add("gui.hbm_m.dfc.setting", ru ? "Настройка луча, 1–100%" : "Beam setting, 1–100%");
        add("gui.hbm_m.dfc.status.coolant", ru ? "Нужен криогель" : "Awaiting cryogel");
        add("gui.hbm_m.dfc.status.fuel", ru ? "Нужно топливо" : "Awaiting fuel");
        add("gui.hbm_m.dfc.status.inserts", ru ? "Нужны вставки" : "Install inserts");
        add("gui.hbm_m.dfc.status.offline", ru ? "Выключен" : "Offline");
        add("gui.hbm_m.dfc.status.output_full", ru ? "Выходной буфер полон" : "Output buffer full");
        add("gui.hbm_m.dfc.status.running", ru ? "Работает" : "Running");
        add("gui.hbm_m.dfc.status.setup", ru ? "Проверьте схему" : "Check alignment");
        add("gui.hbm_m.dfc.status.startup_energy", ru ? "Нужен пусковой заряд" : "Awaiting startup charge");
        add("gui.hbm_m.dfc.status.sustain_energy", ru ? "Нужно питание" : "Awaiting sustain power");
        add("gui.hbm_m.dfc.status.unstable", ru ? "Удержание нарушено!" : "Containment failing!");
        add("gui.hbm_m.dfc.stop", ru ? "Стоп" : "Stop");
        add("gui.hbm_m.dfc.tank", ru ? "%s / %s мБ" : "%s / %s mB");
        add("tooltip.hbm_m.dfc.core", ru ? "Расположите излучатель и приёмник по разные стороны ядра. Направьте инжектор и стабилизатор на ядро." : "Align an emitter and receiver across the core. Aim a fuel injector and stabilizer into it.");
        add("tooltip.hbm_m.dfc.emitter", ru ? "Подайте энергию и криогель. Направьте через ядро на приёмник." : "Power and cool with cryogel. Aim through the core at the receiver.");
        add("tooltip.hbm_m.dfc.injector", ru ? "Подаёт два вида топлива в ядро по лучу." : "Feed two reaction fluids into the core along its beam.");
        add("tooltip.hbm_m.dfc.receiver", ru ? "Подайте криогель. Разместите напротив излучателя за ядром и отводите энергию." : "Cool with cryogel. Face the emitter across the core and draw power from the receiver.");
        add("tooltip.hbm_m.dfc.stabilizer", ru ? "Подайте питание, установите линзу и направьте на ядро." : "Power the stabilizer, install a lens, and aim it at the core.");
    }

    private void addFusionConversionTranslations(boolean ru){
        addDarkFusionTranslations(ru);
        addPlasmaForgeTranslations(ru);
        add(ModBlocks.ITER.get(), ru ? "Термоядерный реактор ITER" : "ITER Fusion Reactor");
        add("tooltip.hbm_m.iter.power", ru ? "Запуск: %s FE. Мощность: %s FE/т." : "Startup: %s FE. Output: %s FE/t.");
        add("tooltip.hbm_m.iter.control", ru ? "ПКМ пустой рукой: запуск или остановка." : "Right-click with an empty hand to start or stop.");
        add("gui.hbm_m.iter.charging", ru ? "Заряд ITER: %s / %s FE" : "ITER startup charge: %s / %s FE");
        add("gui.hbm_m.iter.started", ru ? "ITER запущен." : "ITER started.");
        add("gui.hbm_m.iter.stopped", ru ? "ITER остановлен." : "ITER stopped.");
        add("gui.hbm_m.iter.draining", ru ? "Перед запуском заберите %s FE остаточной энергии." : "Draw the remaining %s FE before charging for another start.");
        add(ModItems.WIRE_DENSE_SCHRABIDATE.get(),ru?"Плотный шрабидатный провод":"Dense Schrabidate Wire");
        add("container.hbm_m.fusion_breeder",ru?"Термоядерный бридер":"Fusion Breeder");
        add("gui.hbm_m.fusion_breeder.flux",ru?"Получено: %s нейтронов/т":"Received: %s flux/t");
        add("gui.hbm_m.fusion_breeder.progress",ru?"%s / %s нейтронов; нужно больше порога":"%s / %s flux; must exceed the threshold");
        add("gui.hbm_m.fusion_mhdt.plasma",ru?"Плазма: %s / %s TU/т":"Plasma: %s / %s TU/t");
        add("gui.hbm_m.fusion_mhdt.generated",ru?"Выработано: %s FE/т":"Generated: %s FE/t");
        add("gui.hbm_m.fusion_mhdt.stored",ru?"Запас: %s / %s FE":"Stored: %s / %s FE");
        add("gui.hbm_m.fusion_mhdt.low_plasma",ru?"Мало плазмы для полной скорости ротора":"Plasma below rotor speed threshold");
        add("gui.hbm_m.fusion_mhdt.cooling",ru?"Недостаточное охлаждение":"Insufficient cooling");
        add("tooltip.hbm_m.fusion_mhdt.recovery",ru?"Shift+ПКМ пустой рукой: пауза и возврат жидкостей.":"Sneak-use with an empty hand: pause and recover fluids.");
        add("jei.hbm_m.fusion_breeder.work",ru?"За партию: больше %s нейтронов":"Per batch: more than %s flux");
        add("jei.hbm_m.fusion_breeder.live",ru?"Нужны нейтроны работающего реактора.":"Needs live reactor neutrons.");
        add("jei.hbm_m.fusion_breeder.priority",ru?"Твёрдое сырьё имеет приоритет.":"Solid input takes priority.");
        add("jei.hbm_m.fusion_breeder.recovery",ru?"Пауза позволяет забрать жидкости.":"Pause to recover retained fluids.");
        add("jei.hbm_m.fusion_breeder.reset",ru?"После партии работа сбрасывается.":"Work resets after one batch.");
        add("jei.hbm_m.fusion_mhdt.info",ru?"Живая плазма, не жидкий ингредиент.":"Live plasma, not a fluid ingredient.");
        add("gui.hbm_m.fusion.startup",ru?"Запуск расходует %s FE.":"Startup consumes %s FE.");
        add("jei.hbm_m.fusion_mhdt.ratio",ru?"До %s FE/т от плазмы.":"Up to %s FE/t from plasma.");
        add("jei.hbm_m.fusion_mhdt.coolant",ru?"Холодный ПФМ: %s мБ/т → тёплый.":"Cold PFC: %s mB/t → warm PFC.");
        add("jei.hbm_m.fusion_mhdt.enabled",ru?"Расход хладагента при включении.":"Uses coolant while enabled.");
        add("jei.hbm_m.fusion_mhdt.storage",ru?"Энергия хранится до передачи.":"Generated energy is retained.");
        add("jei.hbm_m.fusion_mhdt.recovery",ru?"Shift+ПКМ: пауза и возврат.":"Sneak-use: pause for recovery.");
    }
    private void addPlasmaForgeTranslations(boolean ru){
        add("container.hbm_m.plasma_forge",ru?"Плазменная кузня":"Plasma Forge");
        add(ModItems.UPGRADE_TEMPLATE.get(),ru?"Основа улучшения":"Upgrade Template");
        add("gui.hbm_m.solderer.progress",ru?"Работа: %s / %s тактов":"Progress: %s / %s ticks");
        add("gui.hbm_m.solderer.collision",ru?"Защита от совпадения рецептов: %s":"Recipe collision prevention: %s");
        add("gui.hbm_m.solderer.collision_hint",ru?"Не запускает сухой рецепт, пока в баке есть жидкость.":"Prevents dry recipes from processing while fluid is retained.");
        add("gui.hbm_m.solderer.reserved",ru?"Слот зарезервирован: эффекты улучшений ещё не перенесены. Старые предметы можно забрать.":"Reserved: upgrade effects are not ported. Existing items can be recovered.");
        add("gui.hbm_m.plasma_forge.selector",ru?"Рецепты кузни":"Forge Recipes");
        add("gui.hbm_m.plasma_forge.search",ru?"Поиск рецептов кузни":"Search forge recipes");
        add("gui.hbm_m.plasma_forge.ignition",ru?"Нужно живой плазмы: %s TU/т":"Live plasma required: %s TU/t");
        add("gui.hbm_m.plasma_forge.cost",ru?"%s тактов; %s HE/т":"%s ticks; %s HE/t");
        add("gui.hbm_m.plasma_forge.fluid",ru?"%s мБ %s при %s PU":"%s mB %s at %s PU");
        add("gui.hbm_m.plasma_forge.blueprint",ru?"Нужен чертёж: %s":"Requires blueprint pool: %s");
        add("gui.hbm_m.plasma_forge.received",ru?"Плазма: %s / %s TU/т":"Plasma: %s / %s TU/t");
        add("gui.hbm_m.plasma_forge.booster",ru?"Изотоп: %s / %s активных тактов":"Isotope: %s / %s active ticks");
        add("gui.hbm_m.plasma_forge.booster_hint",ru?"Изотопный ускоритель: скорость ×4, прежний расход HE/т.":"Booster isotope: 4× speed, unchanged HE/t.");
        add("jei.hbm_m.plasma_forge.cost",ru?"%s т × %s HE/т":"%s t × %s HE/t");
        add("jei.hbm_m.plasma_forge.ignition",ru?"Плазма ≥ %s TU/т":"Plasma ≥ %s TU/t");
        add("jei.hbm_m.plasma_forge.live",ru?"Нужна живая плазма, не FE.":"Needs live plasma, not just FE.");
        add("jei.hbm_m.plasma_forge.booster",ru?"Изотоп: ×4 скорость, те же HE/т.":"Isotope: 4× speed, same HE/t.");
        add("jei.hbm_m.plasma_forge.unpooled",ru?"Чертёж не нужен.":"No blueprint required.");
        add("jei.hbm_m.plasma_forge.pooled",ru?"Чертёж: %s":"Blueprint: %s");
        add(ModItems.CS137_POWDER.get(),ru?"Цезий-137 (порошок)":"Caesium-137 Powder");
        add(ModItems.HEAVY_DUTY_ELEMENT.get(),ru?"Сверхпрочный элемент":"Heavy Duty Element");
        add(ModItems.PLATE_CAST_SCHRABIDATE.get(),ru?"Литая шрабидатная пластина":"Cast Schrabidate Plate");
        add(ModItems.I131_POWDER.get(),ru?"Йод-131 (порошок)":"Iodine-131 Powder");
        add(ModItems.XE135_POWDER.get(),ru?"Ксенон-135 (порошок)":"Xenon-135 Powder");
    }
    private void addFusionTranslations(boolean ru){
        addIcfTranslations(ru);
        addFusionConversionTranslations(ru);
        add("jei.hbm_m.crucible_alloying",ru?"Сплавление в тигле":"Crucible Alloying");
        add("jei.hbm_m.crucible_alloying.batch",ru?"Точных реакций: %s":"Exact reactions: %s");
        add("jei.hbm_m.combination.heat_work",ru?"Работа: %s TU":"Heat work: %s TU");
        add("jei.hbm_m.combination.compat_ticks",ru?"Совместимый рецепт: %s т":"Compatibility recipe: %s t");
        add("jei.hbm_m.combination.source",ru?"Источник тепла нужен снизу.":"Place a heat source below.");
        add("jei.hbm_m.combination.rate",ru?"Скорость зависит от тепла, не FE.":"Speed follows heat, not FE.");
        add("jei.hbm_m.combination.gas",ru?"Жидкость или газ должны помещаться в бак.":"Keep room for the fluid coproduct.");
        add("container.hbm_m.fusion_torus",ru?"Термоядерный реактор":"Fusion Reactor Vessel");
        add("container.hbm_m.fusion_klystron",ru?"Клистрон":"Klystron");
        add("gui.hbm_m.fusion.energy",ru?"%s / %s HE":"%s / %s HE");
        add("gui.hbm_m.fusion.ignition",ru?"Поджиг: %s KyU/т":"Ignition: %s KyU/t");
        add("gui.hbm_m.fusion.thermal",ru?"Плазма: %s TU/т":"Plasma: %s TU/t");
        add("hud.hbm_m.machine_energy", ru ? "Энергия: %s / %s FE" : "Energy: %s / %s FE");
        add("hud.hbm_m.machine_idle", ru ? "Остановлен" : "Idle");
        add("hud.hbm_m.machine_item", "%s × %s");
        add("hud.hbm_m.machine_running", ru ? "Работает" : "Running");
        add("config.jade.plugin_hbm_m.multiblock_details", ru ? "Данные многоблочных машин HBM" : "HBM multiblock details");
        add("gui.hbm_m.fusion.flux",ru?"Нейтронный поток: %s/т":"Neutron flux: %s/t");
        add("gui.hbm_m.fusion.magnet",ru?"Расход: %s HE/т":"Consumption: %s HE/t");
        add("gui.hbm_m.fusion.fuel",ru?"%s мБ/т %s":"%s mB/t %s");
        add("gui.hbm_m.fusion.cycle",ru?"Продукты за %s тактов:":"Coproducts per %s ticks:");
        add("gui.hbm_m.fusion.fraction",ru?"Расход топлива: %s%%":"Fuel consumption: %s%%");
        add("gui.hbm_m.fusion.received",ru?"Получено: %s KyU/т":"Received: %s KyU/t");
        add("gui.hbm_m.fusion.recover",ru?"Остановить синтез для возврата жидкостей. Оплаченная работа сохраняется.":"Pause processing for fluid recovery. Paid work is preserved.");
        add("gui.hbm_m.fusion.resume",ru?"Продолжить работу":"Resume processing");
        add("gui.hbm_m.fusion.recovery_state",ru?"Возврат жидкостей (пауза): %s":"Fluid recovery (paused): %s");
        add("gui.hbm_m.fusion.selector",ru?"Режимы синтеза":"Fusion Recipes");
        add("gui.hbm_m.fusion.search",ru?"Поиск режима синтеза":"Search fusion phases");
        add("gui.hbm_m.fusion.clear",ru?"Убрать режим, не удаляя жидкости":"Clear phase without voiding fluids");
        add("gui.hbm_m.fusion.target",ru?"Целевая мощность клистрона":"Klystron output target");
        add("gui.hbm_m.fusion.target_hint",ru?"0–1000000 KyU/т; 0 выключает поджиг.":"0–1000000 KyU/t; 0 switches heating off.");
        add("gui.hbm_m.fusion.air",ru?"Воздух: %s / %s мБ":"Air: %s / %s mB");
        add("gui.hbm_m.fusion.connected",ru?"Соединено: %s":"Connected: %s");
        add("gui.hbm_m.fusion.fluid",ru?"%s: %s / %s мБ":"%s: %s / %s mB");
        add("jei.hbm_m.fusion.per_tick",ru?"Топливо: мБ/т":"Fuel: mB/t");
        add("jei.hbm_m.fusion.per_cycle",ru?"за %s т":"per %s t");
        add("jei.hbm_m.fusion.magnet",ru?"Магниты: %s HE/т":"Magnets: %s HE/t");
        add("jei.hbm_m.fusion.ignition",ru?"Поджиг: %s KyU/т":"Ignition: %s KyU/t");
        add("jei.hbm_m.fusion.output",ru?"%s TU/т; поток %s/т":"%s TU/t; %s flux/t");
        add("jei.hbm_m.fusion.cooling",ru?"Магниты ≤123 K; холодный ПФМ.":"Cool magnets to 123 K with cold PFC.");
        add("jei.hbm_m.fusion.thermal",ru?"TU превращает в пар плазменный котёл.":"TU output needs a plasma boiler.");
        add("jei.hbm_m.fusion.construct",ru?"Соберите катушки, оболочку и моторы.":"Build the coil/blanket/motor shell.");
        add("jei.hbm_m.fusion_boiler.cost",ru?"%s TU за 1000 мБ":"%s TU per 1000 mB");
        add("jei.hbm_m.fusion_boiler.rate",ru?"Скорость зависит от плазмы.":"Rate follows incoming plasma.");
        add("jei.hbm_m.fusion_boiler.chain",ru?"Пар подайте в турбину.":"Send steam through turbines.");
        add("jei.hbm_m.fusion_boiler.recovery",ru?"Shift+ПКМ: пауза для возврата.":"Sneak-use: pause for recovery.");
        add("jei.hbm_m.fusion.assembly",ru?"Постройте 484 сваренные катушки BSCCO, 160 блоков оболочки, 280 блоков труб и ядро. Ядро показывает клетки сборки.":"Build 484 welded BSCCO coils, 160 blankets, 280 piping blocks and one core. The core displays the real construction cells.");
        add("subtitles.hbm_m.fusion_reactor",ru?"Вращаются магниты термоядерного реактора":"Fusion reactor magnets spin");
        add("subtitles.hbm_m.boiler_groan",ru?"Котёл гудит":"Boiler groans");
        add(ModItems.WIRE_DENSE_BSCCO.get(),ru?"Плотный провод BSCCO":"Dense BSCCO Wire");
        add(ModItems.PELLET_CHARGED.get(),ru?"Заряженные гранулы":"Charged Pellets");
        add(ModItems.POWDER_CHLOROPHYTE.get(),ru?"Хлорофитовая пыль":"Chlorophyte Powder");
        add(ModItems.NUGGET_COPPER.get(),ru?"Медный самородок":"Copper Nugget");
        add(ModItems.NUGGET_CALCIUM.get(),ru?"Кальциевый самородок":"Calcium Nugget");
        add(ModItems.NUGGET_STRONTIUM.get(),ru?"Стронциевый самородок":"Strontium Nugget");
        add("tooltip.hbm_m.blowtorch.invalid",ru?"Неверные данные горелки; заправка и сварка отключены.":"Invalid torch data; refilling and welding disabled.");
        add("gui.hbm_m.combination.fluid_output",ru?"Газовый продукт пиролиза":"Pyrolysis gas output");
        add("gui.hbm_m.combination.fluid_compat",ru?"Жидкость совместимого рецепта / возврат":"Compatibility recipe fluid / recovery");
        add("gui.hbm_m.combination.work_heat",ru?"Работа: %s / %s TU":"Heat work: %s / %s TU");
        add("gui.hbm_m.combination.work_ticks",ru?"Работа: %s / %s тактов":"Compatibility work: %s / %s ticks");
        add("gui.hbm_m.combination.heat",ru?"Тепло: %s / %s TU":"Stored heat: %s / %s TU");
        add("gui.hbm_m.combination.heat_source",ru?"Нужен настоящий источник тепла снизу, не FE.":"Requires a real heat source below, not FE.");
        add("tooltip.hbm_m.blowtorch.fuel",ru?"%s: %s / %s мБ":"%s: %s / %s mB");
        add("tooltip.hbm_m.blowtorch.welding",ru?"Сварка катушек: три литые стальные пластины оплачивают две сварки по три слитка. Каждый раз нужно топливо.":"Weld raw coils: three cast steel plates pay for two 3-ingot welds. Fuel is required each time.");
        add("tooltip.hbm_m.blowtorch.credit",ru?"Осталась одна оплаченная сталью сварка.":"One steel-paid coil weld remains.");
        String[] keys={"dd","do","dt","tcl","h3","th4","cl","dhc","bf","stellar"};String[] en={"Deuterium Plasma","Deuterium-Oxygen Plasma","Deuterium-Tritium Plasma","Tritium-Chlorine Plasma","Helium-3 Plasma","Tritium-Helium-4 Plasma","Chlorine Plasma","DHC Plasma","Balefire Plasma","Stellar Plasma"};String[] russian={"Дейтериевая плазма","Дейтерий-кислородная плазма","Дейтерий-тритиевая плазма","Тритий-хлорная плазма","Плазма гелия-3","Тритий-гелиевая плазма","Хлорная плазма","Плазма ДГК","Плазма адского пламени","Звёздная плазма"};for(int i=0;i<keys.length;i++)add("recipe.hbm_m.fusion."+keys[i],ru?russian[i]:en[i]);
        if(ru){add(ModBlocks.FUSION_COMPONENT.get(),"Сверхпроводящие катушки BSCCO");add(ModBlocks.FUSION_COMPONENT_BSCCO_WELDED.get(),"Сваренные катушки BSCCO");add(ModBlocks.FUSION_COMPONENT_BLANKET.get(),"Оболочка термоядерного реактора");add(ModBlocks.FUSION_COMPONENT_MOTOR.get(),"Трубы термоядерного реактора");add(ModBlocks.STRUCT_TORUS_CORE.get(),"Ядро корпуса термоядерного реактора");}
    }
    private void addOilProcessingTranslations(boolean ru){
        add("container.hbm_m.vacuum_distill",ru?"Вакуумная дистилляция":"Vacuum Distillation");
        add("gui.hbm_m.oil_processing.select",ru?"Выберите сырьё":"Select feed fluid");
        add("gui.hbm_m.oil_processing.search",ru?"Поиск сырья":"Search feeds");
        add("gui.hbm_m.oil_processing.recover",ru?"Пауза и слив с сохранением давления.":"Pause and recover contents at their actual pressure.");
        add("gui.hbm_m.oil_processing.resume",ru?"Возобновить работу":"Resume processing");
        add("gui.hbm_m.oil_processing.selection_blocked",ru?"Слейте жидкости; уберите конфликтующий идентификатор.":"Recover retained fluids and remove a conflicting identifier.");
        add("gui.hbm_m.oil_processing.fluid",ru?"%s / %s мБ; давление %s":"%s / %s mB; pressure %s");
        add("gui.hbm_m.oil_processing.energy",ru?"Энергия: %s / %s HE":"Energy: %s / %s HE");
        add("gui.hbm_m.oil_processing.deprecated",ru?"Не используется: нужен родной трубопровод с давлением %s. Обычные канистры не подходят.":"Retired slot: native pipes at pressure %s are required. Ordinary canisters cannot carry this input.");
        add("jei.hbm_m.oil_processing.vacuum_cost",ru?"100 мБ P2 + 10 000 HE за такт.":"100 mB P2 + 10,000 HE per tick.");
        add("jei.hbm_m.oil_processing.hydro_cost",ru?"100 мБ сырья + %s мБ H2 P1; 20 000 HE / 2 такта.":"100 mB feed + %s mB H2 P1; 20,000 HE / 2 ticks.");
        add("jei.hbm_m.oil_processing.vacuum_native",ru?"Вход P2: только родные трубы.":"P2 input: native pipes only.");
        add("jei.hbm_m.oil_processing.hydro_native",ru?"H2 P1: родные трубы, не канистры.":"P1 hydrogen: native pipes, not canisters.");
        add("jei.hbm_m.oil_processing.atomic",ru?"Все продукты выдаются вместе.":"All products are delivered atomically.");
        add("jei.hbm_m.oil_processing.recovery",ru?"Пауза и слив не меняют давление.":"Pause and recovery never relabel pressure.");
        add("jei.hbm_m.oil_processing.catalyst",ru?"Катализатор не расходуется.":"Catalyst is reusable.");
        add("subtitles.hbm_m.vacuum_boiler",ru?"Вакуумная колонна работает":"Vacuum column operates");
    }
    private void addCokerTranslations(boolean ru){
        addOilProcessingTranslations(ru);
        add("container.hbm_m.coker",ru?"Коксователь":"Coker");
        add(ModItems.PETROLEUM_COKE.get(),ru?"Нефтяной кокс":"Petroleum Coke");
        add(ModItems.COAL_COKE.get(),ru?"Угольный кокс":"Coal Coke");
        add(ModItems.LIGNITE_COKE.get(),ru?"Бурый кокс":"Lignite Coke");
        add(ModItems.COAL_BRIQUETTE.get(),ru?"Брикет угля":"Coal Briquette");
        add(ModItems.LIGNITE_BRIQUETTE.get(),ru?"Брикет бурого угля":"Lignite Briquette");
        add(ModItems.WOOD_BRIQUETTE.get(),ru?"Брикет древесных опилок":"Sawdust Briquette");
        add("subtitles.hbm_m.combination_operate",ru?"Комбинированная печь гудит":"Combination Oven roars");
        add("subtitles.hbm_m.electric_hum",ru?"Электронагреватель гудит":"Electric Heater hums");
        add("gui.hbm_m.electric_heater.heat","%s TU");
        add("gui.hbm_m.electric_heater.consumption","%s HE/t");
        add("gui.hbm_m.electric_heater.generation","%s TU/t");
        add("gui.hbm_m.electric_heater.setting",ru?"Режим: %s/10 (отвёртка)":"Setting: %s/10 (screwdriver)");
        add("gui.hbm_m.electric_heater.recovery",ru?"Режим восстановления: нажмите пустой рукой с приседанием для перестройки.":"Recovery mode: sneak-use with an empty hand to rebuild.");
        add("gui.hbm_m.electric_heater.unknown_state",ru?"Неизвестное состояние: работа приостановлена, данные сохранены.":"Unknown state: processing paused; original data preserved.");
        add("container.hbm_m.electric_heater.rebuild_hint",ru
                ?"Старый электронагреватель: запасы сохранены. Нажмите пустой рукой с приседанием, чтобы перестроить."
                :"Legacy electric heater: stored resources are preserved. Sneak-use with an empty hand to rebuild.");
        add("container.hbm_m.electric_heater.rebuild_blocked",ru
                ?"Перестройка невозможна: все 12 ячеек должны быть загружены и свободны."
                :"Rebuild blocked: all 12 cells must be loaded and clear.");
        add("container.hbm_m.electric_heater.rebuilt",ru?"Электронагреватель перестроен.":"Electric heater rebuilt.");
        add("container.hbm_m.combination_oven.rebuild_hint",ru
                ?"Старая печь: содержимое, тепло и работа сохранены. Заберите их или нажмите пустой рукой с приседанием, чтобы перестроить."
                :"Legacy oven: contents, heat and work are preserved. Recover them, or sneak-use with an empty hand to rebuild.");
        add("container.hbm_m.combination_oven.rebuild_blocked",ru
                ?"Перестройка невозможна: все 18 ячеек должны быть загружены и свободны. Соседние блоки не изменены."
                :"Cannot rebuild: all 18 cells must be loaded and clear. Neighbor blocks were not changed.");
        add("container.hbm_m.combination_oven.rebuilt",ru
                ?"Комбинированная печь перестроена; сохранённые содержимое, тепло и работа восстановлены."
                :"Combination Oven rebuilt; retained contents, heat and work restored.");
        add("gui.hbm_m.coker.select",ru?"Выберите сырьё":"Select feed fluid");
        add("gui.hbm_m.coker.search",ru?"Поиск сырья":"Search feeds");
        add("gui.hbm_m.coker.recover",ru?"Пауза и слив обоих баков.":"Pause processing and recover both tanks.");
        add("gui.hbm_m.coker.resume",ru?"Возобновить работу":"Resume processing");
        add("gui.hbm_m.coker.selection_blocked",ru?"Слейте оставшиеся жидкости; уберите или замените конфликтующий идентификатор.":"Recover retained fluids; remove or change a conflicting installed identifier.");
        add("gui.hbm_m.coker.work",ru?"Работа: %s / %s ТЕ":"Work: %s / %s TU");
        add("gui.hbm_m.coker.heat",ru?"Тепло: %s / %s ТЕ":"Heat: %s / %s TU");
        add("jei.hbm_m.coker.work",ru?"20 000 ТЕ работы на порцию.":"20,000 TU work per operation.");
        add("jei.hbm_m.coker.real_heat",ru?"Источник тепла снизу; без FE.":"Real heat source below; no FE.");
        add("jei.hbm_m.coker.atomic",ru?"Предмет и жидкость выдаются вместе.":"Item and liquid outputs are atomic.");
        add("jei.hbm_m.coker.recovery",ru?"Пауза и слив сохраняют содержимое.":"Pause and recovery preserve contents.");
        add("jei.hbm_m.coker.fuel",ru?"Теплота топлива: %s ТЕ/ведро.":"Source fuel heat: %s TU/bucket.");
        add("jei.hbm_m.coker.quantity",ru?"Вход: %s мБ; сопутствующая жидкость: %s мБ.":"Feed: %s mB; liquid coproduct: %s mB.");
    }
    private void addCatalyticReformerTranslations(boolean ru){
        addCokerTranslations(ru);
        add("container.hbm_m.catalytic_reformer",ru?"Каталитический риформер":"Catalytic Reformer");
        add("gui.hbm_m.catalytic_reformer.short_title",ru?"Риформер":"Reformer");
        add("gui.hbm_m.catalytic_reformer.select",ru?"Выберите сырьё":"Select feed fluid");
        add("gui.hbm_m.catalytic_reformer.search",ru?"Поиск сырья":"Search feeds");
        add("gui.hbm_m.catalytic_reformer.recover",ru?"Пауза и слив всех четырёх баков.":"Pause processing; recover all four tanks.");
        add("gui.hbm_m.catalytic_reformer.resume",ru?"Возобновить работу":"Resume processing");
        add("gui.hbm_m.catalytic_reformer.selection_blocked",ru?"Сначала слейте несовместимые жидкости.":"Recover retained fluids before changing the feed.");
        add("gui.hbm_m.catalytic_reformer.energy","%s / %s HE");
        add("jei.hbm_m.catalytic_reformer.batch",ru?"100 мБ сырья + 20 000 HE за порцию.":"100 mB feed + 20,000 HE per batch.");
        add("jei.hbm_m.catalytic_reformer.rate",ru?"Одна порция за мировой такт.":"One batch per world tick.");
        add("jei.hbm_m.catalytic_reformer.catalyst",ru?"Катализатор не расходуется.":"Catalyst is required, not consumed.");
        add("jei.hbm_m.catalytic_reformer.outputs",ru?"Все три продукта сохраняются вместе.":"All three products are retained together.");
        add("jei.hbm_m.catalytic_reformer.blocked",ru?"Полный выход: пауза без потерь.":"Any full output pauses without voiding.");
    }
    private void addCrackingTowerTranslations(boolean ru){
        addCatalyticReformerTranslations(ru);
        add("container.hbm_m.cracking_tower",ru?"Установка каталитического крекинга":"Catalytic Cracker");
        add("gui.hbm_m.cracking_tower.short_title",ru?"Каталит. крекинг":"Catalytic Cracker");
        add("gui.hbm_m.cracking_tower.select",ru?"Выберите сырьё":"Select feed fluid");
        add("gui.hbm_m.cracking_tower.search",ru?"Поиск сырья":"Search feeds");
        add("gui.hbm_m.cracking_tower.recover",ru?"Пауза / слив":"Pause / recover");
        add("gui.hbm_m.cracking_tower.resume",ru?"Возобновить":"Resume processing");
        add("gui.hbm_m.cracking_tower.recovery_info",ru?"Пауза останавливает крекинг и разрешает слив сырья и пара. Содержимое не исчезает.":"Pause cracking to recover both feeds as well as all outputs. No contents are discarded.");
        add("gui.hbm_m.cracking_tower.selection_blocked",ru?"Сначала слейте несовместимые жидкости.":"Recover incompatible retained fluids before changing the feed.");
        add("gui.hbm_m.cracking_tower.passive",ru?"Паровой процесс: без FE. До двух порций каждые 5 тактов; все три выхода обязательны.":"Steam-driven, no FE. Up to two batches per 5 ticks; all three outputs are required.");
        add("gui.hbm_m.cracking_tower.tank","%s %s: %s / %s mB");
        add("jei.hbm_m.cracking_tower.batch",ru?"Порция: 100 мБ сырья + 200 мБ пара.":"Batch: 100 mB feed + 200 mB steam.");
        add("jei.hbm_m.cracking_tower.rate",ru?"До двух порций за 5 тактов; без FE.":"Up to two batches per 5 ticks; no FE.");
        add("jei.hbm_m.cracking_tower.spent",ru?"Каждая порция возвращает 2 мБ отраб. пара.":"Each batch returns 2 mB spent steam.");
        add("jei.hbm_m.cracking_tower.blocked",ru?"Любой полный выход ждёт: без потерь.":"Any full output pauses work: no voiding.");
        add("jei.hbm_m.cracking_tower.recover",ru?"Пауза позволяет слить все 5 баков.":"Recovery pause drains all five tanks.");
    }
    private void addAshFoundationTranslations(boolean ru){
        addCrackingTowerTranslations(ru);
        add(ModItems.CRUDE_TAR.get(),ru?"Нефтяная смола":"Crude Oil Tar");
        add(ModItems.CRACK_TAR.get(),ru?"Крекинговая смола":"Cracked Oil Tar");
        add(ModItems.WOOD_TAR.get(),ru?"Древесная смола":"Wood Tar");
        add(ModItems.PARAFFIN_TAR.get(),ru?"Парафин":"Paraffin");
        add(ModBlocks.OIL_SAND.get(),ru?"Нефтеносный песок":"Oil Sand");
        add(ModItems.SOLID_FUEL.get(),ru?"Твёрдое топливо":"Solid Fuel");
        add(ModItems.SOLID_FUEL_BF.get(),ru?"Твёрдое топливо адского пламени":"Solid Fuel (Balefire)");
        add("tooltip.hbm_m.solid_fuel.furnace",ru?"Печь: %s тактов топлива (%s плавок).":"Furnace: %s fuel ticks (%s smelts).");
        add("tooltip.hbm_m.solid_fuel.rotary",ru?"Вращающаяся печь: %s тактов; нагрев ×%s.":"Rotary Furnace: %s fuel ticks; heat ×%s.");
        add(ModBlocks.SOLIDIFIER.get(),ru?"Отвердитель":"Solidifier");
        add("container.hbm_m.solidifier",ru?"Отвердитель":"Solidifier");
        add("jei.hbm_m.solidifier.cost",ru?"%s т × %s HE/т = %s HE":"%s t × %s HE/t = %s HE");
        add("jei.hbm_m.solidifier.heat",ru?"Теплота: %s ТЕ/ведро.":"Fluid heat: %s TU/bucket.");
        add("jei.hbm_m.solidifier.quantity",ru?"Вход: %s мБ; штраф 25%%.":"Rounded input: %s mB; 25%% penalty.");
        add("jei.hbm_m.solidifier.upgrades",ru?"Скорость / экономия: до III.":"Speed / Power: up to III.");
        add("jei.hbm_m.solidifier.retained",ru?"Выход занят: работа ждёт.":"Blocked output pauses paid work.");
        add("jei.hbm_m.solidifier.catalog",ru?"Источник: %s обычных + %s топливных.":"Source: %s static + %s fuel rules.");
        add("jei.hbm_m.solidifier.unavailable",ru?"Недоступных топливных правил: %s.":"Unavailable configured fuel rules: %s.");
        add(ModBlocks.ASHPIT.get(),ru?"Зольник":"Ashpit");
        add(ModItems.FLY_ASH_POWDER.get(),ru?"Зола-унос":"Fly Ash");
        add(ModItems.COAL_ASH_POWDER.get(),ru?"Угольная зола":"Coal Ash");
        add(ModItems.MISC_ASH_POWDER.get(),ru?"Смешанная зола":"Mixed Ash");
        add("container.hbm_m.firebox",ru?"Топка":"Firebox");
        add("gui.hbm_m.solid_heater.heat","%s / %s TU");
        add("gui.hbm_m.solid_heater.burn",ru?"%s TU/t; осталось %s с":"%s TU/t; %s s remaining");
        add("gui.hbm_m.solid_heater.fuels",ru?"Два топливных гнезда. Используется одно топливо за раз.":"Two fuel slots; one fuel item burns at a time.");
        add("gui.hbm_m.solid_heater.coal_bonus",ru?"Уголь, лигнит и кокс: 1,25× время и 2× нагрев.":"Coal, lignite and coke: 1.25× duration and 2× heat.");
        add("gui.hbm_m.solid_heater.special_bonus",ru?"Твёрдое: 1,5×/3×; ракетное: 1,5×/5×; балефайр: 0,5×/15×.":"Solid: 1.5×/3×; rocket: 1.5×/5×; balefire: 0.5×/15×.");
        add("gui.hbm_m.solid_fuel_heater.recovery",ru?"Режим восстановления: нажмите пустой рукой с приседанием для перестройки.":"Recovery mode: sneak-use with an empty hand to rebuild.");
        add("gui.hbm_m.solid_fuel_heater.unknown_state",ru?"Неизвестное состояние: работа приостановлена, исходные данные сохранены.":"Unknown state: processing paused; original data preserved.");
        add("container.hbm_m.solid_fuel_heater.rebuild_hint",ru?"Старый нагреватель: запасы сохранены. Заберите их или нажмите пустой рукой с приседанием для перестройки.":"Legacy heater: stored resources are preserved. Recover them or sneak-use with an empty hand to rebuild.");
        add("container.hbm_m.solid_fuel_heater.rebuild_blocked",ru?"Перестройка невозможна: все 9 ячеек должны быть загружены и свободны.":"Rebuild blocked: all 9 cells must be loaded and clear.");
        add("container.hbm_m.solid_fuel_heater.rebuilt",ru?"Нагреватель перестроен.":"Heater rebuilt.");
        add("jei.hbm_m.solid_heater.title",ru?"Твердотопливный нагрев":"Solid-fuel Heating");
        add("jei.hbm_m.solid_heater.fuel",ru?"Топливо: %s т.; с поправкой: %s т.":"Furnace: %s ticks; adjusted: %s ticks");
        add("jei.hbm_m.solid_heater.heat",ru?"Горение: %s т. × %s TU/t":"Burn: %s ticks × %s TU/t");
        add("jei.hbm_m.solid_heater.ash",ru?"Розжиг: %s ед. золы (%s)":"Ignition ash: %s units (%s)");
        add("jei.hbm_m.solid_heater.total",ru?"Без отсечки: %s TU (с розжигом)":"Full unclipped: %s TU (incl. ignition)");
        add("jei.hbm_m.solid_heater.capacity",ru?"Лимит %s TU; полный: пауза.":"Cap %s TU; full: pause.");
        add("jei.hbm_m.solid_heater.physical",ru?"Тепло вверх; не FE и не крафт.":"Heat to consumer above; no FE/crafting.");
        add("jei.hbm_m.solid_heater.supply",ru?"Теплопередача снизу и тара топлива сохраняются.":"Below-core heat transfer and fuel containers are conserved.");
        add("jei.hbm_m.solid_heater.remainder",ru?"Зола: %s; запас %s/%s (зольник снизу).":"Whole ash: %s; banked %s/%s (Ashpit below).");
        add("jei.hbm_m.solid_heater.ash_wood",ru?"древесная":"wood");
        add("jei.hbm_m.solid_heater.ash_coal",ru?"угольная":"coal");
        add("jei.hbm_m.solid_heater.ash_misc",ru?"смешанная":"mixed");
        add(ModItems.PISTON_PNEUMATIC.get(),ru?"Пневматический поршень":"Pneumatic Piston");
        add("container.hbm_m.ashpit",ru?"Зольник":"Ashpit");
        add("container.hbm_m.chimney_industrial",ru?"Промышленная дымовая труба":"Industrial Chimney");
        add("gui.hbm_m.ashpit.capture",ru?"Установите промышленную трубу прямо над зольником. Золу можно только извлекать.":"Place the Industrial Chimney directly above. All five ash slots are take-only.");
        add("gui.hbm_m.ashpit.fly",ru?"Остаток золы-уноса: %s / %s мБ дыма":"Fly-ash residue: %s / %s mB smoke");
        add("gui.hbm_m.ashpit.soot",ru?"Остаток сажи: %s / %s мБ дыма":"Soot residue: %s / %s mB smoke");
        add("jei.hbm_m.ashpit.title",ru?"Улавливание золы и сажи":"Ash and Soot Capture");
        add("jei.hbm_m.ashpit.below",ru?"Зольник прямо под трубой.":"Ashpit directly under the stack.");
        add("jei.hbm_m.ashpit.paid",ru?"Дым: работа комбин. печи.":"Smoke comes from paid oven work.");
        add("jei.hbm_m.ashpit.no_power",ru?"Труба и зольник не требуют FE.":"Stack and ashpit require no FE.");
        add("jei.hbm_m.ashpit.local",ru?"Без глобального загрязнения.":"No global pollution simulation.");
        add("jei.hbm_m.ashpit.unsupported",ru?"Другие исходные зольники не перенесены.":"Other original ash sources unported.");
    }
    private void addIcfTranslations(boolean ru){
        addAshFoundationTranslations(ru);
        add("gui.hbm_m.icf.short_title",ru?"ICF-реактор":"ICF Reactor");
        add("gui.hbm_m.icf_laser.cells_emitters",ru?"Ячейки %s; излучатели %s":"Cells %s; emitters %s");
        add("gui.hbm_m.icf_laser.capacitors_turbos",ru?"Конденсаторы %s; турбо %s":"Capacitors %s; turbos %s");
        add(ModItems.WIRE_DENSE_NEODYMIUM.get(),ru?"Плотный неодимовый провод":"Dense Neodymium Wire");
        add(ModItems.WIRE_DENSE_DINEUTRONIUM.get(),ru?"Плотный динейтрониевый провод":"Dense Dineutronium Wire");
        add(ModItems.WIRE_DENSE_STAR_METAL.get(), ru ? "Плотный провод из звёздного металла" : "Dense Starmetal Wire");
        add(ModItems.CRYSTAL_CIRCUIT.get(), ru ? "Кристаллическая микросхема" : "Crystal Circuit");
        add(ModItems.SAT_SCIENCE_ASSEMBLER.get(), ru ? "Космическая лаборатория — сборщик 0G" : "Space Laboratory - 0G Assembler");
        add(ModItems.ORBITAL_ASSEMBLY_CRYSTAL_CIRCUIT.get(), ru ? "Орбитальная сборка: кристаллическая микросхема" : "Orbital Assembly: Crystal Circuit Kit");
        add(ModItems.SAT_SCIENCE_SENSOR.get(), ru ? "Космическая лаборатория — сенсорный модуль" : "Space Laboratory - Sensor Relay");
        add("message.hbm_m.satellite.sensor_status", ru
                ? "Сенсорных модулей: %s. Сбор орбитальных данных: %s%%."
                : "Sensor relays: %s. Orbital data collection: %s%%.");
        add("message.hbm_m.satellite.orbit_data_ready", ru
                ? " Орбитальные данные готовы."
                : " Orbital data ready.");
        add(ModItems.DISK_EMPTY.get(), ru ? "Пустой диск" : "Blank Data Disk");
        add(ModItems.DISK_FLIGHT_DATA.get(), ru ? "Диск с данными полёта" : "Disk with Flight Data");
        add(ModItems.DISK_ORBIT_DATA.get(), ru ? "Диск с орбитальными данными" : "Disk with Orbital Data");
        add("tooltip.hbm_m.orbital_assembly.assembler", ru
                ? "Запустите на частоте действующего орбитального научного зонда."
                : "Launch on the frequency of an orbiting Science Probe.");
        add("tooltip.hbm_m.orbital_assembly.kit", ru
                ? "Отправьте к научному зонду. Готовую схему примет посадочная площадка на той же частоте."
                : "Send to a Science Probe. Collect the circuit at a Cargo Landing Pad on the same frequency.");
        add("message.hbm_m.satellite.assembly_no_module", ru
                ? "Комплектов в очереди: %s. Требуется сборщик 0G."
                : "Kits queued: %s. Send a 0G Assembler to start production.");
        add("message.hbm_m.satellite.assembly_idle", ru
                ? "Сборщиков 0G: %s. Ожидание комплектов."
                : "0G assemblers: %s. Waiting for kits.");
        add("message.hbm_m.satellite.assembly_working", ru
                ? "Сборщиков 0G: %s. Комплектов в очереди: %s. До завершения: %s с."
                : "0G assemblers: %s. Kits queued: %s. Circuit ready in %s seconds.");
        add("message.hbm_m.satellite.assembly_ready", ru
                ? "Сборщиков 0G: %s. Готовая схема ожидает посадочную площадку. Осталось комплектов: %s."
                : "0G assemblers: %s. Circuit awaiting a Cargo Landing Pad. Remaining kits: %s.");
        add(ModItems.BATTERY_QUANTUM.get(), ru ? "Квантовый аккумулятор" : "Quantum Battery");
        add(ModItems.WIRE_DENSE_MAGNETIZED_TUNGSTEN.get(),ru?"Плотный провод намагниченного вольфрама":"Dense Magnetized Tungsten Wire");
        add("container.hbm_m.mixer",ru?"Промышленный миксер":"Industrial Mixer");
        add("gui.hbm_m.icf_laser.state.assembled",ru?"собран":"assembled");
        add("gui.hbm_m.icf_laser.state.unassembled",ru?"не собран":"unassembled");
        add("gui.hbm_m.icf_laser.state.unsealed",ru?"негерметичный корпус":"unsealed casing");
        add("gui.hbm_m.icf_laser.state.unloaded",ru?"часть корпуса не загружена":"unloaded structure");
        add("gui.hbm_m.icf_laser.state.too_large",ru?"корпус слишком большой":"structure too large");
        add("gui.hbm_m.icf_laser.state.empty",ru?"нет компонентов":"no components");
        add("jei.hbm_m.icf_chain.cost",ru?"%s т × %s HE/т = %s HE":"%s ticks × %s HE/t = %s HE");
        add("jei.hbm_m.icf_chain.retained",ru?"Нет места на выходе — пауза, не сброс.":"Full outputs pause; nothing is vented.");
        add("jei.hbm_m.mixer.automatic",ru?"Автовыбор по сырью; фильтр выхода необязателен.":"Inputs select automatically; output filter optional.");
        add("jei.hbm_m.pyro.tar_fix",ru?"Исправлено: сохраняются ОБА газа из исходного рецепта.":"Fix: retain BOTH source-declared tar gases.");
        add("jei.hbm_m.pyro.upgrades",ru?"Улучшения меняют время и расход HE.":"Upgrades change duration and HE/t.");
        add(ModItems.COAL_TAR.get(),ru?"Каменноугольная смола":"Coal Tar");
        add("container.hbm_m.pyrooven",ru?"Пиролизная печь":"Pyrolysis Oven");
        add("gui.hbm_m.pyro.power",ru?"Энергия: %s / %s HE; расход %s HE/т":"Energy: %s / %s HE; consumption %s HE/t");
        add("gui.hbm_m.pyro.coproducts",ru?"Электрическая печь. Все побочные газы сохраняются; заполненный выход останавливает процесс.":"Electric oven. All gas coproducts are retained; a full output pauses processing.");
        add("subtitles.hbm_m.pyro_operate",ru?"Работает пиролизная печь":"Pyrolysis oven operates");
        add("jei.hbm_m.icf.press.distinct",ru?"Два разных компонента топлива.":"Two different fuel components.");
        add("jei.hbm_m.icf.press.amount",ru?"Каждого: 1000 мБ или 1 ед.":"Each: 1000 mB or 1 full unit.");
        add("jei.hbm_m.icf.press.passive",ru?"Без FE; одна капсула за партию.":"No FE; one capsule per batch.");
        add("jei.hbm_m.icf.press.priority",ru?"Жидкость имеет приоритет.":"Fluid takes priority over solids.");
        add("jei.hbm_m.icf.press.muon",ru?"Один мюон: %s капсул.":"Muon canister: %s pellet charges.");
        add("jei.hbm_m.icf.vessel.ignition",ru?"Лазер ≥ %s TU/т":"Laser ≥ %s TU/t");
        add("jei.hbm_m.icf.vessel.reactivity",ru?"Нагрев = лазер × %s":"Heat = paid laser × %s");
        add("jei.hbm_m.icf.vessel.depletion",ru?"Работа капсулы: %s TU":"Pellet work: %s TU");
        add("jei.hbm_m.icf.vessel.coolant",ru?"Тепло нагревает хладагент.":"Heat drives coolant heating.");
        add("jei.hbm_m.icf.vessel.stellar",ru?"Синтез создаёт звёздный поток.":"Fusion produces stellar flux.");
        add("jei.hbm_m.icf.vessel.no_fe",ru?"Реактор не выдаёт FE.":"Not an FE generator.");
        add("jei.hbm_m.icf.vessel.loss",ru?"Потери тепла: 0,1%/т.":"Heat loss: 0.1% each tick.");
        add("gui.hbm_m.mixer.automatic",ru?"Рецепт выбирается по сырью. Идентификатор необязателен и задаёт выходную жидкость.":"Inputs select the recipe automatically. An optional identifier filters the output fluid.");
        add(ModItems.SOOT_POWDER.get(),ru?"Сажа":"Soot");
        add(ModItems.FULLERENE_ASH.get(),ru?"Фуллереновая зола":"Fullerene Ash");
        add(ModItems.WIRE_LEAD.get(),ru?"Тонкая свинцовая проволока":"Fine Lead Wire");
        add(ModItems.WIRE_ZIRCONIUM.get(),ru?"Тонкая циркониевая проволока":"Fine Zirconium Wire");
        add("gui.hbm_m.icf_laser.energy",ru?"Энергия: %s / %s HE":"Energy: %s / %s HE");
        add("gui.hbm_m.icf_laser.power",ru?"Лазер: %s TU/т; дальность %s":"Laser: %s TU/t; distance %s");
        add("gui.hbm_m.icf_laser.components",ru?"Ячейки %s; излучатели %s; конденсаторы %s; турбо %s":"Cells %s; emitters %s; capacitors %s; turbo %s");
        add("gui.hbm_m.icf_laser.assembled",ru?"Собран: %s":"Assembled: %s");
        add("gui.hbm_m.icf_laser.paused",ru?"Лазер остановлен":"Laser paused");
        add("gui.hbm_m.icf_laser.status",ru?"ICF: %s; ячейки %s; излучатели %s":"ICF: %s; cells %s; emitters %s");
        add("container.hbm_m.icf",ru?"Инерциальный термоядерный реактор":"Inertial Confinement Fusion");
        add("container.hbm_m.icf_press",ru?"Пресс капсул ICF":"ICF Pellet Press");
        add("gui.hbm_m.icf.recover",ru?"Остановить переработку для возврата жидкостей.":"Pause processing to recover retained fluids.");
        add("gui.hbm_m.icf.resume",ru?"Продолжить работу":"Resume processing");
        add("gui.hbm_m.icf.laser",ru?"Лазер: %s / %s TU/т":"Laser: %s / %s TU/t");
        add("gui.hbm_m.icf.heat",ru?"Тепло: %s / %s TU":"Heat: %s / %s TU");
        add("gui.hbm_m.icf.heatup",ru?"Нагрев от синтеза: %s TU/т":"Fusion heating: %s TU/t");
        add("gui.hbm_m.icf.cooling",ru?"Хладагент: %s мБ/т → %s мБ/т":"Coolant: %s mB/t → %s mB/t");
        add("gui.hbm_m.icf.power",ru?"Выработка: %s / %s FE/т":"Electrical output: %s / %s FE/t");
        add("gui.hbm_m.icf.power_buffer",ru?"Запас: %s / %s FE (выход под ядром)":"Buffer: %s / %s FE (output below core)");
        add("gui.hbm_m.icf.muon",ru?"Мюоны: %s / %s капсул":"Muon charge: %s / %s pellets");
        add("gui.hbm_m.icf.press.top_bottom",ru?"Твёрдое сырьё A: сверху или снизу":"Solid fuel A: top or bottom");
        add("gui.hbm_m.icf.press.sides",ru?"Твёрдое сырьё B: сбоку":"Solid fuel B: horizontal sides");
        add("tooltip.hbm_m.icf.invalid",ru?"Неизвестное или повреждённое топливо ICF":"Unknown or invalid ICF fuel state");
        add("tooltip.hbm_m.icf.fuel",ru?"Топливо: %s / %s":"Fuel: %s / %s");
        add("tooltip.hbm_m.icf.depletion",ru?"Выгорание: %s%%":"Depletion: %s%%");
        add("tooltip.hbm_m.icf.ignition",ru?"Нужно лазера: %s TU/т":"Laser required: %s TU/t");
        add("tooltip.hbm_m.icf.reactivity",ru?"Множитель нагрева: ×%s":"Heating multiplier: ×%s");
        add("tooltip.hbm_m.icf.muon",ru?"Мюонный катализ: порог лазера вчетверо ниже":"Muon-catalyzed: quarter laser threshold");
        for(var fuel:com.hbm_m.recipe.IcfFuel.values()){String english=switch(fuel){case HYDROGEN->"Hydrogen";case DEUTERIUM->"Deuterium";case TRITIUM->"Tritium";case HELIUM3->"Helium-3";case HELIUM4->"Helium-4";case LITHIUM->"Lithium";case BERYLLIUM->"Beryllium";case BORON->"Boron";case CARBON->"Carbon";case OXYGEN->"Oxygen";case SODIUM->"Sodium";case CHLORINE->"Chlorine";case CALCIUM->"Calcium";};String russian=switch(fuel){case HYDROGEN->"Водород";case DEUTERIUM->"Дейтерий";case TRITIUM->"Тритий";case HELIUM3->"Гелий-3";case HELIUM4->"Гелий-4";case LITHIUM->"Литий";case BERYLLIUM->"Бериллий";case BORON->"Бор";case CARBON->"Углерод";case OXYGEN->"Кислород";case SODIUM->"Натрий";case CHLORINE->"Хлор";case CALCIUM->"Кальций";};add("icffuel.hbm_m."+fuel.id(),ru?russian:english);}
        add("block.hbm_m.icf_laser_casing",ru?"Корпус лазера ICF":"ICF Laser Casing");
        add("block.hbm_m.icf_laser_port",ru?"Силовой порт лазера ICF":"ICF Laser Power Port");
        add("block.hbm_m.icf_laser_cell",ru?"Ячейка лазера ICF":"ICF Laser Cell");
        add("block.hbm_m.icf_laser_emitter",ru?"Излучатель лазера ICF":"ICF Laser Emitter");
        add("block.hbm_m.icf_laser_capacitor",ru?"Конденсатор лазера ICF":"ICF Laser Capacitor");
        add("block.hbm_m.icf_laser_turbocharger",ru?"Турбонаддув лазера ICF":"ICF Laser Turbocharger");
        add("block.hbm_m.icf_block",ru?"Собранный лазер ICF":"Assembled ICF Laser");
        if(ru){add(ModBlocks.ICF_COMPONENT.get(),"Стабилизирующий элемент ICF");add(ModBlocks.ICF_COMPONENT_STRUCTURE.get(),"Корпус ICF");add(ModBlocks.ICF_COMPONENT_STRUCTURE_BOLTED.get(),"Корпус ICF (на болтах)");add(ModBlocks.ICF_COMPONENT_VESSEL.get(),"Стенка камеры ICF");add(ModBlocks.ICF_COMPONENT_VESSEL_WELDED.get(),"Стенка камеры ICF (сваренная)");add(ModBlocks.ICF_CONTROLLER.get(),"Контроллер лазера ICF");add(ModBlocks.MACHINE_ICF_PRESS.get(),"Пресс капсул ICF");add(ModBlocks.STRUCT_ICF_CORE.get(),"Строительное ядро реактора ICF");add(ModItems.ICF_PELLET.get(),"Топливная капсула ICF");add(ModItems.ICF_PELLET_DEPLETED.get(),"Выгоревшая капсула ICF");add(ModItems.ICF_PELLET_EMPTY.get(),"Пустая капсула ICF");}
    }

    private void addMissileMenuTranslations(boolean ru) {
        add(ModBlocks.LAUNCHPAD_SOYUZ.get(), ru ? "Рельсовая площадка Союза" : "Soyuz Rail Launch Pad");
        add("gui.hbm_m.soyuz_rail.empty", ru ? "Нет ракеты" : "No rocket");
        add("gui.hbm_m.soyuz_rail.loading", ru ? "Установка ракеты" : "Loading rocket");
        add("gui.hbm_m.soyuz_rail.awaiting_fuel", ru ? "Ожидание топлива" : "Awaiting fuel");
        add("gui.hbm_m.soyuz_rail.fueling", ru ? "Заправка" : "Fueling");
        add("gui.hbm_m.soyuz_rail.ready", ru ? "Готов к пуску" : "Ready");
        add("gui.hbm_m.soyuz_rail.countdown", ru ? "Обратный отсчёт" : "Countdown");
        add("gui.hbm_m.missile_assembly.energy", ru ? "Энергия: %s FE" : "Energy: %s FE");
        add("gui.hbm_m.launch_pad.solid", ru ? "Твёрдое топливо: %s / %s" : "Solid propellant: %s / %s");
        add("gui.hbm_m.launch_pad.recover_fuel", ru ? "Снимите ракету и откачайте жидкость." : "Remove the missile, then pump the old fluid out.");
        String[][] status = {
                {"valid", "Ready to build (5,000 FE)", "Готово к сборке (5000 FE)"},
                {"missing_chip", "Insert a guidance chip.", "Установите плату наведения."},
                {"missing_warhead", "Insert a warhead.", "Установите боеголовку."},
                {"missing_fuselage", "Insert a fuselage.", "Установите корпус."},
                {"missing_thruster", "Insert a thruster.", "Установите двигатель."},
                {"invalid_fins", "Use matching fins, or leave the slot empty.", "Подберите стабилизаторы или оставьте слот пустым."},
                {"unknown_definition", "A part has no loaded definition.", "Не загружено описание детали."},
                {"invalid_chip", "Wrong part in the guidance slot.", "Не та деталь в слоте наведения."},
                {"invalid_warhead", "Wrong part in the warhead slot.", "Не та деталь в слоте боеголовки."},
                {"invalid_fuselage", "Wrong part in the fuselage slot.", "Не та деталь в слоте корпуса."},
                {"invalid_thruster", "Wrong part in the thruster slot.", "Не та деталь в слоте двигателя."},
                {"warhead_connector_mismatch", "Warhead and fuselage sizes do not match.", "Размеры боеголовки и корпуса не совпадают."},
                {"warhead_too_heavy", "Thruster cannot lift this warhead.", "Двигатель не поднимет эту боеголовку."},
                {"fins_connector_mismatch", "Fins do not fit this fuselage.", "Стабилизаторы не подходят к корпусу."},
                {"thruster_connector_mismatch", "Thruster and fuselage sizes do not match.", "Размеры двигателя и корпуса не совпадают."},
                {"fuel_mismatch", "Thruster and fuselage use different fuels.", "Двигатель и корпус используют разное топливо."},
                {"waiting_for_power", "Build paused: supply power.", "Сборка приостановлена: подайте питание."},
                {"building", "Assembling missile…", "Сборка ракеты…"},
                {"clear_output", "Take the missile from the output.", "Заберите ракету из выходного слота."}
        };
        for (var row : status) add("gui.hbm_m.missile_assembly.status." + row[0], row[ru ? 2 : 1]);
    }

    private void addBombMenuTranslations(boolean ru) {
        add("gui.hbm_m.bomb.fuse_seconds", ru ? "Взведена — %s с" : "Armed — %s s");
        add("gui.hbm_m.bomb.ready", ru ? "Собрана — не взведена" : "Ready — disarmed");
        add("gui.hbm_m.bomb.incomplete", ru ? "Не все детали установлены" : "Missing components");
        add("gui.hbm_m.bomb.accepts", ru ? "Подходящие детали:" : "Accepted components:");
        if (ru) {
            add(ModBlocks.DET_CHARGE.get(), "Подрывной заряд (компонент)");
            add(ModBlocks.DET_NUKE.get(), "Ядерный заряд (компонент)");
        }
    }

    private void addRbmkThermalColumnTranslations(boolean ruResearch) {
        add("gui.hbm_m.rbmk_cooler.cold", ruResearch ? "Холод" : "Cold");
        add("gui.hbm_m.rbmk_cooler.warm", ruResearch ? "Тёплый" : "Warm");
        add("gui.hbm_m.rbmk_cooler.cold_full", ruResearch ? "Холодный перфторметил" : "Cold Perfluoromethyl");
        add("gui.hbm_m.rbmk_cooler.warm_full", ruResearch ? "Тёплый перфторметил" : "Warm Perfluoromethyl");
        add("gui.hbm_m.rbmk_cooler.amount", ruResearch ? "%s / %s мВ" : "%s / %s mB");
        add("gui.hbm_m.rbmk_cooler.heat", "%s°C");
        add("gui.hbm_m.rbmk_cooler.rate", ruResearch ? "50 мВ/такт" : "50 mB/t");
        add("gui.hbm_m.rbmk_cooler.area", "5 × 5");
        add("gui.hbm_m.rbmk_cooler.process", ruResearch ? "50 мВ холодного → 50 мВ тёплого за такт" : "50 mB cold → 50 mB warm per tick");
        add("gui.hbm_m.rbmk_cooler.cooling", ruResearch ? "−200°C на колонну; не ниже 20°C" : "−200°C per column; minimum 20°C");
        add("gui.hbm_m.rbmk_heater.recover", ruResearch ? "Слив" : "Recover");
        add("gui.hbm_m.rbmk_heater.run", ruResearch ? "Пуск" : "Run");
        add("gui.hbm_m.rbmk_heater.heat", ruResearch ? "Температура колонны: %s°C" : "Column temperature: %s°C");
        add("gui.hbm_m.rbmk_heater.operations", ruResearch ? "Оплаченных операций за такт: %s" : "Paid operations this tick: %s");
        add("gui.hbm_m.rbmk_heater.no_fe", ruResearch ? "Нагревает жидкость; не вырабатывает FE напрямую." : "Heats fluid; does not generate FE directly.");
        add("gui.hbm_m.rbmk_heater.recovery_help", ruResearch ? "Слив приостанавливает нагрев и заливку; оба бака можно опорожнить через порты."
                : "Recovery pauses heating and filling; both tanks can be drained through the ports.");
        add("gui.hbm_m.rbmk_heater.retarget_help", ruResearch ? "Перед выбором другой жидкости опорожните оба бака."
                : "Empty both tanks before selecting a different fluid.");
        add("gui.hbm_m.rbmk_heater.quarantined", ruResearch ? "Ошибка сохранения" : "Saved state quarantined");
        add("gui.hbm_m.rbmk_heater.quarantined_help", ruResearch ? "Неизвестное или повреждённое состояние сохранено без изменений; обработка и заливка отключены."
                : "Unknown or malformed saved state is preserved unchanged; processing and filling are disabled.");
        add("gui.hbm_m.rbmk_heater.identifier", ruResearch ? "Многоразовый идентификатор жидкости" : "Reusable fluid identifier");
    }

    private void addRbmkPresentationTranslations(boolean ruResearch) {
        addRbmkTelemetryTranslations(ruResearch);
        add("trait.rbmk.source", ruResearch ? "Самозапускающийся" : "Self-igniting");
        add("trait.rbmk.depletion", ruResearch ? "Выгорание: %s" : "Depletion: %s");
        add("trait.rbmk.xenon", ruResearch ? "Ксеноновое отравление: %s" : "Xenon poisoning: %s");
        add("trait.rbmk.splitsWith", ruResearch ? "Поглощает: %s" : "Splits with: %s");
        add("trait.rbmk.splitsInto", ruResearch ? "Испускает: %s" : "Emits: %s");
        add("trait.rbmk.neutron.fast", ruResearch ? "Быстрые нейтроны" : "Fast neutrons");
        add("trait.rbmk.neutron.slow", ruResearch ? "Медленные нейтроны" : "Slow neutrons");
        add("trait.rbmk.neutron.any", ruResearch ? "Любые нейтроны" : "Any neutrons");
        add("trait.rbmk.fluxFunc", ruResearch ? "Функция потока: %s" : "Flux function: %s");
        add("trait.rbmk.funcType", ruResearch ? "Тип функции: %s" : "Function type: %s");
        add("trait.rbmk.xenonGen", ruResearch ? "Образование ксенона: %s" : "Xenon generation: %s");
        add("trait.rbmk.xenonBurn", ruResearch ? "Выгорание ксенона: %s" : "Xenon burnoff: %s");
        add("trait.rbmk.heat", ruResearch ? "Нагрев на единицу потока: %s" : "Heat per flux: %s");
        add("trait.rbmk.diffusion", ruResearch ? "Теплопередача: %s" : "Heat diffusion: %s");
        add("trait.rbmk.skinTemp", ruResearch ? "Оболочка: %s" : "Cladding temperature: %s");
        add("trait.rbmk.coreTemp", ruResearch ? "Сердцевина: %s" : "Core temperature: %s");
        add("trait.rbmk.melt", ruResearch ? "Температура плавления: %s" : "Melting point: %s");
        add("desc.item.wasteCooling", ruResearch ? "Горячий топливный стержень" : "Hot fuel rod — let it cool before disassembly");
        add("gui.hbm_m.rbmk_control.insert", ruResearch ? "Вставить" : "Insert");
        add("gui.hbm_m.rbmk_control.withdraw", ruResearch ? "Извлечь" : "Withdraw");
        add("gui.hbm_m.rbmk_control.level", ruResearch ? "Положение: %s%%" : "Withdrawal: %s%%");
        add("gui.hbm_m.rbmk_control.target", ruResearch ? "Цель: %s%%" : "Target: %s%%");
        add("gui.hbm_m.rbmk_control.short_status", ruResearch ? "%s%%, цель: %s%%" : "%s%% out | Target %s%%");
        add("gui.hbm_m.rbmk_control.clear_group", ruResearch ? "Убрать цветовую группу" : "Clear color group");
        String[] groups = ruResearch ? new String[]{"Красная", "Жёлтая", "Зелёная", "Синяя", "Фиолетовая"}
                : new String[]{"Red", "Yellow", "Green", "Blue", "Purple"};
        for (int i = 0; i < groups.length; i++) add("gui.hbm_m.rbmk.group." + i,
                ruResearch ? groups[i] + " группа" : groups[i] + " control group");
        add(ModBlocks.RBMK_DISPLAY_BLANK.get(), ruResearch ? "РБМК Основа панели" : "RBMK Instrument Panel Base");
        add("gui.hbm_m.rbmk_display.linked", ruResearch ? "Дисплей РБМК подключён." : "RBMK wall display linked.");
        add("gui.hbm_m.rbmk_display.invalid_link", ruResearch ? "Отметьте колонну РБМК не далее 64 блоков." : "Mark a loaded RBMK column within 64 blocks first.");
    }

    private void addRbmkRadioTranslations(boolean ru) {
        add(ModItems.CIRCUIT_NUMITRON.get(), ru ? "Нумитронная схема" : "Numitron Circuit");
        add(ModBlocks.RADIO_TORCH_READER.get(), ru ? "Считыватель радиосигнала" : "Redstone-over-Radio Reader");
        add(ModBlocks.RADIO_TORCH_RECEIVER.get(), ru ? "Приёмник радиосигнала" : "Redstone-over-Radio Receiver");
        add(ModBlocks.RADIO_TORCH_SENDER.get(), ru ? "Передатчик радиосигнала" : "Redstone-over-Radio Sender");
        add("sounds.hbm_m.subtitle.rbmk_lever_start", ru ? "Рычаг РБМК движется" : "RBMK lever moves");
        add("sounds.hbm_m.subtitle.rbmk_lever_stop", ru ? "Рычаг РБМК защёлкивается" : "RBMK lever latches");
        add("sounds.hbm_m.subtitle.rbmk_lever_spark", ru ? "Рычаг РБМК искрит" : "RBMK lever sparks");
        String[][] strings = {
                {"apply", "Apply settings", "Сохранить параметры"},
                {"color", "Six-digit RGB color", "Цвет RGB из шести цифр"},
                {"label", "Readout label", "Подпись прибора"},
                {"channel", "Radio channel (case-sensitive)", "Радиоканал (с учётом регистра)"},
                {"min", "Low end of the dial", "Нижний предел шкалы"},
                {"max", "High end of the dial", "Верхний предел шкалы"},
                {"active", "Enable this readout", "Включить прибор"},
                {"graph_min", "Graph minimum; blank to scale automatically", "Минимум графика; пусто для автомасштаба"},
                {"graph_max", "Graph maximum; blank to scale automatically", "Максимум графика; пусто для автомасштаба"},
                {"shorten", "Abbreviate large numbers", "Сокращать большие числа"},
                {"zero_pad", "Pad with leading zeroes", "Заполнять нулями слева"},
                {"digit", "Toggle this digit", "Включить или отключить цифру"},
                {"lamps_first", "Edit lamps 1–3", "Настроить лампы 1–3"},
                {"lamps_last", "Edit lamps 4–6", "Настроить лампы 4–6"},
                {"dial_poll", "Polling: return to zero when the channel is silent", "Опрос: обнуление без сигнала"},
                {"poll", "Toggle polling", "Включить или отключить опрос"},
                {"metric", "Value from the block behind this reader", "Показатель блока за считывателем"},
                {"names", "RBMK values: columnheat, extraction, rodheat, depletion, xenon, flux, fastflux, slowflux, feed, steam", "Значения РБМК: columnheat, extraction, rodheat, depletion, xenon, flux, fastflux, slowflux, feed, steam"},
                {"remap", "Map incoming text to a redstone strength", "Сопоставить текст и силу сигнала"},
                {"remap_value", "Exact incoming text for this strength", "Точный текст для этой силы сигнала"},
                {"output", "Redstone output: %s / 15", "Сила сигнала: %s / 15"},
                {"input", "Redstone input: %s / 15", "Сила входного сигнала: %s / 15"},
                {"on_signal", "Signal sent when this control is on", "Сигнал при включении"},
                {"off_signal", "Signal sent when this lever is off", "Сигнал при выключении"},
                {"control_active", "Enable operation on the faceplate", "Разрешить управление на панели"},
                {"control_poll", "Keep sending while latched", "Передавать сигнал постоянно"},
                {"invalid", "Check the limits and colors", "Проверьте пределы и цвета"}
        };
        for (String[] entry : strings) add("gui.hbm_m.radio." + entry[0], entry[ru ? 2 : 1]);
    }

    private void addRbmkAutoControlTranslations(boolean ruResearch) {
        add("gui.hbm_m.rbmk_auto.curve", ruResearch ? "Кривая" : "Response curve");
        add("gui.hbm_m.rbmk_auto.scram", ruResearch ? "АЗ-5" : "SCRAM");
        add("gui.hbm_m.rbmk_auto.resume", ruResearch ? "Автоматика" : "Resume auto");
        add("gui.hbm_m.rbmk_auto.automatic", ruResearch ? "Авто" : "Auto");
        add("gui.hbm_m.rbmk_auto.manual", ruResearch ? "Ручн." : "Manual");
        add("gui.hbm_m.rbmk_auto.status", ruResearch ? "%s°C | %s | %s%%" : "%s°C | %s | %s%%");
        add("gui.hbm_m.rbmk_auto.withdrawal", ruResearch ? "Извлечение: 0% = закрыто" : "Withdrawal: 0% = inserted");
        add("gui.hbm_m.rbmk_auto.setting.0", ruResearch ? "Холод, стержень: %s%%" : "Cold rod: %s%%");
        add("gui.hbm_m.rbmk_auto.setting.1", ruResearch ? "Нагрев, стержень: %s%%" : "Hot rod: %s%%");
        add("gui.hbm_m.rbmk_auto.setting.2", ruResearch ? "Холод: %s°C" : "Cold heat: %s°C");
        add("gui.hbm_m.rbmk_auto.setting.3", ruResearch ? "Нагрев: %s°C" : "Hot heat: %s°C");
        add("gui.hbm_m.rbmk_auto.level_step", ruResearch ? "Шаг извлечения: 5 процентных пунктов" : "Adjust withdrawal by 5 percentage points");
        add("gui.hbm_m.rbmk_auto.heat_step", ruResearch ? "Шаг температуры: 25°C" : "Adjust temperature by 25°C");
        add("gui.hbm_m.rbmk_auto.function.linear", ruResearch ? "Линейная" : "Linear");
        add("gui.hbm_m.rbmk_auto.function.quad_up", ruResearch ? "Квадратичная" : "Quadratic");
        add("gui.hbm_m.rbmk_auto.function.quad_down", ruResearch ? "Обратная квадратичная" : "Inverse quadratic");
        add("gui.hbm_m.rbmk_auto.field.0", ruResearch ? "Извлечение при минимальной температуре (%)" : "Withdrawal at minimum heat (%)");
        add("gui.hbm_m.rbmk_auto.field.1", ruResearch ? "Извлечение при максимальной температуре (%)" : "Withdrawal at maximum heat (%)");
        add("gui.hbm_m.rbmk_auto.field.2", ruResearch ? "Минимальная температура (°C)" : "Minimum heat (°C)");
        add("gui.hbm_m.rbmk_auto.field.3", ruResearch ? "Максимальная температура (°C)" : "Maximum heat (°C)");
        add("gui.hbm_m.rbmk_auto.apply", ruResearch ? "Сохранить параметры" : "Apply curve settings");
        add("gui.hbm_m.rbmk_auto.invalid_curve", ruResearch ? "Проверьте пределы" : "Check the curve limits");
    }

    private void addLeviathanTranslations(boolean ru) {
        add("gui.hbm_m.chungus.automatic", ru ? "Автоматический выбор" : "Automatic");
        add("gui.hbm_m.chungus.selected", ru ? "Выбранный пар: %s" : "Selected steam: %s");
        add("gui.hbm_m.chungus.pending", ru ? "Ожидает освобождения баков" : "Waiting for existing steam to clear");
        add("sounds.hbm_m.subtitle.chungus_lever", ru ? "Щелчок рычага турбины" : "Turbine lever clanks");
        add("gui.hbm_m.silo_hatch.blocked", ru ? "Люк шахты перекрывает пуск." : "Silo hatch blocks launch. Open it fully first.");
    }

    private void addRbmkCraneTranslations(boolean ru) {
        add(ModBlocks.DECO_RBMK.get(), ru ? "Облицовка РБМК" : "RBMK Casing");
        String key = "gui.hbm_m.rbmk_crane.";
        add(key + "tool_help", ru ? "Отметьте колонну, затем нажмите на пульт крана." : "Mark a column, then use this on the crane console.");
        add(key + "center", ru ? "Колонна: %s" : "Selected column: %s");
        add(key + "linked", ru ? "Колонна привязана." : "Column linked.");
        add(key + "link_failed", ru ? "Не удалось привязать колонну." : "Cannot link this column.");
        add(key + "hoist", ru ? "Захват" : "Hoist");
        add(key + "loaded", ru ? "Стержень" : "Rod aboard");
        add(key + "no_cargo", ru ? "Нет груза" : "No cargo");
        add(key + "stage.travel", ru ? "В пути" : "Travelling");
        add(key + "stage.lower", ru ? "Опускание" : "Lowering");
        add(key + "stage.raise", ru ? "Подъём" : "Raising");
        add(key + "target.unlinked", ru ? "Нет привязки" : "Not linked");
        add(key + "target.unloaded", ru ? "Не загружено" : "Chunk unloaded");
        add(key + "target.not_column", ru ? "Нет колонны" : "No loadable column");
        add(key + "target.lid_closed", ru ? "Крышка закрыта" : "Lid closed");
        add(key + "target.obstructed", ru ? "Путь перекрыт" : "Hoist obstructed");
        add(key + "target.too_hot", ru ? "Слишком горячо" : "Rod too hot");
        add(key + "target.empty", ru ? "Нет стержня" : "No rod");
        add(key + "target.rejected", ru ? "Не подходит" : "Target rejects rod");
        add(key + "target.pick_up", ru ? "Можно взять" : "Ready to pick up");
        add(key + "target.deposit", ru ? "Можно уложить" : "Ready to deposit");
    }

    private void addPpeTranslations(boolean russian) {
        add("item.hbm_m.envsuit_helmet", russian ? "Шлем защитного костюма M1TTY" : "M1TTY Environment Suit Helmet");
        add("item.hbm_m.envsuit_plate", russian ? "Нагрудник защитного костюма M1TTY" : "M1TTY Environment Suit Chestplate");
        add("item.hbm_m.envsuit_legs", russian ? "Поножи защитного костюма M1TTY" : "M1TTY Environment Suit Leggings");
        add("item.hbm_m.envsuit_boots", russian ? "Ботинки защитного костюма M1TTY" : "M1TTY Environment Suit Boots");
        add("tooltip.hbm_m.envsuit.diving", russian ? "Заряженный комплект даёт воздух, ускоряет плавание и улучшает видимость под водой."
                : "Charged full set supplies air, propels swimming, and lights your view underwater.");
        add("config.hbm_m.field.respiratorOverlayOpacity", russian ? "Непрозрачность визора" : "Respirator visor opacity");
        add("config.hbm_m.field.respiratorOverlayOpacity.tooltip",
                russian ? "0 отключает визор, не изменяя защиту костюма."
                        : "Set to 0 to hide the visor without changing your armor's protection.");
        add("subtitles.hbm_m.filter_screw", russian ? "Установлен фильтр" : "Respirator filter clicks into place");
        add("item.hbm_m.suit_battery", russian ? "Переносная батарея костюма" : "Portable Suit Battery");
        add("tooltip.hbm_m.suit_battery.charge", russian ? "Даёт до 150 000 HE каждой части костюма."
                : "Adds up to 150,000 HE to each worn piece.");
        add("tooltip.hbm_m.suit_battery.requirements", russian ? "ПКМ: расходуется при зарядке полного комплекта силовой брони."
                : "Right-click with a matching powered set equipped. Consumed only if armor needs charge.");
        add("subtitles.hbm_m.suit_battery", russian ? "Костюм заряжается" : "Suit battery charges armor");
        add("item.hbm_m.hev_helmet", russian ? "Шлем HEV Mark IV" : "HEV Mark IV Helmet");
        add("item.hbm_m.hev_plate", russian ? "Нагрудник HEV Mark IV" : "HEV Mark IV Chestplate");
        add("item.hbm_m.hev_legs", russian ? "Поножи HEV Mark IV" : "HEV Mark IV Leggings");
        add("item.hbm_m.hev_boots", russian ? "Ботинки HEV Mark IV" : "HEV Mark IV Boots");
        add("overlay.hbm_m.hev.vitals", "+%s    ||%s%%");
        add("overlay.hbm_m.hev.dose", russian ? "Доза: %s рад" : "Dose: %s RAD");
        add("overlay.hbm_m.hev.rate", russian ? "Среда: %s рад/с" : "Ambient: %s RAD/s");
        add("item.hbm_m.paa_mining_chestplate", russian ? "Горный нагрудник PaA" : "PaA Mining Chestplate");
        add("item.hbm_m.paa_mining_leggings", russian ? "Горные поножи PaA" : "PaA Mining Leggings");
        add("item.hbm_m.paa_mining_boots", russian ? "Горные ботинки PaA" : "PaA Mining Boots");
        add("tooltip.hbm_m.paa_mining_set", russian ? "3 части: Спешка I. Шлем не нужен. Это не химзащита."
                : "3 mining pieces: Haste I. No helmet and no hazmat seal.");
        add("tooltip.hbm_m.paa_battle_set", russian ? "4 части боевого комплекта: химзащита."
                : "4 matching Battle Hazmat pieces: chemical protection.");
        add("tooltip.hbm_m.paa_seal.active", russian ? "Комплект герметичен (4/4)." : "Suit seal active (4/4).");
        add("tooltip.hbm_m.paa_seal.missing", russian ? "Для герметизации нужны: %s" : "Missing matching pieces: %s");
        add("tooltip.hbm_m.paa_seal.helmet", russian ? "шлем" : "helmet");
        add("tooltip.hbm_m.paa_seal.chestplate", russian ? "нагрудник" : "chestplate");
        add("tooltip.hbm_m.paa_seal.leggings", russian ? "поножи" : "leggings");
        add("tooltip.hbm_m.paa_seal.boots", russian ? "ботинки" : "boots");
        add("tooltip.hbm_m.paa_plate_source", russian ? "Золотой слиток + композитная пластина в доменной печи HBM."
                : "Gold ingot + mixed plate in the HBM Blast Furnace.");
        add("jei.hbm_m.paa_battle_guide", russian
                ? "Боевой комплект: шлем, нагрудник, поножи и ботинки. Нужно 23 пластины PaA. Шлему также нужны стеклянные панели и железная пластина. Горная броня PaA не обеспечивает герметичность."
                : "Battle Hazmat: helmet, chestplate, leggings and boots. The full set takes 23 PaA plates; the helmet also needs panes and an iron plate. PaA Mining armor does not seal the suit.");
        add("tooltip.hbm_m.classic_power.filter", russian ? "Встроенный фильтр воздуха. Защиты от ослепления нет."
                : "Built-in air filtration. No glare protection.");
        add("tooltip.hbm_m.classic_power.visor", russian ? "Встроенный фильтр воздуха и защита от ослепления."
                : "Built-in air filtration and glare protection.");
        add("tooltip.hbm_m.schrabidium_armor.set", russian
                ? "Полный комплект: защита от урона, скорость, прыгучесть, сила и спешка."
                : "Full suit: damage reduction, Speed, Jump Boost, Strength and Haste.");
        add("tooltip.hbm_m.euphemium.set", russian ? "Полный комплект: защита от урона, восстановление и мягкое падение."
                : "Full set: prevents ordinary damage, restores health and food, and slows falls.");
        add("tooltip.hbm_m.euphemium.seal", russian ? "Встроенная герметизация. Фильтр не требуется."
                : "Sealed helmet. No cartridge required.");
        add("tooltip.hbm_m.watch.stopped", russian ? "Часы остановились в 2:34." : "The cracked watch stopped at 2:34.");
        add(ModBlocks.MACHINE_WASTE_DRUM.get(), russian ? "Бочка охлаждения топлива" : "Spent Fuel Pool Drum");
        add("gui.hbm_m.spent_fuel_pool.wet", russian ? "Есть вода" : "Water present");
        add("gui.hbm_m.spent_fuel_pool.dry", russian ? "Нужна вода" : "Needs adjacent water");
        add("jei.hbm_m.spent_fuel_pool", russian
                ? "Поставьте рядом с водой для охлаждения извлечённых стержней РБМК. Вода не расходуется."
                : "Place beside water to cool removed RBMK rods below 50 °C without consuming water or changing burnup.");
        add("tooltip.hbm_m.book_of_boxcars", russian
                ? "Издание 4, страницы с золотым обрезом. ПКМ: открыть."
                : "Fourth edition, gold-lined pages. Right-click to open.");
        add("jei.hbm_m.boxcars", russian ? "Книга Вагонов" : "Book of Boxcars");
        add("jei.hbm_m.boxcars_order", russian ? "Слоты читаются слева направо, сверху вниз."
                : "Fill the slots in order, from left to right and top to bottom.");
        add("jei.hbm_m.boxcars_vault", russian ? "Книгу и печатные штампы можно найти в метеоритных хранилищах."
                : "Find the book and printing stamps in Meteor Vaults. Their surface markers lead down to the loot.");
        for (int i = 0; i < ModItems.BOXCAR_PAGES.size(); i++) {
            add(ModItems.BOXCAR_PAGES.get(i).get(), (russian ? "Книга Вагонов: страница " : "Book of Boxcars: Page ") + (i + 1));
            add(ModItems.BOXCAR_STAMPS.get(i).get(), (russian ? "Печатный штамп: часть " : "Printing Press Stamp: Part ") + (i + 1));
        }
        if (russian) add(ModItems.BOOK_OF_.get(), "Книга Вагонов");
        add(ModBlocks.GEM_RICH_BASALT.get(), russian ? "Самоцветный базальт" : "Gem-Rich Basalt");
        add(ModBlocks.ORE_ALEXANDRITE.get(), russian ? "Александритовая руда" : "Alexandrite Ore");
        add(ModItems.PARTS_LEGENDARY.get(), russian ? "Легендарные детали I" : "Tier 1 Legendary Parts");
        add(ModItems.PARTS_LEGENDARY_TIER2.get(), russian ? "Легендарные детали II" : "Tier 2 Legendary Parts");
        add(ModItems.RPA_HELMET.get(), russian ? "Шлем силовой брони Оставшихся" : "Remnants Power Armor Helmet");
        add(ModItems.RPA_PLATE.get(), russian ? "Нагрудник силовой брони Оставшихся" : "Remnants Power Armor Chestplate");
        add(ModItems.RPA_LEGS.get(), russian ? "Поножи силовой брони Оставшихся" : "Remnants Power Armor Leggings");
        add(ModItems.RPA_BOOTS.get(), russian ? "Ботинки силовой брони Оставшихся" : "Remnants Power Armor Boots");
        add(ModItems.NCRPA_HELMET.get(), russian ? "Шлем силовой брони рейнджера НКР" : "NCR Ranger Power Armor Helmet");
        add(ModItems.NCRPA_PLATE.get(), russian ? "Нагрудник силовой брони рейнджера НКР" : "NCR Ranger Power Armor Chestplate");
        add(ModItems.NCRPA_LEGS.get(), russian ? "Поножи силовой брони рейнджера НКР" : "NCR Ranger Power Armor Leggings");
        add(ModItems.NCRPA_BOOTS.get(), russian ? "Ботинки силовой брони рейнджера НКР" : "NCR Ranger Power Armor Boots");
        add("tooltip.hbm_m.ncrpa.optics", russian ? "Полный заряженный комплект: ночное зрение при включённом VATS."
                : "Full powered set: night vision while VATS is active.");
        add("tooltip.hbm_m.ncrpa.sprint", russian ? "Нагрудник увеличивает скорость спринта."
                : "Chestplate assists sprinting.");
        add("tooltip.hbm_m.ncrpa.source", russian ? "Редкая добыча из красной комнаты." : "Rare Red Room treasure.");
        add(ModItems.GUN_PA_MELEE.get(), russian ? "Контроллер ближнего боя силовой брони" : "Power Armor - Melee Controller");
        add("tooltip.hbm_m.remnant_melee.equip", russian ? "Требует полный комплект брони Оставшихся или рейнджера НКР. Заряд не расходуется."
                : "Requires a matching Remnants or NCR Ranger set. No suit charge required.");
        add("tooltip.hbm_m.remnant_melee.controls", russian ? "%s: комбо. %s: сильный удар."
                : "%s: combo. %s: heavy strike.");
        add("subtitles.hbm_m.remnant_punch", russian ? "Перчатка силовой брони бьёт" : "Servo fist hits");
        add("subtitles.hbm_m.remnant_blade", russian ? "Клинок силовой брони бьёт" : "Ranger blade strikes");
        add("item.hbm_m.gun_pa_ranged", russian ? "Пульт запуска ракет рейнджера НКР" : "NCR Ranger Ranged Controller");
        add("item.hbm_m.ammo_rocket_he", russian ? "Осколочно-фугасная ракета" : "High-Explosive Rocket");
        add("item.hbm_m.ammo_rocket_heat", russian ? "Кумулятивная ракета" : "Shaped Charge Rocket");
        add("item.hbm_m.ammo_rocket_demo", russian ? "Штурмовая ракета" : "Demolition Rocket");
        add("item.hbm_m.ammo_rocket_inc", russian ? "Зажигательная ракета" : "Incendiary Rocket");
        add("item.hbm_m.ammo_rocket_phosphorus", russian ? "Ракета с белым фосфором" : "White Phosphorus Rocket");
        add("entity.hbm_m.ncr_rocket", russian ? "Ракета рейнджера НКР" : "NCR Ranger Rocket");
        add("tooltip.hbm_m.ncr_ranged.equip", russian ? "Нужен полный комплект рейнджера НКР. Заряд брони не расходуется."
                : "Requires the full NCR Ranger suit. Does not spend suit charge.");
        add("tooltip.hbm_m.ncr_ranged.controls", russian ? "%s: наведение взглядом. %s: прямой пуск."
                : "%s: guide with your aim. %s: fire straight.");
        add("tooltip.hbm_m.ncr_ranged.ammo", russian ? "Использует первую подходящую ракету с панели или из инвентаря."
                : "Uses the first compatible rocket in your hotbar or inventory.");
        add("tooltip.hbm_m.ncr_ranged.suit", russian ? "Полный комплект позволяет использовать пульт запуска ракет НКР."
                : "The full set can use the NCR Ranger Ranged Controller.");
        add("tooltip.hbm_m.ncr_rocket.he", russian ? "Взрыв поражает блоки и существ." : "Blast affects terrain and nearby targets.");
        add("tooltip.hbm_m.ncr_rocket.heat", russian ? "Усиленный урон при прямом попадании." : "Extra damage on a direct hit.");
        add("tooltip.hbm_m.ncr_rocket.demo", russian ? "Разрушает блоки; поражает существ только у точки удара."
                : "Breaks terrain; harms targets only near the impact center.");
        add("tooltip.hbm_m.ncr_rocket.inc", russian ? "Оставляет горящую область на 15 секунд."
                : "Leaves a burning patch for 15 seconds.");
        add("tooltip.hbm_m.ncr_rocket.phosphorus", russian ? "Оставляет горящую область на 30 секунд."
                : "Leaves a longer-burning patch for 30 seconds.");
        add("subtitles.hbm_m.ncr_launch", russian ? "Рейнджер запускает ракету" : "Ranger rocket launches");
        add("subtitles.hbm_m.ncr_dry", russian ? "Пульт запуска щёлкает" : "Ranger controller clicks");
        add("tooltip.hbm_m.bismuth.unpowered", russian ? "Полный комплект работает без батарей. %s — рывок."
                : "Full suit works without power. Press %s to dash.");
        add("tooltip.hbm_m.bottled_cloud", russian ? "Мод нагрудника: +12,5% скорости и три рывка."
                : "Chestplate upgrade: +12.5% speed and three rechargeable dashes.");
        add("tooltip.hbm_m.bottled_cloud.source", russian ? "Добыча с Человека в маске. Установка на бронестоле."
                : "Dropped by the Mask Man. Install at the Armor Modification Table.");
        add("subtitles.hbm_m.suit_dash", russian ? "Рывок брони" : "Armor dashes");
        add(ModBlocks.OSMIRIDIUM_TEKTITE.get(), russian ? "Осмиридиевый тектит" : "Osmiridium-Infused Tektite");
        add(ModItems.POWDER_TEKTITE.get(), russian ? "Тектитовый порошок" : "Tektite Powder");
        add(ModItems.POWDER_IMPURE_OSMIRIDIUM.get(), russian ? "Неочищенный порошок осмиридия" : "Impure Osmiridium Powder");
        add("tooltip.hbm_m.recipe_pressure", russian ? "Необходимое давление: %s PU" : "Required pressure: %s PU");
        addAcceleratorTranslations(russian);
        add("tooltip.hbm_m.steamsuit_fuel", russian ? "Пар: %s / %s мВ" : "Steam: %s / %s mB");
        add("jei.hbm_m.hot_ingot_cooling.title", russian ? "Остывание слитков" : "Ingot Cooling");
        add("jei.hbm_m.hot_ingot_cooling.carry", russian ? "Остывает в инвентаре" : "Cool in your inventory");
        add("tooltip.hbm_m.hot_ingot_cooling", russian ? "После остывания: %s" : "Cools into: %s");
        for (int fold = 0; fold < ModItems.CHAINSTEEL_FOLDS; fold++) {
            if (fold > 0) add(ModItems.dustedSteel(fold, false).get(),
                    (russian ? "Пыльная сталь (сложений: " : "Dusted Steel (Folds: ") + fold + "/10)");
            add(ModItems.dustedSteel(fold, true).get(),
                    (russian ? "Горячая пыльная сталь (сложений: " : "Hot Dusted Steel (Folds: ") + fold + "/10)");
        }
        add("key.hbm_m.lunar_jetpack", russian ? "Переключить полёт брони" : "Toggle Suit Flight");
        add("message.hbm_m.jetpack.on", russian ? "Ранец включён" : "Jetpack enabled");
        add("message.hbm_m.jetpack.off", russian ? "Ранец выключен" : "Jetpack disabled");
        add("tooltip.hbm_m.jetpack.fly", russian ? "Вертикальная тяга." : "Vertical thrust.");
        add("tooltip.hbm_m.jetpack.break", russian ? "Автоматическое торможение в воздухе. Красться — отключить; красться с прыжком — зависнуть."
                : "Automatically brakes in midair. Sneak to descend; sneak + jump to hover.");
        add("tooltip.hbm_m.jetpack.vector", russian ? "Направляет тягу по взгляду." : "Steer in the direction you look.");
        add("tooltip.hbm_m.jetpack.boost", russian ? "Усиленная направленная тяга с большим расходом топлива."
                : "Stronger vectored thrust with higher fuel consumption.");
        add("item.hbm_m.jetpack_modular", russian ? "Модульный реактивный ранец" : "Modular Jetpack");
        var jetpackPartNames = russian ? java.util.List.of("Бак угольного газа", "Керосиновый бак", "Бак реактивного топлива",
                "Дополнительные баки", "Малые двигатели", "Большой двигатель", "Стабилизатор", "Крылья ранца")
                : java.util.List.of("Coal Gas Jetpack Tank", "Kerosene Jetpack Tank", "Reformed Kerosene Jetpack Tank",
                "Jetpack Extension Tanks", "Jetpack Thrusters", "Large Jetpack Thruster", "Jetpack Stabilizer", "Jetpack Wings");
        for (var part : com.hbm_m.armormod.item.ModularJetpackItem.Part.values())
            add("item.hbm_m." + part.registryPath(), jetpackPartNames.get(part.ordinal()));
        add("tooltip.hbm_m.jetpack.modular", russian ? "Управление тягой зависит от установленного модуля."
                : "Tilt to steer, fit a stabilizer for vertical lift, or fit wings to glide.");
        add("tooltip.hbm_m.jetpack.modular.no_tank", russian ? "Топливный бак не установлен." : "No fuel tank installed.");
        add("tooltip.hbm_m.jetpack.modular.no_thruster", russian ? "Двигатель не установлен." : "No thruster installed.");
        add("tooltip.hbm_m.jetpack.modular.fitted", russian ? "Установлено: %s" : "Fitted: %s");
        add("tooltip.hbm_m.jetpack.modular.install", russian ? "Используйте, надев модульный ранец." : "Use while wearing a Modular Jetpack.");
        add("tooltip.hbm_m.jetpack.modular.purge", russian ? "Замена основного бака сбрасывает оставшееся топливо."
                : "Replacing the main tank discards the remaining fuel.");
        add("tooltip.hbm_m.jetpack.modular.extension", russian ? "Добавляет 6000 мВ к установленному баку." : "Adds 6,000 mB to an installed tank.");
        add("tooltip.hbm_m.jetpack.controls", russian ? "%s — тяга; %s — переключить полёт." : "Hold %s for thrust; %s toggles flight.");
        add("tooltip.hbm_m.jetpack.fuel", "%s: %s / %s mB");
        add("tooltip.hbm_m.jetpack.fit", russian ? "Наденьте или установите в нагрудник. Заправка: красться и использовать ранец с топливом в другой руке."
                : "Wear it or fit it to a chestplate. Sneak-use with fuel in your other hand to refill.");
        add("tooltip.hbm_m.jetpack.reserve", russian ? "Используйте для заправки надетого ранца: до 1000 мВ керосина."
                : "Use to refill a worn jetpack with up to 1,000 mB of kerosene.");
        add("tooltip.hbm_m.wings.fit", russian ? "Наденьте или установите в нагрудник." : "Wear them or fit them to a chestplate.");
        add("tooltip.hbm_m.wings.limp", russian ? "Замедляют падение и защищают от урона. Удерживайте %s для планирования."
                : "Slows falls and prevents fall damage. Hold %s while falling to glide.");
        add("tooltip.hbm_m.wings.murky", russian ? "Полёт без топлива, зависание и защита от падения." : "Fuel-free thrust, hovering and fall protection.");
        add("tooltip.hbm_m.wings.murky_controls", russian ? "%s — взлёт; %s — спуск (вместе — зависание); %s — переключение полёта."
                : "Hold %s to climb, %s to descend, or both to hover. %s toggles flight.");
        add("message.hbm_m.wings.on", russian ? "Полёт на крыльях включён" : "Wing flight enabled");
        add("message.hbm_m.wings.off", russian ? "Полёт на крыльях выключен" : "Wing flight disabled");
        add("subtitles.hbm_m.jetpack_thrust", russian ? "Шум реактивного ранца" : "Jetpack fires");
        add("subtitles.hbm_m.jetpack_tank", russian ? "Заправка реактивного ранца" : "Jetpack refills");
        add("key.hbm_m.mining_lamp", russian ? "Переключить лампу шахтёрского шлема" : "Toggle Mining Lamp");
        add("tooltip.hbm_m.no9.threshold", russian ? "Поглощает %s ед. блокируемого урона" : "Absorbs %s points of blockable damage");
        add("tooltip.hbm_m.no9.lamp", russian ? "%s: переключить направленную лампу" : "%s: toggle the aimed lamp");
        add(ModItems.NOSSY_HAT.get(), russian ? "Шикарная шляпа" : "Fabulous Hat");
        add("tooltip.hbm_m.nossy_hat.source", russian
                ? "Редкая добыча при убийстве зомби или кадавра."
                : "Rare find when you defeat a zombie or husk.");
        add("tooltip.hbm_m.ash_goggles", russian ? "Уменьшают видимый пепел рядом с отложениями Дигаммы"
                : "Reduces haze around Digamma Ash deposits");
        add("jei.hbm_m.drx_ash", russian
                ? "DRX-лазер оставляет пепел в мягком твёрдом блоке под преградой. Для обжига должны быть включены тепловые опасности."
                : "A powered DRX FEL leaves ash in soft solid ground beneath an obstruction. Enable Hot Hazards for beam scorching.");
        add("tooltip.hbm_m.lunar.jetpack", russian
                ? "Полный заряженный комплект: прыжок включает тягу, приседание в воздухе — планирование."
                : "Charged full set: hold Jump to climb; crouch while falling to glide.");
        add("message.hbm_m.lunar.jetpack_on", russian ? "Лунный ранец включён" : "Lunar jetpack enabled");
        add("message.hbm_m.lunar.jetpack_off", russian ? "Лунный ранец выключен" : "Lunar jetpack disabled");
        add("message.hbm_m.dnt.rocket_on", russian ? "Реактивные ботинки включены" : "DNT rocket boots enabled");
        add("message.hbm_m.dnt.rocket_off", russian ? "Реактивные ботинки выключены" : "DNT rocket boots disabled");
        add("subtitles.hbm_m.dnt_thrust", russian ? "Реактивные ботинки гудят" : "DNT rocket boots fire");
        add("tooltip.hbm_m.dnt.protection", russian ? "Заряженный комплект: герметичная броня, блокирует обычный урон и 99,9 % урона от взрывов" : "Powered set: air seal, blocks ordinary hits and 99.9% of blast damage");
        add("tooltip.hbm_m.dnt.rocket_boots", russian ? "%s: взлёт. %s: быстрое снижение. %s: переключить полёт." : "%s: boost. %s: descend faster. %s: toggle flight.");
        add("subtitles.hbm_m.lunar_thrust", russian ? "Гудит лунный реактивный ранец" : "Lunar jetpack fires");
        add(ModItems.TANK_XENON.get(), russian ? "Стальной баллон с ксеноном (1 000 мБ)" : "Xenon Tank (1,000 mB)");
        add(ModBlocks.ORE_NETHER_FIRE.get(), russian ? "Незерская фосфорная руда" : "Nether Phosphorus Ore");
        add("tooltip.hbm_m.lunar.shutdown", russian
                ? "После разрядки рабочего комплекта снимите повязку за 5 секунд."
                : "If a running suit loses power, remove the eyepatch within 5 seconds.");
        add("message.hbm_m.lunar.shutdown_warning", russian
                ? "Авария: снимите повязку или зарядите костюм (5 сек.)!"
                : "Lunar power failure: remove eyepatch or recharge (5s)!");
        add("death.attack.lunar", russian ? "%1$s забыл зарядить жизненно важные органы." : "%1$s forgot to charge their vital organs.");
        if (russian) {
            add(ModItems.BJ_HELMET.get(), "Повязка с тепловизором");
            add(ModItems.BJ_PLATE.get(), "Лунная кибернетическая броня");
            add(ModItems.BJ_PLATE_JETPACK.get(), "Лунная кибернетическая броня с ранцем");
            add(ModItems.BJ_LEGS.get(), "Лунные кибернетические ноги");
            add(ModItems.BJ_BOOTS.get(), "Лунные шипованные ботинки");
        }
        add("tooltip.hbm_m.dieselsuit_fuel", russian ? "Дизель: %s / %s мВ" : "Diesel: %s / %s mB");
        add("tooltip.hbm_m.dieselsuit_use", russian
                ? "Принимает обычный и крекинговый дизель. Бонусы требуют четыре заправленные части."
                : "Accepts diesel and cracked diesel. Set bonuses require four fueled pieces.");
        if (russian) {
            add(ModItems.DIESELSUIT_HELMET.get(), "Дизельный шлем с датчиками");
            add(ModItems.DIESELSUIT_PLATE.get(), "Дизельный нагрудный привод");
            add(ModItems.DIESELSUIT_LEGS.get(), "Дизельные поножи с сервоприводами");
            add(ModItems.DIESELSUIT_BOOTS.get(), "Дизельные ботинки на каблуках");
        }
        add("tooltip.hbm_m.meteorite_heat", russian ? "Нагрев: %s%%. Для ковки нужно не менее 50%%."
                : "Heat: %s%%. Smithing requires at least 50%%.");
        add("tooltip.hbm_m.tungsten_crate.transmutation", russian
                ? "Гамма-лазер ЛСЭ превращает полониевые заготовки в ярхонит."
                : "A gamma FEL beam turns Polonium Billets into Yharonite here.");
        add("gui.hbm_m.tungsten_crate.beam_progress", russian
                ? "Облучение: %s / %s" : "Paid beam exposure: %s / %s");
        add("jei.hbm_m.tungsten_beam.title", russian ? "Лучевая обработка" : "FEL Beam Treatment");
        add("jei.hbm_m.tungsten_beam.pulses", russian ? "Импульсы гамма-луча: %s" : "Powered gamma pulses: %s");
        add("jei.hbm_m.tungsten_beam.align", russian ? "Наведите луч на ящик" : "Aim beam into the crate");
        add("jei.hbm_m.ancient_scrap", russian
                ? "Ищите под пустынной пирамидой Древней гробницы. Нужна алмазная кирка или лучше. Осторожно: радиоактивный газ."
                : "Look below the desert pyramid of an Ancient Tomb. Bring a diamond-tier pickaxe or better. Beware radioactive tomb gas.");
        add("tooltip.hbm_m.demon_core_open.land", russian
                ? "Уроните предмет на твёрдый пол: он закроется и вернёт отвёртку."
                : "Drop onto a solid floor to close it and recover the screwdriver.");
        add("jei.hbm_m.demon_core_drop.title", russian ? "Закрытие ядра" : "Closing the Core");
        add("jei.hbm_m.demon_core_drop.land", russian ? "Уроните на твёрдый пол" : "Drop onto a solid floor");
        add("jei.hbm_m.albion_collision.title", russian ? "Столкновения в Альбионе" : "Albion Collisions");
        add("gui.hbm_m.exposure.energy", russian ? "Энергия: %s / %s; %s за такт" : "Energy: %s / %s; %s per tick");
        add("gui.hbm_m.exposure.doses", russian ? "Частицы: %s / %s" : "Particle doses: %s / %s");
        add("gui.hbm_m.exposure.idle", russian ? "Ожидание материала" : "Waiting for material");
        add("gui.hbm_m.exposure.no_particle", russian ? "Нужна капсула с частицей" : "A particle capsule is required");
        add("gui.hbm_m.exposure.wrong_feed", russian ? "Материал несовместим с частицей" : "Material does not match the stored particle");
        add("gui.hbm_m.exposure.shell_blocked", russian ? "Выход пустых капсул заблокирован" : "Empty capsule output is blocked");
        add("gui.hbm_m.exposure.product_blocked", russian ? "Выход продукта заблокирован" : "Product output is blocked");
        add("gui.hbm_m.exposure.no_power", russian ? "Не хватает энергии" : "Not enough power to keep processing");
        add("gui.hbm_m.exposure.incomplete", russian ? "Секция камеры отсутствует или не загружена" : "Part of the chamber is missing or unloaded");
        add("gui.hbm_m.exposure.running", russian ? "Идёт облучение" : "Exposing material");
        add("jei.hbm_m.exposure.batch", russian ? "Одна капсула: восемь облучений" : "One capsule: eight exposures");
        add("jei.hbm_m.exposure.cost", russian ? "%s тактов при %s энергии за такт" : "%s ticks at %s energy per tick");
        add("jei.hbm_m.albion_collision.injector", russian ? "Ввод" : "Injector");
        add("jei.hbm_m.albion_collision.detector_shells", russian ? "Капсулы детектора" : "Detector shells");
        add("jei.hbm_m.albion_collision.momentum", russian ? "Мин. импульс: %s" : "Min. momentum: %s");
        add("jei.hbm_m.albion_collision.coolant", russian ? "Хладагент ПФМ, ≤123 K" : "Cold PFM coolant, ≤123 K");
        if (russian) {
            add(ModItems.DEMON_CORE_OPEN.get(), "Приоткрытое ядро Дьявола");
            add(ModItems.DEMON_CORE_CLOSED.get(), "Закрытое ядро Дьявола");
        }
        if (russian) {
            add(ModBlocks.ANCIENT_SCRAP.get(), "Древний металлолом");
            add(ModBlocks.GAS_RADON_TOMB.get(), "Газ древней гробницы");
        }
        add("tooltip.hbm_m.steamsuit_use", russian
                ? "Заправляйте обычным паром. Полный комплект даёт Спешку V и герметичность."
                : "Fill with regular HBM steam. A full fueled set grants Haste V and seals against airborne hazards.");
        add("tooltip.hbm_m.hazmat_kit.equip", russian ? "ПКМ: надеть костюм. Старая броня будет возвращена." : "Right-click to equip the suit and recover your old armor.");
        add("message.hbm_m.hazmat_kit.bound", russian ? "Нельзя заменить броню с проклятием несъёмности." : "The kit cannot replace armor with Curse of Binding.");
        add("effect.hbm_m.berylliosis", russian ? "Бериллиоз" : "Berylliosis");
        add("sounds.hbm_m.player.cough", russian ? "Игрок кашляет" : "Player coughs");
        add("message.hbm_m.beryllium_dust", russian ? "Бериллиевая пыль! Отойдите или наденьте полный защитный костюм." : "Beryllium dust! Step away or wear a full protective suit.");
        add("effect.hbm_m.asbestos_cancer", russian ? "Рак от воздействия асбеста" : "Asbestos-Related Cancer");
        add("effect.hbm_m.stability", russian ? "Стабильность" : "Stability");
        add(ModItems.PILL_IODINE.get(), russian ? "Таблетка йода" : "Iodine Pill");
        add(ModItems.RADX.get(), russian ? "Рад-Х" : "Rad-X");
        add("effect.hbm_m.iodine", russian ? "Йодная защита" : "Iodine Protection");
        add("effect.hbm_m.radx", russian ? "Защита Рад-Х" : "Rad-X Protection");
        add(ModItems.RADAWAY_STRONG.get(), russian ? "Усиленный антирадин" : "Strong RadAway");
        add(ModItems.RADAWAY_FLUSH.get(), russian ? "Супер-антирадин" : "Elite RadAway");
        if (russian) {
            add(ModItems.IV_EMPTY.get(), "Пустой пакет для инфузий");
            add(ModItems.IV_BLOOD.get(), "Пакет крови");
            add(ModBlocks.MUSH.get(), "Светящийся гриб");
        }
        add("tooltip.hbm_m.radaway.duration", russian
                ? "Снимает накопленную дозу радиации HBM в течение %s с."
                : "Removes accumulated HBM radiation over %s seconds.");
        add("tooltip.hbm_m.radaway.reusable_bag", russian ? "Пустой пакет можно использовать снова."
                : "Returns a reusable IV Bag.");
        add("tooltip.hbm_m.radiation_prevention.reduction", russian
                ? "Снижает обычную дозу радиации HBM на %s%% на %s с."
                : "Reduces ordinary HBM radiation intake by %s%% for %s seconds.");
        add("tooltip.hbm_m.radiation_prevention.future_only", russian
                ? "Не лечит накопленную дозу. Действует только сильнейший бонус препарата."
                : "Does not remove accumulated dose. Only the strongest medicine bonus applies.");
        add(ModItems.FIVE_HTP.get(), russian ? "Таблетки энтерамина" : "Enteramine Pills");
        add(ModItems.IRON_CLADDING.get(), russian ? "Железная обшивка" : "Iron Cladding");
        add("tooltip.hbm_m.cmb_set", russian ? "Полный комплект: Скорость III, Спешка III, Сила V."
                : "Full set: Speed III, Haste III and Strength V.");
        add(ModItems.DNT_SCRAP_HELMET.get(), russian ? "Кустарный динейтрониевый шлем" : "Scrap Dineutronium Helmet");
        add(ModItems.DNT_SCRAP_CHESTPLATE.get(), russian ? "Кустарный динейтрониевый нагрудник" : "Scrap Dineutronium Chestplate");
        add(ModItems.DNT_SCRAP_LEGGINGS.get(), russian ? "Кустарные динейтрониевые поножи" : "Scrap Dineutronium Leggings");
        add(ModItems.DNT_SCRAP_BOOTS.get(), russian ? "Кустарные динейтрониевые ботинки" : "Scrap Dineutronium Boots");
        if (russian) {
            add(ModItems.JACKT.get(), "Чертовски стильная баллистическая куртка");
            add(ModItems.JACKT2.get(), "Чертовски стильная баллистическая куртка 2: Токийский Дрифт");
            add(ModItems.ZIRCONIUM_LEGS.get(), "Циркониевые штаны");
        }
        add("tooltip.hbm_m.digamma_robes", russian ? "Защита от сильной дигаммы: комплект, Стабильность и максимум здоровья меньше 3."
                : "Advanced Digamma protection: full set, Stability, and below 3 max health.");
        add("tooltip.hbm_m.digamma_robes.mods", russian ? "Для каждой модифицированной части нужна железная обшивка."
                : "Any modified piece needs Iron Cladding.");
        add("tooltip.hbm_m.enteramine", russian ? "Снимает дозу дигаммы и даёт Стабильность на 10 минут."
                : "Clears Digamma dose and grants Stability for 10 minutes.");
        add("tooltip.hbm_m.iron_cladding", russian ? "+0,5 сопротивления отбрасыванию" : "+0.5 knockback resistance when worn");
        add(ModItems.OBSIDIAN_CLADDING.get(), russian ? "Обсидиановая обшивка" : "Obsidian Skin");
        if (russian) {
            add(ModItems.ARMOR_POLISH.get(), "Полироль для брони ШайнингАрмор™");
            add(ModItems.PADS_RUBBER.get(), "Резиновые накладки");
            add(ModItems.PADS_SLIME.get(), "Слизневые накладки");
            add(ModItems.PADS_STATIC.get(), "Статические накладки");
        }
        add("tooltip.hbm_m.obsidian_cladding", russian ? "Защищает выброшенную броню, но не её владельца."
                : "Protects dropped armor from damage. Does not protect the wearer.");
        add("tooltip.hbm_m.armor_polish", russian ? "5%% шанс отменить урон за каждую часть брони. Добыча: оружейники и Красные комнаты."
                : "5%% chance per worn piece to negate damage. Found in weaponsmiths and Red Rooms.");
        if (russian) {
            add(ModItems.BANDAID.get(), "Бархатный пластырь");
            add(ModItems.SERUM.get(), "Сыворотка");
        }
        add("tooltip.hbm_m.bandaid", russian ? "3%% шанс отменить удар и полностью вылечиться за каждую часть брони."
                : "3%% chance per worn piece to cancel the hit and fully heal.");
        add("tooltip.hbm_m.serum", russian ? "Снимает Отравление и даёт Силу V на 5 секунд."
                : "Removes Poison and grants Strength V for 5 seconds.");
        add("jei.hbm_m.bandaid_source", russian ? "Добыча из Красных комнат или редкий трофей с животных."
                : "Found in Red Rooms or rarely dropped by animals killed by a player.");
        add("jei.hbm_m.serum_source", russian ? "Добыча из шахт и Красных комнат или редкий трофей с пещерных пауков."
                : "Found in mineshafts and Red Rooms, or rarely dropped by cave spiders killed by a player.");
        if (russian) {
            add(ModItems.QUARTZ_PLUTONIUM.get(), "Плутонический кварц");
            add(ModItems.MORNING_GLORY.get(), "Ипомея");
            add(ModItems.SPIDER_MILK.get(), "Паучье молоко");
        }
        add("tooltip.hbm_m.quartz_plutonium", russian ? "Снимает 10 рад накопленной дозы за каждую надетую часть брони при ударе."
                : "On hit, removes 10 RAD of accumulated dose per worn piece.");
        add("tooltip.hbm_m.morning_glory", russian ? "Снимает Иссушение; 5%% шанс получить Сопротивление V на 5 секунд при ударе."
                : "Removes Wither. Each worn piece has a 5%% chance to grant Resistance V for 5 seconds on hit.");
        add("tooltip.hbm_m.spider_milk", russian ? "Снимает вредные эффекты, но не лечит болезни от промышленных воздействий."
                : "Removes harmful status effects, but does not cure industrial exposure diseases.");
        add("jei.hbm_m.quartz_plutonium_source", russian ? "Красные комнаты или редкий бонус при ручном извлечении уранового слитка HBM из печи."
                : "Found in Red Rooms or as a rare bonus when taking an HBM uranium ingot from a furnace.");
        add("jei.hbm_m.morning_glory_source", russian ? "Добыча из запертых Красных комнат."
                : "Found in locked Red Rooms.");
        add("jei.hbm_m.spider_milk_source", russian ? "Красные комнаты или редкий трофей с убитых игроком пауков."
                : "Found in Red Rooms or rarely dropped by spiders killed by a player.");
        if (russian) {
            add(ModItems.INK.get(), "林 Чернила");
            add(ModItems.BATHWATER.get(), "Ядовитая мыльная вода");
            add(ModItems.BATHWATER_MK2.get(), "Ядовитая мыльная вода (с запахом лошади)");
            add(ModItems.BOTTLE_MERCURY.get(), "Бутылка ртути");
        }
        add("tooltip.hbm_m.ink", russian ? "10%% шанс отменить удар и рассыпать цветы за каждую надетую часть брони."
                : "Each worn piece has a 10%% chance to cancel the hit and drop flowers.");
        add("tooltip.hbm_m.bathwater", russian ? "Накладывает Отравление III на живого нападающего на 10 секунд."
                : "Inflicts Poison III on living attackers for 10 seconds.");
        add("tooltip.hbm_m.bathwater_mk2", russian ? "Накладывает Иссушение V на живого нападающего на 10 секунд."
                : "Inflicts Wither V on living attackers for 10 seconds.");
        add("jei.hbm_m.ink_source", russian ? "Рецепт с цветами и полиролью или добыча из Красных комнат."
                : "Craft with flowers and Armor Polish, or find it in Red Rooms.");
        add("jei.hbm_m.bathwater_source", russian ? "Редкая добыча из шахт или сундуков деревенских оружейников."
                : "Rare mineshaft or village weaponsmith chest loot.");
        add("jei.hbm_m.bathwater_mk2_source", russian ? "Улучшение ядовитой мыльной воды с четырьмя бутылками ртути и ядерными отходами."
                : "Upgrade Toxic Soapy Water with four mercury bottles and four Nuclear Waste items.");
        add("jei.hbm_m.mercury_bottle", russian ? "1000 мБ. Для наполнения поставьте стеклянную бутылку в правый вход цистерны HBM."
                : "1,000 mB. Fill a Glass Bottle in the right input of an HBM Fluid Tank containing mercury.");
        add(ModItems.WIRE_DENSE_MINGRADE.get(), russian ? "Плотный провод из красной меди" : "Dense Red Copper Wire");
        add(ModItems.CAPACITOR_GOLD_PACK.get(), russian ? "Золотой конденсаторный блок" : "Gold Capacitor Pack");
        add(ModItems.CAPACITOR_NIOBIUM_PACK.get(), russian ? "Ниобиевый конденсаторный блок" : "Niobium Capacitor Pack");
        add(ModItems.CAPACITOR_TANTALUM_PACK.get(), russian ? "Танталовый конденсаторный блок" : "Tantalum Capacitor Pack");
        add(ModBlocks.ORE_AUSTRALIUM.get(), russian ? "Австралиевая руда" : "Australium Ore");
        if (russian) add(ModItems.AUSTRALIUM_III.get(), "Продлитель жизни Mk III");
        add("tooltip.hbm_m.life_extender.shield", russian ? "Защитный экран поглощает до %s ед. урона." : "Adds a rechargeable %s-point damage shield.");
        add(ModBlocks.MACHINE_TRANSFORMER.get(), russian ? "Трансформатор" : "Transformer");
        add(ModBlocks.METEOR_BATTERY.get(), russian ? "Метеоритная батарея" : "Meteor Battery");
        add("tooltip.hbm_m.back_tesla.set", russian ? "Слот нагрудника. Требует полный заряженный комплект силовой брони."
                : "Chestplate upgrade slot. Requires a complete charged powered suit.");
        add("tooltip.hbm_m.back_tesla.range", russian ? "Разряды до 5 блоков. Энергию расходует нагрудник."
                : "Arcs to nearby targets within 5 blocks, using chestplate charge.");
        add("jei.hbm_m.tesla_coil", russian ? "Радиус 10 блоков. Подайте энергию или поставьте на метеоритную батарею."
                : "10-block range. Connect HBM power or Forge Energy, or place above a Meteor Battery.");
        add("message.hbm_m.tesla.energy", russian ? "Катушка Теслы: %s / %s HE" : "Tesla Coil: %s / %s HE");
        add("subtitles.hbm_m.tesla", russian ? "Треск катушки Теслы" : "Tesla coil crackles");
        add("tooltip.hbm_m.queen_of_spades.effect", russian ? "Один шанс из трёх полностью отразить удар любой силы."
                : "One-in-three chance to block a hit completely, regardless of its damage.");
        add("tooltip.hbm_m.queen_of_spades.fit", russian ? "Слот шлема на шлеме или нагруднике. Не защищает от пустоты."
                : "Helmet upgrade slot on a helmet or chestplate. Does not block void damage.");
        add("jei.hbm_m.queen_of_spades.source", russian ? "Редкая награда из запертой Красной комнаты. Не создаётся."
                : "Rare reward from a locked Red Room. Not craftable.");
        add("tooltip.hbm_m.neutrino_lens.link", russian ? "Скопируйте частоту орбитального сканера в менеджере частот."
                : "Copy an Orbital Depth Scanner's frequency in the Satellite ID Manager.");
        add("tooltip.hbm_m.neutrino_lens.use", russian ? "Особый слот шлема. Отмечает ресурсы при работающем спутнике."
                : "Helmet Special slot. Marks resources and landmarks while the linked scanner is in orbit.");
        add("marker.hbm_m.neutrino.alexandrite", russian ? "Александрит" : "Alexandrite");
        add("marker.hbm_m.neutrino.oil", russian ? "Нефть" : "Oil");
        add("marker.hbm_m.neutrino.bedrock_oil", russian ? "Глубинная нефть" : "Bedrock Oil");
        add("marker.hbm_m.neutrino.coltan", russian ? "Колтан" : "Coltan");
        add("marker.hbm_m.neutrino.schist", russian ? "Сланец" : "Schist");
        add("marker.hbm_m.neutrino.australium", russian ? "Австралий" : "Australium");
        add("marker.hbm_m.neutrino.end_portal", russian ? "Портал в Энд" : "End Portal");
        add("marker.hbm_m.neutrino.volcano", russian ? "Ядро вулкана" : "Volcano Core");
        add("marker.hbm_m.neutrino.pink_log", russian ? "Розовое бревно" : "Pink Log");
        add("marker.hbm_m.neutrino.treasure", russian ? "Сокровище!" : "A Treasure!");
        add("marker.hbm_m.neutrino.crate", russian ? "Ящик с припасами" : "Supply Crate");
        add("marker.hbm_m.neutrino.bedrock_ore", russian ? "Глубинная руда" : "Bedrock Ore");
        add("tooltip.hbm_m.life_extender.recharge", russian ? "Слот броневставки нагрудника. Восстановление через %s сек. без урона."
                : "Chestplate Insert slot. Starts recharging after %s seconds without a hit.");
        add("jei.hbm_m.australium_deposit", russian ? "Месторождение в обычном мире: примерно X −400, Z −400, высота 15–29. Переплавьте руду в самородки."
                : "Overworld deposit near X: -400, Z: -400, between Y: 15 and 29. Smelt the ore to recover nuggets.");
        add("jei.hbm_m.armor_battery_install", russian
                ? "Установите в слот батареи силовой брони. Установка не заряжает броню; при снятии лишний заряд теряется."
                : "Fit it into a powered armor piece's Battery slot. Fitting does not create charge. Removing it loses any charge above the lower limit.");
        if (russian) {
            add(ModItems.LODESTONE.get(), "Магнитный камень для брони");
            add(ModItems.HORSESHOE_MAGNET.get(), "Подковообразный магнит");
            add(ModItems.INDUSTRIAL_MAGNET.get(), "Промышленный магнит");
        }
        add("key.hbm_m.armor_magnet", russian ? "Включить или отключить магнит брони" : "Toggle Armor Magnet");
        add("message.hbm_m.armor_magnet.on", russian ? "Магнит брони включён" : "Armor magnet on");
        add("message.hbm_m.armor_magnet.off", russian ? "Магнит брони отключён" : "Armor magnet off");
        add("tooltip.hbm_m.armor_magnet", russian ? "Притягивает предметы с расстояния %s блоков, если установлен на надетой броне."
                : "Pulls dropped items within %s blocks while fitted to worn armor.");
        add("jei.hbm_m.armor_lodestone", russian ? "Редкая находка при ручном извлечении железного слитка из печи."
                : "Rare find when manually taking an iron ingot from a furnace.");
        if (russian) add(ModItems.WD40.get(), "ВТ-40");
        add("tooltip.hbm_m.vt40_health", russian ? "+2 сердца при ношении." : "+2 hearts while fitted and worn.");
        add("tooltip.hbm_m.vt40_wear", russian ? "80% шанс сохранить 1 единицу прочности надетой брони."
                : "80% chance to prevent one point of wear on this armor.");
        add("jei.hbm_m.vt40_source", russian ? "Редкая добыча с киберкрабов, убитых игроком. Сборщики находятся в метеоритных хранилищах."
                : "Rare drop from player-killed Cyber Crabs. Their assemblers are in newly generated Meteor Vaults.");
        add("tooltip.hbm_m.armor_health_bonus", russian ? "%s доп. сердец при ношении." : "+%s hearts while worn.");
        add("tooltip.hbm_m.armor_health_fit", russian ? "Особый модуль, только для нагрудника." : "Special upgrade for chest armor only.");
        add("tooltip.hbm_m.armor_health_nostalgia", russian ? "Ностальгия" : "Nostalgia");
        if (russian) {
            add(ModItems.PROTECTION_CHARM.get(), "Амулет защиты");
            add(ModItems.METEOR_CHARM.get(), "Метеоритный амулет");
        }
        add("tooltip.hbm_m.charm.deflect", russian ? "Отводит обычные метеоры от владельца. При таком падении блоки не разрушаются."
                : "Diverts natural meteors aimed at you and prevents those impacts from breaking blocks.");
        add("tooltip.hbm_m.charm.prevent", russian ? "Не даёт обычным метеорам падать на владельца."
                : "Prevents natural meteors from picking you as their target.");
        add("tooltip.hbm_m.charm.half", russian ? "Вдвое уменьшает урон испорченного передатчика." : "Halves damage from Corrupted Broadcasters.");
        add("tooltip.hbm_m.charm.immune", russian ? "Защищает от урона испорченного передатчика." : "Stops damage from Corrupted Broadcasters.");
        add("tooltip.hbm_m.gold_cutter.worn", russian ? "На броне обезвреживает криперов в пределах %s блоков. Каждый даёт один запал."
                : "When fitted, disarms creepers within %s blocks. Each yields one Safety Fuse.");
        add("tooltip.hbm_m.gold_cutter.pedestal", russian ? "На пьедестале обезвреживает криперов в пределах %s блоков, но не даёт запалов."
                : "On a pedestal, disarms creepers within %s blocks without dropping fuses.");
        add("tooltip.hbm_m.creeper_defuser.hand", russian ? "Нажмите ПКМ по криперу, чтобы обезвредить его и получить запал."
                : "Right-click a creeper to disarm it and recover a Safety Fuse.");
        add("tooltip.hbm_m.charm.area", russian ? "На пьедестале защищает от метеоров на расстоянии %s блоков по каждой горизонтальной оси."
                : "On a pedestal, protects against natural meteors within %s blocks along each horizontal axis.");
        add("jei.hbm_m.charm_pedestal", russian
                ? "Нажмите ПКМ, чтобы положить амулет на пьедестал, и заберите его пустой рукой. Действует в загруженном чанке, до %s блоков по каждой горизонтальной оси. От передатчиков и орбитальных ударов не защищает."
                : "Right-click to display a charm; use an empty hand to take it back. While the pedestal is loaded, it protects targets from natural meteor strikes within %s blocks along each horizontal axis. It does not protect against broadcasters or orbital strikes.");
        add("jei.hbm_m.corrupted_broadcaster", russian ? "Редкая находка в Красной комнате. Вызывает тошноту и наносит урон рядом с блоком."
                : "Rare Red Room reward. Causes nausea and damages creatures near the placed block.");
        add("jei.hbm_m.heart_piece_source", russian ? "Редкая добыча из данжей и храмов или с враждебных мобов (шанс 1 к 1000 при убийстве игроком)."
                : "Rare dungeon, desert pyramid, and jungle temple chest loot. Also a 1-in-1,000 drop from hostile mobs killed by a player.");
        add("jei.hbm_m.coin_creeper_source", russian ? "Шанс 1 к 3 при гибели ядерного крипера. Обычный крипер может мутировать от радиации HBM."
                : "1-in-3 drop from a Nuclear Creeper. Ordinary creepers can mutate after exposure to HBM radiation.");
        if (russian) {
            add(ModItems.SCRUMPY.get(), "Бутылка скрампи");
            add(ModItems.WILD_P.get(), "Виски «Дикий Пегас»");
            add(ModItems.SHACKLES.get(), "Кандалы");
        }
        add("tooltip.hbm_m.armor_revive_fit", russian ? "Особый модуль, только для поножей." : "Special upgrade for leggings only.");
        add("tooltip.hbm_m.armor_revive", russian ? "Спасает от смертельного удара и на 3 секунды даёт сопротивление." : "Survive a lethal hit and gain 3 seconds of Resistance.");
        add("tooltip.hbm_m.armor_revive_charges", russian ? "Осталось воскрешений: %s" : "Revives left: %s");
        add("tooltip.hbm_m.shackles", russian ? "Воскрешает ценой радиации, пока доза ниже предела. Не спасает от смертельной радиации."
                : "Revives at a rising radiation cost while below the dose limit. Does not stop lethal radiation.");
        add("tooltip.hbm_m.shackles_next_cost", russian ? "Следующее воскрешение: +%s рад" : "Next revival: +%s RAD");
        add("message.hbm_m.armor_revived", russian ? "Вас спасло: %s" : "%s saved you");
        add("jei.hbm_m.scrumpy_source", russian ? "Редкая добыча из данжей, пустынных храмов и Красных комнат."
                : "Rare loot in dungeon and desert pyramid chests and Red Rooms.");
        add("jei.hbm_m.wild_p_source", russian ? "Редкая награда из запертой Красной комнаты."
                : "Rare reward from a locked Red Room.");
        add("tooltip.hbm_m.armor_pads.fall", russian ? "Меньше урона от падения на %s%% при ношении."
                : "Reduces fall damage by %s%% while worn.");
        add("tooltip.hbm_m.armor_pads.static", russian ? "Ходьба немного заряжает полный комплект силовой брони."
                : "Walking trickle-charges a complete electric armor set.");
        if (russian) {
            add(ModItems.GAS_TESTER.get(), "Датчик газа");
            add(ModItems.NIGHT_VISION.get(), "Очки ночного видения");
        }
        add("tooltip.hbm_m.gas_sensor", russian ? "Предупреждает об опасных облаках HBM. Работает в инвентаре или на броне."
                : "Warns of nearby HBM gas and dust clouds. Works in your inventory or when fitted to armor.");
        add("message.hbm_m.gas_sensor.warning", russian ? "Датчик: рядом опасное облако!" : "Gas sensor: hazardous cloud nearby!");
        add("sounds.hbm_m.gas_sensor_alert", russian ? "Датчик газа пищит" : "Gas sensor beeps");
        add("key.hbm_m.helmet_optics", russian ? "Переключить ночное видение шлема" : "Toggle Helmet Night Vision");
        add("tooltip.hbm_m.helmet_optics", russian ? "Ночное видение при полном заряженном электрокостюме. Переключение: %s."
                : "Night vision with a full powered electric suit. Toggle: %s.");
        add("message.hbm_m.helmet_optics.on", russian ? "Ночное видение шлема включено" : "Helmet night vision on");
        add("message.hbm_m.helmet_optics.off", russian ? "Ночное видение шлема выключено" : "Helmet night vision off");
        add("tooltip.hbm_m.servos.chest", russian ? "Нагрудник: Спешка %s, +%s%% к урону атаки."
                : "Chestplate: Haste %s, +%s%% attack damage.");
        add("tooltip.hbm_m.servos.legs", russian ? "Поножи: Прыгучесть %s, +%s%% к скорости."
                : "Leggings: Jump Boost %s, +%s%% movement speed.");
        add("tooltip.hbm_m.liquidator_medal", russian ? "Снимает 10 рад/с накопленной дозы, пока надет нагрудник."
                : "Removes 10 RAD/s of accumulated dose while the chestplate is worn.");
        add("tooltip.hbm_m.rbmk_fuel_debris", russian ? "Можно собрать после расплавления загруженного топливного канала РБМК."
                : "Recoverable after a fueled RBMK channel melts down.");
        if (russian) {
            add(ModItems.SERVO_SET.get(), "Комплект сервоприводов");
            add(ModItems.SERVO_SET_DESH.get(), "Комплект дешевых сервоприводов");
            add(ModItems.MEDAL_LIQUIDATOR.get(), "Медаль ликвидатора");
        }
        add("message.hbm_m.red_room.key", russian ? "Нужен красный или треснувший ключ." : "This Red Room needs a Red Key or Cracked Key.");
        add("message.hbm_m.red_room.blocked", russian ? "Место для награды занято. Ключ не потрачен." : "Clear the reward space first. Your key was not used.");
        add("text.autoconfig.hbm_m.option.enableExpeditionSites", russian ? "Тайники и красные комнаты" : "Military gear caches and Red Rooms");
        add("structure.hbm_m.expedition_gear_cache", russian ? "Военный тайник" : "Military Gear Cache");
        add("structure.hbm_m.red_room", russian ? "Красная комната" : "Red Room");
        add(ModItems.INGOT_GH336.get(), russian ? "Слиток гиорсия-336" : "Ghiorsium-336 Ingot");
        add("tooltip.hbm_m.insert.damage", russian ? "%s%% получаемого урона" : "%s%% incoming damage");
        add("tooltip.hbm_m.insert.projectile", russian ? "%s%% урона от снарядов" : "%s%% projectile damage");
        add("tooltip.hbm_m.insert.explosion", russian ? "%s%% урона от взрывов" : "%s%% explosion damage");
        add("tooltip.hbm_m.insert.speed", russian ? "%s%% скорости передвижения" : "%s%% movement speed");
        add("tooltip.hbm_m.insert.polonium", russian ? "При ношении: %s рад/с внутри брони" : "While worn: %s RAD/s inside the armor");
        add("tooltip.hbm_m.insert.wear", russian ? "Прочность: %s/%s" : "Hits remaining: %s/%s");
        add("tooltip.hbm_m.injector_knife", russian ? "Постепенно уменьшает макс. здоровье до 2, пока надет нагрудник."
                : "Gradually reduces max health to 2 while the chestpiece is worn.");
        add("tooltip.hbm_m.injector_5htp", russian ? "При дозе дигаммы от 5 однократно лечит и даёт Стабильность."
                : "At 5 Digamma dose, triggers once to reduce dose and grant Stability.");
        add("message.hbm_m.asbestos_dust", russian ? "Асбестовая пыль! Отойдите или наденьте защитный нагрудник." : "Airborne asbestos! Step away or equip a protective chestplate.");
        add("tooltip.hbm_m.siox.exposure", russian ? "Сбрасывает накопленное воздействие асбестовой пыли HBM."
                : "Clears built-up HBM airborne asbestos exposure.");
        add("tooltip.hbm_m.siox.active", russian ? "Не снимает действующие эффекты."
                : "Does not remove active effects.");
        add("tooltip.hbm_m.asbestos_protection", russian ? "Защищает от воздействия асбестовой пыли" : "Blocks airborne asbestos exposure");
        add("tooltip.hbm_m.fire_proximity_set", russian
                ? "Полный комплект: поглощает %s ед. урона от огня и %s%% оставшегося урона"
                : "Full suit: blocks the first %s fire damage and %s%% of the remainder");
        add("tooltip.hbm_m.respirator.install", russian ? "Щёлкните ПКМ, надев маску, чтобы установить фильтр" : "Right-click while wearing a compatible mask to install");
        add("tooltip.hbm_m.respirator.empty", russian ? "Фильтр не установлен" : "No filter installed");
        add("tooltip.hbm_m.respirator.loaded", russian ? "%s: ресурс %s/%s (снимите маску, затем Shift + ПКМ для извлечения)" : "%s: %s/%s uses (hold the mask and sneak-right-click to remove)");
        add("tooltip.hbm_m.respirator.coarse_dust", russian ? "Крупная пыль" : "Rated for coarse dust");
        add("tooltip.hbm_m.respirator.fine_dust", russian ? "Мелкая пыль" : "Rated for fine dust");
        add("tooltip.hbm_m.respirator.lung_gas", russian ? "Газы, поражающие лёгкие" : "Rated for lung gases");
        add("tooltip.hbm_m.respirator.blistering_gas", russian ? "Кожно-нарывные газы" : "Rated for blistering gases");
        add("tooltip.hbm_m.respirator.monoxide", russian ? "Угарный газ" : "Rated for monoxide");
        add("tooltip.hbm_m.respirator.biological", russian ? "Биологические аэрозоли" : "Rated for biological aerosols");
        add("tooltip.hbm_m.respirator.glare", russian ? "Защищает от ослепления предметами HBM" : "Blocks blinding glare from HBM items");
        add("message.hbm_m.respirator.filter_spent", russian ? "Фильтр исчерпан! Покиньте облако или замените фильтр." : "Respirator filter spent! Leave the cloud or replace it.");
    }

    private void addRbmkTelemetryTranslations(boolean ruResearch) {
        String rbmkTelemetry = "gui.hbm_m.rbmk.telemetry.";
        add(rbmkTelemetry + "total_flux", ruResearch ? "Суммарный поток" : "Total neutron flux");
        add(rbmkTelemetry + "column_heat", ruResearch ? "Температура колонн" : "Column temperature");
        add(rbmkTelemetry + "fuel_heat", ruResearch ? "Температура оболочки топлива" : "Fuel skin temperature");
        add(rbmkTelemetry + "depletion", ruResearch ? "Выгорание топлива" : "Fuel burnup");
        add(rbmkTelemetry + "xenon", ruResearch ? "Ксеноновое отравление" : "Xenon poisoning");
        add(rbmkTelemetry + "flux", ruResearch ? "Средний поток нейтронов" : "Average neutron flux");
        add(rbmkTelemetry + "rod_level", ruResearch ? "Положение стержней" : "Control rod withdrawal");
        add(rbmkTelemetry + "no_data", ruResearch ? "Нет данных" : "No data");
        add(rbmkTelemetry + "all_columns", ruResearch ? "Все доступные колонны" : "All available columns");
        add(rbmkTelemetry + "columns", ruResearch ? "Назначено колонн: %s" : "Assigned columns: %s");
        add(rbmkTelemetry + "history_controls", ruResearch ? "ЛКМ: режим; ПКМ: назначить колонны" : "Left click: cycle metric. Right click: assign selection.");
        add(rbmkTelemetry + "cycle_metric", ruResearch ? "Нажмите для смены режима" : "Click to cycle metric");
        add(rbmkTelemetry + "assign_panel", ruResearch ? "Назначить выбранные колонны" : "Click to assign selected columns");
    }

    @Override
    protected void addTranslations() {
        // Меню конфигурации (ConfigScreen) — общий блок для обеих локалей.
        addConfigTranslations();
        addRuntimeFixTranslations();
        boolean ruResearch = "ru_ru".equals(locale);
        addLaserTranslations(ruResearch);
        addRbmkPresentationTranslations(ruResearch);
        addRbmkRadioTranslations(ruResearch);
        addLeviathanTranslations(ruResearch);
        addRbmkCraneTranslations(ruResearch);
        addPpeTranslations(ruResearch);
        addStorageDrumTranslations(ruResearch);
        addWatzTranslations(ruResearch);
        addOreProcessingTranslations(ruResearch);
        add("container.hbm_m.refinery", ruResearch ? "Нефтеперерабатывающий завод" : "Oil Refinery");
        add("gui.hbm_m.fraction_tower.select", ruResearch ? "Выбрать исходную жидкость" : "Select fractionation feed");
        add("gui.hbm_m.fraction_tower.search", ruResearch ? "Поиск исходных жидкостей" : "Search feed fluids");
        add("gui.hbm_m.fraction_tower.bottom_only", ruResearch ? "Настройте нижний сегмент башни." : "Configure the bottom tower segment.");
        add("gui.hbm_m.fraction_tower.recover", ruResearch ? "Вернуть жидкости" : "Recover fluids");
        add("gui.hbm_m.fraction_tower.resume", ruResearch ? "Продолжить разделение" : "Resume fractionation");
        add("gui.hbm_m.fraction_tower.recovery_info", ruResearch ? "Остановить всю башню для возврата жидкостей баком или трубой."
                : "Pause the entire stack so compatible tanks or pipes can recover its fluids.");
        add("gui.hbm_m.fraction_tower.selection_blocked", ruResearch ? "Опустошите башню перед сменой жидкости." : "Drain the tower stack before selecting another fluid.");
        add("gui.hbm_m.fraction_tower.passive", ruResearch ? "100 мБ каждые 10 тактов. Питание и нагрев не требуются." : "100 mB every 10 ticks. No power or heat required.");
        add(ModBlocks.MACHINE_PUREX.get(), ruResearch ? "Установка переработки PUREX" : "PUREX Reprocessing Plant");
        add("container.hbm_m.purex", ruResearch ? "Переработка PUREX" : "PUREX Reprocessing");
        add("gui.hbm_m.purex.recipe_selector", ruResearch ? "Рецепты PUREX" : "PUREX recipes");
        add("gui.hbm_m.purex.search", ruResearch ? "Поиск рецептов PUREX" : "Search PUREX recipes");
        add("gui.hbm_m.purex.selection_blocked", ruResearch ? "Уберите несовместимые материалы перед сменой рецепта PUREX."
                : "Drain incompatible materials before changing the PUREX recipe.");
        add("gui.hbm_m.purex.paused", ruResearch ? "Обработка остановлена. Заберите жидкости баком или трубой либо выберите рецепт."
                : "Processing paused. Recover input fluids with a tank or pipe, or select a recipe to resume.");
        add("gui.hbm_m.purex.clear_selection", ruResearch ? "Очистить выбор и остановить для возврата жидкости" : "Clear selection and pause for fluid recovery");
        add("gui.hbm_m.purex.empty_ingredient", ruResearch ? "Отсутствующий ингредиент" : "Missing ingredient");
        add(ModItems.WASTE_PLATE_U233.get(), ruResearch ? "Отработавшая пластина U-233" : "Depleted U-233 Plate Fuel");
        add(ModItems.WASTE_PLATE_U235.get(), ruResearch ? "Отработавшая пластина U-235" : "Depleted U-235 Plate Fuel");
        add(ModItems.WASTE_PLATE_PU239.get(), ruResearch ? "Отработавшая пластина Pu-239" : "Depleted Pu-239 Plate Fuel");
        for (var kind : com.hbm_m.item.industrial.ResearchFuelPlateItem.Kind.values()) {
            String name = switch (kind) { case U233 -> "U-233"; case U235 -> "U-235"; case PU239 -> "Pu-239"; case MOX -> "MOX";
                case SA326 -> "HES-326"; case RA226BE -> "Ra226Be"; case PU238BE -> "Pu238Be"; };
            add(com.hbm_m.item.industrial.ResearchSpentFuel.getHot(kind), ruResearch ? "Горячая отработавшая пластина " + name : "Hot Depleted " + name + " Plate Fuel");
        }
        add("tooltip.hbm_m.purex.operation", ruResearch ? "Переработка охлаждённого отработанного топлива; все побочные продукты сохраняются."
                : "Reprocess cooled spent fuel; all coproducts must fit before processing.");
        add("tooltip.hbm_m.purex.recovery", ruResearch ? "Очистите выбор рецепта для остановки и возврата исходных жидкостей."
                : "Clear the selected recipe to pause and recover retained input fluids.");
        add("container.hbm_m.pwr", ruResearch ? "Контроллер PWR" : "PWR Controller");
        add("subtitles.hbm_m.pwr_reactor", ruResearch ? "Щёлкает счётчик нейтронов PWR" : "PWR neutron counter ticks");
        add("container.hbm_m.heatex", ruResearch ? "Теплообменник" : "Heat Exchanger");
        add(ModBlocks.CORIUM_BLOCK.get(), ruResearch ? "Расплав кориума" : "Molten Corium");
        add("gui.hbm_m.pwr.control.0", ruResearch ? "Сборка" : "Build");
        add("gui.hbm_m.gas_centrifuge.recover", ruResearch ? "Вернуть газ" : "Recover gas");
        add("gui.hbm_m.gas_centrifuge.resume", ruResearch ? "Продолжить" : "Resume");
        add("gui.hbm_m.gas_centrifuge.recovery_info", ruResearch ? "Приостановить обработку и слить исходный газ баком или трубой. Сохранено: %s мБ. При работе разрешён только ввод."
                : "Pause processing to extract unprocessed gas with a tank or pipe. Stored: %s mB. Normal operation only accepts input.");
        add("gui.hbm_m.gas_centrifuge.recovery_locked", ruResearch ? "Опустошите обе ступени обогащения и завершите текущий процесс перед возвратом газа."
                : "Drain both enrichment stages and finish the current process before recovering raw gas.");
        add("gui.hbm_m.pwr.assembly_error", ruResearch ? "Ошибка сборки PWR: %s" : "PWR assembly failed: %s");
        add("gui.hbm_m.pwr.control.1", "SCRAM");
        add("gui.hbm_m.pwr.control.2", ruResearch ? "Сброс" : "Reset");
        add("gui.hbm_m.pwr.control.3", ruResearch ? "Извлечь" : "Unload");
        add("gui.hbm_m.pwr.insertion", ruResearch ? "Погружение стержней, %" : "Control rod insertion (%)");
        add("gui.hbm_m.pwr.pending_spent", ruResearch ? "Сохранено горячих отработавших сборок: %s. Блокировка выхода не останавливает деление."
                : "Retained hot spent assemblies: %s. Blocked output does not stop fission.");
        add("gui.hbm_m.pwr.insertion_info", ruResearch ? "0%: извлечены; 100%: погружены. Неконтролируемые связи продолжают реакцию даже после SCRAM."
                : "0% withdrawn; 100% inserted. Uncontrolled connections can still react after SCRAM.");
        add("gui.hbm_m.pwr.drain", ruResearch ? "Слить" : "Drain");
        add("gui.hbm_m.pwr.drain_info", ruResearch ? "Слив холодного контура (только остывший остановленный реактор): %s" : "Cold-loop maintenance drain (cold, fully inserted reactor only): %s");
        add("gui.hbm_m.pwr.apply", ruResearch ? "Задать" : "Set");
        add("gui.hbm_m.pwr.flux", ruResearch ? "Поток: %s" : "Flux: %s");
        add("gui.hbm_m.pwr.heat", ruResearch ? "Ядро: %s / %s TU; корпус: %s TU" : "Core: %s / %s TU; hull: %s TU");
        add("gui.hbm_m.heatex.amount", ruResearch ? "Макс. циклов охлаждения за шаг (1–24000)" : "Cooling operations per step (1–24000)");
        add("gui.hbm_m.heatex.delay", ruResearch ? "Задержка охлаждения (1–1200 тиков)" : "Cooling interval (1–1200 ticks)");
        add("tooltip.hbm_m.pwr.fuel_state.fresh", ruResearch ? "Свежая сборка PWR" : "Fresh PWR fuel assembly");
        add("tooltip.hbm_m.pwr.fuel_state.hot", ruResearch ? "Горячая отработавшая сборка: охладите в химзаводе" : "Hot spent assembly: cool in a Chemical Plant or Factory");
        add("tooltip.hbm_m.pwr.fuel_state.depleted", ruResearch ? "Охлаждённая отработавшая сборка" : "Cooled spent PWR fuel assembly");
        add("tooltip.hbm_m.pwr.fuel_heat", ruResearch ? "Тепло на единицу потока: %s TU" : "Heat per flux: %s TU");
        add("tooltip.hbm_m.pwr.fuel_yield", ruResearch ? "Ресурс: %s единиц потока" : "Fuel yield: %s flux units");
        add("tooltip.hbm_m.pwr.fuel_curve.logarithmic", ruResearch ? "Логарифмический отклик (%s)" : "Logarithmic response (%s)");
        add("tooltip.hbm_m.pwr.fuel_curve.sqrt", ruResearch ? "Корневой отклик (%s)" : "Regularized square-root response (%s)");
        for (var definition : com.hbm_m.item.industrial.PWRFuelDefinition.values())
            for (var state : com.hbm_m.item.industrial.PWRFuelItem.State.values()) {
                String prefix = state == com.hbm_m.item.industrial.PWRFuelItem.State.FRESH ? "" : state == com.hbm_m.item.industrial.PWRFuelItem.State.HOT
                        ? (ruResearch ? "Горячая " : "Hot ") : (ruResearch ? "Отработавшая " : "Depleted ");
                add(com.hbm_m.item.industrial.PWRFuels.stack(definition, state, 1).getItem(), prefix + (ruResearch ? "сборка PWR (" : "PWR Fuel Assembly (") + definition.name() + ")");
            }
        add("gui.hbm_m.factory.lane", ruResearch ? "Линия %s" : "Recipe lane %s");
        add("gui.hbm_m.factory.recipe_selector", ruResearch ? "Химзавод: линия %s" : "Chemical Factory: lane %s");
        add("gui.hbm_m.factory.recovery", ruResearch ? "Очистите выбор рецепта, чтобы слить остатки входных жидкостей через порт."
                : "Clear this recipe to drain leftover input fluids through its process port.");
        add("tooltip.hbm_m.factory.operation", ruResearch ? "4 независимые линии; двойная скорость и мощность рецепта."
                : "4 independent lanes; twice the recipe speed and power per lane.");
        add("tooltip.hbm_m.factory.cooling", ruResearch ? "100 мВ воды в отработанный пар за такт каждой активной линии."
                : "Each active lane converts 100 mB water into spent steam per tick.");
        add("gui.hbm_m.factory.selection_blocked", ruResearch
                ? "Проверьте чертёж и слейте несовместимые жидкости перед сменой рецепта."
                : "Check the blueprint and drain incompatible fluids before changing this recipe.");
        if (ruResearch) {
            add(ModBlocks.MACHINE_REACTOR.get(), "Реактор-размножитель (не портирован)");
            add(ModBlocks.MACHINE_REACTOR_SMALL.get(), "Мини-реактор (не портирован)");
        }
        add("tooltip.hbm_m.research_fuel", ruResearch ? "Ресурс пластины: %s / %s событий" : "Research fuel: %s / %s events remaining");
        add("tooltip.hbm_m.research_source", ruResearch ? "Источник нейтронов: запускает соседние пластины" : "Neutron source: starts adjacent fuel plates");
        add("gui.hbm_m.research.control.0", ruResearch ? "СТОП" : "SCRAM");
        add("gui.hbm_m.research.control.1", "50%");
        add("gui.hbm_m.research.control.2", ruResearch ? "Пуск" : "Start");
        add("gui.hbm_m.research.status", ruResearch ? "Нагрев %s | Вода %s/14 | %s%%" : "Heat %s | Pool %s/14 | %s%%");
        add("gui.hbm_m.research.flux", ruResearch ? "Поток %s | Облучение %s" : "Flux %s | Irradiation %s");
        add("gui.hbm_m.research.gas", ruResearch ? "Газ: %s мВ" : "Gas: %s mB");
        addRbmkAutoControlTranslations(ruResearch);
        addRbmkThermalColumnTranslations(ruResearch);
        addBombMenuTranslations(ruResearch);
        addMissileMenuTranslations(ruResearch);
        add("jei.hbm_m.neutron_irradiation", ruResearch ? "Нейтронное облучение" : "Neutron Irradiation");
        add("container.hbm_m.soyuz_launcher",
                "ru_ru".equals(locale) ? "Стартовая платформа Союза" : "Soyuz Launch Platform");

        // Neu portierte, freistehende Pulver ohne Ingot-Gegenstueck (DEV-Tab, zur Durchsicht)
        if ("ru_ru".equals(this.locale)) {
            add(ModItems.POWDER_SAWDUST.get(), "Опилки");
            add(ModItems.POWDER_YELLOWCAKE.get(), "Уранинит (порошок)");
            add(ModItems.POWDER_BALEFIRE.get(), "Порошок белфайра");
            add(ModItems.POWDER_PALEOGENITE.get(), "Порошок палеогенита");
            add(ModItems.POWDER_THERMITE.get(), "Термит");
            add(ModItems.POWDER_FERTILIZER.get(), "Удобрение");
            add(ModItems.POWDER_FLUX.get(), "Флюс");
            add(ModItems.POWDER_MAGIC.get(), "Волшебный порошок");
            add(ModItems.POWDER_ICE.get(), "Порошковый лёд");
            add(ModItems.POWDER_SPARK_MIX.get(), "Искровая смесь");
            add(ModItems.POWDER_SEMTEX_MIX.get(), "Смесь семтекса");
            add(ModItems.POWDER_DESH_READY.get(), "Готовый деш (порошок)");
            add(ModItems.POWDER_COLTAN.get(), "Колтан (порошок)");
            add(ModItems.TURRET_AMMO.get(), "Патроны для турели");
            add(ModItems.AMMO_9MM_SP.get(), "9-мм патрон (мягкая пуля)");
            add(ModItems.AMMO_9MM_FMJ.get(), "9-мм патрон (оболочечная пуля)");
            add(ModItems.AMMO_9MM_JHP.get(), "9-мм патрон (экспансивная пуля)");
            add(ModItems.AMMO_9MM_AP.get(), "9-мм патрон (бронебойный)");
            add(ModItems.AMMO_50_SP.get(), ".50 патрон (мягкая пуля)");
            add(ModItems.AMMO_50_FMJ.get(), ".50 патрон (оболочечная пуля)");
            add(ModItems.AMMO_50_JHP.get(), ".50 патрон (экспансивная пуля)");
            add(ModItems.AMMO_50_AP.get(), ".50 патрон (бронебойный)");
            add(ModItems.AMMO_50_DU.get(), ".50 патрон (обеднённый уран)");
            add(ModItems.AMMO_556_SP.get(), "5.56-мм патрон (мягкая пуля)");
            add(ModItems.AMMO_556_FMJ.get(), "5.56-мм патрон (оболочечная пуля)");
            add(ModItems.AMMO_556_JHP.get(), "5.56-мм патрон (экспансивная пуля)");
            add(ModItems.AMMO_556_AP.get(), "5.56-мм патрон (бронебойный)");
            add(ModItems.ROCKET_TURRET_STANDARD.get(), "Ракета турели (наведение)");
            add(ModItems.ROCKET_HIMARS_STANDARD.get(), "Ракета HIMARS (стандартная)");
            add(ModItems.ROCKET_HIMARS_HE.get(), "Ракета HIMARS (фугасная)");
            add(ModItems.ROCKET_HIMARS_LAVA.get(), "Ракета HIMARS (лава)");
            add(ModItems.ROCKET_HIMARS_MINI_NUKE.get(), "Ракета HIMARS (мини-ядерная)");
            add(ModItems.ROCKET_HIMARS_WP.get(), "Ракета HIMARS (белый фосфор)");
            add(ModItems.ROCKET_HIMARS_THERMOBARIC.get(), "Ракета HIMARS (термобарическая)");
            add(ModItems.AMMO_TAU_URANIUM.get(), "Урановый заряд (тау-ускоритель)");
            add(ModItems.AMMO_FLAME_DIESEL.get(), "Дизельное топливо (огнемёт)");
            add(ModItems.MISSILE_FUSELAGE.get(), "Фюзеляж ракеты");
            add(ModItems.MISSILE_CHIP.get(), "Чип наведения ракеты");
        } else {
            add(ModItems.POWDER_SAWDUST.get(), "Sawdust");
            add(ModItems.POWDER_YELLOWCAKE.get(), "Yellowcake Powder");
            add(ModItems.POWDER_BALEFIRE.get(), "Balefire Powder");
            add(ModItems.POWDER_PALEOGENITE.get(), "Paleogenite Powder");
            add(ModItems.POWDER_THERMITE.get(), "Thermite");
            add(ModItems.POWDER_FERTILIZER.get(), "Fertilizer");
            add(ModItems.POWDER_FLUX.get(), "Flux");
            add(ModItems.POWDER_MAGIC.get(), "Magic Powder");
            add(ModItems.POWDER_ICE.get(), "Powdered Ice");
            add(ModItems.POWDER_SPARK_MIX.get(), "Spark Mix");
            add(ModItems.POWDER_SEMTEX_MIX.get(), "Semtex Mix");
            add(ModItems.POWDER_DESH_READY.get(), "Desh Ready Powder");
            add(ModItems.POWDER_COLTAN.get(), "Coltan Powder");
            add(ModItems.TURRET_AMMO.get(), "Turret Ammo");
            add(ModItems.AMMO_9MM_SP.get(), "9mm Round (Soft Point)");
            add(ModItems.AMMO_9MM_FMJ.get(), "9mm Round (FMJ)");
            add(ModItems.AMMO_9MM_JHP.get(), "9mm Round (Hollow Point)");
            add(ModItems.AMMO_9MM_AP.get(), "9mm Round (Armor Piercing)");
            add(ModItems.AMMO_50_SP.get(), ".50 Round (Soft Point)");
            add(ModItems.AMMO_50_FMJ.get(), ".50 Round (FMJ)");
            add(ModItems.AMMO_50_JHP.get(), ".50 Round (Hollow Point)");
            add(ModItems.AMMO_50_AP.get(), ".50 Round (Armor Piercing)");
            add(ModItems.AMMO_50_DU.get(), ".50 Round (Depleted Uranium)");
            add(ModItems.AMMO_556_SP.get(), "5.56mm Round (Soft Point)");
            add(ModItems.AMMO_556_FMJ.get(), "5.56mm Round (FMJ)");
            add(ModItems.AMMO_556_JHP.get(), "5.56mm Round (Hollow Point)");
            add(ModItems.AMMO_556_AP.get(), "5.56mm Round (Armor Piercing)");
            add(ModItems.ROCKET_TURRET_STANDARD.get(), "Turret Guided Rocket");
            add(ModItems.ROCKET_HIMARS_STANDARD.get(), "HIMARS Rocket (Standard)");
            add(ModItems.ROCKET_HIMARS_HE.get(), "HIMARS Rocket (HE)");
            add(ModItems.ROCKET_HIMARS_LAVA.get(), "HIMARS Rocket (Lava)");
            add(ModItems.ROCKET_HIMARS_MINI_NUKE.get(), "HIMARS Rocket (Mini-Nuke)");
            add(ModItems.ROCKET_HIMARS_WP.get(), "HIMARS Rocket (White Phosphorus)");
            add(ModItems.ROCKET_HIMARS_THERMOBARIC.get(), "HIMARS Rocket (Thermobaric)");
            add(ModItems.AMMO_TAU_URANIUM.get(), "Uranium Charge (Tau Accelerator)");
            add(ModItems.AMMO_FLAME_DIESEL.get(), "Diesel Fuel (Flamethrower)");
        }

        // АВТОМАТИЧЕСКАЯ ЛОКАЛИЗАЦИЯ СЛИТКОВ
        for (ModIngots ingot : ModIngots.values()) {
            RegistrySupplier<Item> ingotItem = ModItems.getIngot(ingot);
            if (ingotItem != null && ingotItem.isPresent()) {
                String translation = ingot.getTranslation(this.locale);
                if (translation != null) {
                    add(ingotItem.get(), translation);
                }
            }
        }

        Set<ResourceLocation> translatedPowders = new HashSet<>();

        // АВТОМАТИЧЕСКАЯ ЛОКАЛИЗАЦИЯ ПОРОШКОВ
        for (ModPowders powders : ModPowders.values()) {
            RegistrySupplier<Item> powderItem = ModItems.getPowders(powders);
            if (powderItem != null && powderItem.isPresent()) {
                String translation = powders.getTranslation(this.locale);
                if (translation != null) {
                    add(powderItem.get(), translation);
                    translatedPowders.add(powderItem.getId());
                }
            }
        }

        // ДОБАВЛЕНИЕ ЛОКАЛИЗАЦИИ ДЛЯ ПОРОШКОВ ИЗ СЛИТКОВ
        for (ModIngots ingot : ModIngots.values()) {
            RegistrySupplier<Item> powder = ModItems.getPowder(ingot);
            if (powder != null && powder.isPresent() && !translatedPowders.contains(powder.getId())) {
                add(powder.get(), buildPowderName(ingot, false));
            }
            ModItems.getTinyPowder(ingot).ifPresent(tiny -> {
                if (tiny != null && tiny.isPresent()) {
                    add(tiny.get(), buildPowderName(ingot, true));
                }
            });
        }

    // ЯВНАЯ ЛОКАЛИЗАЦИЯ ДЛЯ ОСТАЛЬНЫХ КЛЮЧЕЙ
        switch (this.locale) {
            case "ru_ru":
                // КРЕАТИВНЫЕ ВКЛАДКИ
                add("itemGroup.hbm_m.ntm_resources_tab", "Слитки и ресурсы NTM");
                add("itemGroup.hbm_m.ntm_fuel_tab", "Топливо и элементы механизмов NTM");
                add("itemGroup.hbm_m.ntm_templates_tab", "Шаблоны и штампы NTM");
                add("itemGroup.hbm_m.ntm_ores_tab", "Руды и блоки NTM");
                add("itemGroup.hbm_m.ntm_building_tab", "Строительные блоки NTM");
                add("itemGroup.hbm_m.ntm_machines_tab", "Механизмы и станки NTM");
                add("itemGroup.hbm_m.ntm_instruments_tab", "Броня и инструменты NTM");
                add("itemGroup.hbm_m.ntm_spareparts_tab", "Запчасти NTM");
                add("itemGroup.hbm_m.ntm_bombs_tab", "Бомбы NTM");
                add("itemGroup.hbm_m.ntm_missiles_tab", "Ракеты и спутники NTM");
                add("itemGroup.hbm_m.ntm_weapons_tab", "Оружие и турели NTM");
                add("itemGroup.hbm_m.ntm_consumables_tab", "Расходники и снаряжение NTM");
                add("itemGroup.hbm_m.ntm_dev_tab", "Dev Items");
                
                // СНАРЯГА
                add("item.hbm_m.alloy_sword", "Меч из продвинутого сплава");
                add("item.hbm_m.alloy_pickaxe", "Кирка из продвинутого сплава");
                add("item.hbm_m.alloy_axe", "Топор из продвинутого сплава");
                add("item.hbm_m.alloy_hoe", "Мотыга из продвинутого сплава");
                add("item.hbm_m.alloy_shovel", "Лопата из продвинутого сплава");

                add("item.hbm_m.meteorite_sword", "Метеоритовый меч");
                add("item.hbm_m.meteorite_sword_seared", "Закалённый метеоритовый меч");

                add("item.hbm_m.steel_sword", "Стальной меч");
                add("item.hbm_m.steel_pickaxe", "Стальная кирка");
                add("item.hbm_m.steel_axe", "Стальной топор");
                add("item.hbm_m.steel_hoe", "Стальная мотыга");
                add("item.hbm_m.steel_shovel", "Стальная лопата");

                add("item.hbm_m.titanium_sword", "Титановый меч");
                add("item.hbm_m.titanium_pickaxe", "Титановая кирка");
                add("item.hbm_m.drill_titanium", "Титановый бур");
                add("item.hbm_m.titanium_axe", "Титановый топор");
                add("item.hbm_m.titanium_hoe", "Титановая мотыга");
                add("item.hbm_m.titanium_shovel", "Титановая лопата");

                add("item.hbm_m.starmetal_sword", "Меч из звёздного металла");
                add("item.hbm_m.starmetal_pickaxe", "Кирка из звёздного металла");
                add("item.hbm_m.starmetal_axe", "Топор из звёздного металла");
                add("item.hbm_m.starmetal_hoe", "Мотыга из звёздного металла");
                add("item.hbm_m.starmetal_shovel", "Лопата из звёздного металла");

                // ПРОТОТИП РАКЕТЫ
                add("item.hbm_m.missile_test", "Тестовая баллистическая ракета");
                add("item.hbm_m.missile_abm", "Противобаллистическая ракета");
                add("item.hbm_m.missile_micro", "Микроядерная ракета");
                add("item.hbm_m.missile_schrabidium", "Ракета со шрабидием");
                add("item.hbm_m.missile_bhole", "Ракета с чёрной дырой");
                add(ModItems.BLACK_HOLE.get(), "Миниатюрная чёрная дыра");
                add(ModItems.PELLET_ANTIMATTER.get(), "Кластер антиматерии");
                add(ModItems.FLAME_PONY.get(), "Картинка цветной лошади");
                add("death.attack.black_hole", "%1$s превратился в спагетти.");
                add("item.hbm_m.missile_taint", "Ракета с заражением");
                add("item.hbm_m.missile_emp", "ЭМИ-ракета");
                add("item.hbm_m.missile_generic", "Ракета общего назначения");
                add("item.hbm_m.missile_incendiary", "Зажигательная ракета");
                add("item.hbm_m.missile_cluster", "Кассетная ракета");
                add("item.hbm_m.missile_buster", "Бункерная ракета");
                add("item.hbm_m.missile_decoy", "Ложная ракета");
                add("item.hbm_m.missile_stealth", "Стелс-ракета");
                add("item.hbm_m.missile_strong", "Мощная ракета");
                add("item.hbm_m.missile_incendiary_strong", "Мощная зажигательная ракета");
                add("item.hbm_m.missile_cluster_strong", "Мощная кассетная ракета");
                add("item.hbm_m.missile_buster_strong", "Мощная бункерная ракета");
                add("item.hbm_m.missile_emp_strong", "Мощная ЭМИ-ракета");
                add("item.hbm_m.missile_burst", "Ракета Burst");
                add("item.hbm_m.missile_inferno", "Ракета Inferno");
                add("item.hbm_m.missile_rain", "Ракета Rain");
                add("item.hbm_m.missile_drill", "Ракета Drill");
                add("item.hbm_m.missile_shuttle", "Шаттл-ракета");
                add("item.hbm_m.missile_nuclear", "Ядерная ракета Atlas");
                add("item.hbm_m.missile_nuclear_cluster", "Кассетная ядерная ракета");
                add("item.hbm_m.missile_volcano", "Ракета Volcano");
                add("item.hbm_m.missile_doomsday", "Ракета Doomsday");
                add("item.hbm_m.missile_doomsday_rusted", "Ржавая ракета Doomsday");
                add("item.hbm_m.missile.tier.tier0", "Ракета: уровень 0");
                add("item.hbm_m.missile.tier.tier1", "Ракета: уровень 1");
                add("item.hbm_m.missile.tier.tier2", "Ракета: уровень 2");
                add("item.hbm_m.missile.tier.tier3", "Ракета: уровень 3");
                add("item.hbm_m.missile.tier.tier4", "Ракета: уровень 4");
                add("item.hbm_m.missile.desc.notLaunchable", "Нельзя запустить с пусковой площадки");
                add("item.hbm_m.missile.desc.fuel", "Топливо");
                add("item.hbm_m.missile.desc.fuelCapacity", "Запас топлива");
                add("item.hbm_m.missile.desc.padFluidsRequired", "Топливо и окислитель должны быть загружены в баки пусковой площадки");
                add("item.hbm_m.missile.fuel.solid.prefueled", "Твёрдое топливо (заправлена)");
                add("item.hbm_m.missile.fuel.ethanol_peroxide", "Этанол + пероксид");
                add("item.hbm_m.missile.fuel.kerosene_peroxide", "Керосин + пероксид");
                add("item.hbm_m.missile.fuel.kerosene_loxy", "Керосин + жидкий кислород");
                add("item.hbm_m.missile.fuel.jetfuel_loxy", "Реактивное топливо + жидкий кислород");
                
                add("gui.hbm_m.energy", "Энергия: %s/%s HE");
                add("gui.hbm_m.burn_time", "Время горения: %s%%");
                add("container.hbm_m.gas_centrifuge", "Газовая центрифуга");
                add("desc.gui.gasCent.enrichment", "Обогащение");
                add("desc.gui.gasCent.output", "Выход");
                add("pseudofluid.hbm_m.none", "Нет");
                add("pseudofluid.hbm_m.nuf6", "UF6 (природный)");
                add("pseudofluid.hbm_m.leuf6", "UF6 (низкообогащённый)");
                add("pseudofluid.hbm_m.meuf6", "UF6 (среднеобогащённый)");
                add("pseudofluid.hbm_m.heuf6", "UF6 (высокообогащённый)");
                add("pseudofluid.hbm_m.pf6", "PuF6 (обогащённый)");
                add("pseudofluid.hbm_m.mud", "Отходы WATZ");
                add("pseudofluid.hbm_m.mud_heavy", "Отходы WATZ (концентрат)");
                add("jei.hbm_m.gas_centrifuge.info", "Требуется %s центрифуг(и)");
                add("jei.hbm_m.gas_centrifuge.info_high_speed", "Требуется %s центрифуг(и) (ускоренная)");
                add("tooltip.hbm_m.satchip.freq", "Частота: %s");
                add("message.hbm_m.satchip.freq_set", "Частота установлена: %s");
                add("gui.launchPad.notReady", "Не готова");
                add("gui.launchPad.loading", "Загрузка...");
                add("gui.launchPad.ready", "Готова");
                add("container.launchPad", "Пусковая площадка");
                add("container.launchPadLarge", "Большая пусковая площадка");
                add("container.launchPadRusted", "Ржавая пусковая площадка");
                add("container.hbm_m.shredder", "Измельчитель");
                add("gui.hbm_m.shredder.blade_warning.title", "Нет лезвий!");
                add("gui.hbm_m.shredder.blade_warning.desc", "Установите или отремонтируйте лезвия шреддера.");
                // БРОНЯ
                add("item.hbm_m.alloy_helmet", "Шлем из продвинутого сплава");
                add("item.hbm_m.alloy_chestplate", "Нагрудник из продвинутого сплава");
                add("item.hbm_m.alloy_leggings", "Поножи из продвинутого сплава");
                add("item.hbm_m.alloy_boots", "Ботинки из продвинутого сплава");

                add("item.hbm_m.cobalt_helmet", "Кобальтовый шлем");
                add("item.hbm_m.cobalt_chestplate", "Кобальтовый нагрудник");
                add("item.hbm_m.cobalt_leggings", "Кобальтовые поножи");
                add("item.hbm_m.cobalt_boots", "Кобальтовые ботинки");

                add("item.hbm_m.titanium_helmet", "Титановый шлем");
                add("item.hbm_m.titanium_chestplate", "Титановый нагрудник");
                add("item.hbm_m.titanium_leggings", "Титановые поножи");
                add("item.hbm_m.titanium_boots", "Титановые ботинки");

                add("item.hbm_m.security_helmet", "Шлем охранника");
                add("item.hbm_m.security_chestplate", "Нагрудник охранника");
                add("item.hbm_m.security_leggings", "Поножи охранника");
                add("item.hbm_m.security_boots", "Ботинки охранника");

                add("item.hbm_m.steel_helmet", "Стальной шлем");
                add("item.hbm_m.steel_chestplate", "Стальной нагрудник");
                add("item.hbm_m.steel_leggings", "Стальные поножи");
                add("item.hbm_m.steel_boots", "Стальные ботинки");

                add("item.hbm_m.asbestos_helmet", "Огнезащитный шлем");
                add("item.hbm_m.asbestos_chestplate", "Огнезащитный нагрудник");
                add("item.hbm_m.asbestos_leggings", "Огнезащитные поножи");
                add("item.hbm_m.asbestos_boots", "Огнезащитные ботинки");

                add("item.hbm_m.hazmat_helmet", "Защитный шлем");
                add("item.hbm_m.hazmat_chestplate", "Защитный нагрудник");
                add("item.hbm_m.hazmat_leggings", "Защитные поножи");
                add("item.hbm_m.hazmat_boots", "Защитные ботинки");

                add("item.hbm_m.liquidator_helmet", "Шлем костюма Ликвидатора");
                add("item.hbm_m.liquidator_chestplate", "Нагрудник костюма Ликвидатора");
                add("item.hbm_m.liquidator_leggings", "Поножи костюма Ликвидатора");
                add("item.hbm_m.liquidator_boots", "Ботинки костюма Ликвидатора");

                add("item.hbm_m.paa_helmet", "Шлем боевого защитного комплекта PaA");
                add("item.hbm_m.paa_chestplate", "Нагрудник боевого защитного комплекта PaA");
                add("item.hbm_m.paa_leggings", "Поножи боевого защитного комплекта PaA");
                add("item.hbm_m.paa_boots", "Ботинки боевого защитного комплекта PaA");

                add("item.hbm_m.starmetal_helmet", "Шлем из звёздного металла");
                add("item.hbm_m.starmetal_chestplate", "Нагрудник из звёздного металла");
                add("item.hbm_m.starmetal_leggings", "Поножи из звёздного металла");
                add("item.hbm_m.starmetal_boots", "Ботинки из звёздного металла");

                add(ModItems.T51_HELMET.get(), "Шлем силовой брони T-51b");
                add(ModItems.T51_CHESTPLATE.get(), "Нагрудник силовой брони T-51b");
                add(ModItems.T51_LEGGINGS.get(), "Поножи силовой брони T-51b");
                add(ModItems.T51_BOOTS.get(), "Ботинки силовой брони T-51b");

                add(ModItems.AJR_HELMET.get(), "Шлем Стальных Рейнджеров");
                add(ModItems.AJR_CHESTPLATE.get(), "Нагрудник Стальных Рейнджеров");
                add(ModItems.AJR_LEGGINGS.get(), "Поножи Стальных Рейнджеров");
                add(ModItems.AJR_BOOTS.get(), "Ботинки Стальных Рейнджеров");

                add(ModItems.BISMUTH_HELMET.get(), "Висмутовый шлем");
                add(ModItems.BISMUTH_CHESTPLATE.get(), "Висмутовый нагрудник");
                add(ModItems.BISMUTH_LEGGINGS.get(), "Висмутовые поножи");
                add(ModItems.BISMUTH_BOOTS.get(), "Висмутовые ботинки");

                add(ModItems.AJRO_HELMET.get(), "Шлем силовой брони AJR");
                add(ModItems.AJRO_CHESTPLATE.get(), "Нагрудник силовой брони AJR");
                add(ModItems.AJRO_LEGGINGS.get(), "Поножи силовой брони AJR");
                add(ModItems.AJRO_BOOTS.get(), "Ботинки силовой брони AJR");

                add(ModItems.DNT_HELMET.get(), "Шлем DNT-Нанокостюма");
                add(ModItems.DNT_CHESTPLATE.get(), "Нагрудник DNT-Нанокостюма");
                add(ModItems.DNT_LEGGINGS.get(), "Поножи DNT-Нанокостюма");
                add(ModItems.DNT_BOOTS.get(), "Ботинки DNT-Нанокостюма");

                add("item.hbm_m.geiger_counter", "Счетчик Гейгера");
                add("item.hbm_m.dosimeter", "Дозиметр");
                add(ModItems.DIGAMMA_DIAGNOSTIC.get(), "Диагностика Диггама");
                add("item.hbm_m.battery_creative", "Бесконечная батарейка");
                add("tooltip.hbm_m.creative_battery_desc","Предоставляет бесконечное количество энергии");
                add("tooltip.hbm_m.creative_battery_flavor","Бесконечность - не предел!!");
                add(ModItems.COIL_TUNGSTEN.get(), "Нагревательный элемент");
                // ПРЕДМЕТЫ
                add(ModItems.BATTERY_POTATO.get(), "Картофельная батарейка");
                add(ModItems.BATTERY.get(), "Батарейка");
                add(ModItems.BATTERY_RED_CELL.get(), "Красная энергоячейка");
                add(ModItems.BATTERY_RED_CELL_6.get(), "Красная энергоячейка x6");
                add(ModItems.BATTERY_RED_CELL_24.get(), "Красная энергоячейка x24");
                add(ModItems.BATTERY_ADVANCED.get(), "Продвинутая батарея");
                add(ModItems.BATTERY_ADVANCED_CELL.get(), "Продвинутая энергоячейка");
                add(ModItems.BATTERY_ADVANCED_CELL_4.get(), "Продвинутая энергоячейка x4");
                add(ModItems.BATTERY_ADVANCED_CELL_12.get(), "Продвинутая энергоячейка x12");
                add(ModItems.BATTERY_LITHIUM.get(), "Литиевая батарея");
                add(ModItems.BATTERY_LITHIUM_CELL.get(), "Литиевая энергоячейка");
                add(ModItems.BATTERY_LITHIUM_CELL_3.get(), "Литиевая энергоячейка x3");
                add(ModItems.BATTERY_LITHIUM_CELL_6.get(), "Литиевая энергоячейка x6");
                add(ModItems.BATTERY_SCHRABIDIUM_CELL.get(), "Шрабидиевая энергоячейка");
                add(ModItems.BATTERY_SCHRABIDIUM_CELL_2.get(), "Шрабидиевая энергоячейка x2");
                add(ModItems.BATTERY_SCHRABIDIUM_CELL_4.get(), "Шрабидиевая энергоячейка x4");
                add(ModItems.BATTERY_SPARK.get(), "Спарк батарея");
                add(ModItems.BATTERY_TRIXITE.get(), "Нефритовый стержень спарк батарей оригинал");
                add(ModItems.BATTERY_SPARK_CELL_6.get(), "Спарк энергоячейка");
                add(ModItems.BATTERY_SPARK_CELL_25.get(), "Спарк магический аккумулятор");
                add(ModItems.BATTERY_SPARK_CELL_100.get(), "Спарк магический массив хранения энергии");
                add(ModItems.BATTERY_SPARK_CELL_1000.get(), "Спарк магическая масс-энергитическая пустота");
                add(ModItems.BATTERY_SPARK_CELL_2500.get(), "Спарк магическое море Дирака");
                add(ModItems.BATTERY_SPARK_CELL_10000.get(), "Устойчивый пространственно-временной спарк кристалл");
                add(ModItems.BATTERY_SPARK_CELL_POWER.get(), "Абсурдный физический спарк блок накопления энергии");

                add(ModItems.WIRE_RED_COPPER.get(), "Провод из красной меди");
                add(ModItems.WIRE_COPPER.get(), "Медный провод");
                add(ModItems.WIRE_ALUMINIUM.get(), "Алюминиевый провод");
                add(ModItems.WIRE_GOLD.get(), "Золотой провод");
                add(ModItems.WIRE_TUNGSTEN.get(), "Вольфрамовый провод");
                add(ModItems.WIRE_MAGNETIZED_TUNGSTEN.get(), "Провод из намагниченного вольфрама");
                add(ModItems.WIRE_FINE.get(), "Железный провод");
                add(ModItems.WIRE_CARBON.get(), "Провод из свинца");
                add(ModItems.WIRE_SCHRABIDIUM.get(), "Шрабидиевый провод");
                add(ModItems.WIRE_ADVANCED_ALLOY.get(), "Провод из продвинутого сплава");

                add(ModItems.BATTERY_SCHRABIDIUM.get(), "Шрабидиевая батарейка");

                add(ModItems.STAMP_STONE_FLAT.get(), "Плоский каменный штамп");
                add(ModItems.STAMP_STONE_PLATE.get(), "Каменный штамп пластины");
                add(ModItems.STAMP_STONE_WIRE.get(), "Каменный штамп провода");
                add(ModItems.STAMP_STONE_CIRCUIT.get(), "Каменный штамп чипа");
                add(ModItems.STAMP_IRON_FLAT.get(), "Плоский железный штамп");
                add(ModItems.STAMP_IRON_PLATE.get(), "Железный штамп пластины");
                add(ModItems.STAMP_IRON_WIRE.get(), "Железный штамп провода");
                add(ModItems.STAMP_IRON_CIRCUIT.get(), "Железный штамп чипа");
                add(ModItems.STAMP_STEEL_FLAT.get(), "Плоский стальной штамп");
                add(ModItems.STAMP_STEEL_PLATE.get(), "Стальной штамп пластины");
                add(ModItems.STAMP_STEEL_WIRE.get(), "Стальной штамп провода");
                add(ModItems.STAMP_STEEL_CIRCUIT.get(), "Стальной штамп чипа");
                add(ModItems.STAMP_TITANIUM_FLAT.get(), "Плоский титановый штамп");
                add(ModItems.STAMP_TITANIUM_PLATE.get(), "Титановый штамп пластины");
                add(ModItems.STAMP_TITANIUM_WIRE.get(), "Титановый штамп провода");
                add(ModItems.STAMP_TITANIUM_CIRCUIT.get(), "Титановый штамп чипа");
                add(ModItems.STAMP_OBSIDIAN_FLAT.get(), "Плоский обсидиановый штамп");
                add(ModItems.STAMP_OBSIDIAN_PLATE.get(), "Обсидиановый штамп пластины");
                add(ModItems.STAMP_OBSIDIAN_WIRE.get(), "Обсидиановый штамп провода");
                add(ModItems.STAMP_OBSIDIAN_CIRCUIT.get(), "Обсидиановый штамп чипа");
                add(ModItems.STAMP_DESH_FLAT.get(), "Плоский деш штамп");
                add(ModItems.STAMP_DESH_PLATE.get(), "Деш штамп пластины");
                add(ModItems.STAMP_DESH_WIRE.get(), "Деш штамп провода");
                add(ModItems.STAMP_DESH_CIRCUIT.get(), "Деш штамп чипа");
                add(ModItems.STAMP_DESH_9.get(), "Деш штамп 9мм");
                add(ModItems.STAMP_DESH_44.get(), "Деш штамп .44 Magnum");
                add(ModItems.STAMP_DESH_50.get(), "Деш штамп .50 BMG");
                add(ModItems.STAMP_DESH_357.get(), "Деш штамп .357 Magnum");
                add(ModItems.STAMP_IRON_357.get(), "Железный штамп .357 Magnum");
                add(ModItems.STAMP_IRON_44.get(), "Железный штамп .44 Magnum");
                add(ModItems.STAMP_IRON_50.get(), "Железный штамп .50 BMG");
                add(ModItems.STAMP_IRON_9.get(), "Железный штамп 9мм");
                add(ModItems.HEART_PIECE.get(), "Частичка сердца");
                add(ModItems.HEART_CONTAINER.get(), "Контейнер для сердца");
                add(ModItems.HEART_BOOSTER.get(), "Усилитель сердца");
                add(ModItems.HEART_FAB.get(), "Фаб-сердце");
                add(ModItems.BLACK_DIAMOND.get(), "Черный алмаз");
                add(ModBlocks.SMOKE_BOMB.get(), "Семтекс");
                add(ModItems.TEMPLATE_FOLDER.get(), "Папка шаблонов машин");
                add("jei.hbm_m.template_folder.title", "Папка шаблонов машин");
                add("jei.hbm_m.template_folder.select_stamp", "Откройте папку ПКМ и выберите штамп. Папка не расходуется.");
                add("jei.hbm_m.template_folder.select_product", "Откройте папку ПКМ и выберите нужный предмет. Папка не расходуется.");
                add(ModItems.ASSEMBLY_TEMPLATE.get(), "Шаблон сборочной машины: %s");
                add("tooltip.hbm_m.template_broken", "Шаблон сломан!");
                add("tooltip.hbm_m.created_with_template_folder", "Создано с помощью Папки шаблонов машин");
                add("tooltip.hbm_m.output", "Выход: ");
                add("tooltip.hbm_m.input", "Вход: ");
                add("tooltip.hbm_m.production_time", "Время производства: ");
                add("tooltip.hbm_m.seconds", "секунд");
                add("tooltip.hbm_m.energy_consumption", "Потребление энергии:");
                add("tooltip.hbm_m.tags", "Теги (OreDict):");
                add("item.hbm_m.template_folder.desc", "Шаблоны машин: Бумага + Краситель$Идентификатор: Железная пластина + Краситель$Штамп для пресса: Плоский штамп$Трек сирены: Изолятор + Стальная пластина");
                add("desc.gui.template", "Вставьте сборочный шаблон");
                add("desc.gui.assembler.warning", "Некорректный шаблон!");
                add("desc.gui.upgrade", "Улучшения");
                add("desc.gui.upgrade.speed", "Скорость: -25% времени за уровень");
                add("desc.gui.upgrade.power", "Мощность: -25% потребления за уровень");
                add("desc.gui.upgrade.effectiveness", "Эффективность: шанс бесплатного крафта");
                add("desc.gui.upgrade.afterburner", "Форсаж: дополнительные эффекты");
                add("desc.gui.upgrade.overdrive", "Овердрайв: x2 циклов за тик за уровень");

                // Upgrade items
                add("item.hbm_m.upgrade_speed_1", "Апгрейд скорости Mk.I");
                add("item.hbm_m.upgrade_speed_2", "Апгрейд скорости Mk.II");
                add("item.hbm_m.upgrade_speed_3", "Апгрейд скорости Mk.III");
                add("item.hbm_m.upgrade_effect_1", "Апгрейд эффективности Mk.I");
                add("item.hbm_m.upgrade_effect_2", "Апгрейд эффективности Mk.II");
                add("item.hbm_m.upgrade_effect_3", "Апгрейд эффективности Mk.III");
                add("item.hbm_m.upgrade_power_1", "Апгрейд мощности Mk.I");
                add("item.hbm_m.upgrade_power_2", "Апгрейд мощности Mk.II");
                add("item.hbm_m.upgrade_power_3", "Апгрейд мощности Mk.III");
                add("item.hbm_m.upgrade_fortune_1", "Апгрейд удачи Mk.I");
                add("item.hbm_m.upgrade_fortune_2", "Апгрейд удачи Mk.II");
                add("item.hbm_m.upgrade_fortune_3", "Апгрейд удачи Mk.III");
                add("item.hbm_m.upgrade_afterburn_1", "Апгрейд форсажа Mk.I");
                add("item.hbm_m.upgrade_afterburn_2", "Апгрейд форсажа Mk.II");
                add("item.hbm_m.upgrade_afterburn_3", "Апгрейд форсажа Mk.III");
                add("item.hbm_m.upgrade_overdrive_1", "Апгрейд овердрайва Mk.I");
                add("item.hbm_m.upgrade_overdrive_2", "Апгрейд овердрайва Mk.II");
                add("item.hbm_m.upgrade_overdrive_3", "Апгрейд овердрайва Mk.III");

                // Upgrade tooltips
                add("tooltip.hbm_m.upgrade.type.speed", "Скорость: ускоряет работу, увеличивает потребление");
                add("tooltip.hbm_m.upgrade.type.effect", "Эффективность: увеличивает радиус/эффект");
                add("tooltip.hbm_m.upgrade.type.power", "Мощность: снижает потребление энергии");
                add("tooltip.hbm_m.upgrade.type.fortune", "Удача: увеличивает выход продукции");
                add("tooltip.hbm_m.upgrade.type.afterburn", "Форсаж: добавляет дополнительные эффекты");
                add("tooltip.hbm_m.upgrade.type.overdrive", "Овердрайв: экстремальное ускорение");
                add("tooltip.hbm_m.upgrade.tier", "Уровень: %d");

                // === ИНСТРУМЕНТЫ И УСТРОЙСТВА ===
                add("tooltip.hbm_m.gigadet.line1", "Был создан по приколу");
                add("tooltip.hbm_m.nuclear_charge.line1", "Ядерное оружие высокой мощности!");
                add("tooltip.hbm_m.nuclear_charge.line2", "На данный момент, это самый");
                add("tooltip.hbm_m.nuclear_charge.line3", "разрушительный блок в нашем моде");
                add("tooltip.hbm_m.nuclear_charge.line4", "Если кратер загрузился некорректно");
                add("tooltip.hbm_m.nuclear_charge.line5", "или без биомов, то перезапустите мир");

                add("tooltip.hbm_m.detminer.line1", "Не наносит урон сущностям и игрокам");
                add("tooltip.hbm_m.detminer.line4", "Позволяет добывать глубинные руды и камень");

                add("tooltip.hbm_m.dudnuke.line1", "Ядерное оружие высокой мощности!");
                add("tooltip.hbm_m.dudnuke.line4", "Если кратер загрузился некорректно");
                add("tooltip.hbm_m.dudnuke.line5", "или без биомов, то перезапустите мир");
                add("tooltip.hbm_m.dudnuke.line6", "Может быть обезврежена");

                add("tooltip.hbm_m.dudsalted.line1", "Ядерное оружие высокой мощности!");
                add("tooltip.hbm_m.dudsalted.line4", "Если кратер загрузился некорректно");
                add("tooltip.hbm_m.dudsalted.line5", "или без биомов, то перезапустите мир");
                add("tooltip.hbm_m.dudsalted.line6", "Может быть обезврежена");

                add("tooltip.hbm_m.dudfugas.line1", "Фугасная бомба высокой мощности!");
                add("tooltip.hbm_m.dudfugas.line6", "Может быть обезврежена");

                add("tooltip.hbm_m.defuser.line1", "ПКМ по неразорвавшейся бомбе: обезвредить и извлечь материалы");
                add("tooltip.hbm_m.power_armor.charging", "Зарядите каждую деталь в заряднике HBM или Forge Energy");
                add("jei.hbm_m.limestone_uses", "Известняк: раздробите кусок в верстаке или измельчите пласт в шреддере (4 порошка). Порошок и 3 глины дают 4 цемента. Цемент, песок, гравий и ведро воды дают бетон; химзавод экономнее. Шлак можно измельчить в 4 цемента.");
                add("jei.hbm_m.mineral_uses", "Гематит даёт железо, малахит — медь, боксит — алюминий. Печь даёт один слиток, шреддер — два порошка. Подходят обе разновидности пласта. С Tinkers' Construct их можно плавить в плавильне и отливать слитки; нужен достаточно горячий источник топлива.");
                add("tooltip.hbm_m.power_armor.set", "Бонусы требуют полного заряженного комплекта; обычная защита работает без питания");
                add("jei.hbm_m.dud_salvage", "Нажмите ПКМ дефьюзером по неразорвавшейся бомбе. Ядерная: 4 плутониевые заготовки и 8 шариков ТНТ. Солёная: 2 заготовки, 8 шариков ТНТ и 8 кобальта. Фугасная: 8 стальных пластин и 16 шариков ТНТ. Материалы выпадают рядом с бомбой; берегитесь радиации от плутония.");
                add("jei.hbm_m.salvaged_nuclear_fuel", "Загрузите 8 шариков ТНТ и 4 плутониевые заготовки из ядерной бомбы прямо в настраиваемую бомбу. Для ядерной реакции нужны минимум 8 шариков ТНТ (16 очков взрывчатки). Или переработайте заготовку в центрифуге: 5 самородков Pu-239 и 1 Pu-240. Из 9 самородков Pu-239 соберите слиток для ядерного модуля. Pu-239 и U-235 также можно загружать напрямую; природный уран не подходит.");

                add("tooltip.hbm_m.crowbar.line1", "Инструмент для вскрытия контейнеров");
                add("tooltip.hbm_m.crowbar.line2", "Открывает ящики по нажатию ПКМ");

                add("tooltip.hbm_m.mine_nuke.line1", "Ядерное оружие!");
                add("tooltip.hbm_m.mine_nuke.line2", "Радиус поражения: 35 метров");
                add("tooltip.hbm_m.mine_nuke.line3", "Может быть обезврежена");

                add("tooltip.hbm_m.mine.line1", "Может быть обезврежена");
                add("tooltip.hbm_m.naval_mine.line1", "Взрывается при контакте с игроком");

// ДЕТОНАТОР
                add("tooltip.hbm_m.detonator.target", "Цель: ");
                add("tooltip.hbm_m.detonator.no_target", "Нет цели");
                add("tooltip.hbm_m.detonator.right_click", "ПКМ - активировать");
                add("tooltip.hbm_m.detonator.shift_right_click", "Shift+ПКМ - установить");

// СКАНЕР КЛАСТЕРОВ
                add("tooltip.hbm_m.depth_ores_scanner.scans_chunks", "Сканирует чанки в поисках");
                add("tooltip.hbm_m.depth_ores_scanner.deep_clusters", "глубинных кластеров под игроком");
                add("tooltip.hbm_m.depth_ores_scanner.depth_warning", "Работает на глубине -30 и ниже!");
                add("tooltip.hbm_m.explosion_defense.unbreakable", "§6Взрывоустойчивость: §cНЕДОЕМИЕ§r");
                add("tooltip.hbm_m.explosion_defense.value", "§6Взрывоустойчивость: §e%s§r");
                add("tooltip.hbm_m.radiation_shielding", "Радиационная защита: %s%%");
                add("tooltip.hbm_m.radiation_shielding_double_slab", "Радиационная защита двойной плиты: %s%%");

                add("tooltip.hbm_m.airstrike.common", "Вызывает авиаудар в целевую точку");
                add("tooltip.hbm_m.airstrike.normal", "Дождь из случайных гранат");
                add("tooltip.hbm_m.airstrike.heavy", "3 мощных фугасных бомбы");
                add("tooltip.hbm_m.airstrike.agent", "Химическое оружие 'Agent Orange'");
                add("tooltip.hbm_m.airstrike.nuke", "1 тактическая ядерная бомба");

                add("message.hbm_m.airstrike.not_loaded", "Целевой чанк не загружен!");
                add("message.hbm_m.airstrike.called", "Авиаудар вызван на координатах: %d, %d, %d");
                add("message.hbm_m.airstrike.no_target", "Нет целевого блока в видимости!");
                // DEPTH ORES SCANNER (сообщения)
                add("message.hbm_m.depth_ores_scanner.invalid_height", "Сканер работает только на высоте -30 или ниже!");
                add("message.hbm_m.depth_ores_scanner.directly_below", "Глубинный кластер прямо под нами!");
                add("message.hbm_m.depth_ores_scanner.in_chunk", "В нашем чанке обнаружен глубинный кластер!");
                add("message.hbm_m.depth_ores_scanner.adjacent_chunk", "В соседнем чанке обнаружен глубинный кластер!");
                add("message.hbm_m.depth_ores_scanner.none_found", "Не обнаружено глубинных кластеров поблизости");

// MULTI DETONATOR TOOLTIPS
                add("tooltip.hbm_m.multi_detonator.active_point", "➤ %s:");
                add("tooltip.hbm_m.multi_detonator.point_set", " %s:");
                add("tooltip.hbm_m.multi_detonator.coordinates", "   %d, %d, %d");
                add("tooltip.hbm_m.multi_detonator.point_empty", "○ Точка %d:");
                add("tooltip.hbm_m.multi_detonator.not_set", "   Не установлена");
                add("tooltip.hbm_m.multi_detonator.key_r", "R - открыть меню");
                add("tooltip.hbm_m.multi_detonator.shift_rmb", "Shift+ПКМ - сохранить в активную точку");
                add("tooltip.hbm_m.multi_detonator.rmb_activate", "ПКМ - активировать активную точку");

// MULTI DETONATOR MESSAGES
                add("message.hbm_m.multi_detonator.position_saved", "Позиция '%s' сохранена: %d, %d, %d");
                add("message.hbm_m.multi_detonator.no_coordinates", "Нет заданных координат!");
                add("message.hbm_m.multi_detonator.point_not_set", "Точка %d не установлена!");
                add("message.hbm_m.multi_detonator.chunk_not_loaded", "Позиция не загружена!");
                add("message.hbm_m.multi_detonator.activated", "%s активирован!");
                add("message.hbm_m.multi_detonator.activation_error", "Ошибка при активации!");
                add("message.hbm_m.multi_detonator.incompatible_block", "Блок несовместим!");

// ДЕТЕКТОР НЕФТИ (тултип)
                add("tooltip.hbm_m.oil_detector.scans_chunks", "Сканирует чанки в поисках");
                add("tooltip.hbm_m.oil_detector.oil_deposits", "нефтяных залеж под игроком");

// ДЕТЕКТОР НЕФТИ (сообщения использования)
                add("message.hbm_m.oil_detector.directly_below", "Залежи нефти прямо под нами!");
                add("message.hbm_m.oil_detector.in_chunk", "В нашем чанке обнаружена нефть!");
                add("message.hbm_m.oil_detector.adjacent_chunk", "В соседнем чанке обнаружены залежи нефти!");
                add("message.hbm_m.oil_detector.none_found", "Не обнаружено залежь нефти поблизости");

                // RANGE DETONATOR
                add("tooltip.hbm_m.range_detonator.desc", "Активирует совместимые блоки");
                add("tooltip.hbm_m.range_detonator.hint", "по лучу до 256 блоков.");
                add("message.hbm_m.range_detonator.pos_not_loaded", "Позиция несовместима или не прогружена");
                add("message.hbm_m.range_detonator.activated", "Успешно активировано");
                add("message.hbm_m.detonator.saved", "Позиция сохранена: %d, %d, %d");
                add("message.hbm_m.detonator.pos_not_compatible", "Позиция несовместима или не прогружена");
                add("message.hbm_m.detonator.activated", "Успешно активировано");

                add("tooltip.hbm_m.grenade_nuc.line1", "Ядерное оружие!");
                add("tooltip.hbm_m.grenade_nuc.line2", "Зона поражения: 25 метров");
                add("tooltip.hbm_m.grenade_nuc.line3", "Задержка: 6с");

                add("tooltip.hbm_m.grenade.common.line1", "Ручная граната");

                add("tooltip.hbm_m.grenade.smart.line2", "Детонирует при прямом попадании в сущность");
                add("tooltip.hbm_m.grenade.fire.line2", "Оставляет огонь после детонации");
                add("tooltip.hbm_m.grenade.slime.line2", "Сильно отскакивает от поверхностей");
                add("tooltip.hbm_m.grenade.standard.line2", "Слабый осколочный взрыв");
                add("tooltip.hbm_m.grenade.he.line2", "Усиленный фугасный взрыв");
                add("tooltip.hbm_m.grenade.default.line2", "Кидайте и взрывайте!");

                add("tooltip.hbm_m.grenade_if.common.line1", "IF-Граната");

                add("tooltip.hbm_m.grenade_if.he.line2", "Мощный фугасный взрыв");
                add("tooltip.hbm_m.grenade_if.slime.line2", "Сильно отскакивает от поверхностей");
                add("tooltip.hbm_m.grenade_if.fire.line2", "Оставляет огонь после детонации");
                add("tooltip.hbm_m.grenade_if.standard.line2", "Стандартный взрыв с таймером");
                add("tooltip.hbm_m.grenade_if.default.line2", "Аллах одобряет!");

                // ru_ru case
                add(ModBlocks.BARREL_IRON.get(), "Железная бочка");
                add(ModBlocks.BARREL_STEEL.get(), "Стальная бочка");
                add(ModBlocks.BARREL_TCALLOY.get(), "Бочка из технециевой стали");
                add(ModItems.ZIRCONIUM_SHARP.get(), "Осколок циркония");
                add(ModBlocks.CRATE_CONSERVE.get(), "Ящик с консервами");
                add(ModBlocks.CAGE_LAMP.get(), "Лампа в клетке");
                add(ModBlocks.FLOOD_LAMP.get(), "Прожектор");
                add(ModBlocks.B29.get(), "B-29");
                add(ModBlocks.DORNIER.get(), "Dornier");
                add(ModBlocks.FILE_CABINET.get(), "Шкафчик");
                add(ModBlocks.TAPE_RECORDER.get(), "Магнитофон");
                add(ModBlocks.CRT_BROKEN.get(), "Сломанный монитор");
                add(ModBlocks.CRT_BSOD.get(), "BSOD Монитор ");
                add(ModBlocks.CRT_CLEAN.get(), "Монитор");
                add(ModBlocks.TOASTER.get(), "Тостер");
                add(ModBlocks.STEEL_POLE.get(), "Antenna Pole"); //NEEDS TRANSLATION
                add(ModBlocks.ANTENNA_TOP.get(), "Antenna Top"); //NEEDS TRANSLATION
                add(ModBlocks.PUTER.get(), "(PC) Personal Computer"); //NEEDS TRANSLATION
                add(ModBlocks.BARREL_CORRODED.get(), "Проржавевшая бочка");
                add(ModBlocks.BARREL_LOX.get(), "Бочка с жидким кислородом");
                add(ModBlocks.BARREL_PINK.get(), "Бочка с керосином");
                add(ModBlocks.BARREL_YELLOW.get(), "Бочка с ядерными отходами");
                add(ModBlocks.BARREL_VITRIFIED.get(), "Бочка с остеклованными ядерными отходами");
                add(ModBlocks.BARREL_TAINT.get(), "Бочка с говном");
                add(ModBlocks.TAINT.get(), "Порча");
                add("effect.hbm_m.taint", "Порча");
                add("entity.hbm_m.entity_mob_tainted_creeper", "Заражённый порчей крипер");
                add("item.hbm_m.entity_mob_tainted_creeper_spawn_egg", "Яйцо призыва заражённого крипера");
                add("entity.hbm_m.entity_mob_volatile_creeper", "Возгораемый крипер");
                add("item.hbm_m.entity_mob_volatile_creeper_spawn_egg", "Яйцо призыва возгораемого крипера");
                add("entity.hbm_m.entity_mob_phosgene_creeper", "Фосгеновый крипер");
                add("item.hbm_m.entity_mob_phosgene_creeper_spawn_egg", "Яйцо призыва фосгенового крипера");
                add("entity.hbm_m.entity_mob_gold_creeper", "Золотой крипер");
                add("item.hbm_m.entity_mob_gold_creeper_spawn_egg", "Яйцо призыва золотого крипера");
                add("entity.hbm_m.entity_mob_nuclear_creeper", "Ядерный крипер");
                add("item.hbm_m.entity_mob_nuclear_creeper_spawn_egg", "Яйцо призыва ядерного крипера");
                add("death.attack.taint", "%1$s умер от невероятного количества опухолей.");
// MULTIBLOCK DOORS
                add(ModBlocks.LARGE_VEHICLE_DOOR.get(), "Дверь для крупногабаритного транспорта");
                add(ModBlocks.ROUND_AIRLOCK_DOOR.get(), "Круглая воздушная дверь");
                add(ModBlocks.TRANSITION_SEAL.get(), "Транзитный люк");
                add(ModBlocks.SLIDE_DOOR.get(), "Раздвижная дверь");
                add(ModBlocks.FIRE_DOOR.get(), "Пожарная дверь");
                add(ModBlocks.SLIDING_SEAL_DOOR.get(), "Скользящая герметичная дверь");
                add(ModBlocks.SECURE_ACCESS_DOOR.get(), "Усиленная дверь");
                add(ModBlocks.QE_CONTAINMENT.get(), "QE дверь биологического сдерживания");
                add(ModBlocks.QE_SLIDING.get(), "QE раздвижная дверь");
                add(ModBlocks.VAULT_DOOR.get(), "Дверь убежища Vault-Tec");
                add(ModBlocks.WATER_DOOR.get(), "Подводный люк");
                add(ModBlocks.SILO_HATCH.get(), "Малый люк");
                add(ModBlocks.SILO_HATCH_LARGE.get(), "Люк ракетной шахты");
                add(ModBlocks.CARGO_DOOR.get(), "Грузовая дверь");

                add(ModBlocks.DUD_SALTED.get(), "Неразорвавшаяся солёная бомба");
                add(ModBlocks.DUD_NUKE.get(), "Неразорвавшаяся ядерная бомба");
                add(ModBlocks.DUD_CONVENTIONAL.get(), "Неразорвавшаяся фугасная бомба");
                add(ModBlocks.MINE_FAT.get(), "Мина 'Толстяк'");
                add(ModBlocks.NUKE_FAT_MAN.get(), "Ядерная бомба 'Толстяк'");
                add(ModItems.NUKE_PROTOTYPE.get(), "Прототип атомной бомбы");
                add("container.hbm_m.nuke_prototype", "Прототип");
                add(ModItems.IGNITER.get(), "Детонатор");
                add(ModItems.CELL_SAS3.get(), "Топливная ячейка СА-С3");
                add(ModItems.ROD_QUAD_LEAD.get(), "Четырёхкратный свинцовый стержень");
                add(ModItems.ROD_QUAD_NP237.get(), "Четырёхкратный стержень Нп-237");
                add(ModItems.ROD_QUAD_URANIUM.get(), "Четырёхкратный урановый стержень");
                add(ModItems.FAT_MAN_EXPLOSIVE.get(), "Набор взрывных линз первого поколения");
                add(ModItems.FAT_MAN_IGNITER.get(), "Зажигатель");
                add(ModItems.FAT_MAN_CORE.get(), "Плутониевое ядро");
                add("container.hbm_m.nuke_fat_man", "Ядерная бомба 'Толстяк'");
                add("gui.hbm_m.nuke_fat_man.requires", "Требует:");
                add("gui.hbm_m.nuke_fat_man.line_lenses", " * 4 набора взрывных линз первого поколения");
                add("gui.hbm_m.nuke_fat_man.line_core", " * Плутониевое ядро");
                add("gui.hbm_m.nuke_fat_man.line_igniter", " * Зажигатель");
                // Тултип предмета «линзы» (как early_explosive_lenses.desc, 1.7.10)
                add("tooltip.hbm_m.fat_man_explosive.desc1", "Сборка из 8 осколочно-фугасных линз с алюминиевым");
                add("tooltip.hbm_m.fat_man_explosive.desc2", "толкателем, дюралюминиевой оболочкой и проволочными детонаторами.");
                add(ModBlocks.MINE_AP.get(), "Противопехотная мина");
                add(ModItems.GRENADE_NUC.get(), "Ядерная граната");
                add(ModItems.GRENADE_IF_HE.get(), "IF-Граната: фугасная");
                add(ModItems.GRENADE_IF_FIRE.get(), "IF-Граната: зажигательная");
                add(ModItems.GRENADE_IF_SLIME.get(), "IF-Граната: прыгучая");
                add(ModItems.MULTI_DETONATOR.get(), "Мульти-детонатор");
                add(ModItems.RANGEFINDER.get(), "Дальномер");
                add(ModItems.CONFETTI_TESTER.get(), "Тестер *конфетти* эффектов");
                add(ModItems.RANGE_DETONATOR.get(), "Детонатор дальнего действия");
                add(ModItems.DETONATOR.get(), "Детонатор");
                add(ModBlocks.BARBED_WIRE_POISON.get(), "Колючая проволока (яд)");
                add(ModBlocks.BARBED_WIRE_FIRE.get(), "Колючая проволока (огонь)");
                add(ModBlocks.BARBED_WIRE_RAD.get(), "Колючая проволока (радиация)");
                add(ModBlocks.BARBED_WIRE.get(), "Колючая проволока");
                add(ModBlocks.BARBED_WIRE_WITHER.get(), "Колючая проволока (иссушение)");
                add(ModBlocks.WASTE_CHARGE.get(), "Отходный заряд");
                add(ModBlocks.GIGA_DET.get(), "Чёртов заряд горняка");
                add(ModBlocks.NUCLEAR_CHARGE.get(), "Ядерный заряд");
                add(ModBlocks.C4.get(), "Заряд C4");
                add(ModItems.DEFUSER.get(), "Устройство для разминирования");
                add(ModItems.CROWBAR.get(), "Mk.V Устройство Для Вскрытия Ящиков ''Лом''");
                add(ModItems.DEPTH_ORES_SCANNER.get(), "Сканер глубинных кластеров");
                add(ModItems.OIL_DETECTOR.get(), "Детектор нефти");

                add(ModItems.GHIORSIUM_CLADDING.get(), "Прокладка из гиорсия");
                add(ModItems.DESH_CLADDING.get(), "Обшивка из деш");
                add(ModItems.RUBBER_CLADDING.get(), "Резиновая обшивка");
                add(ModItems.LEAD_CLADDING.get(), "Свинцовая обшивка");
                add(ModItems.PAINT_CLADDING.get(), "Свинцовая краска");
                add(ModItems.CRT_DISPLAY.get(), "Электро-лучевая трубка");
                add(ModItems.MAGNETRON.get(), "Магнетрон");
                add(ModItems.TURBINE_TITANIUM.get(), "Титановая турбина");
                add(ModItems.GRENADESMART.get(), "УМная отскок граната");
                add(ModItems.GRENADESLIME.get(), "Отскок-отскок граната");
                add(ModItems.GRENADE.get(), "Отскок граната");
                add(ModItems.GRENADEHE.get(), "Мощная отскок граната");
                add(ModItems.GRENADEFIRE.get(), "Зажигательная отскок граната");

                add(ModItems.GRENADE_IF.get(), "IF граната");

                add("item.hbm_m.radaway", "Антирадин");
                add("item.hbm_m.wood_ash_powder", "Древесный пепел");
                add("effect.hbm_m.radaway", "Очищение от радиации");


// ru_ru case
                add(ModBlocks.CONVERTER_BLOCK.get(), "Конвертер энергии");
                add(ModBlocks.MACHINE_BATTERY_DINEUTRONIUM.get(), "Динейтрониевое энергохранилище");
                add(ModBlocks.MACHINE_BATTERY_SCHRABIDIUM.get(), "Шрабидиевое энергохранилище");
                add(ModBlocks.MACHINE_BATTERY_LITHIUM.get(), "Литиевое энергохранилище");
                add(ModBlocks.SEQUESTRUM_ORE.get(), "Селитровая руда");
                add(ModItems.SEQUESTRUM.get(), "Селитра");
                // русский:
                add(ModBlocks.ASPHALT.get(), "Асфальт");
                add(ModBlocks.BARRICADE.get(), "Мешки с песком");
                add(ModBlocks.CONCRETE_PILLAR.get(), "Колонна из бетона");
                add(ModBlocks.BASALT_BRICK.get(), "Базальтовые кирпичи");
                add(ModBlocks.BASALT_POLISHED.get(), "Отполированный базальт");
                add(ModBlocks.BRICK_BASE.get(), "Отполированные кирпичи");
                add(ModBlocks.BRICK_DUCRETE.get(), "Дюкритовые кирпичи");
                add(ModBlocks.BRICK_FIRE.get(), "Огнеупорные кирпичи");
                add(ModBlocks.BRICK_LIGHT.get(), "Легкие кирпичи");
                add(ModBlocks.BRICK_OBSIDIAN.get(), "Обсидиановые кирпичи");
                add(ModBlocks.CONCRETE_ASBESTOS.get(), "Асбестобетон");
                add(ModBlocks.CONCRETE_BLACK.get(), "Чёрный бетон");
                add(ModBlocks.CONCRETE_BLUE.get(), "Синий бетон");
                add(ModBlocks.CONCRETE_BROWN.get(), "Коричневый бетон");
                add(ModBlocks.CONCRETE_COLORED_BRONZE.get(), "Бронзовый бетон");
                add(ModBlocks.CONCRETE_COLORED_INDIGO.get(), "Индиго бетон");
                add(ModBlocks.CONCRETE_COLORED_MACHINE.get(), "Бетон 'Выбор Пломбира'");
                add(ModBlocks.CONCRETE_COLORED_MACHINE_STRIPE.get(), "Полосатый бетон 'Выбор Пломбира'");
                add(ModBlocks.CONCRETE_COLORED_PINK.get(), "Розовый бетон");
                add(ModBlocks.CONCRETE_COLORED_PURPLE.get(), "Фиолетовый бетон");
                add(ModBlocks.CONCRETE_COLORED_SAND.get(), "Бетон 'Техас'");
                add(ModBlocks.CONCRETE_CYAN.get(), "Бирюзовый бетон");
                add(ModBlocks.CONCRETE_GRAY.get(), "Серый бетон");
                add(ModBlocks.CONCRETE_GREEN.get(), "Зелёный бетон");
                add(ModBlocks.CONCRETE_LIGHT_BLUE.get(), "Голубой бетон");
                add(ModBlocks.CONCRETE_LIME.get(), "Лаймовый бетон");
                add(ModBlocks.CONCRETE_MAGENTA.get(), "Пурпурный бетон");
                add(ModBlocks.CONCRETE_ORANGE.get(), "Оранжевый бетон");
                add(ModBlocks.CONCRETE_PINK.get(), "Розовый бетон");
                add(ModBlocks.CONCRETE_PURPLE.get(), "Фиолетовый бетон");
                add(ModBlocks.CONCRETE_REBAR.get(), "Грубый бетон");
                add(ModBlocks.CONCRETE_REBAR_ALT.get(), "Бетон с арматурой");
                add(ModBlocks.CONCRETE_RED.get(), "Красный бетон");
                add(ModBlocks.CONCRETE_SILVER.get(), "Серебристый бетон");
                add(ModBlocks.CONCRETE_SUPER.get(), "Супер бетон");
                add(ModBlocks.CONCRETE_SUPER_BROKEN.get(), "Разбитый супер бетон");
                add(ModBlocks.CONCRETE_SUPER_M0.get(), "Супер бетон M0");
                add(ModBlocks.CONCRETE_SUPER_M1.get(), "Супер бетон M1");
                add(ModBlocks.CONCRETE_SUPER_M2.get(), "Супер бетон M2");
                add(ModBlocks.CONCRETE_SUPER_M3.get(), "Супер бетон M3");
                add(ModBlocks.CONCRETE_TILE.get(), "Бетонная плитка");
                add(ModBlocks.CONCRETE_TILE_TREFOIL.get(), "Помеченная бетонная плитка");
                add(ModBlocks.CONCRETE_WHITE.get(), "Белый бетон");
                add(ModBlocks.CONCRETE_YELLOW.get(), "Жёлтый бетон");
                add(ModBlocks.CONCRETE_FLAT.get(), "Плоский бетон");
                add(ModBlocks.DEPTH_BRICK.get(), "Глубинные кирпичи");
                add(ModBlocks.DEPTH_NETHER_BRICK.get(), "Адские глубинные кирпичи");
                add(ModBlocks.DEPTH_NETHER_TILES.get(), "Адская глубинная плитка");
                add(ModBlocks.DEPTH_STONE_NETHER.get(), "Адский глубинный камень");
                add(ModBlocks.DEPTH_TILES.get(), "Глубинная плитка");
                add(ModBlocks.GNEISS_BRICK.get(), "Кирпичи из графитового сланца");
                add(ModBlocks.GNEISS_CHISELED.get(), "Резной графитовый сланец");
                add(ModBlocks.GNEISS_STONE.get(), "Графитовый сланец");
                add(ModBlocks.GNEISS_TILE.get(), "Плитка из графитового сланца");
                add(ModBlocks.METEOR.get(), "Блок метеорита");
                add(ModBlocks.METEOR_BRICK.get(), "Метеоритные кирпичи");
                add(ModBlocks.METEOR_BRICK_CHISELED.get(), "Резные метеоритные кирпичи");
                add(ModBlocks.METEOR_BRICK_CRACKED.get(), "Треснутые метеоритные кирпичи");
                add(ModBlocks.METEOR_BRICK_MOSSY.get(), "Замшелые метеоритные кирпичи");
                add(ModBlocks.METEOR_COBBLE.get(), "Метеоритный булыжник");
                add(ModBlocks.METEOR_CRUSHED.get(), "Дроблёный метеорит");
                add(ModBlocks.METEOR_PILLAR.get(), "Метеоритная колонна");
                add(ModBlocks.METEOR_POLISHED.get(), "Отполированный метеорит");
                add(ModBlocks.METEOR_TREASURE.get(), "Блок метеоритных сокровищ");
                add(ModBlocks.VINYL_TILE.get(), "Виниловая плитка");
                add(ModBlocks.VINYL_TILE_SMALL.get(), "Мелкая виниловая плитка");

                add(ModBlocks.CONCRETE_ASBESTOS_SLAB.get(), "Плита из асбестобетона");
                add(ModBlocks.CONCRETE_BLACK_SLAB.get(), "Чёрная бетонная плита");
                add(ModBlocks.CONCRETE_BLUE_SLAB.get(), "Синяя бетонная плита");
                add(ModBlocks.CONCRETE_BROWN_SLAB.get(), "Коричневая бетонная плита");
                add(ModBlocks.CONCRETE_COLORED_BRONZE_SLAB.get(), "Плита из бронзового бетона");
                add(ModBlocks.CONCRETE_COLORED_INDIGO_SLAB.get(), "Плита из индиго бетона");
                add(ModBlocks.CONCRETE_COLORED_MACHINE_SLAB.get(), "Плита из бетона 'Выбор Пломбира'");
                add(ModBlocks.CONCRETE_COLORED_PINK_SLAB.get(), "Плита из розового бетона");
                add(ModBlocks.CONCRETE_COLORED_PURPLE_SLAB.get(), "Плита из фиолетового бетона");
                add(ModBlocks.CONCRETE_COLORED_SAND_SLAB.get(), "Плита из бетона 'Техас'");
                add(ModBlocks.CONCRETE_CYAN_SLAB.get(), "Бирюзовая бетонная плита");
                add(ModBlocks.CONCRETE_GRAY_SLAB.get(), "Серая бетонная плита");
                add(ModBlocks.CONCRETE_GREEN_SLAB.get(), "Зелёная бетонная плита");
                add(ModBlocks.CONCRETE_LIGHT_BLUE_SLAB.get(), "Голубая бетонная плита");
                add(ModBlocks.CONCRETE_LIME_SLAB.get(), "Лаймовая бетонная плита");
                add(ModBlocks.CONCRETE_MAGENTA_SLAB.get(), "Пурпурная бетонная плита");
                add(ModBlocks.CONCRETE_ORANGE_SLAB.get(), "Оранжевая бетонная плита");
                add(ModBlocks.CONCRETE_PINK_SLAB.get(), "Розовая бетонная плита");
                add(ModItems.AIRSTRIKE_TEST.get(), "Устройство для обозначения авиаудара");
                add(ModItems.AIRSTRIKE_HEAVY.get(), "Устройство для обозначения авиаудара");
                add(ModItems.AIRSTRIKE_AGENT.get(), "Устройство для обозначения авиаудара");
                add(ModItems.AIRSTRIKE_NUKE.get(), "Устройство для обозначения авиаудара");
                add(ModBlocks.CONCRETE_PURPLE_SLAB.get(), "Фиолетовая бетонная плита");
                add(ModBlocks.CONCRETE_RED_SLAB.get(), "Красная бетонная плита");
                add(ModBlocks.CONCRETE_SILVER_SLAB.get(), "Серебристая бетонная плита");
                add(ModBlocks.CONCRETE_WHITE_SLAB.get(), "Белая бетонная плита");
                add(ModBlocks.CONCRETE_YELLOW_SLAB.get(), "Жёлтая бетонная плита");
                add(ModBlocks.CONCRETE_SUPER_SLAB.get(), "Плита из супер бетона");
                add(ModBlocks.CONCRETE_SUPER_M0_SLAB.get(), "Плита из супер бетона M0");
                add(ModBlocks.CONCRETE_SUPER_M1_SLAB.get(), "Плита из супер бетона M1");
                add(ModBlocks.CONCRETE_SUPER_M2_SLAB.get(), "Плита из супер бетона M2");
                add(ModBlocks.CONCRETE_SUPER_M3_SLAB.get(), "Плита из супер бетона M3");
                add(ModBlocks.CONCRETE_SUPER_BROKEN_SLAB.get(), "Плита из разбитого супер бетона");
                add(ModBlocks.CONCRETE_REBAR_SLAB.get(), "Плита из грубого бетона");
                add(ModBlocks.CONCRETE_FLAT_SLAB.get(), "Плита из плоского бетона");
                add(ModBlocks.CONCRETE_TILE_SLAB.get(), "Плита из бетонной плитки");
                add(ModBlocks.DEPTH_BRICK_SLAB.get(), "Плита из глубинных кирпичей");
                add(ModBlocks.DEPTH_TILES_SLAB.get(), "Плита из глубинной плитки");
                add(ModBlocks.DEPTH_NETHER_BRICK_SLAB.get(), "Плита из адских глубинных кирпичей");
                add(ModBlocks.DEPTH_NETHER_TILES_SLAB.get(), "Плита из адской глубинной плитки");
                add(ModBlocks.GNEISS_TILE_SLAB.get(), "Плита из плитки графитового сланца");
                add(ModBlocks.GNEISS_BRICK_SLAB.get(), "Плита из кирпичей графитового сланца");
                add(ModBlocks.BRICK_BASE_SLAB.get(), "Плита из отполированных кирпичей");
                add(ModBlocks.BRICK_LIGHT_SLAB.get(), "Плита из легких кирпичей");
                add(ModBlocks.BRICK_FIRE_SLAB.get(), "Плита из огнеупорных кирпичей");
                add(ModBlocks.BRICK_OBSIDIAN_SLAB.get(), "Плита из обсидиановых кирпичей");
                add(ModBlocks.VINYL_TILE_SLAB.get(), "Плита из виниловой плитки");
                add(ModBlocks.VINYL_TILE_SMALL_SLAB.get(), "Плита из мелкой виниловой плитки");
                add(ModBlocks.BRICK_DUCRETE_SLAB.get(), "Плита из дюкритовых кирпичей");
                add(ModBlocks.ASPHALT_SLAB.get(), "Асфальтовая плита");
                add(ModBlocks.BASALT_POLISHED_SLAB.get(), "Плита из отполированного базальта");
                add(ModBlocks.BASALT_BRICK_SLAB.get(), "Плита из базальтовых кирпичей");
                add(ModBlocks.METEOR_POLISHED_SLAB.get(), "Плита из отполированного метеорита");
                add(ModBlocks.METEOR_BRICK_SLAB.get(), "Плита из метеоритных кирпичей");
                add(ModBlocks.METEOR_BRICK_CRACKED_SLAB.get(), "Плита из треснутых метеоритных кирпичей");
                add(ModBlocks.METEOR_BRICK_MOSSY_SLAB.get(), "Плита из замшелых метеоритных кирпичей");
                add(ModBlocks.METEOR_CRUSHED_SLAB.get(), "Плита из дроблёного метеорита");

                add(ModBlocks.CONCRETE_ASBESTOS_STAIRS.get(), "Ступени из асбестобетона");
                add(ModBlocks.CONCRETE_BLACK_STAIRS.get(), "Чёрные бетонные ступени");
                add(ModBlocks.CONCRETE_BLUE_STAIRS.get(), "Синие бетонные ступени");
                add(ModBlocks.CONCRETE_BROWN_STAIRS.get(), "Коричневые бетонные ступени");
                add(ModBlocks.CONCRETE_COLORED_BRONZE_STAIRS.get(), "Ступени из бронзового бетона");
                add(ModBlocks.CONCRETE_COLORED_INDIGO_STAIRS.get(), "Ступени из индиго бетона");
                add(ModBlocks.CONCRETE_COLORED_MACHINE_STAIRS.get(), "Ступени из бетона 'Выбор Пломбира'");
                add(ModBlocks.CONCRETE_COLORED_PINK_STAIRS.get(), "Ступени из розового бетона");
                add(ModBlocks.CONCRETE_COLORED_PURPLE_STAIRS.get(), "Ступени из фиолетового бетона");
                add(ModBlocks.CONCRETE_COLORED_SAND_STAIRS.get(), "Ступени из бетона 'Техас'");
                add(ModBlocks.CONCRETE_CYAN_STAIRS.get(), "Бирюзовые бетонные ступени");
                add(ModBlocks.CONCRETE_GRAY_STAIRS.get(), "Серые бетонные ступени");
                add(ModBlocks.CONCRETE_GREEN_STAIRS.get(), "Зелёные бетонные ступени");
                add(ModBlocks.CONCRETE_LIGHT_BLUE_STAIRS.get(), "Голубые бетонные ступени");
                add(ModBlocks.CONCRETE_LIME_STAIRS.get(), "Лаймовые бетонные ступени");
                add(ModBlocks.CONCRETE_MAGENTA_STAIRS.get(), "Пурпурные бетонные ступени");
                add(ModBlocks.CONCRETE_ORANGE_STAIRS.get(), "Оранжевые бетонные ступени");
                add(ModBlocks.CONCRETE_PINK_STAIRS.get(), "Розовые бетонные ступени");
                add(ModBlocks.CONCRETE_PURPLE_STAIRS.get(), "Фиолетовые бетонные ступени");
                add(ModBlocks.CONCRETE_RED_STAIRS.get(), "Красные бетонные ступени");
                add(ModBlocks.CONCRETE_SILVER_STAIRS.get(), "Серебристые бетонные ступени");
                add(ModBlocks.CONCRETE_WHITE_STAIRS.get(), "Белые бетонные ступени");
                add(ModBlocks.CONCRETE_YELLOW_STAIRS.get(), "Жёлтые бетонные ступени");
                add(ModBlocks.CONCRETE_SUPER_STAIRS.get(), "Ступени из супер бетона");
                add(ModBlocks.CONCRETE_SUPER_M0_STAIRS.get(), "Ступени из супер бетона M0");
                add(ModBlocks.CONCRETE_SUPER_M1_STAIRS.get(), "Ступени из супер бетона M1");
                add(ModBlocks.CONCRETE_SUPER_M2_STAIRS.get(), "Ступени из супер бетона M2");
                add(ModBlocks.CONCRETE_SUPER_M3_STAIRS.get(), "Ступени из супер бетона M3");
                add(ModBlocks.CONCRETE_SUPER_BROKEN_STAIRS.get(), "Ступени из разбитого супер бетона");
                add(ModBlocks.CONCRETE_REBAR_STAIRS.get(), "Ступени из грубого бетона");
                add(ModBlocks.CONCRETE_FLAT_STAIRS.get(), "Ступени из плоского бетона");
                add(ModBlocks.CONCRETE_TILE_STAIRS.get(), "Ступени из бетонной плитки");
                add(ModBlocks.DEPTH_BRICK_STAIRS.get(), "Ступени из глубинных кирпичей");
                add(ModBlocks.DEPTH_TILES_STAIRS.get(), "Ступени из глубинной плитки");
                add(ModBlocks.DEPTH_NETHER_BRICK_STAIRS.get(), "Ступени из адских глубинных кирпичей");
                add(ModBlocks.DEPTH_NETHER_TILES_STAIRS.get(), "Ступени из адской глубинной плитки");
                add(ModBlocks.GNEISS_TILE_STAIRS.get(), "Ступени из плитки графитового сланца");
                add(ModBlocks.GNEISS_BRICK_STAIRS.get(), "Ступени из кирпичей графитового сланца");
                add(ModBlocks.BRICK_BASE_STAIRS.get(), "Ступени из отполированных кирпичей");
                add(ModBlocks.BRICK_LIGHT_STAIRS.get(), "Ступени из легких кирпичей");
                add(ModBlocks.BRICK_FIRE_STAIRS.get(), "Ступени из огнеупорных кирпичей");
                add(ModBlocks.BRICK_OBSIDIAN_STAIRS.get(), "Ступени из обсидиановых кирпичей");
                add(ModBlocks.VINYL_TILE_STAIRS.get(), "Ступени из виниловой плитки");
                add(ModBlocks.VINYL_TILE_SMALL_STAIRS.get(), "Ступени из мелкой виниловой плитки");
                add(ModBlocks.BRICK_DUCRETE_STAIRS.get(), "Ступени из дюкритовых кирпичей");
                add(ModBlocks.ASPHALT_STAIRS.get(), "Асфальтовые ступени");
                add(ModBlocks.BASALT_POLISHED_STAIRS.get(), "Ступени из отполированного базальта");
                add(ModBlocks.BASALT_BRICK_STAIRS.get(), "Ступени из базальтовых кирпичей");
                add(ModBlocks.METEOR_POLISHED_STAIRS.get(), "Ступени из отполированного метеорита");
                add(ModBlocks.METEOR_BRICK_STAIRS.get(), "Ступени из метеоритных кирпичей");
                add(ModBlocks.METEOR_BRICK_CRACKED_STAIRS.get(), "Ступени из треснутых метеоритных кирпичей");
                add(ModBlocks.METEOR_BRICK_MOSSY_STAIRS.get(), "Ступени из замшелых метеоритных кирпичей");
                add(ModBlocks.METEOR_CRUSHED_STAIRS.get(), "Ступени из дроблёного метеорита");


                add(ModBlocks.DEPTH_STONE.get(), "Глубинный камень");
                add(ModBlocks.DEPTH_CINNABAR.get(), "Глубинная киноварная руда");
                add(ModBlocks.DEPTH_IRON.get(), "Глубинная железная руда");
                add(ModBlocks.DEPTH_ZIRCONIUM.get(), "Глубинная циркониевая руда");
                add(ModBlocks.DEPTH_BORAX.get(), "Глубинная бура");
                add(ModBlocks.DEPTH_TUNGSTEN.get(), "Глубинная вольфрамовая руда");
                add(ModBlocks.DEPTH_TITANIUM.get(), "Глубинная титановая руда");
                add(ModBlocks.BEDROCK_OIL.get(), "Бедроковая нефть");
                add(ModBlocks.BURNED_GRASS.get(), "Выжженная трава");
                add(ModBlocks.WASTE_PLANKS.get(), "Выжженные доски");
                add(ModBlocks.WASTE_LOG.get(), "Выжженное бревно");
                add(ModBlocks.SELLAFIELD_SLAKED.get(), "Погашенный селлафит");
                add(ModBlocks.SELLAFIELD_SLAKED1.get(), "Погашенный селлафит I");
                add(ModBlocks.SELLAFIELD_SLAKED2.get(), "Погашенный селлафит II");
                add(ModBlocks.SELLAFIELD_SLAKED3.get(), "Погашенный селлафит III");
                add(ModBlocks.SELLAFIELD_BEDROCK.get(), "Селлафитовая коренная порода");
                add(ModBlocks.ORE_SELLAFIELD_DIAMOND.get(), "Sellafite алмазная руда");
                add(ModBlocks.ORE_SELLAFIELD_EMERALD.get(), "Sellafite изумрудная руда");
                add(ModBlocks.ORE_SELLAFIELD_URANIUM_SCORCHED.get(), "Sellafite обожжённая урановая руда");
                add(ModBlocks.ORE_SELLAFIELD_SCHRABIDIUM.get(), "Sellafite шрабидиевая руда");
                add(ModBlocks.ORE_SELLAFIELD_RADGEM.get(), "Sellafite радиоактивная руда");
                add(ModItems.COIL_MAGNETIZED_TUNGSTEN_TORUS.get(), "Кольцевая катушка из намагниченного вольфрама");
                add(ModItems.COIL_MAGNETIZED_TUNGSTEN.get(), "Катушка из намагниченного вольфрама");
                add(ModItems.COIL_ADVANCED_ALLOY_TORUS.get(), "Кольцевая катушка из продвинутого сплава");
                add(ModItems.COIL_ADVANCED_ALLOY.get(), "Катушка из продвинутого сплава");
                add(ModItems.COIL_COPPER_TORUS.get(), "Кольцевая медная катушка");
                add(ModItems.COIL_GOLD_TORUS.get(), "Кольцевая золотая катушка");
                add(ModItems.COIL_COPPER.get(), "Медная катушка");
                add(ModItems.COIL_GOLD.get(), "Медная катушка");
                add(ModItems.DUST.get(), "Кучка пыли");
                add(ModItems.DUST_TINY.get(), "Маленькая кучка пыли");
                add(ModItems.COAL_POWDER_TINY.get(), "Маленькая кучка угольной пыли");
                add(ModItems.SCRAP.get(), "Мусор");
                add(ModItems.BILLET_PLUTONIUM.get(), "Заготовка плутония");
                add("item.hbm_m.fluid_barrel", "Жидкостная бочка: %s");
                add("item.hbm_m.fluid_barrel.empty", "Пустая бочка для жидкости");
                add("item.hbm_m.fluid_barrel_infinite", "Бесконечная жидкостная бочка");
                add(ModItems.PIPE_IRON.get(), "Железная труба");
                add(ModItems.PIPE_COPPER.get(), "Медная труба");
                add(ModItems.PIPE_GOLD.get(), "Золотая труба");
                add(ModItems.PIPE_LEAD.get(), "Свинцовая труба");
                add(ModItems.PIPE_STEEL.get(), "Стальная труба");
                add(ModItems.PIPE_TUNGSTEN.get(), "Вольфрамовая труба");
                add(ModItems.PIPE_TITANIUM.get(), "Титановая труба");
                add(ModItems.PIPE_ALUMINUM.get(), "Алюминиевая труба");
                add(ModItems.PIPE_DURA_STEEL.get(), "Труба из прочной стали");
                add("item.hbm_m.fluid_identifier", "Мульти-жидкостный идентификатор: %s");
                add("item.hbm_m.fluid_identifier.none", "Мульти-жидкостный идентификатор");
                add("item.hbm_m.fluid_identifier.info", "Жидкостный идентификатор для:");
                add("item.hbm_m.fluid_identifier.info2", "Второй тип:");
                add("toast.hbm_m.fluid_identifier_active", "Текущий тип: %s");
                add("item.hbm_m.bucket_crude_oil", "Ведро сырой нефти");
                add("item.hbm_m.inf_water", "Бочка с бесконечной водой");
                add("item.hbm_m.inf_water_mk2", "Бочка с бесконечной водой mk2");

                add("gui.hbm_m.fluid_tank.empty", "Пусто");
                add("gui.hbm_m.fluid_tank.empty_locked", "Пусто (тип цистерны: %s)");
                add("gui.hbm_m.fluid_tank.empty_filter", "Пусто (фильтр: %s)");
                add("gui.hbm_m.fluid_tank.filter_set", "Тип установлен: %s!");
                add("gui.hbm_m.fluid_tank.mode.0", "Режим: Только вывод");
                add("gui.hbm_m.fluid_tank.mode.1", "Режим: Буфер");
                add("gui.hbm_m.fluid_tank.mode.2", "Режим: Только ввод");
                add("gui.hbm_m.fluid_tank.mode.3", "Режим: Отключено");
                add("gui.hbm_m.fluid_tank.pressure", "Давление: %s PU");
                add("gui.hbm_m.fluid_tank.pressurized", "Под давлением — используйте компрессор!");
                add("gui.hbm_m.fluid_tank.hold_shift_more", "Удерживайте <LSHIFT> для подробностей");
                add("fluid.hbm_m.trait.polluting", "[Загрязняющая]");
                add("fluid.hbm_m.trait.polluting.when_spilled", "При разливе:");
                add("fluid.hbm_m.trait.polluting.when_burned", "При сжигании:");
                add("fluid.hbm_m.trait.polluting.line", "%s — %s");
                add("fluid.hbm_m.trait.heatable.thermal_capacity", "Теплоёмкость: %s TU на %s mB");
                add("fluid.hbm_m.trait.efficiency_pct", "КПД: %s%%");
                add("fluid.hbm_m.trait.pwr_flux_multiplier", "[Модератор потока PWR]");
                add("fluid.hbm_m.trait.core_flux_pct", "Поток в активной зоне: %s%%");
                add("fluid.hbm_m.trait.pheromone_glyphid", "[Феромоны — глифид]");
                add("fluid.hbm_m.trait.pheromone_modified", "[Феромоны — модифицированные]");
                add("fluid.hbm_m.trait.toxin_header", "[Токсин]");
                add("fluid.hbm_m.trait.toxic_fumes", "Токсичные испарения");
                add("fluid.hbm_m.toxin.chlorine.line1", "Повреждение лёгких (облако)");
                add("fluid.hbm_m.toxin.chlorine.line2", "Сильный раздражитель дыхательных путей");
                add("fluid.hbm_m.toxin.phosgene.line1", "Тяжёлое поражение лёгких (облако)");
                add("fluid.hbm_m.toxin.phosgene.line2", "Очень опасен при вдыхании");
                add("fluid.hbm_m.toxin.mustard.line1", "Кожные и лёгочные поражения");
                add("fluid.hbm_m.toxin.mustard.line2", "Возможны химические ожоги и отравление");
                add("fluid.hbm_m.toxin.estradiol.line1", "Опасные мелкодисперсные частицы");
                add("fluid.hbm_m.toxin.estradiol.line2", "Системное воздействие при контакте");
                add("fluid.hbm_m.toxin.redmud.line1", "Щёлочные и тяжёлые металлы");
                add("fluid.hbm_m.toxin.redmud.line2", "Кожные ожоги и системная интоксикация");


                add("tooltip.hbm_m.depthstone.line1", "Может быть уничтожен только взрывом!");
                add("tooltip.hbm_m.depthstone.line4", "Используйте Шахтёрский заряд для безопасной добычи");
                add(ModItems.MOTOR_BISMUTH.get(), "Висмутовый мотор");
                add(ModItems.MOTOR_DESH.get(), "Деш мотор");
                add(ModItems.MOTOR.get(), "Мотор");
                add(ModItems.BLADE_TEST.get(), "Деш лезвия");
                add(ModItems.BLADE_STEEL.get(), "Стальные лезвия");
                add(ModItems.BLADE_TITANIUM.get(), "Титановые лезвия");
                add(ModItems.BLADE_ALLOY.get(), "Лезвия из продвинутого сплава");
                add(ModItems.BORAX.get(), "Бура");
                add(ModItems.LIMESTONE.get(), "Кусок известняка");
                add(ModItems.MALACHITE_CHUNK.get(), "Кусок малахита");
                add(ModItems.BALL_TNT.get(), "Взрывчатка");
                add(ModItems.BOLT_STEEL.get(), "Болт");
                add(ModItems.CANNED_ASBESTOS.get(), "Консервированный асбест");
                add(ModItems.CANNED_ASS.get(), "Консервированная задница");
                add(ModItems.CANNED_BARK.get(), "Консервированная кора");
                add(ModItems.CANNED_BEEF.get(), "Консервированная говядина");
                add(ModItems.CANNED_BHOLE.get(), "Консервированная чёрная дыра");
                add("item.hbm_m.canned_bhole.desc", "Сделано из настоящих сингулярностей. Нет, правда.");
                add(ModItems.CANNED_CHEESE.get(), "Консервированный сыр");
                add(ModItems.CANNED_CHINESE.get(), "Консервированное китайское блюдо");
                add(ModItems.CANNED_DIESEL.get(), "Консервированный дизель");
                add(ModItems.CANNED_FIST.get(), "Консервированный кулак");
                add(ModItems.CANNED_FRIED.get(), "Жареная консерва");
                add(ModItems.CANNED_HOTDOGS.get(), "Консервированные хот-доги");
                add(ModItems.CANNED_JIZZ.get(), "Консервированное жеребцовое молочко");
                add(ModItems.CANNED_KEROSENE.get(), "Консервированный керосин");
                add(ModItems.CANNED_LEFTOVERS.get(), "Консервированные остатки");
                add(ModItems.CANNED_MILK.get(), "Консервированное молоко");
                add(ModItems.CANNED_MYSTERY.get(), "Консервированная загадка");
                add(ModItems.CANNED_NAPALM.get(), "Консервированный напалм");
                add(ModItems.CANNED_OIL.get(), "Консервированная нефть");
                add(ModItems.CANNED_PASHTET.get(), "Консервированный паштет");
                add(ModItems.CANNED_PIZZA.get(), "Консервированная пицца");
                add(ModItems.CANNED_RECURSION.get(), "Консервированная рекурсия");
                add(ModItems.CANNED_SPAM.get(), "Консервированный спам");
                add(ModItems.CANNED_STEW.get(), "Консервированное рагу");
                add(ModItems.CANNED_TOMATO.get(), "Консервированный томат");
                add(ModItems.CANNED_TUNA.get(), "Консервированный тунец");
                add(ModItems.CANNED_TUBE.get(), "Консервированная трубка");
                add(ModItems.CANNED_YOGURT.get(), "Консервированный йогурт");
                add(ModItems.CAN_BEPIS.get(), "Напиток Бепис");
                add(ModItems.CAN_BREEN.get(), "Напиток Breen");
                add(ModItems.CAN_CREATURE.get(), "Напиток Creature");
                add(ModItems.CAN_EMPTY.get(), "Пустая банка");
                add(ModItems.CAN_KEY.get(), "Консервный нож");
                add(ModItems.CAN_LUNA.get(), "Напиток Luna");
                add(ModItems.CAN_MRSUGAR.get(), "Напиток Mrsugar");
                add(ModItems.CAN_MUG.get(), "Напиток Mug");
                add(ModItems.CAN_OVERCHARGE.get(), "Напиток Overcharge");
                add(ModItems.CAN_REDBOMB.get(), "Напиток RedBomb");
                add(ModItems.CAN_SMART.get(), "Напиток Smart");


                add(ModItems.QUANTUM_CHIP.get(), "Квантовый чип");
                add(ModItems.QUANTUM_CIRCUIT.get(), "Квантовая микросхема");
                add(ModItems.QUANTUM_COMPUTER.get(), "Квантовый компьютер");
                add(ModItems.SILICON_CIRCUIT.get(), "Опечатанная кремниевая пластина");
                add(ModItems.BISMOID_CHIP.get(), "Передовой микрочип");
                add(ModItems.BISMOID_CIRCUIT.get(), "Передовая микросхема");
                add(ModItems.CONTROLLER_CHASSIS.get(), "Корпус контроллера");
                add(ModItems.CONTROLLER.get(), "Контроллер");
                add(ModItems.CONTROLLER_ADVANCED.get(), "Продвинутый контроллер");
                add(ModItems.CAPACITOR_BOARD.get(), "Конденсаторная плата");
                add(ModItems.CAPACITOR_TANTALUM.get(), "Танталовый конденсатор");
                add(ModItems.ANALOG_CIRCUIT.get(), "Аналоговая плата");
                add(ModItems.INTEGRATED_CIRCUIT.get(), "Интегральная схема");
                add(ModItems.ADVANCED_CIRCUIT.get(), "Военная микросхема");
                add(ModItems.MICROCHIP.get(), "Микрочип");
                add(ModItems.ATOMIC_CLOCK.get(), "Атомные часы");
                add(ModItems.VACUUM_TUBE.get(), "Вакуумная трубка");
                add(ModItems.CAPACITOR.get(), "Конденсатор");
                add(ModItems.PCB.get(), "Печатная плата");
                add(ModItems.INSULATOR.get(), "Изолятор");
                add(ModItems.NUGGET_SILICON.get(), "Самородок кремния");
                add(ModItems.NUGGET_TANTALIUM.get(), "Самородок тантала");
                add(ModItems.BILLET_SILICON.get(), "Заготовка кремния");

                add(ModItems.BATTLE_GEARS.get(), "Боевые детали");
                add(ModItems.BATTLE_CASING.get(), "Боевой корпус");
                add(ModItems.BATTLE_COUNTER.get(), "Боевой блок управления");
                add(ModItems.BATTLE_SENSOR.get(), "Боевой сенсор");
                add(ModItems.BATTLE_MODULE.get(), "Боевой модуль");
                add(ModItems.METAL_ROD.get(), "Металлический стержень");
                add(ModItems.STRAWBERRY.get(), "Клубника");
                add(ModItems.PLATE_GOLD.get(), "Золотая пластина");
                add(ModItems.PLATE_GUNMETAL.get(), "Пластина пушечной бронзы");
                add(ModItems.PLATE_TITANIUM.get(), "Титановая пластина");
                add(ModItems.PLATE_GUNSTEEL.get(), "Пластина оружейной стали");
                add(ModItems.PLATE_IRON.get(), "Железная пластина");
                add(ModItems.PLATE_KEVLAR.get(), "Кевларовая пластина");
                add(ModItems.PLATE_LEAD.get(), "Свинцовая пластина");
                add(ModItems.PLATE_MIXED.get(), "Композитная пластина");
                add(ModItems.PLATE_PAA.get(), "Пластина сплава РаА");
                add(ModItems.PLATE_SATURNITE.get(), "Сатурнитовая пластина");
                add(ModItems.PLATE_SCHRABIDIUM.get(), "Шрабидиевая пластина");
                add(ModItems.PLATE_STEEL.get(), "Стальная пластина");
                add(ModItems.PLATE_ADVANCED_ALLOY.get(), "Пластина из продвинутого сплава");
                add(ModItems.PLATE_ALUMINUM.get(), "Алюминиевая пластина");
                add(ModItems.PLATE_COPPER.get(), "Медная пластина");
                add(ModItems.PLATE_BISMUTH.get(), "Композитная висмутовая бронепластина");
                add(ModItems.PLATE_ARMOR_AJR.get(), "Броневая пластина AJR");
                add(ModItems.PLATE_ARMOR_DNT.get(), "Броневая пластина DNT");
                add(ModItems.PLATE_ARMOR_DNT_RUSTED.get(), "Ржавая броневая пластина DNT");
                add(ModItems.PLATE_ARMOR_FAU.get(), "Броневая пластина FAU");
                add(ModItems.PLATE_ARMOR_HEV.get(), "Броневая пластина HEV");
                add(ModItems.PLATE_ARMOR_LUNAR.get(), "Лунная броневая пластина");
                add(ModItems.PLATE_ARMOR_TITANIUM.get(), "Титановая броневая пластина");
                add(ModItems.PLATE_CAST.get(), "Литая пластина");
                add(ModItems.PLATE_CAST_ALT.get(), "Альтернативная литая пластина");
                add(ModItems.PLATE_CAST_BISMUTH.get(), "Висмутовая литая пластина");
                add(ModItems.PLATE_CAST_DARK.get(), "Тёмная литая пластина");
                add(ModItems.PLATE_COMBINE_STEEL.get(), "Пластина из комбинированной стали");
                add(ModItems.PLATE_DURA_STEEL.get(), "Пластина из прочной стали");
                add(ModItems.PLATE_DALEKANIUM.get(), "Далеканиевая пластина");
                add(ModItems.PLATE_DESH.get(), "Дешевая пластина");
                add(ModItems.PLATE_DINEUTRONIUM.get(), "Динейтрониевая пластина");
                add(ModItems.PLATE_EUPHEMIUM.get(), "Эуфемиевая пластина");
                add(ModItems.PLATE_FUEL_MOX.get(), "Топливная пластина MOX");
                add(ModItems.PLATE_FUEL_PU238BE.get(), "Топливная пластина Pu-238/Be");
                add(ModItems.PLATE_FUEL_PU239.get(), "Топливная пластина Pu-239");
                add(ModItems.PLATE_FUEL_RA226BE.get(), "Топливная пластина Ra-226/Be");
                add(ModItems.PLATE_FUEL_SA326.get(), "Топливная пластина SA-326");
                add(ModItems.PLATE_FUEL_U233.get(), "Топливная пластина U-233");
                add(ModItems.PLATE_FUEL_U235.get(), "Топливная пластина U-235");


                add("item.hbm_m.firebrick", "Шамотный кирпич");
                add("item.hbm_m.uranium_raw", "Рудный уран");
                add("item.hbm_m.tungsten_raw", "Рудный вольфрам");
                add("item.hbm_m.titanium_raw", "Рудный титан");
                add("item.hbm_m.thorium_raw", "Рудный торий");
                add("item.hbm_m.lead_raw", "Рудный свинец");
                add("item.hbm_m.cobalt_raw", "Рудный кобальт");
                add("item.hbm_m.beryllium_raw", "Рудный бериллий");
                add("item.hbm_m.aluminum_raw", "Рудный алюминий");
                add("item.hbm_m.cinnabar", "Киноварь");
                add("item.hbm_m.sulfur", "Сера");
                add("item.hbm_m.rareground_ore_chunk", "Кусок редкоземельной руды");
                add("item.hbm_m.lignite", "Бурый уголь");
                add("item.hbm_m.fluorite", "Флюорит");
                add("item.hbm_m.fireclay_ball", "Комок огнеупорной глины");
            
                // КРИСТАЛЛЫ
                add("item.hbm_m.crystal_aluminium", "Алюминиевый кристалл");
                add("item.hbm_m.crystal_beryllium", "Бериллиевый кристалл");
                add("item.hbm_m.crystal_charred", "Обожжённый кристалл");
                add("item.hbm_m.crystal_cinnebar", "Киноварный кристалл");
                add("item.hbm_m.crystal_coal", "Углеродный кристалл");
                add("item.hbm_m.crystal_cobalt", "Кобальтовый кристалл");
                add("item.hbm_m.crystal_copper", "Медный кристалл");
                add("item.hbm_m.crystal_diamond", "Алмазный кристалл");
                add("item.hbm_m.crystal_fluorite", "Кристалл флюорита");
                add("item.hbm_m.crystal_gold", "Кристалл золота");
                add("item.hbm_m.crystal_hardened", "Упрочнённый кристалл");
                add("item.hbm_m.crystal_horn", "Кристаллический рог");
                add("item.hbm_m.crystal_iron", "Кристалл железа");
                add("item.hbm_m.crystal_lapis", "Кристалл лазурита");
                add("item.hbm_m.crystal_lead", "Кристалл свинца");
                add("item.hbm_m.crystal_lithium", "Кристалл лития");
                add("item.hbm_m.crystal_niter", "Кристалл селитры");
                add("item.hbm_m.crystal_osmiridium", "Кристалл осмиридия");
                add("item.hbm_m.crystal_phosphorus", "Кристалл фосфора");
                add("item.hbm_m.crystal_plutonium", "Кристалл плутония");
                add("item.hbm_m.crystal_pulsar", "Импульсный кристалл");
                add("item.hbm_m.crystal_rare", "Кристалл редкоземельного металла");
                add("item.hbm_m.crystal_redstone", "Редстоуновый кристалл");
                add("item.hbm_m.crystal_schrabidium", "Шрабидиевый кристалл");
                add("item.hbm_m.crystal_schraranium", "Кристалл шрарания");
                add("item.hbm_m.crystal_starmetal", "Кристалл звёздного металла");
                add("item.hbm_m.crystal_sulfur", "Кристалл серы");
                add("item.hbm_m.crystal_thorium", "Кристалл тория");
                add("item.hbm_m.crystal_titanium", "Кристалл титана");
                add("item.hbm_m.crystal_trixite", "Кристалл триксита");
                add("item.hbm_m.crystal_tungsten", "Кристалл вольфрама");
                add("item.hbm_m.crystal_uranium", "Кристалл урана");
                add("item.hbm_m.crystal_virus", "Кристалл вируса");
                add("item.hbm_m.crystal_xen", "Ксеноновый кристалл");

                add("item.hbm_m.blueprint_folder", "Папка чертежей");
                add("item.hbm_m.blueprint_folder.named", "Папка шаблонов машин");
                add("item.hbm_m.blueprint_folder.empty", "Пустая папка");
                add("item.hbm_m.blueprint_folder.obsolete", "Устаревший шаблон (группа удалена)");
                add("item.hbm_m.blueprint_folder.desc", "Вставьте в Сборочную машину для разблокировки рецептов");
                add("item.hbm_m.blueprint_folder.recipes", "Содержит рецепты:");
                add("gui.hbm_m.recipe_from_group", "Из группы:");
                
                add("sounds.hbm_m.radaway_use", "Использование антирадина");
                
                
                add("armorMod.applicableTo", "Применяется к:");
                add("armorMod.all", "Всему");
                add("armorMod.helmets", "Шлему");
                add("armorMod.chestplates", "Нагруднику");
                add("armorMod.leggings", "Поножам");
                add("armorMod.boots", "Ботинкам");
                add("armorMod.insertHere", "Вставьте броню, чтобы её модифицировать...");
                add("armorMod.type.helmet", "Шлем");
                add("armorMod.type.chestplate", "Нагрудник");
                add("armorMod.type.leggings", "Поножи");
                add("armorMod.type.boots", "Ботинки");
                add("armorMod.type.servo", "Сервоприводы");
                add("armorMod.type.cladding", "Обшивка");
                add("armorMod.type.insert", "Пластина");
                add("armorMod.type.special", "Особое");
                add("armorMod.type.battery", "Аккумулятор");

                add("gui.hbm_m.blast_furnace.accepts", "Принимает предметы со стороны: %s");
                add("direction.hbm_m.down", "Вниз");
                add("direction.hbm_m.up", "Вверх");
                add("direction.hbm_m.north", "Север");
                add("direction.hbm_m.south", "Юг");
                add("direction.hbm_m.west", "Запад");
                add("direction.hbm_m.east", "Восток");
                add("gui.hbm_m.anvil.inputs", "Входы:");
                add("gui.hbm_m.anvil.outputs", "Выходы:");
                add("gui.hbm_m.anvil.search", "Поиск");
                add("gui.hbm_m.anvil.search_hint", "Поиск...");
                add("gui.hbm_m.anvil.tier", "Требуемый уровень: %s");
                add("tier.hbm_m.anvil.iron", "Железо");
                add("tier.hbm_m.anvil.steel", "Сталь");
                add("tier.hbm_m.anvil.oil", "Нефтяной");
                add("tier.hbm_m.anvil.nuclear", "Ядерный");
                add("tier.hbm_m.anvil.rbmk", "РБМК");
                add("tier.hbm_m.anvil.fusion", "Термоядерный");
                add("tier.hbm_m.anvil.particle", "Частичный ускоритель");
                add("tier.hbm_m.anvil.gerald", "Джеральд");
                add("tier.hbm_m.anvil.murky", "Мрачный");

                // БЛОКИ
                add(ModBlocks.RESOURCE_ASBESTOS.get(), "Асбестовый кластер");
                add(ModBlocks.RESOURCE_BAUXITE.get(), "Боксит");
                add(ModBlocks.RESOURCE_HEMATITE.get(), "Гематит");
                add(ModBlocks.RESOURCE_LIMESTONE.get(), "Пласт известняка");
                add(ModBlocks.STONE_RESOURCE_LIMESTONE.get(), "Пласт известняка");
                add(ModBlocks.RESOURCE_MALACHITE.get(), "Малахит");
                add(ModBlocks.RESOURCE_SULFUR.get(), "Серный кластер");
                add("block.hbm_m.anvil_block", "Индустриальная наковальня");
                add("block.hbm_m.anvil_iron", "Железная наковальня");
                add("block.hbm_m.anvil_lead", "Свинцовая наковальня");
                add("block.hbm_m.anvil_steel", "Стальная наковальня");
                add("block.hbm_m.steam_condenser", "Паровой конденсатор");
                add("block.hbm_m.anvil_desh", "Наковальня из деша");
                add("block.hbm_m.block_steel", "Стальной блок");
                add("block.hbm_m.anvil_ferrouranium", "Наковальня из ферроурания");
                add("block.hbm_m.anvil_saturnite", "Сатурнитовая наковальня");
                add("block.hbm_m.anvil_bismuth_bronze", "Наковальня из висмутовой бронзы");
                add("block.hbm_m.anvil_arsenic_bronze", "Наковальня из мышьяковой бронзы");
                add("block.hbm_m.anvil_schrabidate", "Шрабидатовая наковальня");
                add("block.hbm_m.anvil_dnt", "Наковальня DNT");
                add("block.hbm_m.anvil_osmiridium", "Осмиридиевая наковальня");
                add("block.hbm_m.anvil_murky", "Мрачная наковальня");
                add("block.hbm_m.door_office", "Офисная дверь");
                add("block.hbm_m.door_bunker", "Бункерная дверь");
                add("block.hbm_m.metal_door", "Металлическая дверь");
                add("block.hbm_m.demon_lamp", "Милая лампа (WIP)");
                add("block.hbm_m.explosive_charge", "Заряд взрывчатки");
                add("block.hbm_m.det_miner", "Шахтёрский заряд");
                add("block.hbm_m.concrete_vent", "Вентиляция в бетоне");
                add("block.hbm_m.concrete_fan", "Вентилятор в бетоне");
                add("block.hbm_m.concrete_marked", "Помеченный бетон");
                add("block.hbm_m.concrete_cracked", "Потрескавшийся бетон");
                add("block.hbm_m.concrete_mossy", "Замшелый бетон");
                add("block.hbm_m.concrete", "Бетон");
                add("block.hbm_m.reinforced_glass", "Усиленное стекло");
                add("block.hbm_m.machine_siren", "Сирена");
                add("block.hbm_m.broadcaster", "Передатчик");
                add("block.hbm_m.crate", "Ящик");
                add("block.hbm_m.crate_lead", "Свинцовый ящик");
                add("block.hbm_m.crate_metal", "Металлический ящик");
                add("block.hbm_m.crate_weapon", "Ящик с оружием");
                add("block.hbm_m.plutonium_fuel_block", "Блок плутониевого топлива");
                add("block.hbm_m.polonium210_block", "Блок полония-210");
                add("block.hbm_m.armor_table", "Стол модификации брони");
                add("block.hbm_m.machine_assembler", "Сборочная машина (Старая)");
                add("block.hbm_m.advanced_assembly_machine", "Сборочная машина");
                add("block.hbm_m.block_uranium", "Урановый блок");
                add(ModBlocks.FLUID_TANK.get(), "Цистерна");
                add(ModBlocks.BAT9000.get(), "Большой цилиндрический резервуар ZE-9000");
                add(ModBlocks.MACHINE_BATTERY_SOCKET.get(), "Аккумуляторный разъём");
                add(ModBlocks.FLUID_DUCT.get(), "Жидкостная труба (NEO)");
                add(ModBlocks.FLUID_DUCT_COLORED.get(), "Жидкостная труба (цветная)");
                add(ModBlocks.FLUID_DUCT_SILVER.get(), "Жидкостная труба (серебристая)");
                add("item.hbm_m.fluid_duct", "Жидкостная труба: %s");
                add("item.hbm_m.fluid_duct.empty", "Пустая жидкостная труба");
                add("item.hbm_m.fluid_duct_colored", "Цветная жидкостная труба: %s");
                add("item.hbm_m.fluid_duct_colored.empty", "Пустая цветная жидкостная труба");
                add("item.hbm_m.fluid_duct_silver", "Серебристая жидкостная труба: %s");
                add("item.hbm_m.fluid_duct_silver.empty", "Пустая серебристая жидкостная труба");
                add(ModBlocks.FLUID_VALVE.get(), "Жидкостный клапан");
                add(ModBlocks.FLUID_PUMP.get(), "Жидкостный насос");
                add(ModBlocks.FLUID_EXHAUST.get(), "Выхлопная труба");
                add("gui.hbm_m.fluid_duct.overlay.fluid_empty", "Жидкость не задана");
                add(ModBlocks.INDUSTRIAL_BOILER.get(), "Промышленный котел");
                add(ModBlocks.SOLAR_BOILER.get(), "Солнечный котел");
                    add(ModBlocks.SOLAR_MIRRORS.get(), "Солнечные зеркала");
                    add(ModBlocks.WATZ_POWERPLANT.get(), "Реактор WATZ");
                    add(ModBlocks.HYDROTREATER.get(), "Гидроочиститель");
                    add(ModBlocks.CATALYTIC_REFORMER.get(), "Каталитический риформер");
                    add(ModBlocks.DEUTERIUM_TOWER.get(), "Башня дейтерия (WIP)");
                    add(ModBlocks.CHEMICAL_FACTORY.get(), "Химический завод");
                    add(ModBlocks.STEAM_TURBINE.get(), "Паровая турбина");
                    add(ModBlocks.LIQUEFACTOR.get(), "Сжижитель (WIP)");
                    add(ModBlocks.CORE_EMITTER.get(), "Эмиттер ядра (WIP)");
                    add(ModBlocks.CORE_INJECTOR.get(), "Инжектор ядра (WIP)");
                    add(ModBlocks.CORE_RECEIVER.get(), "Приемник ядра (WIP)");
                    add(ModBlocks.VACUUM_DISTILL.get(), "Вакуумная дистилляция");
                    add(ModBlocks.TURBOFAN.get(), "Турбовентилятор (WIP)");

                    // --- WIP Machines (3D OBJ models) ---
                    add(ModBlocks.AMMO_PRESS.get(), "Пресс для патронов (WIP)");
                    add(ModBlocks.ANNIHILATOR.get(), "Аннигилятор (WIP)");
                    add(ModBlocks.ARC_FURNACE.get(), "Дуговая печь");
                    add(ModBlocks.ASSEMBLY_FACTORY.get(), "Сборочный завод (WIP)");
                    add(ModBlocks.AUTOSAW.get(), "Автопила (WIP)");
                    add(ModBlocks.BEAMLINE.get(), "Канал пучка");
                    add(ModBlocks.BOILER.get(), "Котёл (WIP)");
                    add(ModBlocks.BOILER_FUSION.get(), "Термоядерный котёл");
                    add(ModBlocks.BREEDER_FUSION.get(), "Термоядерный бридер");
                    add(ModBlocks.CHIMNEY_BRICK.get(), "Кирпичная труба (WIP)");
                    add(ModBlocks.CHIMNEY_INDUSTRIAL.get(), "Промышленная труба");
                    add(ModBlocks.COKER.get(), "Коксователь");
                    add(ModBlocks.COLLECTOR.get(), "Коллектор плазмы");
                    add(ModBlocks.COMBINATION_OVEN.get(), "Комбинированная печь");
                    add("container.hbm_m.combination_oven", "Комбинированная печь");
                    add("container.hbm_m.arc_furnace", "Дуговая печь");
                    add(ModBlocks.COMBUSTION_ENGINE.get(), "Двигатель внутреннего сгорания (WIP)");
                    add(ModBlocks.COMPRESSOR.get(), "Компрессор");
                    add(ModBlocks.CONDENSER_POWERED.get(), "Электрический конденсатор");
                    add(ModBlocks.CONVEYOR_PRESS.get(), "Конвейерный пресс (WIP)");
                    add(ModBlocks.COUPLER.get(), "Соединитель плазмы");
                    add(ModBlocks.DETECTOR.get(), "Детектор частиц");
                    add(ModBlocks.DIESELGEN.get(), "Дизельный генератор (WIP)");
                    add(ModBlocks.DIPOLE.get(), "Дипольный магнит");
                    add(ModBlocks.DRONE.get(), "Дрон (WIP)");
                    add(ModBlocks.ELECTRIC_HEATER.get(), "Электронагреватель");
                    add(ModBlocks.ELECTROLYSER.get(), "Электролизер (WIP)");
                    add(ModBlocks.EPRESS.get(), "Экструзионный пресс (WIP)");
                    add(ModBlocks.EXPOSURE_CHAMBER.get(), "Камера облучения");
                    add(ModBlocks.FENSU.get(), "Промышленный вентилятор (WIP)");
                    add(ModBlocks.FENSU2.get(), "Промышленный вентилятор Мк2 (WIP)");
                    add(ModBlocks.FIREBOX.get(), "Топка");
                    add(ModBlocks.FRACTION_SPACER.get(), "Фракционный разделитель (WIP)");
                    add(ModBlocks.FURNACE_IRON.get(), "Железная печь (WIP)");
                    add(ModBlocks.FURNACE_STEEL.get(), "Стальная печь (WIP)");
                    add(ModBlocks.HEATEX.get(), "Теплообменник");
                    add(ModBlocks.HEPHAESTUS.get(), "Гефест (WIP)");
                    add(ModBlocks.ICF.get(), "Инерциальный термоядерный реактор");
                    add(ModBlocks.INTAKE.get(), "Воздухозаборник");
                    add(ModBlocks.KLYSTRON.get(), "Клистрон");
                    add(ModBlocks.MHDT.get(), "МГД-турбина");
                    add(ModBlocks.MICROWAVE.get(), "Микроволновое реле (WIP)");
                    add(ModBlocks.MINING_LASER.get(), "Горнодобывающий лазер (WIP)");
                    add(ModBlocks.OILBURNER.get(), "Нефтяная горелка (WIP)");
                    add(ModBlocks.OILBURNER_HP.get(), "Нефтяная горелка ВД (WIP)");
                    add(ModBlocks.ORBUS.get(), "Орбус (WIP)");
                    add(ModBlocks.ORE_SLOPPER.get(), "Рудный шлаппер");
                    add("container.hbm_m.ore_slopper", "Рудный шлаппер");
                    add(ModBlocks.PLASMA_FORGE.get(), "Плазменная кузня");
                    add(ModBlocks.PYROOVEN.get(), "Пиролизная печь");
                    add(ModBlocks.QUADRUPOLE.get(), "Квадрупольный магнит");
                    add(ModBlocks.RADGEN.get(), "Радиоизотопный генератор (WIP)");
                    add(ModBlocks.RADIOLYSIS.get(), "Камера радиолиза (WIP)");
                    add(ModBlocks.REACTOR_SMALL.get(), "Исследовательский реактор");
                    add(ModBlocks.RFC.get(), "Резонатор ускорителя");
                    add(ModBlocks.ROTARY_FURNACE.get(), "Вращающаяся печь");
                    add(ModBlocks.SAWMILL.get(), "Лесопилка (WIP)");
                    add(ModBlocks.SOURCE.get(), "Источник частиц");
                    add(ModBlocks.STIRLING.get(), "Двигатель Стирлинга (WIP)");
                    add(ModBlocks.STIRLING_CREATIVE.get(), "Креативный двигатель Стирлинга (WIP)");
                    add(ModBlocks.STIRLING_STEEL.get(), "Стальной двигатель Стирлинга (WIP)");
                    add(ModBlocks.STRAND_CASTER.get(), "Машина непрерывного литья (WIP)");
                    add(ModBlocks.TORUS.get(), "Корпус термоядерного реактора");
                    add(ModBlocks.TURBINEGAS.get(), "Газовая турбина (WIP)");
                    add(ModBlocks.WATZ_PUMP.get(), "Насос WATZ");
                    add(ModBlocks.CHUNGUS.get(), "Чангус (WIP)");

                add("block.hbm_m.machine_battery", "Энергохранилище");
                add("block.hbm_m.ore_oil", "Нефтеносная руда");
                add("block.hbm_m.geysir_dirt", "Гейзерный грунт");
                add("block.hbm_m.geysir_stone", "Гейзерный камень");
                add("block.hbm_m.nuclear_fallout", "Радиоактивный осадок");
                add("block.hbm_m.block_fallout", "Блок радиоактивных осадков");
                add("block.hbm_m.dead_dirt", "Мёртвая земля");
                add("block.hbm_m.block_u233", "Блок урана-233");
                add("block.hbm_m.block_u235", "Блок урана-235");
                add("block.hbm_m.block_u238", "Блок урана-238");
                add("block.hbm_m.block_plutonium", "Плутониевый блок");
                add("block.hbm_m.block_pu238", "Блок плутония-238");
                add("block.hbm_m.block_pu239", "Блок плутония-239");
                add("block.hbm_m.block_pu240", "Блок плутония-240");
                add("block.hbm_m.block_pu241", "Блок плутония-241");
                add("block.hbm_m.block_actinium", "Актиниевый блок");
                add("block.hbm_m.block_advanced_alloy", "Блок продвинутого сплава");
                add("block.hbm_m.block_aluminum", "Алюминиевый блок");
                add("block.hbm_m.block_schrabidium", "Шрабидиевый блок");
                add("block.hbm_m.block_saturnite", "Сатурнитовый блок");
                add("block.hbm_m.block_lead", "Свинцовый блок");
                add("block.hbm_m.block_red_copper", "Блок красной меди");
                add("block.hbm_m.block_titanium", "Титановый блок");
                add("block.hbm_m.block_cobalt", "Кобальтовый блок");
                add("block.hbm_m.block_tungsten", "Вольфрамовый блок");
                add("block.hbm_m.block_starmetal", "Блок звёздного металла");
                add("block.hbm_m.block_beryllium", "Бериллиевый блок");
                add("block.hbm_m.block_bismuth", "Висмутовый блок");
                add("block.hbm_m.block_desh", "Блок деша");
                add("block.hbm_m.block_combine_steel", "Блок комбинированной стали");
                // Надо чекнуть верность перевода dura steel, ибо у нас предметы dura steel почему-то переведены как высокоскоростные
                add("block.hbm_m.block_dura_steel", "Блок высокопрочной стали");
                add("block.hbm_m.block_euphemium", "Эвфемиевый блок");
                add("block.hbm_m.block_dineutronium", "Динейтрониевый блок");
                add("block.hbm_m.block_australium", "Австралиевый блок");
                add("block.hbm_m.block_lanthanium", "Лантановый блок");
                add("block.hbm_m.block_niobium", "Ниобиевый блок");
                add("block.hbm_m.block_cadmium", "Кадмиевый блок");
                add("block.hbm_m.block_zirconium", "Циркониевый блок");
                add("block.hbm_m.block_neptunium", "Нептуниевый блок");
                add("block.hbm_m.block_boron", "Борный блок");
                add("block.hbm_m.block_ra226", "Блок радия-226");
                add("block.hbm_m.block_thorium", "Ториевый блок");
                add("block.hbm_m.block_mox_fuel", "Блок MOX-топлива");
                add("block.hbm_m.block_schrabidium_fuel", "Блок шрабидиевого топлива");
                add("block.hbm_m.block_schraranium", "Шрараниевый блок");
                add("block.hbm_m.block_schrabidate", "Шрабидатовый блок");
                add("block.hbm_m.block_solinium", "Солиниевый блок");
                add("block.hbm_m.block_schrabidium_cluster", "Шрабидиевый кластер");
                add("block.hbm_m.schrabidium_ore", "Шрабидиевая руда");
                add("block.hbm_m.schrabidium_ore_nether", "Адская шрабидиевая руда");
                add("block.hbm_m.schrabidium_ore_gneiss", "Гнейсовая шрабидиевая руда");
                add("block.hbm_m.block_uranium_fuel", "Блок уранового топлива");
                add("block.hbm_m.block_thorium_fuel", "Блок ториевого топлива");
                add("block.hbm_m.block_plutonium_fuel", "Блок плутониевого топлива");
                add("block.hbm_m.block_ferrouranium", "Ферроурановый блок");
                // перевод tc alloy block неточный
                add("block.hbm_m.block_tcalloy", "Блок TCalloy");
                // перевод cd alloy block также неточный
                add("block.hbm_m.block_cdalloy", "Блок CDalloy");
                add("block.hbm_m.deco_steel", "Стальной декоративный блок");
                add(ModBlocks.DECO_RUSTY_STEEL.get(), "Ржавый стальной декоративный блок");
                add("block.hbm_m.depth_stone_slab", "Плита из глубинного камня");
                add("block.hbm_m.depth_stone_nether_slab", "Плита из адского глубинного камня");
                add("block.hbm_m.depth_stone_stairs", "Ступеньки из глубинных кирпичей");
                add("block.hbm_m.barrel_plastic", "Пластиковая бочка");
                add("block.hbm_m.barrel_red", "Красная бочка");
                add("block.hbm_m.airbomb", "Авиабомба");
                add("block.hbm_m.balebomb_test", "Жар-бомба");
                add("item.hbm_m.airbomb_a", "Авиабомба [снаряд]");
                add("item.hbm_m.airnukebomb_a", "Ядерная бомба [снаряд]");


                add("block.hbm_m.wire_coated", "Провод из красной меди");
                add("block.hbm_m.wood_burner", "Дровяной генератор");
                add("block.hbm_m.shredder", "Измельчитель");
                add("block.hbm_m.blast_furnace", "Доменная печь");
                add("block.hbm_m.blast_furnace_extension", "Расширение доменной печи");
                add("block.hbm_m.heating_oven", "Нагревательная печь");
                add("block.hbm_m.press", "Пресс");
                add("block.hbm_m.geiger_counter_block", "Стационарный счетчик Гейгера");
                add("block.hbm_m.decon", "Обеззараживатель игрока");
                add("block.hbm_m.rad_absorber.base", "Поглотитель радиации");
                add("block.hbm_m.rad_absorber.red", "Усовершенствованный поглотитель радиации");
                add("block.hbm_m.rad_absorber.green", "Элитный поглотитель радиации");
                add("block.hbm_m.rad_absorber.pink", "Продвинутый поглотитель радиации");
                add("item.hbm_m.powder_desh_mix", "Смесь деш");
                add("item.hbm_m.powder_nitan_mix", "Нитановая смесь");
                add("block.hbm_m.freaky_alien_block", "Блок ебанутого инопланетянина");
                add("block.hbm_m.reinforced_stone", "Уплотнённый камень");
                add("block.hbm_m.reinforced_stone_slab", "Плита из уплотнённого камня");
                add("block.hbm_m.reinforced_stone_stairs", "Ступеньки из уплотнённого камня");
                add("block.hbm_m.concrete_hazard", "Бетон ''Выбор строителя'' - Полоса опасности");
                add("block.hbm_m.concrete_hazard_slab", "Бетонная плита ''Выбор строителя'' - Полоса опасности");
                add("block.hbm_m.concrete_hazard_stairs", "Бетонные ступеньки ''Выбор строителя'' - Полоса опасности");
                add("block.hbm_m.concrete_stairs", "Бетонные ступеньки");
                add("block.hbm_m.concrete_slab", "Бетонная плита");
                add("block.hbm_m.concrete_cracked_slab", "Плита из треснутого бетона");
                add("block.hbm_m.concrete_cracked_stairs", "Ступени из треснутого бетона");
                add("block.hbm_m.concrete_mossy_slab", "Плита из замшелого бетона");
                add("block.hbm_m.concrete_mossy_stairs", "Ступени из замшелого бетона");
                add("block.hbm_m.switch", "Рубильник");
                add("block.hbm_m.strawberry_bush", "Куст клубники");
                add("block.hbm_m.strawberry", "Клубника");
                add("block.hbm_m.brick_concrete", "Бетонные кирпичи");
                add("block.hbm_m.brick_concrete_slab", "Плита из бетонных кирпичей");
                add("block.hbm_m.brick_concrete_stairs", "Ступени из бетонных кирпичей");
                add("block.hbm_m.brick_concrete_broken", "Сломанные бетонные кирпичи");
                add("block.hbm_m.brick_concrete_broken_slab", "Плита из сломанных бетонных кирпичей");
                add("block.hbm_m.brick_concrete_broken_stairs", "Ступени из сломанных бетонных кирпичей");
                add("block.hbm_m.brick_concrete_cracked", "Треснутые Бетонные кирпичи");
                add("block.hbm_m.brick_concrete_cracked_slab", "Плита из треснутых бетонных кирпичей");
                add("block.hbm_m.brick_concrete_cracked_stairs", "Ступени из треснутых бетонных кирпичей");
                add("block.hbm_m.brick_concrete_mossy", "Замшелые бетонные кирпичи");
                add("block.hbm_m.brick_concrete_mossy_slab", "Плита из замшелых бетонных кирпичей");
                add("block.hbm_m.brick_concrete_mossy_stairs", "Ступени из замшелых бетонных кирпичей");
                add("block.hbm_m.brick_concrete_marked", "Помеченные бетонные кирпичи");

                // ЖИДКОСТИ

                add("fluid.hbm_m.water", "Вода");
                add("fluid.hbm_m.air", "Воздух");
                add("fluid.hbm_m.crude_oil", "Сырая нефть");
                add("fluid.hbm_m.petroleum", "Нефть");
                add("fluid.hbm_m.diesel", "Дизель");
                add("fluid.hbm_m.diesel_crack", "Крекированный дизель");
                add("fluid.hbm_m.diesel_crack_reform", "Очищенный крекированный дизель");
                add("fluid.hbm_m.diesel_reform", "Риформинг-дизель");
                add("fluid.hbm_m.gasoline", "Бензин");
                add("fluid.hbm_m.gasoline_leaded", "Этилированный бензин");
                add("fluid.hbm_m.kerosene", "Керосин");
                add("fluid.hbm_m.kerosene_reform", "Риформинг-керосин");
                add("fluid.hbm_m.heavyoil", "Тяжёлая нефть");
                add("fluid.hbm_m.heavyoil_vacuum", "Вакуумная тяжёлая нефть");
                add("fluid.hbm_m.lightoil", "Лёгкая нефть");
                add("fluid.hbm_m.lightoil_crack", "Лёгкая крекированная нефть");
                add("fluid.hbm_m.lightoil_ds", "Обессеренная лёгкая нефть");
                add("fluid.hbm_m.lightoil_vacuum", "Вакуумная лёгкая нефть");
                add("fluid.hbm_m.heatingoil", "Печное топливо");
                add("fluid.hbm_m.heatingoil_vacuum", "Вакуумное печное топливо");
                add("fluid.hbm_m.naphtha", "Нафта");
                add("fluid.hbm_m.naphtha_coker", "Коксовая нафта");
                add("fluid.hbm_m.naphtha_crack", "Крекированная нафта");
                add("fluid.hbm_m.naphtha_ds", "Обессеренная нафта");
                add("fluid.hbm_m.bitumen", "Битум");
                add("fluid.hbm_m.lubricant", "Смазка");
                add("fluid.hbm_m.crackoil", "Крекированная нефть");
                add("fluid.hbm_m.crackoil_ds", "Обессеренная крекированная нефть");
                add("fluid.hbm_m.hotcrackoil", "Горячая крекированная нефть");
                add("fluid.hbm_m.hotcrackoil_ds", "Обессеренная горячая крекированная нефть");
                add("fluid.hbm_m.hotoil", "Горячая нефть");
                add("fluid.hbm_m.hotoil_ds", "Обессеренная горячая нефть");
                add("fluid.hbm_m.oil_base", "Базовое масло");
                add("fluid.hbm_m.oil_coker", "Коксовая нефть");
                add("fluid.hbm_m.oil_ds", "Обессеренная нефть");
                add("fluid.hbm_m.reclaimed", "Регенерированное масло");
                add("fluid.hbm_m.slop", "Шлам");
                add("fluid.hbm_m.lpg", "СУГ (Сжиженный углеводородный газ)");
                add("fluid.hbm_m.petroil", "Нефтяное масло");
                add("fluid.hbm_m.petroil_leaded", "Этилированное нефтяное масло");
                add("fluid.hbm_m.reformate", "Риформат");
                add("fluid.hbm_m.aromatics", "Ароматические углеводороды");
                add("fluid.hbm_m.unsaturateds", "Ненасыщенные углеводороды");
                add("fluid.hbm_m.xylene", "Ксилол");
                add("fluid.hbm_m.coalcreosote", "Угольный креозот");
                add("fluid.hbm_m.coaloil", "Синтетическое угольное топливо");
                add("fluid.hbm_m.woodoil", "Древесное масло");
                add("fluid.hbm_m.fishoil", "Рыбий жир");
                add("fluid.hbm_m.sunfloweroil", "Подсолнечное масло");
                add("fluid.hbm_m.gas", "Природный газ");
                add("fluid.hbm_m.gas_coker", "Коксовый газ");
                add("fluid.hbm_m.coalgas", "Угольный газ");
                add("fluid.hbm_m.coalgas_leaded", "Этилированный угольный газ");
                add("fluid.hbm_m.syngas", "Синтез-газ");
                add("fluid.hbm_m.reformgas", "Риформинг-газ");
                add("fluid.hbm_m.sourgas", "Высокосернистый газ");
                add("fluid.hbm_m.biogas", "Биогаз");
                add("fluid.hbm_m.hydrogen", "Водород");
                add("fluid.hbm_m.oxygen", "Кислород");
                add("fluid.hbm_m.carbondioxide", "Углекислый газ");
                add("fluid.hbm_m.oxyhydrogen", "Гремучий газ");
                add("fluid.hbm_m.smoke", "Дым");
                add("fluid.hbm_m.smoke_leaded", "Этилированный дым");
                add("fluid.hbm_m.smoke_poison", "Ядовитый дым");
                add("fluid.hbm_m.wastegas", "Отработанный газ");
                add("fluid.hbm_m.chlorine", "Хлор");
                add("fluid.hbm_m.phosgene", "Phosgene");
                add("fluid.hbm_m.mustardgas", "Mustard Gas");
                add("fluid.hbm_m.xenon", "Xenon");
                add("fluid.hbm_m.deuterium", "Deuterium");
                add("fluid.hbm_m.tritium", "Tritium");
                add("fluid.hbm_m.helium3", "Helium-3");
                add("fluid.hbm_m.helium4", "Helium-4");
                add("fluid.hbm_m.uf6", "Uranium Hexafluoride");
                add("fluid.hbm_m.puf6", "Plutonium Hexafluoride");
                add("fluid.hbm_m.plasma_dt", "D-T Plasma");
                add("fluid.hbm_m.plasma_hd", "H-D Plasma");
                add("fluid.hbm_m.plasma_ht", "H-T Plasma");
                add("fluid.hbm_m.plasma_dh3", "D-He3 Plasma");
                add("fluid.hbm_m.plasma_xm", "Xenon-Mercury Plasma");
                add("fluid.hbm_m.plasma_bf", "Balefire Plasma");
                add("fluid.hbm_m.steam", "Steam");
                add("fluid.hbm_m.hotsteam", "Hot Steam");
                add("fluid.hbm_m.superhotsteam", "Super Hot Steam");
                add("fluid.hbm_m.ultrahotsteam", "Ultra Hot Steam");
                add("fluid.hbm_m.spentsteam", "Spent Steam");
                add("fluid.hbm_m.heavywater", "Heavy Water");
                add("fluid.hbm_m.heavywater_hot", "Hot Heavy Water");
                add("fluid.hbm_m.coolant", "Coolant");
                add("fluid.hbm_m.coolant_hot", "Hot Coolant");
                add("fluid.hbm_m.cryogel", "Cryogel");
                add("fluid.hbm_m.perfluoromethyl", "Perfluoromethyl");
                add("fluid.hbm_m.perfluoromethyl_cold", "Cold Perfluoromethyl");
                add("fluid.hbm_m.perfluoromethyl_hot", "Hot Perfluoromethyl");
                add("fluid.hbm_m.sulfuric_acid", "Sulfuric Acid");
                add("fluid.hbm_m.nitric_acid", "Nitric Acid");
                add("fluid.hbm_m.nitroglycerin", "Nitroglycerin");
                add("fluid.hbm_m.peroxide", "Hydrogen Peroxide");
                add("fluid.hbm_m.lye", "Lye");
                add("fluid.hbm_m.vitriol", "Vitriol");
                add("fluid.hbm_m.solvent", "Solvent");
                add("fluid.hbm_m.fracksol", "Fracking Solution");
                add("fluid.hbm_m.ethanol", "Ethanol");
                add("fluid.hbm_m.biofuel", "Biofuel");
                add("fluid.hbm_m.mercury", "Mercury");
                add("fluid.hbm_m.lead", "Liquid Lead");
                add("fluid.hbm_m.lead_hot", "Hot Liquid Lead");
                add("fluid.hbm_m.sodium", "Liquid Sodium");
                add("fluid.hbm_m.sodium_hot", "Hot Liquid Sodium");
                add("fluid.hbm_m.calcium_solution", "Calcium Solution");
                add("fluid.hbm_m.calcium_chloride", "Calcium Chloride");
                add("fluid.hbm_m.potassium_chloride", "Potassium Chloride");
                add("fluid.hbm_m.chlorocalcite_solution", "Chlorocalcite Solution");
                add("fluid.hbm_m.chlorocalcite_mix", "Chlorocalcite Mix");
                add("fluid.hbm_m.chlorocalcite_cleaned", "Cleaned Chlorocalcite");
                add("fluid.hbm_m.bauxite_solution", "Bauxite Solution");
                add("fluid.hbm_m.alumina", "Alumina");
                add("fluid.hbm_m.sodium_aluminate", "Sodium Aluminate");
                add("fluid.hbm_m.redmud", "Red Mud");
                add("fluid.hbm_m.schrabidic", "Schrabidic Acid");
                add("fluid.hbm_m.aschrab", "Anti-Schrabidium");
                add("fluid.hbm_m.sas3", "SAS-3");
                add("fluid.hbm_m.balefire", "Balefire");
                add("fluid.hbm_m.amat", "Antimatter");
                add("fluid.hbm_m.thorium_salt", "Thorium Salt");
                add("fluid.hbm_m.thorium_salt_hot", "Hot Thorium Salt");
                add("fluid.hbm_m.thorium_salt_depleted", "Depleted Thorium Salt");
                add("fluid.hbm_m.watz", "Watz Fluid");
                add("fluid.hbm_m.lava", "Lava");
                add("fluid.hbm_m.concrete", "Concrete");
                add("fluid.hbm_m.blood", "Blood");
                add("fluid.hbm_m.blood_hot", "Hot Blood");
                add("fluid.hbm_m.colloid", "Colloid");
                add("fluid.hbm_m.smear", "Smear");
                add("fluid.hbm_m.wastefluid", "Waste Fluid");
                add("fluid.hbm_m.radiosolvent", "Radiosolvent");
                add("fluid.hbm_m.salient", "Salient");
                add("fluid.hbm_m.iongel", "Ion Gel");
                add("fluid.hbm_m.fullerene", "Fullerene");
                add("fluid.hbm_m.nitan", "Nitan Mix");
                add("fluid.hbm_m.dhc", "DHC");
                add("fluid.hbm_m.egg", "Liquid Egg");
                add("fluid.hbm_m.cholesterol", "Cholesterol");
                add("fluid.hbm_m.estradiol", "Estradiol");
                add("fluid.hbm_m.pheromone", "Pheromone");
                add("fluid.hbm_m.pheromone_m", "Male Pheromone");
                add("fluid.hbm_m.seedslurry", "Seed Slurry");
                add("fluid.hbm_m.enderjuice", "Ender Juice");
                add("fluid.hbm_m.xpjuice", "XP Juice");
                add("fluid.hbm_m.mug", "Mug Root Beer");
                add("fluid.hbm_m.mug_hot", "Hot Mug Root Beer");
                add("fluid.hbm_m.none", "None");
                add("fluid.hbm_m.death", "Death");
                add("fluid.hbm_m.pain", "Pain");
                add("fluid.hbm_m.stellar_flux", "Stellar Flux");
                add("fluid.hbm_m.bromide", "Bromide");


                // РУДЫ

                add("block.hbm_m.uranium_ore", "Урановая руда");
                add("block.hbm_m.aluminum_ore", "Алюминиевая руда");
                add("block.hbm_m.aluminum_ore_deepslate", "Глубинная алюминиевая руда");
                add("block.hbm_m.cinnabar_ore_deepslate", "Глубинная киноварная руда");
                add("block.hbm_m.cobalt_ore_deepslate", "Глубинная кобальтовая руда");
                add("block.hbm_m.titanium_ore", "Титановая руда");
                add("block.hbm_m.titanium_ore_deepslate", "Глубинная титановая руда");
                add("block.hbm_m.tungsten_ore", "Вольфрамовая руда");
                add("block.hbm_m.asbestos_ore", "Асбестовая руда");
                add("block.hbm_m.sulfur_ore", "Серная руда");
                add("block.hbm_m.cobalt_ore", "Кобальтовая руда");
                add("block.hbm_m.lignite_ore", "Руда бурого угля");
                add("block.hbm_m.uranium_ore_deepslate", "Глубинная урановая руда");
                add("block.hbm_m.thorium_ore", "Ториевая руда");
                add("block.hbm_m.thorium_ore_deepslate", "Глубинная ториевая руда");
                add("block.hbm_m.rareground_ore", "Руда редкоземельных металлов");
                add("block.hbm_m.rareground_ore_deepslate", "Глубинная руда редкоземельных металлов");
                add("block.hbm_m.beryllium_ore", "Бериллиевая руда");
                add("block.hbm_m.beryllium_ore_deepslate", "Глубинная бериллиевая руда");
                add("block.hbm_m.fluorite_ore", "Флюоритовая руда");
                add("block.hbm_m.lead_ore", "Свинцовая руда");
                add("block.hbm_m.lead_ore_deepslate", "Глубинная свинцовая руда");
                add("block.hbm_m.cinnabar_ore", "Киноварная руда");
                add("block.hbm_m.crate_iron", "Железный ящик");
                add("block.hbm_m.crate_steel", "Стальной ящик");
                add("block.hbm_m.crate_desh", "Деш ящик");
                add("block.hbm_m.crate_tungsten", "Вольфрамовый ящик");
                add("block.hbm_m.crate_template", "Шаблонный ящик");

                add("block.hbm_m.waste_grass", "Мёртвая трава");
                add("block.hbm_m.waste_leaves", "Мёртвая листва");

                // MACHINE GUI
                
                add("tooltip.hbm_m.armor_table.main_slot", "Вставьте броню, чтобы её модифицировать...");
                add("tooltip.hbm_m.slot", "Слот");
                add("tooltip.hbm_m.armor_table.helmet_slot", "Шлем");
                add("tooltip.hbm_m.armor_table.chestplate_slot", "Нагрудник");
                add("tooltip.hbm_m.armor_table.leggings_slot", "Поножи");
                add("tooltip.hbm_m.armor_table.boots_slot", "Ботинки");
                add("tooltip.hbm_m.armor_table.battery_slot", "Аккумулятор");
                add("tooltip.hbm_m.armor_table.special_slot", "Особое");
                add("tooltip.hbm_m.armor_table.plating_slot", "Пластина");
                add("tooltip.hbm_m.armor_table.casing_slot", "Обшивка");
                add("tooltip.hbm_m.armor_table.servos_slot", "Сервоприводы");

                // POWER ARMOR CONTROLS
                add("key.hbm_m.power_armor_dash", "Рывок силовой брони");
                add("key.hbm_m.power_armor_vats", "VATS силовой брони");
                add("key.hbm_m.power_armor_thermal", "Тепловизор силовой брони");

                add("hud.hbm_m.vats.on", "HUD: ON");
                add("hud.hbm_m.vats.off", "HUD: OFF");
                add("hud.hbm_m.thermal.on", "Тепловизор: ON");
                add("hud.hbm_m.thermal.off", "Тепловизор: OFF");
                add("hud.hbm_m.thermal.warning", "Внимание: шейдерная версия тепловизора экспериментальная и может быть нестабильной. В случае проблем переключитесь на более простую версию в конфиге (Alt + 0, вкладка Рендеринг). Чтобы включить тепловизор, нажмите еще раз. Это сообщение больше не будет показано для данного мира.");
                add("hud.hbm_m.dash.perform", "Рывок выполнен");
                add("text.autoconfig.hbm_m.option.thermalRenderMode", "Режим рендера тепловизора");
                add("text.autoconfig.hbm_m.option.thermalRenderMode.@Tooltip", "Выберите способ рендера тепловизора.");
                add("text.autoconfig.hbm_m.option.thermalRenderMode.FULL_SHADER", "Полный шейдер");
                add("text.autoconfig.hbm_m.option.thermalRenderMode.ORIGINAL_FALLBACK", "Спектральный фолбэк");

                // ARMOR BATTERIES
                add("item.hbm_m.armor_battery", "Батарея брони");
                add("item.hbm_m.armor_battery_mk2", "Батарея брони MK2");
                add("item.hbm_m.armor_battery_mk3", "Батарея брони MK3");

                // ARMOR MODIFICATIONS
                add("tooltip.hbm_m.mod.servos.description", "Увеличивает скорость движения");
                add("tooltip.hbm_m.mod.servos.effect", "+Скорость движения");
                add("tooltip.hbm_m.mod.cladding.description", "Защищает от коррозии и повреждений");
                add("tooltip.hbm_m.mod.cladding.effect", "+Защита от коррозии");
                add("tooltip.hbm_m.mod.kevlar.description", "Увеличивает защиту от пуль");
                add("tooltip.hbm_m.mod.kevlar.effect", "+Защита от пуль");
                add("tooltip.hbm_m.mod.extra.description", "Расширяет возможности брони");
                add("tooltip.hbm_m.mod.extra.effect", "+Дополнительные возможности");
                add("tooltip.hbm_m.mod.battery.description", "Увеличивает емкость батареи");
                add("tooltip.hbm_m.mod.battery.effect", "+25% емкость батареи");
                add("tooltip.hbm_m.mod.battery_mk2.effect", "+50% емкость батареи");
                add("tooltip.hbm_m.mod.battery_mk3.effect", "+100% емкость батареи");

                add("tooltip.hbm_m.rad_protection.value", "Сопротивление радиации: %s");

                add("container.hbm_m.armor_table", "Стол модификации брони");
                add("container.hbm_m.machine_assembler", "Сборочная машина (Старая)");
                add("container.hbm_m.advanced_assembly_machine", "Сборочная машина");
                add(ModBlocks.CRUCIBLE.get(), "Тигель");
                add(ModBlocks.FOUNDRY_BASIN.get(), "Литейный бассейн");
                add(ModBlocks.FOUNDRY_CHANNEL.get(), "Литейный канал");
                add("container.hbm_m.crucible", "Тигель");
                add(ModBlocks.LAUNCH_PAD.get(), "Пусковая площадка");
                add(ModBlocks.LAUNCH_PAD_RUSTED.get(), "Ржавая пусковая площадка");
                add(ModItems.DESIGNATOR.get(), "Целеуказатель");
                add(ModItems.DESIGNATOR_RANGE.get(), "Целеуказатель с дальномером");
                add(ModItems.DESIGNATOR_MANUAL.get(), "Ручной целеуказатель");
                add("tooltip.hbm_m.designator.target", "Координаты цели:");
                add("tooltip.hbm_m.designator.no_target", "Выберите цель.");
                add("message.hbm_m.designator.position_set", "Позиция установлена!");
                add("message.hbm_m.designator.position_set_xy", "Позиция установлена: X: %s, Z: %s");
                add("gui.hbm_m.designator", "Ручной целеуказатель");
                add("gui.hbm_m.designator.set_x", "Установить текущую позицию X...");
                add("gui.hbm_m.designator.set_z", "Установить текущую позицию Z...");
                add(ModBlocks.CRYSTALLIZER.get(), "Рудный окислитель");
                add(ModBlocks.BREEDER.get(), "Реактор-размножитель (WIP)");
                add(ModBlocks.LARGE_PYLON.get(), "Большой пилон (WIP)");
                add(ModBlocks.HYDRAULIC_FRACKINING_TOWER.get(), "Башня гидроразрыва пласта");
                add(ModBlocks.COOLING_TOWER.get(), "Градирня");
                add(ModBlocks.TOWER_SMALL.get(), "Градирня (малая)");
                add("container.hbm_m.cooling_tower", "Градирня");
                add("info.hbm_m.cooling_tower.status", "Горячий теплоноситель: %d / %d мБ | Теплоноситель: %d / %d мБ | %s");
                add("info.hbm_m.cooling_tower.active", "Охлаждение");
                add("info.hbm_m.cooling_tower.idle", "Простой");
                add(ModBlocks.CYCLOTRON.get(), "Циклотрон (WIP)");
                add(ModItems.PART_LITHIUM.get(),   "Частица лития");
                add(ModItems.PART_BERYLLIUM.get(), "Частица бериллия");
                add(ModItems.PART_CARBON.get(),    "Частица углерода");
                add(ModItems.PART_COPPER.get(),    "Частица меди");
                add(ModItems.PART_PLUTONIUM.get(), "Частица плутония");
                add(ModBlocks.ZIRNOX.get(), "Зирнокс");
                add(ModBlocks.ARC_WELDER.get(), "Дуговой сварщик");
                add(ModBlocks.SOLDERING_STATION.get(), "Паяльная станция");
                add(ModBlocks.MIXER.get(), "Промышленный миксер");
                add(ModBlocks.DERRICK.get(), "Деррик (WIP)");
                add(ModBlocks.RBMK_CONSOLE.get(), "Пульт РБМК");
                add(ModBlocks.RBMK_ROD.get(), "РБМК Топливный канал");
                add(ModBlocks.RBMK_ROD_MOD.get(), "РБМК Топливный канал (с замедлителем)");
                add(ModBlocks.RBMK_CONTROL.get(), "РБМК Стержень управления");
                add(ModBlocks.RBMK_CONTROL_AUTO.get(), "РБМК Автостержень управления");
                add(ModBlocks.RBMK_MODERATOR.get(), "РБМК Замедлитель");
                add(ModBlocks.RBMK_ABSORBER.get(), "РБМК Поглотитель");
                add(ModBlocks.RBMK_REFLECTOR.get(), "РБМК Отражатель");
                add(ModBlocks.RBMK_COOLER.get(), "РБМК Охладитель");
                add(ModItems.STEEL_BEAM.get(), "Стальная балка");
                add(ModBlocks.STEEL_GRATE.get(), "Стальная решётка");
                add(ModBlocks.RBMK_BOILER.get(), "РБМК Паровой канал");
                add(ModBlocks.RBMK_HEATER.get(), "РБМК Нагреватель");
                add(ModBlocks.RBMK_OUTGASSER.get(), "РБМК Канал облучения");
                add(ModBlocks.RBMK_STORAGE.get(), "РБМК Хранилище");
                add(ModBlocks.RBMK_BLANK.get(), "РБМК Заглушка");
                add(ModBlocks.RBMK_CONTROL_BLUE.get(),        "РБМК Стержень управления (синий)");
                add(ModBlocks.RBMK_CONTROL_GREEN.get(),       "РБМК Стержень управления (зелёный)");
                add(ModBlocks.RBMK_CONTROL_YELLOW.get(),      "РБМК Стержень управления (жёлтый)");
                add(ModBlocks.RBMK_CONTROL_PURPLE.get(),      "РБМК Стержень управления (фиолетовый)");
                add(ModBlocks.RBMK_CONTROL_MOD.get(),         "РБМК Стержень управления с замедлителем");
                add(ModBlocks.RBMK_CONTROL_MOD_AUTO.get(),    "РБМК Авто-стержень с замедлителем");
                add(ModBlocks.RBMK_CONTROL_REASIM.get(),      "РБМК Стержень управления (ReaSim)");
                add(ModBlocks.RBMK_CONTROL_REASIM_AUTO.get(), "РБМК Авто-стержень (ReaSim)");
                add(ModBlocks.RBMK_STEAM_INLET.get(),         "РБМК Вход пара");
                add(ModBlocks.RBMK_STEAM_OUTLET.get(),        "РБМК Выход пара");
                add(ModBlocks.RBMK_LOADER.get(),              "РБМК Загрузчик (основание)");
                add(ModBlocks.RBMK_AUTOLOADER.get(),          "РБМК Автозагрузчик");
                add(ModBlocks.RBMK_CRANE_CONSOLE.get(),       "РБМК Пульт крана");
                add(ModBlocks.RBMK_DEBRIS.get(),              "РБМК Обломки");
                add(ModBlocks.RBMK_DEBRIS_BURNING.get(),      "РБМК Горящие обломки");
                add(ModBlocks.RBMK_DEBRIS_DIGAMMA.get(),      "РБМК Обломки (дигамма)");
                add(ModBlocks.RBMK_DEBRIS_RADIATING.get(),    "РБМК Радиоактивные обломки");
                add(ModBlocks.RBMK_DISPLAY.get(),             "РБМК Дисплей");
                add(ModBlocks.RBMK_GAUGE.get(),               "РБМК Манометр");
                add(ModBlocks.RBMK_INDICATOR.get(),           "РБМК Индикатор");
                add(ModBlocks.RBMK_LEVER.get(),               "РБМК Рычаг");
                add(ModBlocks.RBMK_NUMITRON.get(),            "РБМК Нумитрон");
                add(ModBlocks.RBMK_GRAPH.get(),               "РБМК Граф");
                add(ModBlocks.RBMK_TERMINAL.get(),            "РБМК Терминал");
                add(ModBlocks.RBMK_KEYPAD.get(),              "РБМК Клавиатура");
                add(ModBlocks.FLARE_STACK.get(), "Факельная башня (WIP)");
                add(ModBlocks.PUMPJACK.get(), "Станок-качалка (WIP)");
                add(ModBlocks.RADAR.get(), "Радар (WIP)");
                add(ModBlocks.LARGE_RADAR.get(), "Большой радар (WIP)");
                add(ModBlocks.RADAR_SCREEN.get(), "Экран радара");
                add(ModBlocks.CRACKING_TOWER.get(), "Установка каталитического крекинга");
                add(ModBlocks.FRACTION_TOWER.get(), "Фракционная башня");
                add(ModBlocks.MINING_DRILL.get(), "Large Mining Drill");
                add(ModBlocks.FEL.get(), "Лазер на свободных электронах");
                add(ModBlocks.SILEX.get(), "Лазерный разделитель SILEX");
                add(ModBlocks.CHEMICAL_PLANT.get(), "Химическая установка");
                add(ModBlocks.CENTRIFUGE.get(), "Центрифуга (WIP)");
                add(ModBlocks.INDUSTRIAL_TURBINE.get(), "Промышленная турбина");
                add(ModBlocks.TURBINE.get(), "Турбина");
                add(ModBlocks.SUBSTATION.get(), "Подстанция (WIP)");
                add("container.hbm_m.wood_burner", "Дровяной генератор");
                add(ModBlocks.TURRET_SENTRY.get(), "Турель \"Часовой\"");
                add("container.hbm_m.turret_sentry", "Турель \"Часовой\"");
                add(ModBlocks.TURRET_CHEKHOV.get(), "Турель \"Чехов\"");
                add("container.hbm_m.turret_chekhov", "Турель \"Чехов\"");
                add(ModBlocks.TURRET_FRIENDLY.get(), "Дружественная турель");
                add("container.hbm_m.turret_friendly", "Дружественная турель");
                add(ModBlocks.TURRET_JEREMY.get(), "Турель \"Джереми\"");
                add("container.hbm_m.turret_jeremy", "Турель \"Джереми\"");
                add(ModBlocks.TURRET_TAUON.get(), "Тау-турель");
                add("container.hbm_m.turret_tauon", "Тау-турель");
                add(ModBlocks.TURRET_RICHARD.get(), "Турель \"Ричард\"");
                add("container.hbm_m.turret_richard", "Турель \"Ричард\"");
                add(ModBlocks.TURRET_HOWARD.get(), "Турель \"Говард\"");
                add("container.hbm_m.turret_howard", "Турель \"Говард\"");
                add(ModBlocks.TURRET_MAXWELL.get(), "Турель \"Максвелл\"");
                add("container.hbm_m.turret_maxwell", "Турель \"Максвелл\"");
                add(ModBlocks.TURRET_FRITZ.get(), "Турель \"Фриц\"");
                add("container.hbm_m.turret_fritz", "Турель \"Фриц\"");
                add(ModBlocks.TURRET_ARTY.get(), "Артиллерийская турель");
                add("container.hbm_m.turret_arty", "Артиллерийская турель");
                add(ModBlocks.TURRET_HIMARS.get(), "Турель HIMARS");
                add("container.hbm_m.turret_himars", "Турель HIMARS");
                add("container.hbm_m.industrial_boiler", "Промышленный котел");
                add("container.hbm_m.solar_boiler", "Солнечный котел");
                add("container.hbm_m.solar_mirrors", "Солнечные зеркала");
                add("msg.hbm_m.solar_mirror.sky_access", "Зеркало освещено солнцем");
                add("msg.hbm_m.solar_mirror.no_sky_access", "Зеркало затенено");
                add("container.hbm_m.watz_powerplant", "Реактор WATZ");
                add("container.hbm_m.hydrotreater", "Гидроочиститель");
                add("container.hbm_m.deuterium_tower", "Башня дейтерия");
                add("container.hbm_m.chemical_factory", "Химический завод");
                add("container.hbm_m.steam_turbine", "Паровая турбина");
                add("container.hbm_m.steam_condenser", "Паровой конденсатор");
                add("container.hbm_m.liquefactor", "Сжижитель");
                add("container.hbm_m.core_emitter", "Эмиттер ядра");
                add("container.hbm_m.core_injector", "Инжектор ядра");
                add("container.hbm_m.core_receiver", "Приемник ядра");
                add("container.hbm_m.turbofan", "Турбовентилятор");
                add("container.hbm_m.industrial_turbine", "Промышленная турбина");
                add("container.hbm_m.radar", "Радар (WIP)");
                add("chat.radar.tolow", "Радар должен быть установлен выше!");
                add("gui.hbm_m.radar.scan_missiles", "Сканировать ракеты");
                add("gui.hbm_m.radar.scan_players", "Сканировать игроков");
                add("gui.hbm_m.radar.smart_mode", "Умный режим");
                add("gui.hbm_m.radar.tooltip.detect_missiles", "Обнаружение ракет");
                add("gui.hbm_m.radar.tooltip.detect_shells", "Обнаружение снарядов");
                add("gui.hbm_m.radar.tooltip.detect_players", "Обнаружение игроков");
                add("gui.hbm_m.radar.tooltip.smart_mode", "Умный режим");
                add("gui.hbm_m.radar.tooltip.smart_mode.desc", "Выход редстоуна игнорирует удаляющиеся ракеты");
                add("gui.hbm_m.radar.tooltip.red_mode", "Режим красного камня");
                add("gui.hbm_m.radar.tooltip.red_mode.on", "Включён: Сигнал редстоуна базируется на дальности");
                add("gui.hbm_m.radar.tooltip.red_mode.off", "Выключен: Сигнал редстоуна базируется на уровне цели");
                add("gui.hbm_m.radar.contact.velocity", "Скорость: %s б/т");
                add("gui.hbm_m.radar.contact.distance", "Дистанция: %s");
                add("gui.hbm_m.radar.contact.distance_h", "Гор.: %s");
                add("gui.hbm_m.radar.contact.coords", "X/Y/Z: %s / %s / %s");
                add("gui.hbm_m.radar.contact.alt", "Выс.: %s");
                add("gui.hbm_m.radar.slots", "Слоты");
                add("gui.hbm_m.radar.tooltip.show_map", "Показать карту");
                add("gui.hbm_m.radar.tooltip.toggle_gui", "Переключить интерфейс");
                add("gui.hbm_m.radar.tooltip.clear_map", "Очистить карту");
                add("tooltip.hbm_m.radar_linker.linked", "Привязан к:");
                add("tooltip.hbm_m.radar_linker.not_linked", "Не привязан. ПКМ по пусковой установке.");
                add("message.hbm_m.radar_linker.linked", "Пусковая установка привязана к радару");
                add("container.hbm_m.fraction_tower", "Фракционная башня");
                add("container.hbm_m.turbine", "Турбина");
                add("container.hbm_m.substation", "Подстанция (WIP)");
                add("container.hbm_m.heating_oven", "Нагревательная печь");
                add("container.hbm_m.machine_battery", "Энергохранилище");
                add("container.hbm_m.battery_socket", "Аккумуляторный разъём");
                add("container.hbm_m.press", "Пресс");
                add("container.hbm_m.anvil_block", "Индустриальная наковальня");
                add("container.hbm_m.anvil", "Наковальня %s");
                add("container.hbm_m.crate_iron", "Железный ящик");
                add("container.hbm_m.crate_steel", "Стальной ящик");
                add("container.hbm_m.crate_desh", "Деш ящик");
                add("container.hbm_m.crate_tungsten", "Вольфрамовый ящик");
                add("container.hbm_m.crate_template", "Шаблонный ящик");
                add("container.hbm_m.crystallizer", "Кристаллизатор");
                add("container.hbm_m.breeder", "Бридер");
                add("container.hbm_m.large_pylon", "Большой пилон");
                add("container.hbm_m.chemical_plant", "Химическая установка");
                add("container.hbm_m.centrifuge", "Центрифуга");

                add("gui.hbm_m.battery.priority.0", "Приоритет: Низкий");
                add("gui.hbm_m.battery.priority.0.desc", "Низший приоритет. Опустошается в первую очередь, заполняется в последнюю");
                add("gui.hbm_m.battery.priority.1", "Приоритет: Нормальный");
                add("gui.hbm_m.battery.priority.1.desc", "Стандартный приоритет для передачи энергии.");
                add("gui.hbm_m.battery.priority.2", "Приоритет: Высокий");
                add("gui.hbm_m.battery.priority.2.desc", "Высший приоритет. Заполняется первым, опустошается последним.");
                add("gui.hbm_m.battery.priority.recommended", "(Рекомендуется)");

                add("gui.hbm_m.battery.condition.no_signal", "Когда НЕТ редстоун-сигнала:");
                add("gui.hbm_m.battery.condition.with_signal", "Когда ЕСТЬ редстоун-сигнал:");

                add("gui.hbm_m.door_model_selection.title", "Выбор модели двери");
                add("door.model_type.hbm_m.legacy", "Классика");
                add("door.skin.hbm_m.round_airlock_door.default", "Новая");
                add("door.skin.hbm_m.round_airlock_door.clean", "Чистая");
                add("door.skin.hbm_m.round_airlock_door.green", "Зелёная");
                add("door.skin.hbm_m.fire_door.default", "Новая");
                add("door.skin.hbm_m.fire_door.black", "Чёрная");
                add("door.skin.hbm_m.fire_door.orange", "Оранжевая");
                add("door.skin.hbm_m.fire_door.trefoil", "Радиация");
                add("door.skin.hbm_m.fire_door.yellow", "Жёлтая");
                add("door.skin.hbm_m.secure_access_door.default", "Новая");
                add("door.skin.hbm_m.secure_access_door.gray", "Серая");
                add("door.skin.hbm_m.secure_access_door.black", "Черная");
                add("door.skin.hbm_m.secure_access_door.yellow", "Жёлтая");
                add("door.skin.hbm_m.sliding_blast_door.default", "Стандартная");
                add("door.skin.hbm_m.sliding_blast_door.variant1", "Вариант 1");
                add("door.skin.hbm_m.sliding_blast_door.variant2", "Вариант 2");
                add("door.skin.hbm_m.sliding_seal_door.default", "Новая");
                add("door.skin.hbm_m.large_vehicle_door.default", "Чистая");
                add("door.skin.hbm_m.large_vehicle_door.rad", "Радиация");
                add("door.skin.hbm_m.large_vehicle_door.clear", "Стандартная");
                add("door.skin.hbm_m.water_door.default", "Новая");
                add("door.skin.hbm_m.water_door.clean", "Чистая");
                add("door.skin.hbm_m.qe_sliding_door.default", "Новая");
                add("door.skin.hbm_m.qe_containment_door.default", "Новая");
                add("door.skin.hbm_m.qe_containment_door.trefoil", "Радиация");
                add("door.skin.hbm_m.qe_containment_door.trefoil_yellow", "Радиация 2");
                add("door.skin.hbm_m.vault_door.default", "Vault 101");
                add("door.skin.hbm_m.vault_door.skin_106", "Vault 106");
                add("door.skin.hbm_m.vault_door.skin_2", "Vault 2");
                add("door.skin.hbm_m.vault_door.skin_99", "Vault 99");
                add("door.skin.hbm_m.vault_door.skin_81", "Vault 81");
                add("door.skin.hbm_m.vault_door.skin_111", "Vault 111");

                add(ModItems.SCREWDRIVER.get(), "Отвёртка");
                add("tooltip.hbm_m.screwdriver", "Клик ПКМ - настройка конвертера энергии или смена скина двери");
                add("tooltip.hbm_m.door_skin", "Используй отвёртку, чтобы сменить скин!");

                add("gui.hbm_m.battery.mode.both", "Режим: Приём и Передача");
                add("gui.hbm_m.battery.mode.both.desc", "Разрешены все операции с энергией.");
                add("gui.hbm_m.battery.mode.input", "Режим: Только Приём");
                add("gui.hbm_m.battery.mode.input.desc", "Разрешён только приём энергии.");
                add("gui.hbm_m.battery.mode.output", "Режим: Только Передача");
                add("gui.hbm_m.battery.mode.output.desc", "Разрешена только отдача энергии.");
                add("gui.hbm_m.battery.mode.locked", "Режим: Заблокировано");
                add("gui.hbm_m.battery.mode.locked.desc", "Все операции с энергией отключены.");

                add("gui.recipe.setRecipe", "Выбрать рецепт");
                add("gui.recipe.duration", "Время");
                add("gui.recipe.consumption", "Потребление");
                add("gui.recipe.input", "Вход");
                add("gui.recipe.output", "Выход");
                add("gui.hbm_m.fluid.empty", "Пусто");

                add("tooltip.hbm_m.battery.stored", "Хранится энергии:");
                add("tooltip.hbm_m.battery.transfer_rate", "Скорость зарядки: %1$s HE/t");
                add("tooltip.hbm_m.battery.discharge_rate", "Скорость разрядки: %1$s HE/t");

                add("tooltip.hbm_m.machine_battery.capacity", "Ёмкость: %1$s HE");
                add("tooltip.hbm_m.machine_battery.charge_speed", "Скорость зарядки: %1$s HE/т");
                add("tooltip.hbm_m.machine_battery.discharge_speed", "Скорость разрядки: %1$s HE/т");
                add("tooltip.hbm_m.machine_battery.stored", "Заряжено: %1$s / %2$s HE");
                add("tooltip.hbm_m.requires", "Требуется");


                add("trait.radioactive", "Радиоактивный");
                add("trait.blinding", "Ослепление");
                add("trait.digamma", "Дигамма-радиация");
                add("trait.explosive", "Воспламеняющийся / Взрывоопасный");
                add("trait.hot", "Пирофорный / Горячий");
                add("trait.hydro", "Гидрореактивный");
                add("trait.drop", "Опасно выкидывать");
                add("sounds.hbm_m.subtitle.debris", "Обломки падают");
                add("hazard.hbm_m.radiation.format", "%s РАД/с");
                add("hazard.hbm_m.radiation.stack", "Стак: %s РАД/с");
                add("hazard.hbm_m.digamma", "[Дигамма]");
                add("hazard.hbm_m.digamma.format", "%s мДРХ/с");
                add("hazard.hbm_m.digamma.stack", "Стак: %s мДРХ/с");
                add("hazard.hbm_m.blinding", "[Ослепление]");
                add("hazard.hbm_m.hydro_reactive", "[Гидрореактивный]");
                add("hazard.hbm_m.explosive_on_fire", "[Воспламеняющийся / Взрывоопасный]");
                add("hazard.hbm_m.pyrophoric", "[Пирофорный / Горячий]");
                add("hazard.hbm_m.explosion_strength.format", " Сила взрыва - %s");
                add("hazard.hbm_m.stack", "Стак: %s");

                add("geiger.title", "СЧЁТЧИК ГЕЙГЕРА");
                add("geiger.title.dosimeter", "ДОЗИМЕТР");
                add("geiger.chunkRad", "Фоновая радиация после защиты:");
                add("geiger.localRad", "Излучение ближайших источников после защиты:");
                add("geiger.envRad", "Общее радиационное заражение среды:");
                add("geiger.playerRad", "Уровень радиоактивного заражения игрока:");
                add("geiger.playerRes", "Защищённость игрока:");
                add("digamma.title", "ДИАГНОСТИКА ДИГАММЫ");
                add("digamma.playerDigamma", "Доза дигаммы:");
                add("digamma.playerHealth", "Влияние дигаммы:");
                add("digamma.playerRes", "Сопротивление к дигамме:");

                add("tooltip.hbm_m.abilities", "Способности:");
                add("tooltip.hbm_m.vein_miner", "Жилковый майнер (%s)");
                add("tooltip.hbm_m.aoe", "Зона действия %s");
                add("tooltip.hbm_m.silk_touch", "Шёлковое касание");
                add("tooltip.hbm_m.fortune", "Удача (%s)");
                add("tooltip.hbm_m.right_click", "ПКМ - переключить способность");
                add("tooltip.hbm_m.rbmk_fuel_drx", "Продвинутый ядерный топливный стержень с повышенной энергоотдачей");
                add("tooltip.hbm_m.shift_right_click", "Shift + ПКМ - выключить всё");

                add("message.hbm_m.vein_miner.enabled", "Жилковый майнер %s активирован!");
                add("message.hbm_m.vein_miner.disabled", "Жилковый майнер %s деактивирован!");
                add("message.hbm_m.aoe.enabled", "Зона действия %1$s x %1$s x %1$s активирована!");
                add("message.hbm_m.aoe.disabled", "Зона действия %s x %s x %s деактивирована!");
                add("message.hbm_m.silk_touch.enabled", "Шёлковое касание активировано!");
                add("message.hbm_m.silk_touch.disabled", "Шёлковое касание деактивировано!");
                add("message.hbm_m.fortune.enabled", "Удача %s активирована!");
                add("message.hbm_m.fortune.disabled", "Удача %s деактивирована!");
                add("message.hbm_m.disabled", "Все способности выключены!");
                add("message.hbm_m.loaded", "Мир загружен с %s %s для Minecraft %s!");
                add("message.hbm_m.modernized", "Hbm's Nuclear Tech Mod: Modernized");
                add("message.hbm_m.new_version", "Доступна новая версия %s!");
                add("message.hbm_m.download_now", "Скачать: ");
                add("message.hbm_m.button_modrinth", "[Modrinth]");
                add("message.hbm_m.button_curseforge", "[CurseForge]");
                add("message.hbm_m.support_pitch", "Нравится мод? Поддержите команду:");
                add("message.hbm_m.button_boosty", "[Boosty]");
                add("message.hbm_m.button_crypto", "[Crypto]");

                add("item.hbm_m.meter.rads_over_limit", ">%s RAD/s");
                add("tooltip.hbm_m.hold_shift_for_details", "<Зажмите SHIFT для деталей>");
                
                add("sounds.hbm_m.geiger_counter", "Щелчки счетчика Гейгера");
                add("sounds.hbm_m.tool.techboop", "Пик счетчика Гейгера");
                add("sounds.hbm_m.thermal_vision_on", "Включение тепловизора");
                add("sounds.hbm_m.thermal_vision_off", "Выключение тепловизора");
                
                add("commands.hbm_m.rad.cleared", "Радиация очищена у %s игроков.");
                add("commands.hbm_m.rad.cleared.self", "Ваша радиация очищена.");
                add("commands.hbm_m.rad.added", "Добавлено %s радиации %s игрокам.");
                add("commands.hbm_m.rad.added.self", "Вам добавлено %s радиации.");
                add("commands.hbm_m.rad.removed", "Убрано %s радиации у %s игроков.");
                add("commands.hbm_m.rad.removed.self", "У вас убрано %s радиации.");
                add("commands.hbm_m.explosion.success", "Вызван ядерный взрыв: %s");
                add("commands.hbm_m.explosion.unknown_type", "Неизвестный тип взрыва");
                add("commands.hbm_m.explosion.not_server_level", "Эта команда должна выполняться на серверном уровне");
                add("commands.hbm_m.explosion.greedy_too_short", "Ожидаются опции key:value и три координаты (x y z)");
                add("commands.hbm_m.explosion.bad_coord_suffix", "Нужны все три координаты (x y z) или ни одной - тогда позиция источника");
                add("commands.hbm_m.explosion.bad_key_value", "Неверный токен key:value или координаты");
                add("commands.hbm_m.explosion.unsupported_key", "Этот тип взрыва не поддерживает опцию: %s");

                // СООБЩЕНИЯ О СМЕРТИ
                add("death.attack.radiation", "Игрок %s умер от лучевой болезни");
                add("death.attack.hardlanding_smash", "%1$s был раздавлен в лепешку %2$s");

                add("advancements.hbm_m.radiation_200.title", "Ура, Радиация!");
                add("advancements.hbm_m.radiation_200.description", "Достигнуть уровня радиации в 200 РАД");
                add("advancements.hbm_m.radiation_1000.title", "Ай, Радиация!");
                add("advancements.hbm_m.radiation_1000.description", "Умереть от лучевой болезни");

                add("chat.hbm_m.structure.obstructed", "Другие блоки мешают установке структуры!!");
                add("chat.hbm_m.chungus.on", "Турбина Левиафан: ВКЛ");
                add("chat.hbm_m.chungus.off", "Турбина Левиафан: ВЫКЛ");


                add("text.autoconfig.hbm_m.title", "Настройки радиации (HBM Modernized)");

                // ── Config GUI (config.hbm_m.*) — собственное меню на vanilla-виджетах ──
                add("config.hbm_m.title", "Настройки HBM Modernized");
                add("config.hbm_m.tab.client", "Клиент");
                add("config.hbm_m.tab.server", "Сервер");
                add("config.hbm_m.save", "Сохранить");
                add("config.hbm_m.apply", "Применить");
                add("config.hbm_m.restart.title", "Требуется перезапуск");
                add("config.hbm_m.restart.message", "Некоторые изменения вступят в силу только после перезапуска игры или перезагрузки ресурсов (F3+T). Применить?");
                add("config.hbm_m.reset", "Сбросить");
                add("config.hbm_m.reset.all", "Сбросить всё");
                add("config.hbm_m.reset.title", "Сбросить настройки?");
                add("config.hbm_m.reset.message", "Сбросить все значения текущей стороны к значениям по умолчанию? Изменения применятся после сохранения.");

                add("text.autoconfig.hbm_m.category.general", "Общие настройки");
                add("text.autoconfig.hbm_m.option.enableRadiation", "Включить радиацию");
                add("text.autoconfig.hbm_m.option.enableChunkRads", "Включить радиацию в чанках");
                add("text.autoconfig.hbm_m.category.hazards", "Опасности HBM");
                add("text.autoconfig.hbm_m.option.enableHotHazard", "Горячие материалы HBM");
                add("text.autoconfig.hbm_m.option.enableExplosiveHazard", "Взрывоопасные материалы HBM");
                add("text.autoconfig.hbm_m.option.enableHydroactiveHazard", "Гидрореактивные материалы HBM");
                add("text.autoconfig.hbm_m.option.enableBlindingHazard", "Ослепляющие материалы HBM");
                add("text.autoconfig.hbm_m.option.enableToxicGasHazard", "Токсичные газы и разливы HBM");
                add("text.autoconfig.hbm_m.option.enableDigammaHazard", "Дигамма-излучение HBM");
                add("text.autoconfig.hbm_m.option.enableAirborneAsbestos", "Видимые облака асбеста HBM");
                add("text.autoconfig.hbm_m.option.enableBerylliosis", "Бериллиевая пыль");
                add("text.autoconfig.hbm_m.option.enableMOTD", "Сообщение при входе в мир (MOTD)");
                add("text.autoconfig.hbm_m.option.usePrismSystem", "Использовать систему PRISM (иначе Simple, WIP)");

                add("text.autoconfig.hbm_m.category.world_effects", "Эффекты мира");
                add("text.autoconfig.hbm_m.option.enableRadFogEffect", "Радиоактивный туман в чанках");
                add("text.autoconfig.hbm_m.option.enableRadFogEffect.@Tooltip", "Частицы тумана при ≥100 RAD в чанке (1 из 20 тиков), как fogRad/fogCh в 1.7.10. Порог и частота заданы в коде.");
                add("text.autoconfig.hbm_m.option.worldRadEffects", "Эффекты радиации на мир (изменения блоков)");
                add("text.autoconfig.hbm_m.option.worldRadEffects.@Tooltip", "Как в 1.7.10 (RadiationConfig.worldRadEffects): замена травы/листьев при ≥10 RAD в чанке, 5 чанков/тик, 10 проходов. Пороги не настраиваются.");
                add("text.autoconfig.hbm_m.option.taintTrails","Следы заражения");
                add("text.autoconfig.hbm_m.option.taintTrails.@Tooltip","При заражении игрок оставляет следы заражения под собой.");

                add("text.autoconfig.hbm_m.category.player", "Игрок");
                add("text.autoconfig.hbm_m.option.maxPlayerRad", "Максимальный уровень радиации у игрока");
                add("text.autoconfig.hbm_m.option.radDecay", "Скорость распада радиации у игрока");
                add("text.autoconfig.hbm_m.option.radDamage", "Урон от радиации");
                add("text.autoconfig.hbm_m.option.radDamageThreshold", "Порог урона от радиации");
                add("text.autoconfig.hbm_m.option.radSickness", "Порог для тошноты");
                add("text.autoconfig.hbm_m.option.radWater", "Порог для негативного эффекта воды, WIP");
                add("text.autoconfig.hbm_m.option.radConfusion", "Порог для замешательства, WIP");
                add("text.autoconfig.hbm_m.option.radBlindness", "Порог для слепоты");

                add("text.autoconfig.hbm_m.category.overlay", "Экранные наложения");

                add("text.autoconfig.hbm_m.option.radiationPixelEffect", "Экранные помехи от радиации");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.enableRadiationPixelEffect", "Экранный эффект радиационных помех");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelEffectThreshold", "Порог срабатывания эффекта");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelMaxIntensityRad", "Максимальная интенсивность эффекта");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelEffectMaxDots", "Макс. количество пикселей");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelEffectGreenChance", "Шанс зеленого пикселя");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelMinLifetime", "Мин. время жизни пикселя");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelMaxLifetime", "Макс. время жизни пикселя");
                add("text.autoconfig.hbm_m.option.obstructionHighlight", "Подсветка препятствий мультиблоков");
                add("text.autoconfig.hbm_m.option.obstructionHighlight.enableObstructionHighlight", "Включить подсветку препятствий");
                add("text.autoconfig.hbm_m.option.obstructionHighlight.enableObstructionHighlight.@Tooltip", "Если включено, блоки, мешающие размещению мультиблока, \nбудут подсвечиваться красной рамкой.");
                add("text.autoconfig.hbm_m.option.obstructionHighlight.obstructionHighlightDuration", "Длительность подсветки (сек)");
                add("text.autoconfig.hbm_m.option.obstructionHighlight.obstructionHighlightDuration.@Tooltip", "Время в секундах, в течение которого будет видна подсветка препятствий.");
                add("text.autoconfig.hbm_m.option.obstructionHighlight.obstructionHighlightAlpha", "Непрозрачность подсветки препятствий");
                add("text.autoconfig.hbm_m.option.obstructionHighlight.obstructionHighlightAlpha.@Tooltip", "Устанавливает непрозрачность заливки подсветки.\n0% = Невидимая, 100% = Непрозрачная.");

                add("text.autoconfig.hbm_m.category.chunk", "Чанк");
                
                add("text.autoconfig.hbm_m.option.maxRad", "Максимальная радиация в чанке");
                add("text.autoconfig.hbm_m.option.fogRad", "Порог радиации для появления тумана");
                add("text.autoconfig.hbm_m.option.fogCh", "Шанс появления тумана (1 из fogCh), WIP");
                add("text.autoconfig.hbm_m.option.radChunkDecay", "Скорость распада радиации в чанке");
                add("text.autoconfig.hbm_m.option.radChunkSpreadFactor", "Фактор распространения радиации между чанками");
                add("text.autoconfig.hbm_m.option.radSpreadThreshold", "Порог распространения радиации");
                add("text.autoconfig.hbm_m.option.minRadDecayAmount", "Мин. распад радиации за тик");
                add("text.autoconfig.hbm_m.option.radSourceInfluenceFactor", "Влияние источников радиации на чанк");
                add("text.autoconfig.hbm_m.option.radRandomizationFactor", "Фактор рандомизации радиации в чанке");

                add("text.autoconfig.hbm_m.category.rendering", "Рендеринг");

                add("text.autoconfig.hbm_m.option.modelUpdateDistance", "Дистанция для рендеринга динамических частей .obj моделей");
                add("text.autoconfig.hbm_m.option.modelStaticRenderDistance", "Дистанция для рендеринга статических частей .obj моделей");
                add("text.autoconfig.hbm_m.option.enableOcclusionCulling", "Включить куллинг моделей");
                add("text.autoconfig.hbm_m.option.useInstancedStaticRendering", "Батчинг частей obj моделей");
                add("text.autoconfig.hbm_m.option.useSlicedLight", "Sliced light (2×4×2 зонды)");
                add("text.autoconfig.hbm_m.option.useMultiDrawIndirect", "Multi-draw indirect (MDI)");

                add("text.autoconfig.hbm_m.option.vatsRenderDistanceChunks", "Дальность прорисовки VATS");

                add("text.autoconfig.hbm_m.category.debug", "Отладка");

                add("text.autoconfig.hbm_m.option.enableDebugRender", "Включить отладочный рендер радиации");
                add("text.autoconfig.hbm_m.option.debugRenderTextSize", "Размер текста отладочного рендера");
                add("text.autoconfig.hbm_m.option.debugRenderDistance", "Дальность отладочного рендеринга (чанки)");
                add("text.autoconfig.hbm_m.option.debugRenderInSurvival", "Показывать отладочный рендер в режиме выживания");
                add("text.autoconfig.hbm_m.option.enableDebugLogging", "Включить отладочные логи");

                add("text.autoconfig.hbm_m.option.enableRadiation.@Tooltip", "Если выключено, вся радиация отключается (чанки, предметы)");
                add("text.autoconfig.hbm_m.option.enableChunkRads.@Tooltip", "Если выключено, радиация в чанках всегда 0");
                add("text.autoconfig.hbm_m.option.enableHydroactiveHazard.@Tooltip", "Только явно назначенные материалы hbm_m реагируют с водой; предметы других модов безопасны.");
                add("text.autoconfig.hbm_m.option.enableAirborneAsbestos.@Tooltip", "Воздействие возможно только внутри видимых облаков hbm_m. Ношение, добыча и обработка обычного асбеста безопасны.");
                add("text.autoconfig.hbm_m.option.enableMOTD.@Tooltip", "Приветствие при входе в мир и уведомление, если на Modrinth есть более новая версия мода");
                add("text.autoconfig.hbm_m.option.usePrismSystem.@Tooltip", "Использовать систему PRISM для радиации в чанках (WIP)");

                add("text.autoconfig.hbm_m.option.maxPlayerRad.@Tooltip", "Максимальная радиация, которую может накопить игрок");
                add("text.autoconfig.hbm_m.option.radDecay.@Tooltip", "Скорость распада радиации у игрока за тик");
                add("text.autoconfig.hbm_m.option.radDamage.@Tooltip", "Урон за тик при превышении порога");
                add("text.autoconfig.hbm_m.option.radDamageThreshold.@Tooltip", "Игрок начинает получать урон выше этого значения");
                add("text.autoconfig.hbm_m.option.radSickness.@Tooltip", "Порог для эффекта тошноты");
                add("text.autoconfig.hbm_m.option.radWater.@Tooltip", "Порог для негативного эффекта воды (WIP)");
                add("text.autoconfig.hbm_m.option.radConfusion.@Tooltip", "Порог для эффекта замешательства (WIP)");
                add("text.autoconfig.hbm_m.option.radBlindness.@Tooltip", "Порог для эффекта слепоты");

                add("text.autoconfig.hbm_m.option.radiationPixelEffect.enableRadiationPixelEffect.@Tooltip", "Включает/выключает эффект случайных мерцающих пикселей на экране, когда игрок подвергается радиационному облучению.");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelEffectThreshold.@Tooltip", "Минимальный уровень входящей радиации (в RAD/с), при котором начинает появляться эффект визуальных помех.");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelMaxIntensityRad.@Tooltip", "Уровень входящей радиации (в RAD/с), при котором эффект помех достигает своей максимальной силы (максимальное количество пикселей).");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelEffectMaxDots.@Tooltip", "Максимальное количество пикселей, которое может одновременно находиться на экране при пиковой интенсивности эффекта. Влияет на производительность на слабых системах.");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelEffectGreenChance.@Tooltip", "Вероятность (от 0.0 до 1.0), что новый появившийся пиксель будет зеленым, а не белым. Например, 0.1 = 10% шанс.");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelMinLifetime.@Tooltip", "Минимальное время (в тиках), которое один пиксель будет оставаться на экране. 20 тиков = 1 секунда.");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelMaxLifetime.@Tooltip", "Максимальное время (в тиках), которое один пиксель будет оставаться на экране. Для каждого пикселя выбирается случайное значение между минимальным и максимальным временем жизни.");
                add("text.autoconfig.hbm_m.option.infoToastOffsetX", "Положение подсказки: отступ слева");
                add("text.autoconfig.hbm_m.option.infoToastOffsetY", "Положение подсказки: отступ сверху");
                add("text.autoconfig.hbm_m.option.infoToastOffsetX.@Tooltip", "Расстояние от левого края экрана.");
                add("text.autoconfig.hbm_m.option.infoToastOffsetY.@Tooltip", "Расстояние от верхнего края экрана.");

                add("text.autoconfig.hbm_m.option.maxRad.@Tooltip", "Максимальная радиация в чанке");
                add("text.autoconfig.hbm_m.option.fogRad.@Tooltip", "Порог радиации для появления тумана (WIP)");
                add("text.autoconfig.hbm_m.option.fogCh.@Tooltip", "Шанс появления тумана (WIP)");
                add("text.autoconfig.hbm_m.option.radChunkDecay.@Tooltip", "Скорость распада радиации в чанке");
                add("text.autoconfig.hbm_m.option.radChunkSpreadFactor.@Tooltip", "Сколько радиации распространяется на соседние чанки");
                add("text.autoconfig.hbm_m.option.radSpreadThreshold.@Tooltip", "Ниже этого значения радиация не распространяется");
                add("text.autoconfig.hbm_m.option.minRadDecayAmount.@Tooltip", "Минимальный распад радиации за тик в чанке");
                add("text.autoconfig.hbm_m.option.radSourceInfluenceFactor.@Tooltip", "Влияние источников радиации на чанк.");
                add("text.autoconfig.hbm_m.option.radRandomizationFactor.@Tooltip", "Фактор рандомизации радиации в чанке");

                add("text.autoconfig.hbm_m.option.modelUpdateDistance.@Tooltip", "Дистанция для рендеринга динамических частей .obj моделей (в чанках)");
                add("text.autoconfig.hbm_m.option.modelStaticRenderDistance.@Tooltip", "Дистанция для рендеринга статических частей .obj моделей (в чанках)");
                add("text.autoconfig.hbm_m.option.enableMissileNetworkTrack.@Tooltip", "Включите это, если хотите чтобы сервер отсылал всем клиентам пакеты с местоположением баллистических ракет, чтобы их было видно ЗА ванильной дальностью прорисовки.");
                add("text.autoconfig.hbm_m.option.enableOcclusionCulling.@Tooltip", "Включить куллинг моделей (выключите, если ваши модели рендерятся некорректно)");
                add("text.autoconfig.hbm_m.option.useInstancedStaticRendering.@Tooltip", "Использовать батчинговый рендер для частей obj. Сильно повышает производительность рендеринга в бесшейдерном режиме, при проблемах отключите.");
                add("text.autoconfig.hbm_m.option.useSlicedLight.@Tooltip", "16 зондов освещения вместо 8 углов — лучше на высоких башнях. Несовместимо с MDI: при включении части снова рисуются отдельными instanced draw. После смены — F3+T.");
                add("text.autoconfig.hbm_m.option.useMultiDrawIndirect.@Tooltip", "Один glMultiDrawElementsIndirect на кадр вместо многих instanced draw (без shader pack). Выигрыш заметен при большом числе одинаковых машин. Не работает с sliced light и GPU bone skinning.");

                add("text.autoconfig.hbm_m.option.vatsRenderDistanceChunks.@Tooltip", "Дальность отрисовки полосок здоровья мобов (чанки). Больше значение - дальше видно, но выше нагрузка.");

                add("text.autoconfig.hbm_m.option.enableDebugRender.@Tooltip", "Показывать отладочный оверлей радиации в чанках (F3)");
                add("text.autoconfig.hbm_m.option.debugRenderTextSize.@Tooltip", "Размер текста для отладочного оверлея");
                add("text.autoconfig.hbm_m.option.debugRenderDistance.@Tooltip", "Дальность отладочного рендеринга (чанки)");
                add("text.autoconfig.hbm_m.option.debugRenderInSurvival.@Tooltip", "Показывать отладочный рендер в режиме выживания");
                add("text.autoconfig.hbm_m.option.enableDebugLogging.@Tooltip", "Если выключено, будет активно глубокое логгирование игровых событий. Не стоит включать, если не испытываете проблем");

                // ── Недостающие категории и опции (weapons / machines / nukes / explosions / пробелы rendering) ──
                add("text.autoconfig.hbm_m.category.weapons", "Оружие");
                add("text.autoconfig.hbm_m.category.machines", "Станки и механизмы");
                add("text.autoconfig.hbm_m.category.nukes", "Ядерка");
                add("text.autoconfig.hbm_m.category.explosions", "Взрывчатка");

                add("text.autoconfig.hbm_m.option.dropSingularity", "Сингулярность при падении предмета");
                add("text.autoconfig.hbm_m.option.dropSingularity.@Tooltip", "Создаёт сингулярность/чёрную дыру при падении предмета-сингулярности (WeaponConfig.dropSing).");
                add("text.autoconfig.hbm_m.option.dropCell", "Антиматерия при падении ячейки");
                add("text.autoconfig.hbm_m.option.dropCell.@Tooltip", "Вызывает аннигиляционный взрыв при падении антиматериальной ячейки/пеллета (WeaponConfig.dropCell).");

                add("text.autoconfig.hbm_m.option.machineRadar", "Радар");
                add("text.autoconfig.hbm_m.option.machineRadar.generateChunks", "Генерировать чанки");
                add("text.autoconfig.hbm_m.option.machineRadar.generateChunks.@Tooltip", "Если включено, радар принудительно прогружает/генерирует сканируемые чанки.");
                add("text.autoconfig.hbm_m.option.frackingTower", "Фрекинговая вышка");
                add("text.autoconfig.hbm_m.option.frackingTower.maxPower", "Макс. энергия");
                add("text.autoconfig.hbm_m.option.frackingTower.maxPower.@Tooltip", "Максимальный запас энергии фрекинговой вышки.");
                add("text.autoconfig.hbm_m.option.frackingTower.consumption", "Потребление энергии");
                add("text.autoconfig.hbm_m.option.frackingTower.consumption.@Tooltip", "Энергия, потребляемая за одну операцию.");
                add("text.autoconfig.hbm_m.option.frackingTower.solutionRequired", "Требуется раствора");
                add("text.autoconfig.hbm_m.option.frackingTower.solutionRequired.@Tooltip", "Расход фрекингового раствора (мБ) за операцию.");
                add("text.autoconfig.hbm_m.option.frackingTower.delay", "Задержка операции");
                add("text.autoconfig.hbm_m.option.frackingTower.delay.@Tooltip", "Тиков между операциями фрекинга.");
                add("text.autoconfig.hbm_m.option.frackingTower.oilPerDeposit", "Нефть на месторождение");
                add("text.autoconfig.hbm_m.option.frackingTower.oilPerDeposit.@Tooltip", "Нефть (мБ) с обычного месторождения.");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerDepositMin", "Мин. газа на месторождение");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerDepositMin.@Tooltip", "Минимум газа (мБ) с обычного месторождения.");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerDepositMax", "Макс. газа на месторождение");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerDepositMax.@Tooltip", "Максимум газа (мБ) с обычного месторождения.");
                add("text.autoconfig.hbm_m.option.frackingTower.drainChance", "Шанс истощения");
                add("text.autoconfig.hbm_m.option.frackingTower.drainChance.@Tooltip", "Шанс (0–1), что операция истощает месторождение.");
                add("text.autoconfig.hbm_m.option.frackingTower.oilPerBedrockDeposit", "Нефть на бедрок-месторождение");
                add("text.autoconfig.hbm_m.option.frackingTower.oilPerBedrockDeposit.@Tooltip", "Нефть (мБ) с бедрок-месторождения.");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerBedrockDepositMin", "Мин. газа на бедрок-месторождение");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerBedrockDepositMin.@Tooltip", "Минимум газа (мБ) с бедрок-месторождения.");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerBedrockDepositMax", "Макс. газа на бедрок-месторождение");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerBedrockDepositMax.@Tooltip", "Максимум газа (мБ) с бедрок-месторождения.");
                add("text.autoconfig.hbm_m.option.frackingTower.destructionRange", "Радиус разрушения");
                add("text.autoconfig.hbm_m.option.frackingTower.destructionRange.@Tooltip", "Радиус взрыва при разрушении фрекинговой вышки.");

                add("text.autoconfig.hbm_m.option.gadgetRadius", "Радиус «Gadget»");
                add("text.autoconfig.hbm_m.option.gadgetRadius.@Tooltip", "Радиус взрыва «Gadget».");
                add("text.autoconfig.hbm_m.option.boyRadius", "Радиус «Little Boy»");
                add("text.autoconfig.hbm_m.option.boyRadius.@Tooltip", "Радиус взрыва «Little Boy».");
                add("text.autoconfig.hbm_m.option.manRadius", "Радиус «Fat Man»");
                add("text.autoconfig.hbm_m.option.manRadius.@Tooltip", "Радиус взрыва «Fat Man».");
                add("text.autoconfig.hbm_m.option.mikeRadius", "Радиус «Ivy Mike»");
                add("text.autoconfig.hbm_m.option.mikeRadius.@Tooltip", "Радиус взрыва «Ivy Mike».");
                add("text.autoconfig.hbm_m.option.tsarRadius", "Радиус «Царь-бомбы»");
                add("text.autoconfig.hbm_m.option.tsarRadius.@Tooltip", "Радиус взрыва «Царь-бомбы».");
                add("text.autoconfig.hbm_m.option.prototypeRadius", "Радиус «Prototype»");
                add("text.autoconfig.hbm_m.option.prototypeRadius.@Tooltip", "Радиус взрыва «Prototype».");
                add("text.autoconfig.hbm_m.option.fleijaRadius", "Радиус «F.L.E.I.J.A.»");
                add("text.autoconfig.hbm_m.option.fleijaRadius.@Tooltip", "Радиус взрыва «F.L.E.I.J.A.».");
                add("text.autoconfig.hbm_m.option.soliniumRadius", "Радиус «Solinium»");
                add("text.autoconfig.hbm_m.option.soliniumRadius.@Tooltip", "Радиус взрыва солиниевого заряда (blue rinse).");
                add("text.autoconfig.hbm_m.option.n2Radius", "Радиус N2-мины");
                add("text.autoconfig.hbm_m.option.n2Radius.@Tooltip", "Радиус взрыва N2-мины.");
                add("text.autoconfig.hbm_m.option.missileRadius", "Радиус ядерной ракеты");
                add("text.autoconfig.hbm_m.option.missileRadius.@Tooltip", "Радиус взрыва ядерной баллистической ракеты.");
                add("text.autoconfig.hbm_m.option.mirvRadius", "Радиус РГЧ (MIRV)");
                add("text.autoconfig.hbm_m.option.mirvRadius.@Tooltip", "Радиус взрыва боеголовки типа MIRV.");
                add("text.autoconfig.hbm_m.option.fatmanRadius", "Радиус гранатомёта «Fatman»");
                add("text.autoconfig.hbm_m.option.fatmanRadius.@Tooltip", "Радиус взрыва мини-ядерки гранатомёта «Fatman Launcher».");
                add("text.autoconfig.hbm_m.option.nukaRadius", "Радиус «Nuka»-гранаты");
                add("text.autoconfig.hbm_m.option.nukaRadius.@Tooltip", "Радиус взрыва «Nuka»-гранаты.");
                add("text.autoconfig.hbm_m.option.aSchrabRadius", "Радиус антишрабидия");
                add("text.autoconfig.hbm_m.option.aSchrabRadius.@Tooltip", "Радиус взрыва упавшего антишрабидия.");

                add("text.autoconfig.hbm_m.option.mk5TickTimeMs", "Время тика MK5 (мс)");
                add("text.autoconfig.hbm_m.option.mk5TickTimeMs.@Tooltip", "Минимум миллисекунд на тик для обработки чанков взрывом MK5.");
                add("text.autoconfig.hbm_m.option.blastSpeed", "Скорость взрыва");
                add("text.autoconfig.hbm_m.option.blastSpeed.@Tooltip", "Базовая скорость взрыва MK3/Tom (блоков/тик).");
                add("text.autoconfig.hbm_m.option.falloutRangePercent", "Радиус осадков (%)");
                add("text.autoconfig.hbm_m.option.falloutRangePercent.@Tooltip", "Радиус зоны радиоактивных осадков в % от базового радиуса взрыва.");
                add("text.autoconfig.hbm_m.option.falloutDelay", "Задержка осадков");
                add("text.autoconfig.hbm_m.option.falloutDelay.@Tooltip", "Сколько тиков ждать перед следующим расчётом чанка осадков.");
                add("text.autoconfig.hbm_m.option.enableChunkLoading", "Прогрузка чанков");
                add("text.autoconfig.hbm_m.option.enableChunkLoading.@Tooltip", "Разрешает процедурным взрывам удерживать центральный чанк загруженным и генерировать новые чанки.");
                add("text.autoconfig.hbm_m.option.explosionAlgorithm", "Алгоритм взрыва");
                add("text.autoconfig.hbm_m.option.explosionAlgorithm.@Tooltip", "0 = Legacy, 1 = Threaded DDA, 2 = Threaded DDA с накоплением урона.");
                add("text.autoconfig.hbm_m.option.enableCraterBiomes", "Биомы кратеров");
                add("text.autoconfig.hbm_m.option.enableCraterBiomes.@Tooltip", "Превращает кратер от ядерного взрыва в радиоактивные биомы кратеров.");
                add("text.autoconfig.hbm_m.option.craterBiomeInnerRad", "RAD/s внутреннего биома кратера");
                add("text.autoconfig.hbm_m.option.craterBiomeInnerRad.@Tooltip", "RAD/s для игрока внутри биома inner_crater.");
                add("text.autoconfig.hbm_m.option.craterBiomeRad", "RAD/s биома кратера");
                add("text.autoconfig.hbm_m.option.craterBiomeRad.@Tooltip", "RAD/s для игрока внутри биома crater.");
                add("text.autoconfig.hbm_m.option.craterBiomeOuterRad", "RAD/s внешнего биома кратера");
                add("text.autoconfig.hbm_m.option.craterBiomeOuterRad.@Tooltip", "RAD/s для игрока внутри биома outer_crater.");
                add("text.autoconfig.hbm_m.option.craterBiomeWaterMult", "Множитель осадков в воде");
                add("text.autoconfig.hbm_m.option.craterBiomeWaterMult.@Tooltip", "Множитель RAD/s в биомах кратера, когда игрок в воде или под дождём.");
                add("text.autoconfig.hbm_m.option.limitExplosionLifespan", "Лимит жизни взрыва");
                add("text.autoconfig.hbm_m.option.limitExplosionLifespan.@Tooltip", "Сколько секунд невыгруженный взрыв может просуществовать. 0 = без лимита.");

                // Rendering — недостающие опции трекинга ракет и instanced-рендера
                add("text.autoconfig.hbm_m.option.enableMissileNetworkTrack", "Отслеживать ракеты по сети");
                add("text.autoconfig.hbm_m.option.missileTrackMaxRangeBlocks", "Макс. дальность трекинга ракет (блоки)");
                add("text.autoconfig.hbm_m.option.missileTrackMaxRangeBlocks.@Tooltip", "Максимальное расстояние (в блоках), на котором ракеты синхронизируются по сети. 0 = без лимита.");
                add("text.autoconfig.hbm_m.option.missileTrackInterval", "Интервал трекинга ракет");
                add("text.autoconfig.hbm_m.option.missileTrackInterval.@Tooltip", "Как часто (в тиках) позиции ракет отправляются клиентам.");
                add("text.autoconfig.hbm_m.option.instanceVboOrphanBeforeUpload", "Orphaning instance VBO");
                add("text.autoconfig.hbm_m.option.instanceVboOrphanBeforeUpload.@Tooltip", "Перед заливкой instance VBO вызывать glBufferData(NULL) того же размера, чтобы драйвер не синхронизировался с предыдущим кадром. Отключайте только при проблемах.");
                add("text.autoconfig.hbm_m.option.gpuBoneSkinning", "GPU bone skinning");
                add("text.autoconfig.hbm_m.option.gpuBoneSkinning.@Tooltip", "Считать матрицы base×part на GPU для продвинутого сборщика (только vanilla; под Iris/Oculus — отдельный путь).");
                add("text.autoconfig.hbm_m.option.mdiDebugLogDispatch", "Лог MDI-диспетча");
                add("text.autoconfig.hbm_m.option.mdiDebugLogDispatch.@Tooltip", "Писать одну строку INFO на каждый MDI-dispatch (число sub-draw, инстансов, атлас).");
                add("text.autoconfig.hbm_m.option.mdiVerboseSubdraws", "Подробный лог MDI");
                add("text.autoconfig.hbm_m.option.mdiVerboseSubdraws.@Tooltip", "Доп. строка INFO на каждую MDI-команду (тег части, baseInstance и т.д.).");
                add("text.autoconfig.hbm_m.option.maxInstancedInstancesPerPart", "Макс. инстансов на часть");
                add("text.autoconfig.hbm_m.option.maxInstancedInstancesPerPart.@Tooltip", "Максимум инстансов на одну OBJ-часть для instanced-рендера. Большие поля машин требуют 4096+.");

                // FSB ARMOR TOOLTIPS
                add("tooltip.hbm_m.fsb_bonus", "Бонусы полного набора брони:");
                add("tooltip.hbm_m.fsb_resistances", "Сопротивления при полном наборе брони:");
                add("tooltip.hbm_m.res.fire", "Огню");
                add("tooltip.hbm_m.res.phys", "Физическому");
                add("tooltip.hbm_m.res.expl", "Взрывам");
                add("tooltip.hbm_m.res.fall", "Падению");
                add("tooltip.hbm_m.res.proj", "Лазерам");
                add("tooltip.hbm_m.res.other", "Прочему");
                add("armor.fsb.geigerCounter", "Звуковой счётчик Гейгера");
                add("armor.fsb.geigerHUD", "HUD счётчика Гейгера");
                add("armor.fsb.vats", "Детектор врагов");
                add("armor.fsb.thermalVision", "Тепловизор");
                add("armor.fsb.hardLanding", "Жёсткая посадка");
                add("armor.fsb.stepSize", "Шаг: %d");
                add("armor.fsb.dash", "Дополнительных рывков: %d");
                break;
            
            case "en_us":

                // Missile prototype + shared missile strings
                add("item.hbm_m.missile_test", "Test Ballistic Missile");
                add("item.hbm_m.missile_abm", "Anti Ballistic Missile");
                add("item.hbm_m.missile_micro", "Micro-Nuclear Missile");
                add("item.hbm_m.missile_schrabidium", "Schrabidium Missile");
                add("item.hbm_m.missile_bhole", "Black Hole Missile");
                add(ModItems.BLACK_HOLE.get(), "Miniature Black Hole");
                add("death.attack.black_hole", "%1$s was spaghettified.");
                add("item.hbm_m.missile_taint", "Taint Missile");
                add("item.hbm_m.missile_emp", "EMP Missile");
                add("item.hbm_m.missile_generic", "Generic Missile");
                add("item.hbm_m.missile_incendiary", "Incendiary Missile");
                add("item.hbm_m.missile_cluster", "Cluster Missile");
                add("item.hbm_m.missile_buster", "Bunker Buster Missile");
                add("item.hbm_m.missile_decoy", "Decoy Missile");
                add("item.hbm_m.missile_stealth", "Stealth Missile");
                add("item.hbm_m.missile_strong", "Strong Missile");
                add("item.hbm_m.missile_incendiary_strong", "Strong Incendiary Missile");
                add("item.hbm_m.missile_cluster_strong", "Strong Cluster Missile");
                add("item.hbm_m.missile_buster_strong", "Strong Bunker Buster Missile");
                add("item.hbm_m.missile_emp_strong", "Strong EMP Missile");
                add("item.hbm_m.missile_burst", "Burst Missile");
                add("item.hbm_m.missile_inferno", "Inferno Missile");
                add("item.hbm_m.missile_rain", "Rain Missile");
                add("item.hbm_m.missile_drill", "Drill Missile");
                add("item.hbm_m.missile_shuttle", "Shuttle Missile");
                add("item.hbm_m.missile_nuclear", "Atlas Nuclear Missile");
                add("item.hbm_m.missile_nuclear_cluster", "Nuclear Cluster Missile");
                add("item.hbm_m.missile_volcano", "Volcano Missile");
                add("item.hbm_m.missile_doomsday", "Doomsday Missile");
                add("item.hbm_m.missile_doomsday_rusted", "Rusted Doomsday Missile");
                add("item.hbm_m.missile.tier.tier0", "Missile: Tier 0");
                add("item.hbm_m.missile.tier.tier1", "Missile: Tier 1");
                add("item.hbm_m.missile.tier.tier2", "Missile: Tier 2");
                add("item.hbm_m.missile.tier.tier3", "Missile: Tier 3");
                add("item.hbm_m.missile.tier.tier4", "Missile: Tier 4");
                add("item.hbm_m.missile.desc.notLaunchable", "Cannot be launched from pad");
                add("item.hbm_m.missile.desc.fuel", "Fuel");
                add("item.hbm_m.missile.desc.fuelCapacity", "Fuel capacity");
                add("item.hbm_m.missile.desc.padFluidsRequired", "Load the required fuel and oxidizer into the launch pad tanks");
                add("item.hbm_m.missile.fuel.solid.prefueled", "Solid fuel (pre-fueled)");
                add("item.hbm_m.missile.fuel.ethanol_peroxide", "Ethanol + peroxide");
                add("item.hbm_m.missile.fuel.kerosene_peroxide", "Kerosene + peroxide");
                add("item.hbm_m.missile.fuel.kerosene_loxy", "Kerosene + liquid oxygen");
                add("item.hbm_m.missile.fuel.jetfuel_loxy", "Jet fuel + liquid oxygen");

                // TABS
                add("itemGroup.hbm_m.ntm_resources_tab", "NTM Ingots and Resources");
                add("itemGroup.hbm_m.ntm_fuel_tab", "NTM Fuel and Machine Components");
                add("itemGroup.hbm_m.ntm_templates_tab", "NTM Templates");
                add("itemGroup.hbm_m.ntm_ores_tab", "NTM Ores and Blocks");
                add("itemGroup.hbm_m.ntm_machines_tab", "NTM Machines");
                add("itemGroup.hbm_m.ntm_bombs_tab", "NTM Bombs");
                add("itemGroup.hbm_m.ntm_missiles_tab", "NTM Missiles and Satellites");
                add("itemGroup.hbm_m.ntm_weapons_tab", "NTM Weapons and Turrets");
                add("itemGroup.hbm_m.ntm_consumables_tab", "NTM Consumables and Equipment");
                add("itemGroup.hbm_m.ntm_dev_tab", "Dev Items");
                add("itemGroup.hbm_m.ntm_spareparts_tab", "NTM Spare Parts");
                add("itemGroup.hbm_m.ntm_instruments_tab", "NTM Instruments");
                add("itemGroup.hbm_m.ntm_building_tab", "NTM Building Blocks");

                add(ModBlocks.NUKE_FAT_MAN.get(), "Fat Man");
                add(ModItems.NUKE_PROTOTYPE.get(), "Prototype");
                add(ModBlocks.NUKE_GADGET.get(), "The Gadget");
                add(ModBlocks.NUKE_BOY.get(), "Little Boy");
                add(ModBlocks.NUKE_MIKE.get(), "Ivy Mike");
                add(ModBlocks.NUKE_TSAR.get(), "Tsar Bomba");
                add(ModBlocks.NUKE_CUSTOM.get(), "Custom Nuke");
                add(ModBlocks.NUKE_FLEIJA.get(), "F.L.E.I.J.A.");
                add("container.hbm_m.nuke_prototype", "Prototype");
                add("container.hbm_m.data_driven_bomb", "Nuclear Weapon Components");
                add("gui.hbm_m.bomb.armed", "ARMED - %s ticks");
                add("gui.hbm_m.bomb.safe", "SAFE");
                add("message.hbm_m.bomb_disarmed", "Bomb safely disarmed");
                add(ModItems.IGNITER.get(), "Igniter");
                add(ModItems.CELL_SAS3.get(), "SA-S3 Fuel Cell");
                add(ModItems.ROD_QUAD_LEAD.get(), "Quad Lead Rod");
                add(ModItems.ROD_QUAD_NP237.get(), "Quad Np-237 Rod");
                add(ModItems.ROD_QUAD_URANIUM.get(), "Quad Uranium Rod");
                add(ModItems.FAT_MAN_EXPLOSIVE.get(), "Array of First-Generation High-Explosive Lenses");
                add(ModItems.FAT_MAN_IGNITER.get(), "Bomb Firing Unit");
                add(ModItems.FAT_MAN_CORE.get(), "Plutonium Core");
                add("container.hbm_m.nuke_fat_man", "Fat Man");
                // GUI tooltip (mirrors desc.gui.nukeMan.desc, 1.7.10): header + per-line list
                add("gui.hbm_m.nuke_fat_man.requires", "Requires:");
                add("gui.hbm_m.nuke_fat_man.line_lenses", " * 4 Arrays of First-Generation High-Explosive Lenses");
                add("gui.hbm_m.nuke_fat_man.line_core", " * Plutonium Core");
                add("gui.hbm_m.nuke_fat_man.line_igniter", " * Bomb Firing Unit");
                // Item tooltip for the lenses (mirrors early_explosive_lenses.desc, 1.7.10)
                add("tooltip.hbm_m.fat_man_explosive.desc1", "Assembly of 8 high-explosive lenses with an aluminium");
                add("tooltip.hbm_m.fat_man_explosive.desc2", "pusher, duraluminium shell, and bridgewire detonators.");
                // EQUIPMENT
                add("item.hbm_m.alloy_sword", "Alloy Sword");
                add("item.hbm_m.alloy_pickaxe", "Alloy Pickaxe");
                add("item.hbm_m.alloy_axe", "Alloy Axe");
                add("item.hbm_m.alloy_hoe", "Alloy Hoe");
                add("item.hbm_m.alloy_shovel", "Alloy Shovel");

                add("item.hbm_m.meteorite_sword", "Meteorite Sword");
                add("item.hbm_m.meteorite_sword_seared", "Seared Meteorite Sword");

                add("item.hbm_m.steel_sword", "Steel Sword");
                add("item.hbm_m.steel_pickaxe", "Steel Pickaxe");
                add("item.hbm_m.steel_axe", "Steel Axe");
                add("item.hbm_m.steel_hoe", "Steel Hoe");
                add("item.hbm_m.steel_shovel", "Steel Shovel");

                add("gui.hbm_m.energy", "Energy: %s/%s HE");
                add("gui.hbm_m.burn_time", "Burn time: %s%%");
                add("container.hbm_m.gas_centrifuge", "Gas Centrifuge");
                add("desc.gui.gasCent.enrichment", "Enrichment");
                add("desc.gui.gasCent.output", "Output");
                add("pseudofluid.hbm_m.none", "None");
                add("pseudofluid.hbm_m.nuf6", "UF6 (natural)");
                add("pseudofluid.hbm_m.leuf6", "UF6 (low-enriched)");
                add("pseudofluid.hbm_m.meuf6", "UF6 (mid-enriched)");
                add("pseudofluid.hbm_m.heuf6", "UF6 (highly-enriched)");
                add("pseudofluid.hbm_m.pf6", "PuF6 (enriched)");
                add("pseudofluid.hbm_m.mud", "WATZ Sludge");
                add("pseudofluid.hbm_m.mud_heavy", "WATZ Sludge (concentrated)");
                add("jei.hbm_m.gas_centrifuge.info", "Requires %s centrifuge(s)");
                add("jei.hbm_m.gas_centrifuge.info_high_speed", "Requires %s centrifuge(s) (high-speed)");
                add("gui.launchPad.notReady", "Not ready");
                add("gui.launchPad.loading", "Loading...");
                add("gui.launchPad.ready", "Ready");
                add("container.launchPad", "Launch Pad");
                add("container.launchPadLarge", "Large Launch Pad");
                add("container.launchPadRusted", "Rusted Launch Pad");
                add("container.hbm_m.shredder", "Shredder");
                add("gui.hbm_m.shredder.blade_warning.title", "Blades missing!");
                add("gui.hbm_m.shredder.blade_warning.desc", "Install or repair the shredder blades.");
                add("item.hbm_m.titanium_sword", "Titanium Sword");
                add("item.hbm_m.titanium_pickaxe", "Titanium Pickaxe");
                add("item.hbm_m.drill_titanium", "Titanium Drill");
                add("item.hbm_m.titanium_axe", "Titanium Axe");
                add("item.hbm_m.titanium_hoe", "Titanium Hoe");
                add("item.hbm_m.titanium_shovel", "Titanium Shovel");

                add("item.hbm_m.starmetal_sword", "Starmetal Sword");
                add("item.hbm_m.starmetal_pickaxe", "Starmetal Pickaxe");
                add("item.hbm_m.starmetal_axe", "Starmetal Axe");
                add("item.hbm_m.starmetal_hoe", "Starmetal Hoe");
                add("item.hbm_m.starmetal_shovel", "Starmetal Shovel");

                // ARMOR

                add("item.hbm_m.alloy_helmet", "Alloy Helmet");
                add("item.hbm_m.alloy_chestplate", "Alloy Chestplate");
                add("item.hbm_m.alloy_leggings", "Alloy Leggings");
                add("item.hbm_m.alloy_boots", "Alloy Boots");

                add("item.hbm_m.cobalt_helmet", "Cobalt Helmet");
                add("item.hbm_m.cobalt_chestplate", "Cobalt Chestplate");
                add("item.hbm_m.cobalt_leggings", "Cobalt Leggings");
                add("item.hbm_m.cobalt_boots", "Cobalt Boots");

                add("item.hbm_m.titanium_helmet", "Titanium Helmet");
                add("item.hbm_m.titanium_chestplate", "Titanium Chestplate");
                add("item.hbm_m.titanium_leggings", "Titanium Leggings");
                add("item.hbm_m.titanium_boots", "Titanium Boots");

                add("item.hbm_m.security_helmet", "Security Helmet");
                add("item.hbm_m.security_chestplate", "Security Chestplate");
                add("item.hbm_m.security_leggings", "Security Leggings");
                add("item.hbm_m.security_boots", "Security Boots");

                add("item.hbm_m.steel_helmet", "Steel Helmet");
                add("item.hbm_m.steel_chestplate", "Steel Chestplate");
                add("item.hbm_m.steel_leggings", "Steel Leggings");
                add("item.hbm_m.steel_boots", "Steel Boots");

                add("item.hbm_m.asbestos_helmet", "Fire Proximity Helmet");
                add("item.hbm_m.asbestos_chestplate", "Fire Proximity Chestplate");
                add("item.hbm_m.asbestos_leggings", "Fire Proximity Leggings");
                add("item.hbm_m.asbestos_boots", "Fire Proximity Boots");

                add("item.hbm_m.hazmat_helmet", "Hazmat Helmet");
                add("item.hbm_m.hazmat_chestplate", "Hazmat Chestplate");
                add("item.hbm_m.hazmat_leggings", "Hazmat Leggings");
                add("item.hbm_m.hazmat_boots", "Hazmat Boots");

                add("item.hbm_m.liquidator_helmet", "Liquidator Suit Helmet");
                add("item.hbm_m.liquidator_chestplate", "Liquidator Suit Chestplate");
                add("item.hbm_m.liquidator_leggings", "Liquidator Suit Leggings");
                add("item.hbm_m.liquidator_boots", "Liquidator Suit Boots");

                add("item.hbm_m.paa_helmet", "PaA Battle Hazmat Suit Helmet");
                add("item.hbm_m.paa_chestplate", "PaA Battle Hazmat Suit Chestplate");
                add("item.hbm_m.paa_leggings", "PaA Battle Hazmat Suit Leggings");
                add("item.hbm_m.paa_boots", "PaA Battle Hazmat Suit Boots");

                add("item.hbm_m.starmetal_helmet", "Starmetal Helmet");
                add("item.hbm_m.starmetal_chestplate", "Starmetal Chestplate");
                add("item.hbm_m.starmetal_leggings", "Starmetal Leggings");
                add("item.hbm_m.starmetal_boots", "Starmetal Boots");

                add(ModItems.T51_HELMET.get(), "T-51b Power Armor Helmet");
                add(ModItems.T51_CHESTPLATE.get(), "T-51b Power Armor Chestplate");
                add(ModItems.T51_LEGGINGS.get(), "T-51b Power Armor Leggings");
                add(ModItems.T51_BOOTS.get(), "T-51b Power Armor Boots");

                add(ModItems.AJR_HELMET.get(), "Steel Ranger Helmet");
                add(ModItems.AJR_CHESTPLATE.get(), "Steel Ranger Chestplate");
                add(ModItems.AJR_LEGGINGS.get(), "Steel Ranger Leggings");
                add(ModItems.AJR_BOOTS.get(), "Steel Ranger Boots");

                add(ModItems.AJRO_HELMET.get(), "AJR Power Armor Helmet");
                add(ModItems.AJRO_CHESTPLATE.get(), "AJR Power Armor Chestplate");
                add(ModItems.AJRO_LEGGINGS.get(), "AJR Power Armor Leggings");
                add(ModItems.AJRO_BOOTS.get(), "AJR Power Armor Boots");

                add(ModItems.BISMUTH_HELMET.get(), "Bismuth Armor Helmet");
                add(ModItems.BISMUTH_CHESTPLATE.get(), "Bismuth Armor Chestplate");
                add(ModItems.BISMUTH_LEGGINGS.get(), "Bismuth Armor Leggings");
                add(ModItems.BISMUTH_BOOTS.get(), "Bismuth Armor Boots");

                add(ModItems.DNT_HELMET.get(), "DNT Nano Suit Helmet");
                add(ModItems.DNT_CHESTPLATE.get(), "DNT Nano Suit Chestplate");
                add(ModItems.DNT_LEGGINGS.get(), "DNT Nano Suit Leggings");
                add(ModItems.DNT_BOOTS.get(), "DNT Nano Suit Boots");


                // ITEMS
                add(ModItems.CANNED_ASBESTOS.get(), "Canned Asbestos");
                add(ModItems.CANNED_ASS.get(), "Canned Ass Meat");
                add(ModItems.CANNED_BARK.get(), "Canned Bark");
                add(ModItems.CANNED_BEEF.get(), "Canned Beef");
                add(ModItems.CANNED_BHOLE.get(), "Canned Black Hole");
                add("item.hbm_m.canned_bhole.desc", "Made from actual singularities. No, really.");
                add(ModItems.CANNED_CHEESE.get(), "Canned Cheese");
                add(ModItems.CANNED_CHINESE.get(), "Canned Chinese");
                add(ModItems.CANNED_DIESEL.get(), "Canned Diesel");
                add(ModItems.CANNED_FIST.get(), "Canned Fist");
                add(ModItems.CANNED_FRIED.get(), "Canned Fried");
                add(ModItems.CANNED_HOTDOGS.get(), "Canned Hotdogs");
                add(ModItems.CANNED_JIZZ.get(), "Mystery Canned Item");
                add(ModItems.CANNED_KEROSENE.get(), "Canned Kerosene");
                add(ModItems.CANNED_LEFTOVERS.get(), "Canned Leftovers");
                add(ModItems.CANNED_MILK.get(), "Canned Milk");
                add(ModItems.CANNED_MYSTERY.get(), "Canned Mystery");
                add(ModItems.CANNED_NAPALM.get(), "Canned Napalm");
                add(ModItems.CANNED_OIL.get(), "Canned Oil");
                add(ModItems.CANNED_PASHTET.get(), "Canned Pate");
                add(ModItems.CANNED_PIZZA.get(), "Canned Pizza");
                add(ModItems.CANNED_RECURSION.get(), "Canned Recursion");
                add(ModItems.CANNED_SPAM.get(), "Canned Spam");
                add(ModItems.CANNED_STEW.get(), "Canned Stew");
                add(ModItems.CANNED_TOMATO.get(), "Canned Tomato");
                add(ModItems.CANNED_TUNA.get(), "Canned Tuna");
                add(ModItems.CANNED_TUBE.get(), "Canned Tube");
                add(ModItems.CANNED_YOGURT.get(), "Canned Yogurt");
                add(ModItems.CAN_BEPIS.get(), "Can of Bepis");
                add(ModItems.CAN_BREEN.get(), "Can of Breen");
                add(ModItems.CAN_CREATURE.get(), "Can of Creature");
                add(ModItems.CAN_EMPTY.get(), "Empty Can");
                add(ModItems.CAN_KEY.get(), "Can Key");
                add(ModItems.CAN_LUNA.get(), "Can of Luna");
                add(ModItems.CAN_MRSUGAR.get(), "Can of Mrsugar");
                add(ModItems.CAN_MUG.get(), "Can of Mug");
                add(ModItems.CAN_OVERCHARGE.get(), "Can of Overcharge");
                add(ModItems.CAN_REDBOMB.get(), "Can of Redbomb");
                add(ModItems.CAN_SMART.get(), "Can of Smart");


                add(ModItems.BATTERY_POTATO.get(), "Potato Battery");
                add(ModItems.BATTERY.get(), "Battery");
                add(ModItems.BATTERY_RED_CELL.get(), "Red Energy Cell");
                add(ModItems.BATTERY_RED_CELL_6.get(), "Red Energy Cell x6");
                add(ModItems.BATTERY_RED_CELL_24.get(), "Red Energy Cell x24");
                add(ModItems.BATTERY_ADVANCED.get(), "Advanced Battery");
                add(ModItems.BATTERY_ADVANCED_CELL.get(), "Advanced Energy Cell");
                add(ModItems.BATTERY_ADVANCED_CELL_4.get(), "Advanced Energy Cell x4");
                add(ModItems.BATTERY_ADVANCED_CELL_12.get(), "Advanced Energy Cell x12");
                add(ModItems.BATTERY_LITHIUM.get(), "Lithium Battery");
                add(ModItems.BATTERY_LITHIUM_CELL.get(), "Lithium Energy Cell");
                add(ModItems.BATTERY_LITHIUM_CELL_3.get(), "Lithium Energy Cell x3");
                add(ModItems.BATTERY_LITHIUM_CELL_6.get(), "Lithium Energy Cell x6");
                add(ModItems.BATTERY_SCHRABIDIUM.get(), "Schrabidium Battery");
                add(ModItems.BATTERY_SCHRABIDIUM_CELL.get(), "Schrabidium Energy Cell");
                add(ModItems.BATTERY_SCHRABIDIUM_CELL_2.get(), "Schrabidium Energy Cell x2");
                add(ModItems.BATTERY_SCHRABIDIUM_CELL_4.get(), "Schrabidium Energy Cell x4");
                add(ModItems.BATTERY_SPARK.get(), "Spark Battery");
                add(ModItems.BATTERY_TRIXITE.get(), "Trixite Battery");
                add(ModItems.BATTERY_SPARK_CELL_6.get(), "Spark Energy Cell x6");
                add(ModItems.BATTERY_SPARK_CELL_25.get(), "Spark Energy Cell x25");
                add(ModItems.BATTERY_SPARK_CELL_100.get(), "Spark Energy Cell x100");
                add(ModItems.BATTERY_SPARK_CELL_1000.get(), "Spark Energy Cell x1000");
                add(ModItems.BATTERY_SPARK_CELL_2500.get(), "Spark Energy Cell x2500");
                add(ModItems.BATTERY_SPARK_CELL_10000.get(), "Spark Energy Cell x10000");
                add(ModItems.BATTERY_SPARK_CELL_POWER.get(), "Spark Power Cell");

                add(ModItems.WIRE_RED_COPPER.get(), "Red Copper Wire");
                add(ModItems.WIRE_COPPER.get(), "Copper Wire");
                add(ModItems.WIRE_ALUMINIUM.get(), "Aluminium Wire");
                add(ModItems.WIRE_GOLD.get(), "Golden Wire");
                add(ModItems.WIRE_TUNGSTEN.get(), "Tungsten Wire");
                add(ModItems.WIRE_MAGNETIZED_TUNGSTEN.get(), "Magnetized Tungsten Wire");
                add(ModItems.WIRE_FINE.get(), "Fine Wire");
                add(ModItems.WIRE_CARBON.get(), "Lead Wire");
                add(ModItems.WIRE_SCHRABIDIUM.get(), "Shrabidium Wire");
                add(ModItems.WIRE_ADVANCED_ALLOY.get(), "Advanced Alloy Wire");

                add(ModItems.STAMP_STONE_FLAT.get(), "Stone Flat Stamp");
                add(ModItems.STAMP_STONE_PLATE.get(), "Stone Plate Stamp");
                add(ModItems.STAMP_STONE_WIRE.get(), "Stone Wire Stamp");
                add(ModItems.STAMP_STONE_CIRCUIT.get(), "Stone Circuit Stamp");
                add(ModItems.STAMP_IRON_FLAT.get(), "Iron Flat Stamp");
                add(ModItems.STAMP_IRON_PLATE.get(), "Iron Plate Stamp");
                add(ModItems.STAMP_IRON_WIRE.get(), "Iron Wire Stamp");
                add(ModItems.STAMP_IRON_CIRCUIT.get(), "Iron Circuit Stamp");
                add(ModItems.STAMP_STEEL_FLAT.get(), "Steel Flat Stamp");
                add(ModItems.STAMP_STEEL_PLATE.get(), "Steel Plate Stamp");
                add(ModItems.STAMP_STEEL_WIRE.get(), "Steel Wire Stamp");
                add(ModItems.STAMP_STEEL_CIRCUIT.get(), "Steel Circuit Stamp");
                add(ModItems.STAMP_TITANIUM_FLAT.get(), "Titanium Flat Stamp");
                add(ModItems.STAMP_TITANIUM_PLATE.get(), "Titanium Plate Stamp");
                add(ModItems.STAMP_TITANIUM_WIRE.get(), "Titanium Wire Stamp");
                add(ModItems.STAMP_TITANIUM_CIRCUIT.get(), "Titanium Circuit Stamp");
                add(ModItems.STAMP_OBSIDIAN_FLAT.get(), "Obsidian Flat Stamp");
                add(ModItems.STAMP_OBSIDIAN_PLATE.get(), "Obsidian Plate Stamp");
                add(ModItems.STAMP_OBSIDIAN_WIRE.get(), "Obsidian Wire Stamp");
                add(ModItems.STAMP_OBSIDIAN_CIRCUIT.get(), "Obsidian Circuit Stamp");
                add(ModItems.STAMP_DESH_FLAT.get(), "Desh Flat Stamp");
                add(ModItems.STAMP_DESH_PLATE.get(), "Desh Plate Stamp");
                add(ModItems.STAMP_DESH_WIRE.get(), "Desh Wire Stamp");
                add(ModItems.STAMP_DESH_CIRCUIT.get(), "Desh Circuit Stamp");
                add(ModItems.STAMP_DESH_9.get(), "Desh 9mm Stamp");
                add(ModItems.STAMP_DESH_44.get(), "Desh .44 Magnum Stamp");
                add(ModItems.STAMP_DESH_50.get(), "Desh .50 BMG Stamp");
                add(ModItems.STAMP_DESH_357.get(), "Desh .357 Magnum Stamp");
                add(ModItems.STAMP_IRON_357.get(), "Iron .357 Magnum Stamp");
                add(ModItems.STAMP_IRON_44.get(), "Iron .44 Magnum Stamp");
                add(ModItems.STAMP_IRON_50.get(), "Iron .50 BMG Stamp");
                add(ModItems.STAMP_IRON_9.get(), "Iron 9mm Stamp");


                add(ModItems.QUANTUM_CHIP.get(), "Quantum Chip");
                add(ModItems.QUANTUM_CIRCUIT.get(), "Quantum Circuit");
                add(ModItems.QUANTUM_COMPUTER.get(), "Quantum Computer");
                add(ModItems.RBMK_FUEL_DRX.get(), "DRX Fuel Rod");
                add(ModItems.SILICON_CIRCUIT.get(), "Silicone Circuit");
                add(ModItems.BISMOID_CHIP.get(), "Bismoid Chip");
                add(ModItems.BISMOID_CIRCUIT.get(), "Bismoid Circuit");
                add(ModItems.CONTROLLER_CHASSIS.get(), "Controller Chassis");
                add(ModItems.CONTROLLER.get(), "Controller");
                add(ModItems.CONTROLLER_ADVANCED.get(), "Controller Advanced");
                add(ModItems.CAPACITOR_BOARD.get(), "Capacitor Board");
                add(ModItems.CAPACITOR_TANTALUM.get(), "Tantalum Capacitor");
                add(ModItems.ANALOG_CIRCUIT.get(), "Analog Circuit");
                add(ModItems.INTEGRATED_CIRCUIT.get(), "Integrated Circuit");
                add(ModItems.ADVANCED_CIRCUIT.get(), "Advancer Circuit");
                add(ModItems.MICROCHIP.get(), "Microchip");
                add(ModItems.ATOMIC_CLOCK.get(), "Atomic Clock");
                add(ModItems.VACUUM_TUBE.get(), "Vacuum Tube");
                add(ModItems.CAPACITOR.get(), "Capacitor");
                add(ModItems.CENTRIFUGE_ELEMENT.get(), "Centrifuge Element");
                add(ModItems.PCB.get(), "PCB");
                add(ModItems.STRAWBERRY.get(), "Strawberry");


                add(ModItems.BATTLE_GEARS.get(), "Battle Gears");
                add(ModItems.BATTLE_CASING.get(), "Battle Casing");
                add(ModItems.BATTLE_COUNTER.get(), "Battle Counter");
                add(ModItems.BATTLE_SENSOR.get(), "Battle Sensor");
                add(ModItems.BATTLE_MODULE.get(), "Battle Module");
                add(ModItems.METAL_ROD.get(), "Metal Rod");
                

                add(ModItems.GRENADE.get(), "Bouncing Grenade");
                add(ModItems.GRENADEHE.get(), "Powerful Bouncing Grenade");
                add(ModItems.GRENADEFIRE.get(), "Fire Bouncing Grenade");
                add(ModItems.GRENADESLIME.get(), "Bouncy Bouncing Grenade");
                add(ModItems.GRENADESMART.get(), "Smart Bouncing Grenade");

                add(ModItems.GRENADE_IF.get(), "IF Grenade");

                add("item.hbm_m.geiger_counter", "Geiger Counter");
                add("item.hbm_m.dosimeter", "Dosimeter");
                add(ModItems.DIGAMMA_DIAGNOSTIC.get(), "Digamma Diagnostic");
                add("item.hbm_m.battery_creative", "Creative Battery");
                add("tooltip.hbm_m.creative_battery_desc","Provides an infinite amount of power");
                add("tooltip.hbm_m.creative_battery_flavor","To infinity... and beyond!!");
                add("item.hbm_m.blueprint_folder", "Blueprint Folder");
                add("item.hbm_m.blueprint_folder.named", "Machine Template Folder");
                add("item.hbm_m.blueprint_folder.empty", "Empty folder");
                add("item.hbm_m.blueprint_folder.obsolete", "Folder is Deprecated (Group was removed)");
                add("item.hbm_m.blueprint_folder.desc", "Insert into Assembly Machine to unlock recipes");
                add("item.hbm_m.blueprint_folder.recipes", "Contains recipes:");
                add("gui.hbm_m.recipe_from_group", "From Group:");

                add("item.hbm_m.heart_piece", "Heart Piece");
                add(ModItems.HEART_CONTAINER.get(), "Heart Container");
                add(ModItems.HEART_BOOSTER.get(), "Heart Booster");
                add(ModItems.HEART_FAB.get(), "Heart of Darkness");
                add(ModItems.BLACK_DIAMOND.get(), "Black Diamond");

                add(ModItems.GHIORSIUM_CLADDING.get(), "Ghiorsium Cladding");
                add(ModItems.DESH_CLADDING.get(), "Desh Cladding");
                add(ModItems.RUBBER_CLADDING.get(), "Rubber Cladding");
                add(ModItems.LEAD_CLADDING.get(), "Lead Cladding");
                add(ModItems.PAINT_CLADDING.get(), "Lead Paint");

                add("item.hbm_m.radaway", "Radaway");
                add("effect.hbm_m.radaway", "Radiation cleansing");
                add("sounds.hbm_m.radaway_use", "Use of radaway");

                add(ModItems.TEMPLATE_FOLDER.get(), "Template Folder");
                add("jei.hbm_m.template_folder.title", "Template Folder");
                add("jei.hbm_m.template_folder.select_stamp", "Right-click the folder and select the stamp. The folder is reusable.");
                add("jei.hbm_m.template_folder.select_product", "Right-click the folder and pick the item. The folder is reusable.");
                add(ModItems.ASSEMBLY_TEMPLATE.get(), "Assembly Template: %s");
                add("tooltip.hbm_m.template_broken", "Broken template");
                add("tooltip.hbm_m.created_with_template_folder", "Created via Template Folder");
                add("tooltip.hbm_m.output", "Output: ");
                add("tooltip.hbm_m.input", "Input: ");
                add("tooltip.hbm_m.production_time", "Production time:");
                add("tooltip.hbm_m.seconds", "seconds");
                add("tooltip.hbm_m.energy_consumption", "Energy Consumption:");
                add("tooltip.hbm_m.tags", "Тags (OreDict):");
                add("item.hbm_m.template_folder.desc", "Machine Templates: Paper + Dye$Fluid IDs: Iron Plate + Dye$Press Stamps: Flat Stamp$Siren Tracks: Insulator + Steel Plate");
                add("desc.gui.template", "Insert Assembly Template");
                add("desc.gui.assembler.warning", "No valid template!");
                add("desc.gui.upgrade", "Upgrades");
                add("desc.gui.upgrade.speed", "Speed: -25% time per level");
                add("desc.gui.upgrade.power", "Power: -25% consumption per level");
                add("desc.gui.upgrade.effectiveness", "Effectiveness: free craft chance");
                add("desc.gui.upgrade.afterburner", "Afterburner: additional effects");
                add("desc.gui.upgrade.overdrive", "Overdrive: x2 cycles per tick per level");

                // Upgrade items
                add("item.hbm_m.upgrade_speed_1", "Speed Upgrade Mk.I");
                add("item.hbm_m.upgrade_speed_2", "Speed Upgrade Mk.II");
                add("item.hbm_m.upgrade_speed_3", "Speed Upgrade Mk.III");
                add("item.hbm_m.upgrade_effect_1", "Effectiveness Upgrade Mk.I");
                add("item.hbm_m.upgrade_effect_2", "Effectiveness Upgrade Mk.II");
                add("item.hbm_m.upgrade_effect_3", "Effectiveness Upgrade Mk.III");
                add("item.hbm_m.upgrade_power_1", "Power Upgrade Mk.I");
                add("item.hbm_m.upgrade_power_2", "Power Upgrade Mk.II");
                add("item.hbm_m.upgrade_power_3", "Power Upgrade Mk.III");
                add("item.hbm_m.upgrade_fortune_1", "Fortune Upgrade Mk.I");
                add("item.hbm_m.upgrade_fortune_2", "Fortune Upgrade Mk.II");
                add("item.hbm_m.upgrade_fortune_3", "Fortune Upgrade Mk.III");
                add("item.hbm_m.upgrade_afterburn_1", "Afterburner Upgrade Mk.I");
                add("item.hbm_m.upgrade_afterburn_2", "Afterburner Upgrade Mk.II");
                add("item.hbm_m.upgrade_afterburn_3", "Afterburner Upgrade Mk.III");
                add("item.hbm_m.upgrade_overdrive_1", "Overdrive Upgrade Mk.I");
                add("item.hbm_m.upgrade_overdrive_2", "Overdrive Upgrade Mk.II");
                add("item.hbm_m.upgrade_overdrive_3", "Overdrive Upgrade Mk.III");

                // Upgrade tooltips
                add("tooltip.hbm_m.upgrade.type.speed", "Speed: increases processing speed, increases power consumption");
                add("tooltip.hbm_m.upgrade.type.effect", "Effectiveness: increases range/effect");
                add("tooltip.hbm_m.upgrade.type.power", "Power: reduces energy consumption");
                add("tooltip.hbm_m.upgrade.type.fortune", "Fortune: increases output yield");
                add("tooltip.hbm_m.upgrade.type.afterburn", "Afterburner: adds additional effects");
                add("tooltip.hbm_m.upgrade.type.overdrive", "Overdrive: extreme speed boost at high cost");
                add("tooltip.hbm_m.upgrade.tier", "Tier: %d");

                // === ИНСТРУМЕНТЫ И УСТРОЙСТВА ===
                add("tooltip.hbm_m.crowbar.line1", "Tool for prying open containers.");
                add("tooltip.hbm_m.crowbar.line2", "Opens crates on right-click");
                add("tooltip.hbm_m.defuser.line1", "Right-click a dud to disarm it and recover its materials");
                add("tooltip.hbm_m.power_armor.charging", "Charge every piece with an HBM or Forge Energy charger");
                add("jei.hbm_m.limestone_uses", "Limestone: crush a lump in crafting, or shred a stratum for 4 powders. One powder and 3 clay balls make 4 cement. Mix cement, sand, gravel and a water bucket into concrete; the chemical plant uses cement more efficiently. Slag blocks shred into 4 cement.");
                add("jei.hbm_m.mineral_uses", "Hematite gives iron, malachite gives copper, and bauxite gives aluminum. Smelt for one ingot or shred for two powders. Both stratum variants work. With Tinkers' Construct installed, melt these strata and cast the metal into ingots; use fuel hot enough for the metal.");
                add("tooltip.hbm_m.power_armor.set", "Bonuses need a matching charged set; physical plating works without power");
                add("jei.hbm_m.dud_salvage", "Right-click a dud with a defuser. Nuclear dud: 4 plutonium billets and 8 TNT balls. Salted dud: 2 billets, 8 TNT balls and 8 raw cobalt. Conventional dud: 8 steel plates and 16 TNT balls. Salvage drops beside the dud; handle radioactive plutonium with protection.");
                add("jei.hbm_m.salvaged_nuclear_fuel", "Load the nuclear dud's 8 TNT balls and 4 plutonium billets directly into a Custom Nuke. Nuclear reactions need at least 8 TNT balls (16 explosive points). Alternatively, centrifuge each billet into 5 Pu-239 nuggets and 1 Pu-240 nugget. Craft 9 Pu-239 nuggets into an ingot for a nuclear module. Pu-239 and U-235 ingots also load directly; natural uranium does not.");
                add("tooltip.hbm_m.defuser.line2", "RMB on a compatible device to disarm");
                add("tooltip.hbm_m.mine.line1", "Can be defused");
                add("tooltip.hbm_m.naval_mine.line1", "Explodes on contact with a player");
                add("tooltip.hbm_m.gigadet.line1", "Was made for fun");
                

                add("tooltip.hbm_m.nuclear_charge.line1", "High-yield nuclear weapon!");
                add("tooltip.hbm_m.nuclear_charge.line2", "At the moment, this is the");
                add("tooltip.hbm_m.nuclear_charge.line3", "most destructive block in our mod.");
                add("tooltip.hbm_m.nuclear_charge.line4", "If the crater loaded incorrectly");
                add("tooltip.hbm_m.nuclear_charge.line5", "or without biomes, restart the world.");

                add("tooltip.hbm_m.mine_nuke.line1", "Nuclear weapon!");
                add("tooltip.hbm_m.mine_nuke.line2", "Blast radius: 35 meters");
                add("tooltip.hbm_m.mine_nuke.line3", "Can be defused");

                add("tooltip.hbm_m.dudnuke.line1", "High-yield nuclear weapon!");
                add("tooltip.hbm_m.dudnuke.line4", "If the crater loaded incorrectly");
                add("tooltip.hbm_m.dudnuke.line5", "or without biomes, restart the world");
                add("tooltip.hbm_m.dudnuke.line6", "Can be defused");

                add("tooltip.hbm_m.dudsalted.line1", "High-yield nuclear weapon!");
                add("tooltip.hbm_m.dudsalted.line4", "If the crater loaded incorrectly");
                add("tooltip.hbm_m.dudsalted.line5", "or without biomes, restart the world");
                add("tooltip.hbm_m.dudsalted.line6", "Can be defused");

                add("tooltip.hbm_m.dudfugas.line1", "High-yield explosion!");
                add("tooltip.hbm_m.dudfugas.line6", "Can be defused");

// ДЕТОНАТОР
                add("tooltip.hbm_m.detonator.target", "Target: ");
                add("tooltip.hbm_m.detonator.no_target", "No target");
                add("tooltip.hbm_m.detonator.right_click", "RMB - Activate");
                add("tooltip.hbm_m.detonator.shift_right_click", "Shift+RMB - Set target");

// СКАНЕР КЛАСТЕРОВ
                add("tooltip.hbm_m.depth_ores_scanner.scans_chunks", "Scans chunks for");
                add("tooltip.hbm_m.depth_ores_scanner.deep_clusters", "depth clusters beneath the player");
                add("tooltip.hbm_m.depth_ores_scanner.depth_warning", "works at depth -30 and below!");
                add("tooltip.hbm_m.explosion_defense.unbreakable", "§6Blast Resistance: §cUNBREAKABLE§r");
                add("tooltip.hbm_m.explosion_defense.value", "§6Blast Resistance: §e%s§r");
                add("tooltip.hbm_m.radiation_shielding", "Radiation shielding: %s%%");
                add("tooltip.hbm_m.radiation_shielding_double_slab", "Radiation shielding when doubled: %s%%");

                add("tooltip.hbm_m.airstrike.common", "Calls an airstrike at the target point");
                add("tooltip.hbm_m.airstrike.normal", "Rain of random grenades");
                add("tooltip.hbm_m.airstrike.heavy", "3 powerful high-explosive bombs");
                add("tooltip.hbm_m.airstrike.agent", "Chemical weapon 'Agent Orange'");
                add("tooltip.hbm_m.airstrike.nuke", "1 tactical nuclear bomb");

                add("message.hbm_m.airstrike.not_loaded", "Target chunk not loaded!");
                add("message.hbm_m.airstrike.called", "Airstrike called at coordinates: %d, %d, %d");
                add("message.hbm_m.airstrike.no_target", "No target block in sight!");
// DEPTH ORES SCANNER (сообщения)
                add("message.hbm_m.depth_ores_scanner.invalid_height", "Scanner works only at height -30 or below!");
                add("message.hbm_m.depth_ores_scanner.directly_below", "Depth cluster directly below us!");
                add("message.hbm_m.depth_ores_scanner.in_chunk", "Depth cluster found in our chunk!");
                add("message.hbm_m.depth_ores_scanner.adjacent_chunk", "Depth cluster found in adjacent chunk!");
                add("message.hbm_m.depth_ores_scanner.none_found", "No depth clusters found nearby");

// ДЕТЕКТОР НЕФТИ (тултип)
                add("tooltip.hbm_m.oil_detector.scans_chunks", "Scans chunks for");
                add("tooltip.hbm_m.oil_detector.oil_deposits", "oil deposits beneath the player");

// ДЕТЕКТОР НЕФТИ (сообщения использования)
                add("message.hbm_m.oil_detector.directly_below", "Oil deposits directly below us!");
                add("message.hbm_m.oil_detector.in_chunk", "Oil found in our chunk!");
                add("message.hbm_m.oil_detector.adjacent_chunk", "Oil deposits found in adjacent chunk!");
                add("message.hbm_m.oil_detector.none_found", "No oil deposits found nearby");

// MULTI DETONATOR TOOLTIPS
                add("tooltip.hbm_m.multi_detonator.active_point", "➤ %s:");
                add("tooltip.hbm_m.multi_detonator.point_set", " %s:");
                add("tooltip.hbm_m.multi_detonator.coordinates", "   %d, %d, %d");
                add("tooltip.hbm_m.multi_detonator.point_empty", "○ Point %d:");
                add("tooltip.hbm_m.multi_detonator.not_set", "   Not set");
                add("tooltip.hbm_m.multi_detonator.key_r", "R - open menu");
                add("tooltip.hbm_m.multi_detonator.shift_rmb", "Shift+RMB - save to active point");
                add("tooltip.hbm_m.multi_detonator.rmb_activate", "RMB - activate active point");

// MULTI DETONATOR MESSAGES
                add("message.hbm_m.multi_detonator.position_saved", "Position '%s' saved: %d, %d, %d");
                add("message.hbm_m.multi_detonator.no_coordinates", "No coordinates set!");
                add("message.hbm_m.multi_detonator.point_not_set", "Point %d not set!");
                add("message.hbm_m.multi_detonator.chunk_not_loaded", "Position not loaded!");
                add("message.hbm_m.multi_detonator.activated", "%s activated!");
                add("message.hbm_m.multi_detonator.activation_error", "Activation error!");
                add("message.hbm_m.multi_detonator.incompatible_block", "Block incompatible!");

                add("message.hbm_m.detonator.saved", "Position saved: %d, %d, %d");
                add("message.hbm_m.detonator.pos_not_compatible", "Position incompatible or not loaded");
                add("message.hbm_m.detonator.activated", "Activated!");
// RANGE DETONATOR
                add("tooltip.hbm_m.range_detonator.desc", "Activates compatible blocks");
                add("tooltip.hbm_m.range_detonator.hint", "along a ray up to 256 blocks.");
                add("message.hbm_m.range_detonator.pos_not_loaded", "Position incompatible or not loaded");
                add("message.hbm_m.range_detonator.activated", "Successfully activated");


                add("tooltip.hbm_m.grenade_nuc.line1", "Nuclear weapon!");
                add("tooltip.hbm_m.grenade_nuc.line2", "Blast radius: 25 meters");
                add("tooltip.hbm_m.grenade_nuc.line3", "Fuse time: 7s");
                add("tooltip.hbm_m.detminer.line1", "Does not damage entities or players");
                add("tooltip.hbm_m.detminer.line4", "Allows mining depth ores and stone");


                add("tooltip.hbm_m.grenade.common.line1", "Hand grenade");

                add("tooltip.hbm_m.grenade.smart.line2", "Detonates on direct hit with an entity");
                add("tooltip.hbm_m.grenade.fire.line2", "Leaves fire after detonation");
                add("tooltip.hbm_m.grenade.slime.line2", "Bounces strongly off surfaces");
                add("tooltip.hbm_m.grenade.standard.line2", "Weak fragmentation blast");
                add("tooltip.hbm_m.grenade.he.line2", "Enhanced high-explosive blast");
                add("tooltip.hbm_m.grenade.default.line2", "Throw it and watch it boom!");

                add("tooltip.hbm_m.grenade_if.common.line1", "IF-Grenade");

                add("tooltip.hbm_m.grenade_if.he.line2", "Powerful high-explosive blast");
                add("tooltip.hbm_m.grenade_if.slime.line2", "Bounces strongly off surfaces");
                add("tooltip.hbm_m.grenade_if.fire.line2", "Leaves fire after detonation");
                add("tooltip.hbm_m.grenade_if.standard.line2", "Standard timed explosion");
                add("tooltip.hbm_m.grenade_if.default.line2", "Throw it and wait for the boom");

                add("tooltip.hbm_m.depthstone.line1", "Can be mined or destroyed only by explosion!");
                add("tooltip.hbm_m.depthstone.line4", "Use Det Miner to safe-mine depth ores");

                add(ModItems.CRT_DISPLAY.get(), "CRT");
                add(ModItems.MAGNETRON.get(), "Magnetron");
                add(ModItems.TURBINE_TITANIUM.get(), "Titanium Turbine");
                add(ModBlocks.DEPTH_STONE.get(), "Depth Stone");
                add(ModBlocks.DEPTH_CINNABAR.get(), "Deep Cinnabar Ore");
                add(ModBlocks.DEPTH_IRON.get(), "Deep Iron Ore");
                add(ModBlocks.DEPTH_ZIRCONIUM.get(), "Deep Zirconium Ore");
                add(ModBlocks.DEPTH_BORAX.get(), "Deep Borax Ore");
                add(ModBlocks.DEPTH_TUNGSTEN.get(), "Deep Tungsten Ore");
                add(ModBlocks.DEPTH_TITANIUM.get(), "Deep Titanium Ore");
                add(ModBlocks.BEDROCK_OIL.get(), "Bedrock Oil");
                add(ModBlocks.BURNED_GRASS.get(), "Burned Grass");
                add(ModBlocks.WASTE_PLANKS.get(), "Burned Planks");
                add(ModBlocks.WASTE_LOG.get(), "Burned Log");
                add(ModBlocks.CONCRETE_PILLAR.get(), "Concrete Pillar");
                add(ModBlocks.SELLAFIELD_SLAKED.get(), "Slaked Sellafield");
                add(ModBlocks.SELLAFIELD_SLAKED1.get(), "Slaked Sellafield I");
                add(ModBlocks.SELLAFIELD_SLAKED2.get(), "Slaked Sellafield II");
                add(ModBlocks.SELLAFIELD_SLAKED3.get(), "Slaked Sellafield III");
                add(ModBlocks.SELLAFIELD_BEDROCK.get(), "Sellafield Bedrock");
                add(ModBlocks.ORE_SELLAFIELD_DIAMOND.get(), "Sellafite Diamond Ore");
                add(ModBlocks.ORE_SELLAFIELD_EMERALD.get(), "Sellafite Emerald Ore");
                add(ModBlocks.ORE_SELLAFIELD_URANIUM_SCORCHED.get(), "Sellafite Scorched Uranium Ore");
                add(ModBlocks.ORE_SELLAFIELD_SCHRABIDIUM.get(), "Sellafite Schrabidium Ore");
                add(ModBlocks.ORE_SELLAFIELD_RADGEM.get(), "Sellafite Radgem Ore");
                add(ModItems.MOTOR_BISMUTH.get(), "Bismuth Motor");
                add(ModItems.MOTOR_DESH.get(), "Desh Motor");
                add(ModItems.MOTOR.get(), "Motor");
                add(ModBlocks.ASPHALT.get(), "Asphalt");
                add(ModBlocks.BARRICADE.get(), "Sand Barricade");
                add(ModBlocks.BASALT_BRICK.get(), "Basalt Bricks");
                add(ModBlocks.BASALT_POLISHED.get(), "Polished Basalt");
                add(ModBlocks.BRICK_BASE.get(), "Polished Bricks");
                add(ModBlocks.BRICK_DUCRETE.get(), "Ducrete Bricks");
                add(ModBlocks.BRICK_FIRE.get(), "Fire Bricks");
                add(ModBlocks.BRICK_LIGHT.get(), "Light Bricks");
                add(ModBlocks.BRICK_OBSIDIAN.get(), "Obsidian Bricks");
                add(ModBlocks.CONCRETE_ASBESTOS.get(), "Asbestos Concrete");
                add(ModBlocks.CONCRETE_BLACK.get(), "Black Concrete");
                add(ModBlocks.CONCRETE_BLUE.get(), "Blue Concrete");
                add(ModBlocks.CONCRETE_BROWN.get(), "Brown Concrete");
                add(ModBlocks.CONCRETE_COLORED_BRONZE.get(), "Bronze Concrete");
                add(ModBlocks.CONCRETE_COLORED_INDIGO.get(), "Indigo Concrete");
                add(ModBlocks.CONCRETE_COLORED_MACHINE.get(), "Concrete 'Machine'");
                add(ModBlocks.CONCRETE_COLORED_MACHINE_STRIPE.get(), "Striped Concrete 'Machine'");
                add(ModBlocks.CONCRETE_COLORED_PINK.get(), "Pink Concrete");
                add(ModBlocks.CONCRETE_COLORED_PURPLE.get(), "Purple Concrete");
                add(ModBlocks.CONCRETE_COLORED_SAND.get(), "Concrete 'Texas'");
                add(ModBlocks.CONCRETE_CYAN.get(), "Cyan Concrete");
                add(ModBlocks.CONCRETE_GRAY.get(), "Gray Concrete");
                add(ModBlocks.CONCRETE_GREEN.get(), "Green Concrete");
                add(ModBlocks.CONCRETE_LIGHT_BLUE.get(), "Light Blue Concrete");
                add(ModBlocks.CONCRETE_LIME.get(), "Lime Concrete");
                add(ModBlocks.CONCRETE_MAGENTA.get(), "Magenta Concrete");
                add(ModBlocks.CONCRETE_ORANGE.get(), "Orange Concrete");
                add(ModBlocks.CONCRETE_PINK.get(), "Pink Concrete");
                add(ModBlocks.CONCRETE_PURPLE.get(), "Purple Concrete");
                add(ModBlocks.CONCRETE_REBAR.get(), "Rough Concrete");
                add(ModBlocks.CONCRETE_REBAR_ALT.get(), "Rebar Concrete");
                add(ModBlocks.CONCRETE_RED.get(), "Red Concrete");
                add(ModBlocks.CONCRETE_SILVER.get(), "Silver Concrete");
                add(ModBlocks.CONCRETE_SUPER.get(), "Super Concrete");
                add(ModBlocks.CONCRETE_SUPER_BROKEN.get(), "Broken Super Concrete");
                add(ModBlocks.CONCRETE_SUPER_M0.get(), "Super Concrete M0");
                add(ModBlocks.CONCRETE_SUPER_M1.get(), "Super Concrete M1");
                add(ModBlocks.CONCRETE_SUPER_M2.get(), "Super Concrete M2");
                add(ModBlocks.CONCRETE_SUPER_M3.get(), "Super Concrete M3");
                add(ModBlocks.CONCRETE_TILE.get(), "Concrete Tile");
                add(ModBlocks.CONCRETE_TILE_TREFOIL.get(), "Marked Concrete Tile");
                add(ModBlocks.CONCRETE_WHITE.get(), "White Concrete");
                add(ModBlocks.CONCRETE_YELLOW.get(), "Yellow Concrete");
                add(ModBlocks.CONCRETE_FLAT.get(), "Flat Concrete");
                add(ModBlocks.DEPTH_BRICK.get(), "Depth Bricks");
                add(ModBlocks.DEPTH_NETHER_BRICK.get(), "Depth Nether Bricks");
                add(ModBlocks.DEPTH_NETHER_TILES.get(), "Depth Nether Tiles");
                add(ModBlocks.DEPTH_STONE_NETHER.get(), "Depth Nether Stone");
                add(ModBlocks.DEPTH_TILES.get(), "Depth Tiles");
                add(ModBlocks.GNEISS_BRICK.get(), "Gneiss Brick");
                add(ModBlocks.GNEISS_CHISELED.get(), "Chiseled Gneiss");
                add(ModBlocks.GNEISS_STONE.get(), "Graphite Slate");
                add(ModBlocks.GNEISS_TILE.get(), "Graphite Slate Tile");
                add(ModBlocks.METEOR.get(), "Meteor Block");
                add(ModBlocks.METEOR_BRICK.get(), "Meteor Bricks");
                add(ModBlocks.METEOR_BRICK_CHISELED.get(), "Chiseled Meteor Bricks");
                add(ModBlocks.METEOR_BRICK_CRACKED.get(), "Cracked Meteor Bricks");
                add(ModBlocks.METEOR_BRICK_MOSSY.get(), "Mossy Meteor Bricks");
                add(ModBlocks.METEOR_COBBLE.get(), "Meteor Cobble");
                add(ModBlocks.METEOR_CRUSHED.get(), "Crushed Meteor");
                add(ModBlocks.METEOR_PILLAR.get(), "Meteor Pillar");
                add(ModBlocks.METEOR_POLISHED.get(), "Polished Meteor");
                add(ModBlocks.METEOR_TREASURE.get(), "Meteor Treasure");
                add(ModBlocks.VINYL_TILE.get(), "Vinyl Tiles");
                add(ModBlocks.VINYL_TILE_SMALL.get(), "Small Vinyl Tiles");


                add(ModBlocks.CONCRETE_ASBESTOS_SLAB.get(), "Asbestos Concrete Slab");
                add(ModBlocks.CONCRETE_BLACK_SLAB.get(), "Black Concrete Slab");
                add(ModBlocks.CONCRETE_BLUE_SLAB.get(), "Blue Concrete Slab");
                add(ModBlocks.CONCRETE_BROWN_SLAB.get(), "Brown Concrete Slab");
                add(ModBlocks.CONCRETE_COLORED_BRONZE_SLAB.get(), "Bronze Concrete Slab");
                add(ModBlocks.CONCRETE_COLORED_INDIGO_SLAB.get(), "Indigo Concrete Slab");
                add(ModBlocks.CONCRETE_COLORED_MACHINE_SLAB.get(), "Concrete 'Machine' Slab");
                add(ModBlocks.CONCRETE_COLORED_PINK_SLAB.get(), "Pink Concrete Slab");
                add(ModBlocks.CONCRETE_COLORED_PURPLE_SLAB.get(), "Purple Concrete Slab");
                add(ModBlocks.CONCRETE_COLORED_SAND_SLAB.get(), "Concrete 'Texas' Slab");
                add(ModBlocks.CONCRETE_CYAN_SLAB.get(), "Cyan Concrete Slab");
                add(ModBlocks.CONCRETE_GRAY_SLAB.get(), "Gray Concrete Slab");
                add(ModBlocks.CONCRETE_GREEN_SLAB.get(), "Green Concrete Slab");
                add(ModBlocks.CONCRETE_LIGHT_BLUE_SLAB.get(), "Light Blue Concrete Slab");
                add(ModBlocks.CONCRETE_LIME_SLAB.get(), "Lime Concrete Slab");
                add(ModBlocks.CONCRETE_MAGENTA_SLAB.get(), "Magenta Concrete Slab");
                add(ModBlocks.CONCRETE_ORANGE_SLAB.get(), "Orange Concrete Slab");
                add(ModBlocks.CONCRETE_PINK_SLAB.get(), "Pink Concrete Slab");
                add(ModBlocks.CONCRETE_PURPLE_SLAB.get(), "Purple Concrete Slab");
                add(ModBlocks.CONCRETE_RED_SLAB.get(), "Red Concrete Slab");
                add(ModBlocks.CONCRETE_SILVER_SLAB.get(), "Silver Concrete Slab");
                add(ModBlocks.CONCRETE_WHITE_SLAB.get(), "White Concrete Slab");
                add(ModBlocks.CONCRETE_YELLOW_SLAB.get(), "Yellow Concrete Slab");
                add(ModBlocks.CONCRETE_SUPER_SLAB.get(), "Super Concrete Slab");
                add(ModBlocks.CONCRETE_SUPER_M0_SLAB.get(), "Super Concrete M0 Slab");
                add(ModBlocks.CONCRETE_SUPER_M1_SLAB.get(), "Super Concrete M1 Slab");
                add(ModBlocks.CONCRETE_SUPER_M2_SLAB.get(), "Super Concrete M2 Slab");
                add(ModBlocks.CONCRETE_SUPER_M3_SLAB.get(), "Super Concrete M3 Slab");
                add(ModBlocks.CONCRETE_SUPER_BROKEN_SLAB.get(), "Broken Super Concrete Slab");
                add(ModBlocks.CONCRETE_REBAR_SLAB.get(), "Rough Concrete Slab");
                add(ModBlocks.CONCRETE_FLAT_SLAB.get(), "Flat Concrete Slab");
                add(ModBlocks.CONCRETE_TILE_SLAB.get(), "Concrete Tile Slab");
                add(ModBlocks.DEPTH_BRICK_SLAB.get(), "Depth Bricks Slab");
                add(ModBlocks.DEPTH_TILES_SLAB.get(), "Depth Tiles Slab");
                add(ModBlocks.DEPTH_NETHER_BRICK_SLAB.get(), "Depth Nether Bricks Slab");
                add(ModBlocks.DEPTH_NETHER_TILES_SLAB.get(), "Depth Nether Tiles Slab");
                add(ModBlocks.GNEISS_TILE_SLAB.get(), "Graphite Slate Tile Slab");
                add(ModBlocks.GNEISS_BRICK_SLAB.get(), "Gneiss Brick Slab");
                add(ModBlocks.BRICK_BASE_SLAB.get(), "Polished Bricks Slab");
                add(ModBlocks.BRICK_LIGHT_SLAB.get(), "Light Bricks Slab");
                add(ModBlocks.BRICK_FIRE_SLAB.get(), "Fire Bricks Slab");
                add(ModBlocks.BRICK_OBSIDIAN_SLAB.get(), "Obsidian Bricks Slab");
                add(ModBlocks.VINYL_TILE_SLAB.get(), "Vinyl Tiles Slab");
                add(ModBlocks.VINYL_TILE_SMALL_SLAB.get(), "Small Vinyl Tiles Slab");
                add(ModBlocks.BRICK_DUCRETE_SLAB.get(), "Ducrete Bricks Slab");
                add(ModBlocks.ASPHALT_SLAB.get(), "Asphalt Slab");
                add(ModBlocks.BASALT_POLISHED_SLAB.get(), "Polished Basalt Slab");
                add(ModBlocks.BASALT_BRICK_SLAB.get(), "Basalt Bricks Slab");
                add(ModBlocks.METEOR_POLISHED_SLAB.get(), "Polished Meteor Slab");
                add(ModBlocks.METEOR_BRICK_SLAB.get(), "Meteor Bricks Slab");
                add(ModBlocks.METEOR_BRICK_CRACKED_SLAB.get(), "Cracked Meteor Bricks Slab");
                add(ModBlocks.METEOR_BRICK_MOSSY_SLAB.get(), "Mossy Meteor Bricks Slab");
                add(ModBlocks.METEOR_CRUSHED_SLAB.get(), "Crushed Meteor Slab");

                add(ModBlocks.CONCRETE_ASBESTOS_STAIRS.get(), "Asbestos Concrete Stairs");
                add(ModBlocks.CONCRETE_BLACK_STAIRS.get(), "Black Concrete Stairs");
                add(ModBlocks.CONCRETE_BLUE_STAIRS.get(), "Blue Concrete Stairs");
                add(ModBlocks.CONCRETE_BROWN_STAIRS.get(), "Brown Concrete Stairs");
                add(ModBlocks.CONCRETE_COLORED_BRONZE_STAIRS.get(), "Bronze Concrete Stairs");
                add(ModBlocks.CONCRETE_COLORED_INDIGO_STAIRS.get(), "Indigo Concrete Stairs");
                add(ModBlocks.CONCRETE_COLORED_MACHINE_STAIRS.get(), "Concrete 'Machine' Stairs");
                add(ModBlocks.CONCRETE_COLORED_PINK_STAIRS.get(), "Pink Concrete Stairs");
                add(ModBlocks.CONCRETE_COLORED_PURPLE_STAIRS.get(), "Purple Concrete Stairs");
                add(ModBlocks.CONCRETE_COLORED_SAND_STAIRS.get(), "Concrete 'Texas' Stairs");
                add(ModBlocks.CONCRETE_CYAN_STAIRS.get(), "Cyan Concrete Stairs");
                add(ModBlocks.CONCRETE_GRAY_STAIRS.get(), "Gray Concrete Stairs");
                add(ModBlocks.CONCRETE_GREEN_STAIRS.get(), "Green Concrete Stairs");
                add(ModBlocks.CONCRETE_LIGHT_BLUE_STAIRS.get(), "Light Blue Concrete Stairs");
                add(ModBlocks.CONCRETE_LIME_STAIRS.get(), "Lime Concrete Stairs");
                add(ModBlocks.CONCRETE_MAGENTA_STAIRS.get(), "Magenta Concrete Stairs");
                add(ModBlocks.CONCRETE_ORANGE_STAIRS.get(), "Orange Concrete Stairs");
                add(ModBlocks.CONCRETE_PINK_STAIRS.get(), "Pink Concrete Stairs");
                add(ModBlocks.CONCRETE_PURPLE_STAIRS.get(), "Purple Concrete Stairs");
                add(ModBlocks.CONCRETE_RED_STAIRS.get(), "Red Concrete Stairs");
                add(ModBlocks.CONCRETE_SILVER_STAIRS.get(), "Silver Concrete Stairs");
                add(ModBlocks.CONCRETE_WHITE_STAIRS.get(), "White Concrete Stairs");
                add(ModBlocks.CONCRETE_YELLOW_STAIRS.get(), "Yellow Concrete Stairs");
                add(ModBlocks.CONCRETE_SUPER_STAIRS.get(), "Super Concrete Stairs");
                add(ModBlocks.CONCRETE_SUPER_M0_STAIRS.get(), "Super Concrete M0 Stairs");
                add(ModBlocks.CONCRETE_SUPER_M1_STAIRS.get(), "Super Concrete M1 Stairs");
                add(ModBlocks.CONCRETE_SUPER_M2_STAIRS.get(), "Super Concrete M2 Stairs");
                add(ModBlocks.CONCRETE_SUPER_M3_STAIRS.get(), "Super Concrete M3 Stairs");
                add(ModBlocks.CONCRETE_SUPER_BROKEN_STAIRS.get(), "Broken Super Concrete Stairs");
                add(ModBlocks.CONCRETE_REBAR_STAIRS.get(), "Rough Concrete Stairs");
                add(ModBlocks.CONCRETE_FLAT_STAIRS.get(), "Flat Concrete Stairs");
                add(ModBlocks.CONCRETE_TILE_STAIRS.get(), "Concrete Tile Stairs");
                add(ModBlocks.DEPTH_BRICK_STAIRS.get(), "Depth Bricks Stairs");
                add(ModBlocks.DEPTH_TILES_STAIRS.get(), "Depth Tiles Stairs");
                add(ModBlocks.DEPTH_NETHER_BRICK_STAIRS.get(), "Depth Nether Bricks Stairs");
                add(ModBlocks.DEPTH_NETHER_TILES_STAIRS.get(), "Depth Nether Tiles Stairs");
                add(ModBlocks.GNEISS_TILE_STAIRS.get(), "Graphite Slate Tile Stairs");
                add(ModBlocks.GNEISS_BRICK_STAIRS.get(), "Gneiss Brick Stairs");
                add(ModBlocks.BRICK_BASE_STAIRS.get(), "Polished Bricks Stairs");
                add(ModBlocks.BRICK_LIGHT_STAIRS.get(), "Light Bricks Stairs");
                add(ModBlocks.BRICK_FIRE_STAIRS.get(), "Fire Bricks Stairs");
                add(ModBlocks.BRICK_OBSIDIAN_STAIRS.get(), "Obsidian Bricks Stairs");
                add(ModBlocks.VINYL_TILE_STAIRS.get(), "Vinyl Tiles Stairs");
                add(ModBlocks.VINYL_TILE_SMALL_STAIRS.get(), "Small Vinyl Tiles Stairs");
                add(ModBlocks.BRICK_DUCRETE_STAIRS.get(), "Ducrete Bricks Stairs");
                add(ModBlocks.ASPHALT_STAIRS.get(), "Asphalt Stairs");
                add(ModBlocks.BASALT_POLISHED_STAIRS.get(), "Polished Basalt Stairs");
                add(ModBlocks.BASALT_BRICK_STAIRS.get(), "Basalt Bricks Stairs");
                add(ModBlocks.METEOR_POLISHED_STAIRS.get(), "Polished Meteor Stairs");
                add(ModBlocks.METEOR_BRICK_STAIRS.get(), "Meteor Bricks Stairs");
                add(ModBlocks.METEOR_BRICK_CRACKED_STAIRS.get(), "Cracked Meteor Bricks Stairs");
                add(ModBlocks.METEOR_BRICK_MOSSY_STAIRS.get(), "Mossy Meteor Bricks Stairs");
                add(ModBlocks.METEOR_CRUSHED_STAIRS.get(), "Crushed Meteor Stairs");

                add(ModItems.COIL_TUNGSTEN.get(), "Heating Element");
                add(ModBlocks.CONVERTER_BLOCK.get(), "Energy Converter");
                add(ModBlocks.MACHINE_BATTERY_DINEUTRONIUM.get(), "Spark Battery");
                add(ModBlocks.MACHINE_BATTERY_SCHRABIDIUM.get(), "Shrabidium Battery");
                add(ModBlocks.MACHINE_BATTERY_LITHIUM.get(), "Lithium Battery");
                // en_us case

                add(ModItems.COIL_MAGNETIZED_TUNGSTEN_TORUS.get(), "Magnetized Tungsten Torus Coil");
                add(ModItems.COIL_MAGNETIZED_TUNGSTEN.get(), "Magnetized Tungsten Coil");
                add(ModItems.COIL_ADVANCED_ALLOY_TORUS.get(), "Advanced Alloy Torus Coil");
                add(ModItems.COIL_ADVANCED_ALLOY.get(), "Advanced Alloy Coil");
                add(ModItems.COIL_COPPER_TORUS.get(), "Copper Torus Coil");
                add(ModItems.COIL_COPPER.get(), "Copper Coil");

                add(ModItems.COIL_GOLD_TORUS.get(), "Golden Torus Coil");
                add(ModItems.COIL_GOLD.get(), "Golden Coil");

                add(ModItems.DUST.get(), "Dust");
                add(ModItems.DUST_TINY.get(), "Tiny Pile of Dust");
                add(ModItems.COAL_POWDER_TINY.get(), "Tiny Pile of Coal Powder");
                add(ModItems.SCRAP.get(), "Scrap");
                add("item.hbm_m.copper_powder", "Copper Powder");
                add("item.hbm_m.cs137_powder_tiny", "Tiny Cesium-137 Powder");
                add("item.hbm_m.diamond_powder", "Diamond Powder");
                add("item.hbm_m.emerald_powder", "Emerald Powder");
                add("item.hbm_m.fire_powder", "Fire Powder");
                add("item.hbm_m.fluid_barrel", "Fluid Barrel: %s");
                add("item.hbm_m.fluid_barrel.empty", "Empty Fluid Barrel");
                add("item.hbm_m.fluid_barrel_infinite", "Infinite Fluid Barrel");
                add(ModItems.PIPE_IRON.get(), "Iron Pipe");
                add(ModItems.PIPE_COPPER.get(), "Copper Pipe");
                add(ModItems.PIPE_GOLD.get(), "Gold Pipe");
                add(ModItems.PIPE_LEAD.get(), "Lead Pipe");
                add(ModItems.PIPE_STEEL.get(), "Steel Pipe");
                add(ModItems.PIPE_TUNGSTEN.get(), "Tungsten Pipe");
                add(ModItems.PIPE_TITANIUM.get(), "Titanium Pipe");
                add(ModItems.PIPE_ALUMINUM.get(), "Aluminum Pipe");
                add(ModItems.PIPE_DURA_STEEL.get(), "Dura Steel Pipe");
                add("item.hbm_m.fluid_identifier", "Multi Fluid Identifier: %s");
                add("item.hbm_m.fluid_identifier.none", "Multi Fluid Identifier");
                add("item.hbm_m.fluid_identifier.info", "Universal fluid identifier for:");
                add("item.hbm_m.fluid_identifier.info2", "Secondary type:");
                add("toast.hbm_m.fluid_identifier_active", "Current type: %s");
                add("item.hbm_m.bucket_crude_oil", "Crude Oil Bucket");
                add("item.hbm_m.inf_water", "Infinite Water Barrel");
                add("item.hbm_m.inf_water_mk2", "Infinite Water Barrel mk2");

                add("gui.hbm_m.fluid_tank.empty", "Empty");
                add("gui.hbm_m.fluid_tank.empty_locked", "Empty (tank type: %s)");
                add("gui.hbm_m.fluid_tank.empty_filter", "Empty (filter: %s)");
                add("gui.hbm_m.fluid_tank.filter_set", "Type set to %s!");
                add("gui.hbm_m.fluid_tank.mode.0", "Mode: Output only");
                add("gui.hbm_m.fluid_tank.mode.1", "Mode: Buffer");
                add("gui.hbm_m.fluid_tank.mode.2", "Mode: Input only");
                add("gui.hbm_m.fluid_tank.mode.3", "Mode: Disabled");
                add("gui.hbm_m.fluid_tank.pressure", "Pressure: %s PU");
                add("gui.hbm_m.fluid_tank.pressurized", "Pressurized — use a compressor!");
                add("gui.hbm_m.fluid_tank.hold_shift_more", "Hold <LSHIFT> for more info");
                add("fluid.hbm_m.trait.polluting", "[Polluting]");
                add("fluid.hbm_m.trait.polluting.when_spilled", "When spilled:");
                add("fluid.hbm_m.trait.polluting.when_burned", "When burned:");
                add("fluid.hbm_m.trait.polluting.line", "%s — %s");
                add("fluid.hbm_m.trait.heatable.thermal_capacity", "Thermal capacity: %s TU per %s mB");
                add("fluid.hbm_m.trait.efficiency_pct", "Efficiency: %s%%");
                add("fluid.hbm_m.trait.pwr_flux_multiplier", "[PWR flux moderator]");
                add("fluid.hbm_m.trait.core_flux_pct", "Core flux: %s%%");
                add("fluid.hbm_m.trait.pheromone_glyphid", "[Pheromones — glyphid]");
                add("fluid.hbm_m.trait.pheromone_modified", "[Pheromones — modified]");
                add("fluid.hbm_m.trait.toxin_header", "[Toxin]");
                add("fluid.hbm_m.trait.toxic_fumes", "Toxic fumes");
                add("fluid.hbm_m.toxin.chlorine.line1", "Lung damage (cloud)");
                add("fluid.hbm_m.toxin.chlorine.line2", "Strong respiratory irritant");
                add("fluid.hbm_m.toxin.phosgene.line1", "Severe lung injury (cloud)");
                add("fluid.hbm_m.toxin.phosgene.line2", "Extremely hazardous if inhaled");
                add("fluid.hbm_m.toxin.mustard.line1", "Skin and lung injury");
                add("fluid.hbm_m.toxin.mustard.line2", "Chemical burns and systemic poisoning possible");
                add("fluid.hbm_m.toxin.estradiol.line1", "Hazardous fine particulates");
                add("fluid.hbm_m.toxin.estradiol.line2", "Systemic effects on exposure");
                add("fluid.hbm_m.toxin.redmud.line1", "Caustic and heavy-metal exposure");
                add("fluid.hbm_m.toxin.redmud.line2", "Skin burns and systemic intoxication");
                add("item.hbm_m.i131_powder_tiny", "Tiny Iodine-131 Powder");
                add("item.hbm_m.lapis_powder", "Lapis Powder");
                add("item.hbm_m.lignite_powder", "Lignite Powder");
                add("item.hbm_m.lithium_powder", "Lithium Powder");
                add("item.hbm_m.lithium_powder_tiny", "Tiny Lithium Powder");
                add("item.hbm_m.nuclear_waste_long_depleted_tiny", "Tiny Depleted Long-lived Nuclear Waste");
                add("item.hbm_m.nuclear_waste_long_tiny", "Tiny Long-lived Nuclear Waste");
                add("item.hbm_m.nuclear_waste_short_depleted_tiny", "Tiny Depleted Short-lived Nuclear Waste");
                add("item.hbm_m.nuclear_waste_short_tiny", "Tiny Short-lived Nuclear Waste");
                add("item.hbm_m.nuclear_waste_tiny", "Tiny Nuclear Waste");
                add("item.hbm_m.nuclear_waste_vitrified_tiny", "Tiny Vitrified Nuclear Waste");
                add("item.hbm_m.nugget_mercury_tiny", "Tiny Mercury Nugget");
                add("item.hbm_m.paleogenite_powder_tiny", "Tiny Paleogenite Powder");
                add("item.hbm_m.quartz_powder", "Quartz Powder");
                add("item.hbm_m.xe135_powder_tiny", "Tiny Xenon-135 Powder");
                add("fluid.hbm_m.water", "Water");
                add("fluid.hbm_m.air", "Air");
                add("fluid.hbm_m.crude_oil", "Crude Oil");
                add("fluid.hbm_m.petroleum", "Petroleum");
                add("fluid.hbm_m.diesel", "Diesel");
                add("fluid.hbm_m.diesel_crack", "Cracked Diesel");
                add("fluid.hbm_m.diesel_crack_reform", "Reformed Cracked Diesel");
                add("fluid.hbm_m.diesel_reform", "Reformed Diesel");
                add("fluid.hbm_m.gasoline", "Gasoline");
                add("fluid.hbm_m.gasoline_leaded", "Leaded Gasoline");
                add("fluid.hbm_m.kerosene", "Kerosene");
                add("fluid.hbm_m.kerosene_reform", "Reformed Kerosene");
                add("fluid.hbm_m.heavyoil", "Heavy Oil");
                add("fluid.hbm_m.heavyoil_vacuum", "Vacuum Heavy Oil");
                add("fluid.hbm_m.lightoil", "Light Oil");
                add("fluid.hbm_m.lightoil_crack", "Cracked Light Oil");
                add("fluid.hbm_m.lightoil_ds", "Desulfurized Light Oil");
                add("fluid.hbm_m.lightoil_vacuum", "Vacuum Light Oil");
                add("fluid.hbm_m.heatingoil", "Heating Oil");
                add("fluid.hbm_m.heatingoil_vacuum", "Vacuum Heating Oil");
                add("fluid.hbm_m.naphtha", "Naphtha");
                add("fluid.hbm_m.naphtha_coker", "Coker Naphtha");
                add("fluid.hbm_m.naphtha_crack", "Cracked Naphtha");
                add("fluid.hbm_m.naphtha_ds", "Desulfurized Naphtha");
                add("fluid.hbm_m.bitumen", "Bitumen");
                add("fluid.hbm_m.lubricant", "Lubricant");
                add("fluid.hbm_m.crackoil", "Cracked Oil");
                add("fluid.hbm_m.crackoil_ds", "Desulfurized Cracked Oil");
                add("fluid.hbm_m.hotcrackoil", "Hot Cracked Oil");
                add("fluid.hbm_m.hotcrackoil_ds", "Desulfurized Hot Cracked Oil");
                add("fluid.hbm_m.hotoil", "Hot Oil");
                add("fluid.hbm_m.hotoil_ds", "Desulfurized Hot Oil");
                add("fluid.hbm_m.oil_base", "Base Oil");
                add("fluid.hbm_m.oil_coker", "Coker Oil");
                add("fluid.hbm_m.oil_ds", "Desulfurized Oil");
                add("fluid.hbm_m.reclaimed", "Reclaimed Oil");
                add("fluid.hbm_m.slop", "Slop");
                add("fluid.hbm_m.lpg", "LPG");
                add("fluid.hbm_m.petroil", "Petroil");
                add("fluid.hbm_m.petroil_leaded", "Leaded Petroil");
                add("fluid.hbm_m.reformate", "Reformate");
                add("fluid.hbm_m.aromatics", "Aromatics");
                add("fluid.hbm_m.unsaturateds", "Unsaturateds");
                add("fluid.hbm_m.xylene", "Xylene");
                add("fluid.hbm_m.coalcreosote", "Coal Creosote");
                add("fluid.hbm_m.coaloil", "Coal Oil");
                add("fluid.hbm_m.woodoil", "Wood Oil");
                add("fluid.hbm_m.fishoil", "Fish Oil");
                add("fluid.hbm_m.sunfloweroil", "Sunflower Oil");
                add("fluid.hbm_m.gas", "Natural Gas");
                add("fluid.hbm_m.gas_coker", "Coker Gas");
                add("fluid.hbm_m.coalgas", "Coal Gas");
                add("fluid.hbm_m.coalgas_leaded", "Leaded Coal Gas");
                add("fluid.hbm_m.syngas", "Syngas");
                add("fluid.hbm_m.reformgas", "Reform Gas");
                add("fluid.hbm_m.sourgas", "Sour Gas");
                add("fluid.hbm_m.biogas", "Biogas");
                add("fluid.hbm_m.hydrogen", "Hydrogen");
                add("fluid.hbm_m.oxygen", "Oxygen");
                add("fluid.hbm_m.carbondioxide", "Carbon Dioxide");
                add("fluid.hbm_m.oxyhydrogen", "Oxyhydrogen");
                add("fluid.hbm_m.smoke", "Smoke");
                add("fluid.hbm_m.smoke_leaded", "Leaded Smoke");
                add("fluid.hbm_m.smoke_poison", "Poison Smoke");
                add("fluid.hbm_m.wastegas", "Waste Gas");
                add("fluid.hbm_m.chlorine", "Chlorine");
                add("fluid.hbm_m.phosgene", "Phosgene");
                add("fluid.hbm_m.mustardgas", "Mustard Gas");
                add("fluid.hbm_m.xenon", "Xenon");
                add("fluid.hbm_m.deuterium", "Deuterium");
                add("fluid.hbm_m.tritium", "Tritium");
                add("fluid.hbm_m.helium3", "Helium-3");
                add("fluid.hbm_m.helium4", "Helium-4");
                add("fluid.hbm_m.uf6", "Uranium Hexafluoride");
                add("fluid.hbm_m.puf6", "Plutonium Hexafluoride");
                add("fluid.hbm_m.plasma_dt", "D-T Plasma");
                add("fluid.hbm_m.plasma_hd", "H-D Plasma");
                add("fluid.hbm_m.plasma_ht", "H-T Plasma");
                add("fluid.hbm_m.plasma_dh3", "D-He3 Plasma");
                add("fluid.hbm_m.plasma_xm", "Xenon-Mercury Plasma");
                add("fluid.hbm_m.plasma_bf", "Balefire Plasma");
                add("fluid.hbm_m.steam", "Steam");
                add("fluid.hbm_m.hotsteam", "Hot Steam");
                add("fluid.hbm_m.superhotsteam", "Super Hot Steam");
                add("fluid.hbm_m.ultrahotsteam", "Ultra Hot Steam");
                add("fluid.hbm_m.spentsteam", "Spent Steam");
                add("fluid.hbm_m.heavywater", "Heavy Water");
                add("fluid.hbm_m.heavywater_hot", "Hot Heavy Water");
                add("fluid.hbm_m.coolant", "Coolant");
                add("fluid.hbm_m.coolant_hot", "Hot Coolant");
                add("fluid.hbm_m.cryogel", "Cryogel");
                add("fluid.hbm_m.perfluoromethyl", "Perfluoromethyl");
                add("fluid.hbm_m.perfluoromethyl_cold", "Cold Perfluoromethyl");
                add("fluid.hbm_m.perfluoromethyl_hot", "Hot Perfluoromethyl");
                add("fluid.hbm_m.sulfuric_acid", "Sulfuric Acid");
                add("fluid.hbm_m.nitric_acid", "Nitric Acid");
                add("fluid.hbm_m.nitroglycerin", "Nitroglycerin");
                add("fluid.hbm_m.peroxide", "Hydrogen Peroxide");
                add("fluid.hbm_m.lye", "Lye");
                add("fluid.hbm_m.vitriol", "Vitriol");
                add("fluid.hbm_m.solvent", "Solvent");
                add("fluid.hbm_m.fracksol", "Fracking Solution");
                add("fluid.hbm_m.ethanol", "Ethanol");
                add("fluid.hbm_m.biofuel", "Biofuel");
                add("fluid.hbm_m.mercury", "Mercury");
                add("fluid.hbm_m.lead", "Liquid Lead");
                add("fluid.hbm_m.lead_hot", "Hot Liquid Lead");
                add("fluid.hbm_m.sodium", "Liquid Sodium");
                add("fluid.hbm_m.sodium_hot", "Hot Liquid Sodium");
                add("fluid.hbm_m.calcium_solution", "Calcium Solution");
                add("fluid.hbm_m.calcium_chloride", "Calcium Chloride");
                add("fluid.hbm_m.potassium_chloride", "Potassium Chloride");
                add("fluid.hbm_m.chlorocalcite_solution", "Chlorocalcite Solution");
                add("fluid.hbm_m.chlorocalcite_mix", "Chlorocalcite Mix");
                add("fluid.hbm_m.chlorocalcite_cleaned", "Cleaned Chlorocalcite");
                add("fluid.hbm_m.bauxite_solution", "Bauxite Solution");
                add("fluid.hbm_m.alumina", "Alumina");
                add("fluid.hbm_m.sodium_aluminate", "Sodium Aluminate");
                add("fluid.hbm_m.redmud", "Red Mud");
                add("fluid.hbm_m.schrabidic", "Schrabidic Acid");
                add("fluid.hbm_m.aschrab", "Anti-Schrabidium");
                add("fluid.hbm_m.sas3", "SAS-3");
                add("fluid.hbm_m.balefire", "Balefire");
                add("fluid.hbm_m.amat", "Antimatter");
                add("fluid.hbm_m.thorium_salt", "Thorium Salt");
                add("fluid.hbm_m.thorium_salt_hot", "Hot Thorium Salt");
                add("fluid.hbm_m.thorium_salt_depleted", "Depleted Thorium Salt");
                add("fluid.hbm_m.watz", "Watz Fluid");
                add("fluid.hbm_m.lava", "Lava");
                add("fluid.hbm_m.concrete", "Concrete");
                add("fluid.hbm_m.blood", "Blood");
                add("fluid.hbm_m.blood_hot", "Hot Blood");
                add("fluid.hbm_m.colloid", "Colloid");
                add("fluid.hbm_m.smear", "Smear");
                add("fluid.hbm_m.wastefluid", "Waste Fluid");
                add("fluid.hbm_m.radiosolvent", "Radiosolvent");
                add("fluid.hbm_m.salient", "Salient");
                add("fluid.hbm_m.iongel", "Ion Gel");
                add("fluid.hbm_m.fullerene", "Fullerene");
                add("fluid.hbm_m.nitan", "Nitan Mix");
                add("fluid.hbm_m.dhc", "DHC");
                add("fluid.hbm_m.egg", "Liquid Egg");
                add("fluid.hbm_m.cholesterol", "Cholesterol");
                add("fluid.hbm_m.estradiol", "Estradiol");
                add("fluid.hbm_m.pheromone", "Pheromone");
                add("fluid.hbm_m.pheromone_m", "Male Pheromone");
                add("fluid.hbm_m.seedslurry", "Seed Slurry");
                add("fluid.hbm_m.enderjuice", "Ender Juice");
                add("fluid.hbm_m.xpjuice", "XP Juice");
                add("fluid.hbm_m.mug", "Mug Root Beer");
                add("fluid.hbm_m.mug_hot", "Hot Mug Root Beer");
                add("fluid.hbm_m.none", "None");
                add("fluid.hbm_m.death", "Death");
                add("fluid.hbm_m.pain", "Pain");
                add("fluid.hbm_m.stellar_flux", "Stellar Flux");
                add("fluid.hbm_m.bromide", "Bromide");
                add(ModItems.BILLET_PLUTONIUM.get(), "Plutonium Billet");

                add(ModItems.GAS_EMPTY.get(), "Empty Gas Tank");
                add(ModItems.DUCTTAPE.get(), "Duct Tape");
                add(ModItems.HAZMAT_CLOTH.get(), "Hazmat Cloth");
                add(ModItems.HAZMAT_CLOTH_GREY.get(), "Lead-Reinforced Hazmat Cloth");
                add(ModItems.HAZMAT_CLOTH_RED.get(), "Advanced Hazmat Cloth");
                add(ModItems.ASBESTOS_CLOTH.get(), "Fire Proximity Cloth");
                add(ModItems.BLADE_TEST.get(), "Desh Blades");
                add(ModItems.BLADE_STEEL.get(), "Steel Blades");
                add(ModItems.BLADE_TITANIUM.get(), "Titanium Blades");
                add(ModItems.BLADE_ALLOY.get(), "Advanced Alloy Blades");
                add(ModItems.BORAX.get(), "Borax");
                add(ModItems.LIMESTONE.get(), "Limestone Lump");
                add(ModItems.MALACHITE_CHUNK.get(), "Malachite Chunk");
                add(ModItems.BALL_TNT.get(), "TNT Ball");
                add(ModItems.BOLT_STEEL.get(), "Steel Bolt");
                add(ModItems.BOLT_HIGHSPEED_STEEL.get(), "High-Speed Steel Bolt");
                add(ModItems.BOLT_LEAD.get(), "Lead Bolt");
                add(ModItems.BOLT_TUNGSTEN.get(), "Tungsten Bolt");
                add(ModItems.SHELL_STEEL.get(), "Steel Shell");
                add(ModItems.SHELL_TITANIUM.get(), "Titanium Shell");
                add(ModItems.SHELL_ALUMINUM.get(), "Aluminum Shell");
                add(ModItems.SHELL_COPPER.get(), "Copper Shell");
                add(ModItems.ZIRCONIUM_SHARP.get(), "Zirconium Sharp");
                add(ModBlocks.CRATE_CONSERVE.get(), "Canned Goods Crate");
                add(ModBlocks.CAGE_LAMP.get(), "Cage Lamp");
                add(ModBlocks.FLOOD_LAMP.get(), "Flood Lamp");
                add(ModBlocks.B29.get(), "B-29");
                add(ModBlocks.DORNIER.get(), "Dornier");
                add(ModBlocks.FILE_CABINET.get(), "File Cabinet");
                add(ModBlocks.TAPE_RECORDER.get(), "Tape Recorder");
                add(ModBlocks.CRT_BROKEN.get(), "Broken CRT");
                add(ModBlocks.CRT_BSOD.get(), "BSOD CRT");
                add(ModBlocks.CRT_CLEAN.get(), "Clean CRT");
                add(ModBlocks.TOASTER.get(), "Toaster");
                add(ModBlocks.STEEL_POLE.get(), "Antenna Pole");
                add(ModBlocks.ANTENNA_TOP.get(), "Antenna Top");
                add(ModBlocks.PUTER.get(), "IBM Personal Computer 300pl");
                add(ModBlocks.DECO_STEEL_SCAFFOLD.get(), "Steel Scaffolding");
                add(ModBlocks.REBAR.get(), "Rebar");
                add(ModBlocks.STEEL_WALL.get(), "Steel Wall(WIP)");
                add(ModBlocks.BARREL_CORRODED.get(), "Corroded Barrel");
                add(ModBlocks.BARREL_LOX.get(), "LOX Barrel");
                add(ModBlocks.BARREL_PINK.get(), "Pink Barrel");
                add(ModBlocks.BARREL_YELLOW.get(), "Yellow Barrel");
                add(ModBlocks.BARREL_VITRIFIED.get(), "Vitrified Barrel");
                add(ModBlocks.BARREL_TAINT.get(), "Tainted Barrel");
                add(ModBlocks.TAINT.get(), "Taint");
                add("effect.hbm_m.taint", "Tainted");
                add("entity.hbm_m.entity_mob_tainted_creeper", "Tainted Creeper");
                add("item.hbm_m.entity_mob_tainted_creeper_spawn_egg", "Tainted Creeper Spawn Egg");
                add("entity.hbm_m.entity_mob_volatile_creeper", "Volatile Creeper");
                add("item.hbm_m.entity_mob_volatile_creeper_spawn_egg", "Volatile Creeper Spawn Egg");
                add("entity.hbm_m.entity_mob_phosgene_creeper", "Phosgene Creeper");
                add("item.hbm_m.entity_mob_phosgene_creeper_spawn_egg", "Phosgene Creeper Spawn Egg");
                add("entity.hbm_m.entity_mob_gold_creeper", "Golden Creeper");
                add("item.hbm_m.entity_mob_gold_creeper_spawn_egg", "Golden Creeper Spawn Egg");
                add("entity.hbm_m.entity_mob_nuclear_creeper", "Nuclear Creeper");
                add("item.hbm_m.entity_mob_nuclear_creeper_spawn_egg", "Nuclear Creeper Spawn Egg");
                add("death.attack.taint", "%1$s died from flux tumors.");
                add(ModBlocks.BARREL_IRON.get(), "Iron Barrel");
                add(ModBlocks.BARREL_STEEL.get(), "Steel Barrel");
                add(ModBlocks.BARREL_TCALLOY.get(), "Iron Barrel");

                // MULTIBLOCK DOORS
                add(ModBlocks.LARGE_VEHICLE_DOOR.get(), "Large Vehicle Door");
                add(ModBlocks.ROUND_AIRLOCK_DOOR.get(), "Round Airlock Door");
                add(ModBlocks.FIRE_DOOR.get(), "Fire Door");
                add(ModBlocks.SLIDING_SEAL_DOOR.get(), "Sliding Seal Door");
                add(ModBlocks.SECURE_ACCESS_DOOR.get(), "Secure Access Door");
                add(ModBlocks.QE_CONTAINMENT.get(), "QE Containment Door");
                add(ModBlocks.QE_SLIDING.get(), "QE Sliding Door");
                add(ModBlocks.VAULT_DOOR.get(), "Vault-Tec Blast Door");
                add(ModBlocks.WATER_DOOR.get(), "Waterproof Hatch");
                add(ModBlocks.SILO_HATCH.get(), "Silo Hatch");
                add(ModBlocks.SILO_HATCH_LARGE.get(), "Large Silo Hatch");
                add(ModBlocks.TRANSITION_SEAL.get(), "Transition Seal");
                add(ModBlocks.SLIDE_DOOR.get(), "Sliding Blast Door");
                add(ModBlocks.CARGO_DOOR.get(), "Cargo Door");


                add(ModBlocks.DUD_SALTED.get(), "Unexploded Salted Bomb");
                add(ModBlocks.DUD_NUKE.get(), "Unexploded Nuclear Bomb");
                add(ModBlocks.DUD_CONVENTIONAL.get(), "Unexploded High-Explosive Bomb");
                add(ModBlocks.MINE_FAT.get(), "FatMan Mine");
                add(ModBlocks.MINE_AP.get(), "Anti-Personnel Mine");
                add(ModBlocks.NAVAL_MINE.get(), "N45 Naval Mine");
                add(ModItems.GRENADE_NUC.get(), "Nuclear Grenade");
                add(ModItems.GRENADE_IF_HE.get(), "IF Grenade: HE");
                add(ModItems.GRENADE_IF_FIRE.get(), "IF Grenade: Incendiary");
                add(ModItems.GRENADE_IF_SLIME.get(), "IF Grenade: Bouncy");
                add(ModItems.MULTI_DETONATOR.get(), "Multi Detonator");
                add(ModItems.RANGEFINDER.get(), "Rangefinder");
                add(ModItems.CONFETTI_TESTER.get(), "Confetti Effect Tester");
                add(ModItems.RANGE_DETONATOR.get(), "Range Detonator");
                add(ModItems.DETONATOR.get(), "Detonator");
                add(ModBlocks.BARBED_WIRE_POISON.get(), "Poison Barbed Wire");
                add(ModBlocks.BARBED_WIRE_FIRE.get(), "Fire Barbed Wire");
                add(ModBlocks.BARBED_WIRE_RAD.get(), "Radiation Barbed Wire");
                add(ModBlocks.BARBED_WIRE.get(), "Barbed Wire");
                add(ModBlocks.BARBED_WIRE_WITHER.get(), "Wither Barbed Wire");
                add(ModBlocks.WASTE_CHARGE.get(), "Waste Charge");
                add(ModBlocks.GIGA_DET.get(), "Giga Det");
                add(ModBlocks.NUCLEAR_CHARGE.get(), "Nuclear Charge");
                add(ModBlocks.C4.get(), "C4 Charge");
                add(ModItems.DEFUSER.get(), "Defuser");
                add(ModItems.CROWBAR.get(), "Mk.V Crate Opening Device ''Crowbar''");
                add(ModItems.DEPTH_ORES_SCANNER.get(), "Depth Ore Scanner");
                add(ModItems.OIL_DETECTOR.get(), "Oil Detector");


                add(ModBlocks.SMOKE_BOMB.get(), "Semtex");
                add(ModItems.NUGGET_SILICON.get(), "Silicon Nugget");
                add(ModItems.NUGGET_TANTALIUM.get(), "Tantalium Nugget");
                add(ModItems.BILLET_SILICON.get(), "Silicon Billet");
                add(ModItems.PLATE_GOLD.get(), "Golden Plate");
                add(ModItems.PLATE_GUNMETAL.get(), "Gunmetal Plate");
                add(ModItems.PLATE_GUNSTEEL.get(), "Gunsteel Plate");
                add(ModItems.PLATE_TITANIUM.get(), "Titanium Plate");
                add(ModItems.PLATE_IRON.get(), "Iron Plate");
                add(ModItems.PLATE_KEVLAR.get(), "Kevlar Plate");
                add(ModItems.PLATE_LEAD.get(), "Lead Plate");
                add(ModItems.PLATE_MIXED.get(), "Mixed Plate");
                add(ModItems.PLATE_PAA.get(), "PAA Plate");
                add(ModItems.INSULATOR.get(), "Insulator");
                add(ModItems.PLATE_SATURNITE.get(), "Saturnite Plate");
                add(ModItems.PLATE_SCHRABIDIUM.get(), "Schrabidium Plate");
                add(ModItems.PLATE_STEEL.get(), "Steel Plate");
                add(ModItems.PLATE_ADVANCED_ALLOY.get(), "Advanced Alloy Plate");
                add(ModItems.PLATE_ALUMINUM.get(), "Aluminum Plate");
                add(ModItems.PLATE_COPPER.get(), "Copper Plate");
                add(ModItems.PLATE_BISMUTH.get(), "Composite Bismuth Armor Plate");
                add(ModItems.PLATE_ARMOR_AJR.get(), "AJR Armor Plate");
                add(ModItems.PLATE_ARMOR_DNT.get(), "DNT Armor Plate");
                add(ModItems.PLATE_ARMOR_DNT_RUSTED.get(), "Rusted DNT Armor Plate");
                add(ModItems.PLATE_ARMOR_FAU.get(), "FAU Armor Plate");
                add(ModItems.PLATE_ARMOR_HEV.get(), "HEV Armor Plate");
                add(ModItems.PLATE_ARMOR_LUNAR.get(), "Lunar Armor Plate");
                add(ModItems.PLATE_ARMOR_TITANIUM.get(), "Titanium Armor Plate");
                add(ModItems.PLATE_CAST.get(), "Casting Mold");
                add(ModItems.PLATE_CAST_ALT.get(), "Alternative Casting Mold");
                add(ModItems.PLATE_CAST_BISMUTH.get(), "Bismuth Casting Mold");
                add(ModItems.PLATE_CAST_DARK.get(), "Dark Casting Mold");
                add(ModItems.PLATE_COMBINE_STEEL.get(), "Combine Steel Plate");
                add(ModItems.PLATE_DURA_STEEL.get(), "Dura Steel Plate");
                add(ModItems.PLATE_DALEKANIUM.get(), "Dalekanium Plate");
                add(ModItems.PLATE_DESH.get(), "Desh Plate");
                add(ModItems.PLATE_DINEUTRONIUM.get(), "Dineutronium Plate");
                add(ModItems.PLATE_EUPHEMIUM.get(), "Euphemium Plate");
                add(ModItems.PLATE_FUEL_MOX.get(), "MOX Fuel Plate");
                add(ModItems.PLATE_FUEL_PU238BE.get(), "Pu-238/Be Fuel Plate");
                add(ModItems.PLATE_FUEL_PU239.get(), "Pu-239 Fuel Plate");
                add(ModItems.PLATE_FUEL_RA226BE.get(), "Ra-226/Be Fuel Plate");
                add(ModItems.PLATE_FUEL_SA326.get(), "SA-326 Fuel Plate");
                add(ModItems.PLATE_FUEL_U233.get(), "U-233 Fuel Plate");
                add(ModItems.PLATE_FUEL_U235.get(), "U-235 Fuel Plate");


                add("item.hbm_m.firebrick", "Firebrick");
                add("item.hbm_m.uranium_raw", "Raw Uranium");
                add("item.hbm_m.tungsten_raw", "Raw Tungsten");
                add("item.hbm_m.titanium_raw", "Raw Titanium");
                add("item.hbm_m.thorium_raw", "Raw Thorium");
                add("item.hbm_m.lead_raw", "Raw Lead");
                add("item.hbm_m.cobalt_raw", "Raw Cobalt");
                add("item.hbm_m.beryllium_raw", "Raw Beryllium");
                add("item.hbm_m.aluminum_raw", "Raw Aluminum");
                add("item.hbm_m.radium_raw", "Raw Radium");
                add("item.hbm_m.saltpeter", "Saltpeter");
                add("item.hbm_m.cryolite", "Cryolite");
                add("item.hbm_m.molysite", "Molysite");
                add("item.hbm_m.rareearth_raw", "Raw Rare Earth");
                add("item.hbm_m.powder_chlorocalcite", "Chlorocalcite Powder");
                add("item.hbm_m.powder_sodium", "Sodium Powder");
                add("item.hbm_m.cinnabar", "Cinnabar");
                add("item.hbm_m.sulfur", "Sulfur");
                add("item.hbm_m.rareground_ore_chunk", "Rareground Ore Chunk");
                add("item.hbm_m.lignite", "Lignite");
                add("item.hbm_m.fluorite", "Fluorite");
                add("item.hbm_m.fireclay_ball", "Fireclay Ball");
                add("item.hbm_m.wood_ash_powder", "Wood Ash Powder");

                // КРИСТАЛЛЫ
                add("item.hbm_m.crystal_aluminium", "Aluminium Crystal");
                add("item.hbm_m.crystal_beryllium", "Beryllium Crystal");
                add("item.hbm_m.crystal_charred", "Charred Crystal");
                add("item.hbm_m.crystal_cinnebar", "Cinnabar Crystal");
                add("item.hbm_m.crystal_coal", "Carbon Crystal");
                add("item.hbm_m.crystal_cobalt", "Cobalt Crystal");
                add("item.hbm_m.crystal_copper", "Copper Crystal");
                add("item.hbm_m.crystal_diamond", "Diamond Crystal");
                add("item.hbm_m.crystal_fluorite", "Fluorite Crystal");
                add("item.hbm_m.crystal_gold", "Gold Crystal");
                add("item.hbm_m.crystal_hardened", "Hardened Crystal");
                add("item.hbm_m.crystal_horn", "Horn Crystal");
                add("item.hbm_m.crystal_iron", "Iron Crystal");
                add("item.hbm_m.crystal_lapis", "Lapis Lazuli Crystal");
                add("item.hbm_m.crystal_lead", "Lead Crystal");
                add("item.hbm_m.crystal_lithium", "Lithium Crystal");
                add("item.hbm_m.crystal_niter", "Niter Crystal");
                add("item.hbm_m.crystal_osmiridium", "Osmiridium Crystal");
                add("item.hbm_m.crystal_phosphorus", "Phosphorus Crystal");
                add("item.hbm_m.crystal_plutonium", "Plutonium Crystal");
                add("item.hbm_m.crystal_pulsar", "Pulsar Crystal");
                add("item.hbm_m.crystal_rare", "Rare Metal Crystal");
                add("item.hbm_m.crystal_redstone", "Redstone Crystal");
                add("item.hbm_m.crystal_schrabidium", "Schrabidium Crystal");
                add("item.hbm_m.crystal_schraranium", "Schraranium Crystal");
                add("item.hbm_m.crystal_starmetal", "Star Metal Crystal");
                add("item.hbm_m.crystal_sulfur", "Sulfur Crystal");
                add("item.hbm_m.crystal_thorium", "Thorium Crystal");
                add("item.hbm_m.crystal_titanium", "Titanium Crystal");
                add("item.hbm_m.crystal_trixite", "Trixite Crystal");
                add("item.hbm_m.crystal_tungsten", "Tungsten Crystal");
                add("item.hbm_m.crystal_uranium", "Uranium Crystal");
                add("item.hbm_m.crystal_virus", "Virus Crystal");
                add("item.hbm_m.crystal_xen", "Xenon Crystal");
                
                add("armorMod.applicableTo", "Applicable To:");
                add("armorMod.all", "All");
                add("armorMod.helmets", "Helmets");
                add("armorMod.chestplates", "Chestplates");
                add("armorMod.leggings", "Leggings");
                add("armorMod.boots", "Boots");
                add("armorMod.insertHere", "Insert armor to modify...");
                add("armorMod.type.helmet", "Helmet");
                add("armorMod.type.chestplate", "Chestplate");
                add("armorMod.type.leggings", "Leggings");
                add("armorMod.type.boots", "Boots");
                add("armorMod.type.servo", "Servos");
                add("armorMod.type.cladding", "Cladding");
                add("armorMod.type.insert", "Insert");
                add("armorMod.type.special", "Special");
                add("armorMod.type.battery", "Battery");

                add("tooltip.hbm_m.applies_to", "Applicable To:");

                // ARMOR MODIFICATION TABLE TOOLTIPS

                add("tooltip.hbm_m.armor_table.main_slot", "Insert armor to modify...");
                add("tooltip.hbm_m.slot", "Slot");
                add("tooltip.hbm_m.armor_table.helmet_slot", "Helmet");
                add("tooltip.hbm_m.armor_table.chestplate_slot", "Chestplate");
                add("tooltip.hbm_m.armor_table.leggings_slot", "Leggings");
                add("tooltip.hbm_m.armor_table.boots_slot", "Boots");
                add("tooltip.hbm_m.armor_table.battery_slot", "Battery");
                add("tooltip.hbm_m.armor_table.special_slot", "Special");
                add("tooltip.hbm_m.armor_table.plating_slot", "Insert");
                add("tooltip.hbm_m.armor_table.casing_slot", "Cladding");
                add("tooltip.hbm_m.armor_table.servos_slot", "Servos");

                // POWER ARMOR FSB TOOLTIPS
                add("tooltip.hbm_m.fsb_bonus", "Full Set Bonus:");
                add("tooltip.hbm_m.fsb_resistances", "Full Set Resistance:");
                add("tooltip.hbm_m.res.fire", "Fire");
                add("tooltip.hbm_m.res.phys", "Physical");
                add("tooltip.hbm_m.res.expl", "Explosion");
                add("tooltip.hbm_m.res.fall", "Fall damage");
                add("tooltip.hbm_m.res.proj", "Lasers");
                add("tooltip.hbm_m.res.other", "Other");
                add("armor.fsb.geigerCounter", "Auditory Geiger Counter");
                add("armor.fsb.geigerHUD", "Geiger HUD");
                add("armor.fsb.vats", "Enemy HUD");
                add("armor.fsb.thermalVision", "Thermal Sight");
                add("armor.fsb.hardLanding", "Hard Landing");
                add("armor.fsb.stepSize", "Step Assist Lv.%d");
                add("armor.fsb.dash", "Dash x%d");

                add("hud.hbm_m.vats.on", "HUD: ON");
                add("hud.hbm_m.vats.off", "HUD: OFF");
                add("hud.hbm_m.thermal.on", "Thermal Vision: ON");
                add("hud.hbm_m.thermal.off", "Thermal Vision: OFF");
                add("hud.hbm_m.thermal.warning", "Warning: the shader thermal vision mode is experimental and may be unstable. If problems occur, switch to a simpler mode in the config (Alt + 0, Rendering tab). To enable thermal vision, press again. This message will not be shown again for this world.");
                add("hud.hbm_m.dash.perform", "Dash Performed");
                add("text.autoconfig.hbm_m.option.thermalRenderMode", "Thermal Vision Render Mode");
                add("text.autoconfig.hbm_m.option.thermalRenderMode.@Tooltip", "Choose how thermal vision is rendered.");
                add("text.autoconfig.hbm_m.option.thermalRenderMode.FULL_SHADER", "Full shader");
                add("text.autoconfig.hbm_m.option.thermalRenderMode.ORIGINAL_FALLBACK", "Spectral fallback");


                // POWER ARMOR CONTROLS
                add("key.hbm_m.power_armor_dash", "Power Armor Dash");
                add("key.hbm_m.power_armor_vats", "Power Armor VATS");
                add("key.hbm_m.power_armor_thermal", "Power Armor Thermal Vision");

                // ARMOR BATTERIES
                add("item.hbm_m.armor_battery", "Armor Battery");
                add("item.hbm_m.armor_battery_mk2", "Armor Battery MK2");
                add("item.hbm_m.armor_battery_mk3", "Armor Battery MK3");

                // ARMOR MODIFICATIONS
                add("tooltip.hbm_m.mod.servos.description", "Increases movement speed");
                add("tooltip.hbm_m.mod.servos.effect", "+Movement Speed");
                add("tooltip.hbm_m.mod.cladding.description", "Protects against corrosion and damage");
                add("tooltip.hbm_m.mod.cladding.effect", "+Corrosion Protection");
                add("tooltip.hbm_m.mod.kevlar.description", "Increases bullet protection");
                add("tooltip.hbm_m.mod.kevlar.effect", "+Bullet Protection");
                add("tooltip.hbm_m.mod.extra.description", "Extends armor capabilities");
                add("tooltip.hbm_m.mod.extra.effect", "+Extended Capabilities");
                add("tooltip.hbm_m.mod.battery.description", "Increases battery capacity");
                add("tooltip.hbm_m.mod.battery.effect", "+25% Battery Capacity");
                add("tooltip.hbm_m.mod.battery_mk2.effect", "+50% Battery Capacity");
                add("tooltip.hbm_m.mod.battery_mk3.effect", "+100% Battery Capacity");

                add("gui.hbm_m.blast_furnace.accepts", "Accepts items from: %s");
                add("direction.hbm_m.down", "Down");
                add("direction.hbm_m.up", "Up");
                add("direction.hbm_m.north", "North");
                add("direction.hbm_m.south", "South");
                add("direction.hbm_m.west", "West");
                add("direction.hbm_m.east", "East");
                add("gui.hbm_m.anvil.inputs", "Inputs:");
                add("gui.hbm_m.anvil.outputs", "Outputs:");
                add("gui.hbm_m.anvil.search", "Search");
                add("gui.hbm_m.anvil.search_hint", "Search...");
                add("gui.hbm_m.anvil.tier", "Required Tier: %s");
                add("tier.hbm_m.anvil.iron", "Iron");
                add("tier.hbm_m.anvil.steel", "Steel");
                add("tier.hbm_m.anvil.oil", "Oil");
                add("tier.hbm_m.anvil.nuclear", "Nuclear");
                add("tier.hbm_m.anvil.rbmk", "RBMK");
                add("tier.hbm_m.anvil.fusion", "Fusion");
                add("tier.hbm_m.anvil.particle", "Particle");
                add("tier.hbm_m.anvil.gerald", "Gerald");
                add("tier.hbm_m.anvil.murky", "Murky");

                // BLOCKS
                add("block.hbm_m.anvil_block", "Industrial Anvil");
                add("block.hbm_m.anvil_iron", "Iron Anvil");
                add("block.hbm_m.anvil_lead", "Lead Anvil");
                add("block.hbm_m.anvil_steel", "Steel Anvil");
                add("block.hbm_m.anvil_desh", "Desh Anvil");
                add("block.hbm_m.anvil_ferrouranium", "Ferrouranium Anvil");
                add("block.hbm_m.anvil_saturnite", "Saturnite Anvil");
                add("block.hbm_m.anvil_bismuth_bronze", "Bismuth Bronze Anvil");
                add("block.hbm_m.anvil_arsenic_bronze", "Arsenic Bronze Anvil");
                add("block.hbm_m.anvil_schrabidate", "Schrabidate Anvil");
                add("block.hbm_m.anvil_dnt", "DNT Anvil");
                add("block.hbm_m.anvil_osmiridium", "Osmiridium Anvil");
                add("block.hbm_m.anvil_murky", "Murky Anvil");
                add("block.hbm_m.door_office", "Office Door");
                add("block.hbm_m.door_bunker", "Bunker Door");
                add("block.hbm_m.metal_door", "Metal Door");
                add("block.hbm_m.demon_lamp", "Demon Lamp (WIP)");
                add("block.hbm_m.explosive_charge", "Explosive Charge");
                add("block.hbm_m.reinforced_glass", "Reinforced Glass");
                add("block.hbm_m.machine_siren", "Siren");
                add("block.hbm_m.broadcaster", "Broadcaster");
                add("block.hbm_m.crate", "Crate");
                add("block.hbm_m.crate_lead", "Lead Crate");
                add("block.hbm_m.crate_metal", "Metal Crate");
                add("block.hbm_m.crate_weapon", "Weapon Crate");
                add("block.hbm_m.block_uranium", "Uranium Block");
                add("block.hbm_m.plutonium_block", "Plutonium Block");
                add("block.hbm_m.plutonium_fuel_block", "Plutonium Fuel Block");
                add("block.hbm_m.polonium210_block", "Polonium-210 Block");
                add("block.hbm_m.armor_table", "Armor Modification Table");
                add("block.hbm_m.machine_assembler", "Assembly Machine (Legacy)");
                add("block.hbm_m.advanced_assembly_machine", "Assembly Machine");
                add(ModBlocks.LAUNCH_PAD.get(), "Launch Pad");
                add(ModBlocks.LAUNCH_PAD_RUSTED.get(), "Launch Pad Rusted");
                add(ModItems.DESIGNATOR.get(), "Designator");
                add(ModItems.DESIGNATOR_RANGE.get(), "Range Designator");
                add(ModItems.DESIGNATOR_MANUAL.get(), "Manual Designator");
                add("tooltip.hbm_m.designator.target", "Target Coordinates:");
                add("tooltip.hbm_m.designator.no_target", "Please select a target.");
                add("message.hbm_m.designator.position_set", "Position set!");
                add("message.hbm_m.designator.position_set_xy", "Position set to X: %s, Z: %s");
                add("gui.hbm_m.designator", "Manual Designator");
                add("gui.hbm_m.designator.set_x", "Set coord to current X position...");
                add("gui.hbm_m.designator.set_z", "Set coord to current Z position...");
                add(ModBlocks.CRYSTALLIZER.get(), "Ore Acidizer");
                add(ModBlocks.BREEDER.get(), "Breeder (WIP)");
                add(ModBlocks.LARGE_PYLON.get(), "Large Pylon (WIP)");
                add(ModBlocks.HYDRAULIC_FRACKINING_TOWER.get(), "Hydraulic Fracking Tower");
                add(ModBlocks.COOLING_TOWER.get(), "Cooling Tower");
                add(ModBlocks.TOWER_SMALL.get(), "Cooling Tower (Small)");
                add("container.hbm_m.cooling_tower", "Cooling Tower");
                add("info.hbm_m.cooling_tower.status", "Hot Coolant: %d / %d mB | Coolant: %d / %d mB | %s");
                add("info.hbm_m.cooling_tower.active", "Cooling");
                add("info.hbm_m.cooling_tower.idle", "Idle");
                add(ModBlocks.CYCLOTRON.get(), "Cyclotron (WIP)");
                add(ModItems.PART_LITHIUM.get(),   "Lithium Part");
                add(ModItems.PART_BERYLLIUM.get(), "Beryllium Part");
                add(ModItems.PART_CARBON.get(),    "Carbon Part");
                add(ModItems.PART_COPPER.get(),    "Copper Part");
                add(ModItems.PART_PLUTONIUM.get(), "Plutonium Part");
                add(ModBlocks.ZIRNOX.get(), "Zirnox");
                add(ModBlocks.ARC_WELDER.get(), "Arc Welder");
                add(ModBlocks.SOLDERING_STATION.get(), "Soldering Station");
                add(ModBlocks.MIXER.get(), "Industrial Mixer");
                add(ModBlocks.CHEMICAL_PLANT.get(), "Chemical Plant");
                add(ModBlocks.CENTRIFUGE.get(), "Centrifuge");
                add(ModBlocks.FLUID_TANK.get(), "Tank");
                add(ModBlocks.BAT9000.get(), "Large Cylindrical Tank ZE-9000");
                add(ModBlocks.DERRICK.get(), "Derrick (WIP)");
                add(ModBlocks.RBMK_CONSOLE.get(), "RBMK Console");
                add(ModBlocks.RBMK_ROD.get(), "RBMK Fuel Channel");
                add(ModBlocks.RBMK_ROD_MOD.get(), "RBMK Fuel Channel (Moderated)");
                add(ModBlocks.RBMK_CONTROL.get(), "RBMK Control Rod");
                add(ModBlocks.RBMK_CONTROL_AUTO.get(), "RBMK Auto Control Rod");
                add(ModBlocks.RBMK_MODERATOR.get(), "RBMK Moderator");
                add(ModBlocks.RBMK_ABSORBER.get(), "RBMK Absorber");
                add(ModBlocks.RBMK_REFLECTOR.get(), "RBMK Reflector");
                add(ModBlocks.RBMK_COOLER.get(), "RBMK Cooler");
                add(ModItems.STEEL_BEAM.get(), "Steel Beam");
                add(ModBlocks.STEEL_GRATE.get(), "Steel Grate");
                add(ModBlocks.RBMK_BOILER.get(), "RBMK Steam Channel");
                add(ModBlocks.RBMK_HEATER.get(), "RBMK Heater");
                add(ModBlocks.RBMK_OUTGASSER.get(), "RBMK Irradiation Channel");
                add(ModBlocks.RBMK_STORAGE.get(), "RBMK Storage");
                add(ModBlocks.RBMK_BLANK.get(), "RBMK Blank");
                add(ModBlocks.RBMK_CONTROL_BLUE.get(),        "RBMK Control Rod (Blue)");
                add(ModBlocks.RBMK_CONTROL_GREEN.get(),       "RBMK Control Rod (Green)");
                add(ModBlocks.RBMK_CONTROL_YELLOW.get(),      "RBMK Control Rod (Yellow)");
                add(ModBlocks.RBMK_CONTROL_PURPLE.get(),      "RBMK Control Rod (Purple)");
                add(ModBlocks.RBMK_CONTROL_MOD.get(),         "RBMK Control Rod (Moderated)");
                add(ModBlocks.RBMK_CONTROL_MOD_AUTO.get(),    "RBMK Auto Control Rod (Moderated)");
                add(ModBlocks.RBMK_CONTROL_REASIM.get(),      "RBMK Control Rod (ReaSim)");
                add(ModBlocks.RBMK_CONTROL_REASIM_AUTO.get(), "RBMK Auto Control Rod (ReaSim)");
                add(ModBlocks.RBMK_STEAM_INLET.get(),         "RBMK Steam Inlet");
                add(ModBlocks.RBMK_STEAM_OUTLET.get(),        "RBMK Steam Outlet");
                add(ModBlocks.RBMK_LOADER.get(),              "RBMK Loader Base");
                add(ModBlocks.RBMK_AUTOLOADER.get(),          "RBMK Autoloader");
                add(ModBlocks.RBMK_CRANE_CONSOLE.get(),       "RBMK Crane Console");
                add(ModBlocks.RBMK_DEBRIS.get(),              "RBMK Debris");
                add(ModBlocks.RBMK_DEBRIS_BURNING.get(),      "RBMK Debris (Burning)");
                add(ModBlocks.RBMK_DEBRIS_DIGAMMA.get(),      "RBMK Debris (Digamma)");
                add(ModBlocks.RBMK_DEBRIS_RADIATING.get(),    "RBMK Debris (Radiating)");
                add(ModBlocks.RBMK_DISPLAY.get(),             "RBMK Display");
                add(ModBlocks.RBMK_GAUGE.get(),               "RBMK Gauge");
                add(ModBlocks.RBMK_INDICATOR.get(),           "RBMK Indicator");
                add(ModBlocks.RBMK_LEVER.get(),               "RBMK Lever");
                add(ModBlocks.RBMK_NUMITRON.get(),            "RBMK Numitron");
                add(ModBlocks.RBMK_GRAPH.get(),               "RBMK Graph");
                add(ModBlocks.RBMK_TERMINAL.get(),            "RBMK Terminal");
                add(ModBlocks.RBMK_KEYPAD.get(),              "RBMK Key Pad");
                add(ModItems.RBMK_LID.get(), "RBMK Lid");
                add(ModItems.RBMK_LID_GLASS.get(), "RBMK Glass Lid");
                add(ModItems.RBMK_FUEL_EMPTY.get(), "RBMK Fuel Rod (Empty)");
                add(ModItems.RBMK_FUEL_LEU235.get(), "RBMK Fuel Rod LEU-235");
                add(ModItems.RBMK_FUEL_HEU235.get(), "RBMK Fuel Rod HEU-235");
                add(ModItems.RBMK_FUEL_LEP.get(), "RBMK Fuel Rod LEP");
                add(ModItems.RBMK_FUEL_HEP.get(), "RBMK Fuel Rod HEP-239");
                add(ModItems.RBMK_FUEL_MOX.get(), "RBMK Fuel Rod MOX");
                add(ModItems.RBMK_PELLET_LEU235.get(), "RBMK Pellet LEU-235");
                add(ModItems.RBMK_PELLET_HEU235.get(), "RBMK Pellet HEU-235");
                add(ModItems.RBMK_PELLET_LEP.get(), "RBMK Pellet LEP");
                add(ModItems.RBMK_PELLET_HEP.get(), "RBMK Pellet HEP-239");
                add(ModItems.RBMK_PELLET_MOX.get(), "RBMK Pellet MOX");
                add(ModBlocks.FLARE_STACK.get(), "Flare Stack (WIP)");
                add(ModBlocks.PUMPJACK.get(), "Pumpjack (WIP)");
                add(ModBlocks.RADAR.get(), "Radar (WIP)");
                add(ModBlocks.LARGE_RADAR.get(), "Large Radar (WIP)");
                add(ModBlocks.RADAR_SCREEN.get(), "Radar Screen");
                add(ModBlocks.CRACKING_TOWER.get(), "Catalytic Cracker");
                add(ModBlocks.FRACTION_TOWER.get(), "Fraction Tower");
                add(ModBlocks.MINING_DRILL.get(), "Large Mining Drill");
                add(ModBlocks.FEL.get(), "Free Electron Laser");
                add(ModBlocks.SILEX.get(), "SILEX Laser Separator");
                add(ModBlocks.MACHINE_BATTERY_SOCKET.get(), "Battery Socket");
                add(ModBlocks.FLUID_DUCT.get(), "Fluid Duct (NEO)");
                add(ModBlocks.FLUID_DUCT_COLORED.get(), "Fluid Duct (Colored)");
                add(ModBlocks.FLUID_DUCT_SILVER.get(), "Fluid Duct (Silver)");
                add("item.hbm_m.fluid_duct", "Fluid Duct: %s");
                add("item.hbm_m.fluid_duct.empty", "Empty Fluid Duct");
                add("item.hbm_m.fluid_duct_colored", "Colored Fluid Duct: %s");
                add("item.hbm_m.fluid_duct_colored.empty", "Empty Colored Fluid Duct");
                add("item.hbm_m.fluid_duct_silver", "Silver Fluid Duct: %s");
                add("item.hbm_m.fluid_duct_silver.empty", "Empty Silver Fluid Duct");
                add(ModBlocks.FLUID_VALVE.get(), "Fluid Valve");
                add(ModBlocks.FLUID_PUMP.get(), "Fluid Pump");
                add(ModBlocks.FLUID_EXHAUST.get(), "Fluid Exhaust");
                add("gui.hbm_m.fluid_duct.overlay.fluid_empty", "No fluid assigned");
                add(ModBlocks.INDUSTRIAL_BOILER.get(), "Industrial Boiler");
                add(ModBlocks.SOLAR_BOILER.get(), "Solar Boiler");
                    add(ModBlocks.SOLAR_MIRRORS.get(), "Solar Mirrors");
                    add(ModBlocks.WATZ_POWERPLANT.get(), "WATZ Reactor");
                    add(ModBlocks.HYDROTREATER.get(), "Hydrotreater");
                    add(ModBlocks.CATALYTIC_REFORMER.get(), "Catalytic Reformer");
                    add(ModBlocks.DEUTERIUM_TOWER.get(), "Deuterium Tower (WIP)");
                    add(ModBlocks.CHEMICAL_FACTORY.get(), "Chemical Factory");
                    add(ModBlocks.STEAM_TURBINE.get(), "Steam Turbine");
                    add(ModBlocks.STEAM_CONDENSER.get(), "Steam Condenser");
                    add(ModBlocks.LIQUEFACTOR.get(), "Liquefactor (WIP)");
                    add(ModBlocks.CORE_EMITTER.get(), "Core Emitter (WIP)");
                    add(ModBlocks.CORE_INJECTOR.get(), "Core Injector (WIP)");
                    add(ModBlocks.CORE_RECEIVER.get(), "Core Receiver (WIP)");
                    add(ModBlocks.VACUUM_DISTILL.get(), "Vacuum Distillation");
                    add(ModBlocks.TURBOFAN.get(), "Turbofan (WIP)");
                    add(ModBlocks.INDUSTRIAL_TURBINE.get(), "Industrial Turbine");
                add(ModBlocks.TURBINE.get(), "Turbine");
                add(ModBlocks.SUBSTATION.get(), "Substation (WIP)");

                // --- WIP Machines (3D OBJ models) ---
                add(ModBlocks.AMMO_PRESS.get(), "Ammo Press (WIP)");
                add(ModBlocks.ANNIHILATOR.get(), "Annihilator (WIP)");
                add(ModBlocks.ARC_FURNACE.get(), "Arc Furnace");
                add(ModBlocks.ASSEMBLY_FACTORY.get(), "Assembly Factory (WIP)");
                add(ModBlocks.AUTOSAW.get(), "Autosaw (WIP)");
                add(ModBlocks.BEAMLINE.get(), "Accelerator Beamline");
                add(ModBlocks.BOILER.get(), "Boiler (WIP)");
                add(ModBlocks.BOILER_FUSION.get(), "Fusion Boiler");
                add(ModBlocks.BREEDER_FUSION.get(), "Fusion Breeder");
                add(ModBlocks.CHIMNEY_BRICK.get(), "Brick Chimney (WIP)");
                add(ModBlocks.CHIMNEY_INDUSTRIAL.get(), "Industrial Chimney");
                    add(ModBlocks.COKER.get(), "Coker");
                add(ModBlocks.COLLECTOR.get(), "Fusion Collector");
                add(ModBlocks.COMBINATION_OVEN.get(), "Combination Oven");
                add("container.hbm_m.combination_oven", "Combination Oven");
                add("container.hbm_m.arc_furnace", "Arc Furnace");
                add(ModBlocks.COMBUSTION_ENGINE.get(), "Combustion Engine (WIP)");
                add(ModBlocks.COMPRESSOR.get(), "Compressor");
                add(ModBlocks.CONDENSER_POWERED.get(), "Powered Condenser");
                add(ModBlocks.CONVEYOR_PRESS.get(), "Conveyor Press (WIP)");
                add(ModBlocks.COUPLER.get(), "Fusion Plasma Coupler");
                add(ModBlocks.DETECTOR.get(), "Particle Detector");
                add(ModBlocks.DIESELGEN.get(), "Diesel Generator (WIP)");
                add(ModBlocks.DIPOLE.get(), "Dipole Magnet");
                add(ModBlocks.DRONE.get(), "Drone (WIP)");
                add(ModBlocks.ELECTRIC_HEATER.get(), "Electric Heater");
                add(ModBlocks.ELECTROLYSER.get(), "Electrolyser (WIP)");
                add(ModBlocks.EPRESS.get(), "Extrusion Press (WIP)");
                add(ModBlocks.EXPOSURE_CHAMBER.get(), "Exposure Chamber");
                add(ModBlocks.FENSU.get(), "Industrial Fan (WIP)");
                add(ModBlocks.FENSU2.get(), "Industrial Fan Mk2 (WIP)");
                add(ModBlocks.FIREBOX.get(), "Firebox");
                add(ModBlocks.FRACTION_SPACER.get(), "Fraction Spacer (WIP)");
                add(ModBlocks.FURNACE_IRON.get(), "Iron Furnace (WIP)");
                add(ModBlocks.FURNACE_STEEL.get(), "Steel Furnace (WIP)");
                add(ModBlocks.HEATEX.get(), "Heat Exchanger");
                add(ModBlocks.HEPHAESTUS.get(), "Hephaestus (WIP)");
                add(ModBlocks.ICF.get(), "Inertial Confinement Fusion");
                add(ModBlocks.INTAKE.get(), "Air Intake");
                add(ModBlocks.KLYSTRON.get(), "Klystron");
                add(ModBlocks.MHDT.get(), "MHD Turbine");
                add(ModBlocks.MICROWAVE.get(), "Microwave Relay (WIP)");
                add(ModBlocks.MINING_LASER.get(), "Mining Laser (WIP)");
                add(ModBlocks.OILBURNER.get(), "Oil Burner (WIP)");
                add(ModBlocks.OILBURNER_HP.get(), "Oil Burner HP (WIP)");
                add(ModBlocks.ORBUS.get(), "Orbus (WIP)");
                add(ModBlocks.ORE_SLOPPER.get(), "Ore Slopper");
                add("container.hbm_m.ore_slopper", "Ore Slopper");
                add(ModBlocks.PLASMA_FORGE.get(), "Plasma Forge");
                add(ModBlocks.PYROOVEN.get(), "Pyrolysis Oven");
                add(ModBlocks.QUADRUPOLE.get(), "Quadrupole Magnet");
                add(ModBlocks.RADGEN.get(), "Radioisotope Generator (WIP)");
                add(ModBlocks.RADIOLYSIS.get(), "Radiolysis Chamber (WIP)");
                add(ModBlocks.REACTOR_SMALL.get(), "Research Reactor");
                add(ModBlocks.RFC.get(), "Radiofrequency Cavity");
                add(ModBlocks.ROTARY_FURNACE.get(), "Rotary Furnace");
                add(ModBlocks.SAWMILL.get(), "Sawmill (WIP)");
                add(ModBlocks.SOURCE.get(), "Particle Source");
                add(ModBlocks.STIRLING.get(), "Stirling Engine (WIP)");
                add(ModBlocks.STIRLING_CREATIVE.get(), "Creative Stirling Engine (WIP)");
                add(ModBlocks.STIRLING_STEEL.get(), "Steel Stirling Engine (WIP)");
                add(ModBlocks.STRAND_CASTER.get(), "Strand Caster (WIP)");
                add(ModBlocks.TORUS.get(), "Fusion Reactor Vessel");
                add(ModBlocks.TURBINEGAS.get(), "Gas Turbine (WIP)");
                add(ModBlocks.WATZ_PUMP.get(), "WATZ Pump");
                add(ModBlocks.CHUNGUS.get(), "Chungus (WIP)");

                add("block.hbm_m.machine_battery", "Machine Battery");
                add("block.hbm_m.shredder", "Shredder");
                add("block.hbm_m.wood_burner", "Wood Burner Generator");
                add("block.hbm_m.blast_furnace", "Blast Furnace");
                add("block.hbm_m.blast_furnace_extension", "Blast Furnace Extension");
                add("block.hbm_m.heating_oven", "Heating Oven");
                add("block.hbm_m.press", "Press");
                add("block.hbm_m.crate_iron", "Iron Crate");
                add("block.hbm_m.crate_steel", "Steel Crate");
                add("block.hbm_m.crate_desh", "Desh Crate");
                add("block.hbm_m.crate_tungsten", "Tungsten Crate");
                add("block.hbm_m.crate_template", "Template Crate");

                add("block.hbm_m.det_miner", "Det Miner");
                add("block.hbm_m.concrete_vent", "Concrete Vent");
                add("block.hbm_m.concrete_fan", "Concrete Fan");
                add("block.hbm_m.concrete_marked", "Marked Concrete");
                add("block.hbm_m.concrete_cracked", "Cracked Concrete");
                add("block.hbm_m.concrete_mossy", "Mossy Concrete");
                add("block.hbm_m.concrete", "Concrete");
                add("block.hbm_m.concrete_cracked_stairs", "Concrete Cracked Stairs");
                add("block.hbm_m.concrete_cracked_slab", "Concrete Cracked Slab");
                add("block.hbm_m.concrete_mossy_stairs", "Concrete Mossy Stairs");
                add("block.hbm_m.concrete_mossy_slab", "Concrete Mossy Slab");
                add("block.hbm_m.brick_concrete", "Concrete Bricks");
                add("block.hbm_m.brick_concrete_slab", "Concrete Bricks Slab");
                add("block.hbm_m.brick_concrete_stairs", "Concrete Bricks Stairs");
                add("block.hbm_m.brick_concrete_broken", "Broken Concrete Bricks");
                add("block.hbm_m.brick_concrete_broken_slab", "Broken Concrete Bricks Slab");
                add("block.hbm_m.brick_concrete_broken_stairs", "Broken Concrete Bricks Stairs");
                add("block.hbm_m.brick_concrete_cracked", "Cracked Concrete Bricks");
                add("block.hbm_m.brick_concrete_cracked_slab", "Cracked Concrete Bricks Slab");
                add("block.hbm_m.brick_concrete_cracked_stairs", "Cracked Concrete Bricks Stairs");
                add("block.hbm_m.brick_concrete_mossy", "Mossy Concrete Bricks");
                add("block.hbm_m.brick_concrete_mossy_slab", "Mossy Concrete Bricks Slab");
                add("block.hbm_m.brick_concrete_mossy_stairs", "Mossy Concrete Bricks Stairs");
                add("block.hbm_m.brick_concrete_marked", "Marked Concrete Bricks");

                add("block.hbm_m.concrete_hazard", "Concrete Block with Hazard line");
                add("block.hbm_m.concrete_hazard_slab", "Concrete Slab with Hazard line");
                add("block.hbm_m.concrete_hazard_stairs", "Concrete Stairs with Hazard line");
                add("block.hbm_m.concrete_stairs", "Concrete Stairs");
                add("block.hbm_m.concrete_slab", "Concrete Slab");
                add("block.hbm_m.strawberry_bush", "Strawberry Bush");

                add("block.hbm_m.ore_oil", "Oil Ore");
                add("block.hbm_m.geysir_dirt", "Geysir Dirt");
                add("block.hbm_m.geysir_stone", "Geysir Stone");
                add("block.hbm_m.nuclear_fallout", "Fallout");
                add("block.hbm_m.block_fallout", "Block of Fallout");
                add("block.hbm_m.dead_dirt", "Dead Dirt");
                add("block.hbm_m.block_u233", "Uranium-233 Block");
                add("block.hbm_m.block_u235", "Uranium-235 Block");
                add("block.hbm_m.block_u238", "Uranium-238 Block");
                add("block.hbm_m.block_plutonium", "Plutonium Block");
                add("block.hbm_m.block_pu238", "Plutonium-238 Block");
                add("block.hbm_m.block_pu239", "Plutonium-239 Block");
                add("block.hbm_m.block_pu240", "Plutonium-240 Block");
                add("block.hbm_m.block_pu241", "Plutonium-241 Block");
                add("block.hbm_m.block_actinium", "Actinium Block");
                add("block.hbm_m.block_advanced_alloy", "Advanced Alloy Block");
                add("block.hbm_m.block_aluminum", "Aluminum Block");
                add("block.hbm_m.block_schrabidium", "Schrabidium Block");
                add("block.hbm_m.block_saturnite", "Saturnite Block");
                add("block.hbm_m.block_lead", "Lead Block");
                add("block.hbm_m.block_steel", "Steel Block");
                add("block.hbm_m.block_red_copper", "Red Copper Block");
                add("block.hbm_m.block_titanium", "Titanium Block");
                add("block.hbm_m.block_cobalt", "Cobalt Block");
                add("block.hbm_m.block_tungsten", "Tungsten Block");
                add("block.hbm_m.block_starmetal", "Star Metal Block");
                add("block.hbm_m.block_beryllium", "Beryllium Block");
                add("block.hbm_m.block_bismuth", "Bismuth Block");
                add("block.hbm_m.block_desh", "Desh Block");
                add("block.hbm_m.block_combine_steel", "Combine Steel Block");
                add("block.hbm_m.block_dura_steel", "Dura Steel Block");
                add("block.hbm_m.block_euphemium", "Euphemium Block");
                add("block.hbm_m.block_dineutronium", "Dineutronium Block");
                add("block.hbm_m.block_australium", "Australium Block");
                add("block.hbm_m.block_lanthanium", "Lanthanium Block");
                add("block.hbm_m.block_niobium", "Niobium Block");
                add("block.hbm_m.block_cadmium", "Cadmium Block");
                add("block.hbm_m.block_zirconium", "Zirconium Block");
                add("block.hbm_m.block_neptunium", "Neptunium Block");
                add("block.hbm_m.block_boron", "Boron Block");
                add("block.hbm_m.block_ra226", "Radium-226 Block");
                add("block.hbm_m.block_thorium", "Thorium Block");
                add("block.hbm_m.block_mox_fuel", "MOX Fuel Block");
                add("block.hbm_m.block_schrabidium_fuel", "Schrabidium Fuel Block");
                add("block.hbm_m.block_schraranium", "Schraranium Block");
                add("block.hbm_m.block_schrabidate", "Schrabidate Block");
                add("block.hbm_m.block_solinium", "Solinium Block");
                add("block.hbm_m.block_schrabidium_cluster", "Schrabidium Cluster");
                add("block.hbm_m.schrabidium_ore", "Schrabidium Ore");
                add("block.hbm_m.schrabidium_ore_nether", "Nether Schrabidium Ore");
                add("block.hbm_m.schrabidium_ore_gneiss", "Gneiss Schrabidium Ore");
                add("block.hbm_m.block_uranium_fuel", "Uranium Fuel Block");
                add("block.hbm_m.block_thorium_fuel", "Thorium Fuel Block");
                add("block.hbm_m.block_plutonium_fuel", "Plutonium Fuel Block");
                add("block.hbm_m.block_ferrouranium", "Ferrouranium Block");
                add("block.hbm_m.block_tcalloy", "TCalloy Block");
                add("block.hbm_m.block_cdalloy", "CDalloy Block");
                add(ModBlocks.DECO_STEEL.get(), "Steel Deco Block");
                add(ModBlocks.DECO_RUSTY_STEEL.get(), "Rusty Steel Deco Block");
                add(ModBlocks.DECO_TUNGSTEN.get(), "Tungsten Deco Block");
                add(ModBlocks.DECO_ALUMINUM.get(), "Aluminum Deco Block");
                add(ModBlocks.DECO_RED_COPPER.get(), "Red Copper Deco Block");
                add(ModBlocks.DECO_BERYLLIUM.get(), "Beryllium Deco Block");
                add(ModBlocks.DECO_LEAD.get(), "Lead Deco Block");
                add("block.hbm_m.depth_stone_slab", "Depth Stone Slab");
                add("block.hbm_m.depth_stone_nether_slab", "Nether Depth Stone Slab");
                add("block.hbm_m.depth_stone_stairs", "Depth Stone Stairs");
                add("block.hbm_m.barrel_plastic", "Plastic Barrel");
                add("block.hbm_m.barrel_red", "Red Barrel");
                add("block.hbm_m.airbomb", "Airbomb");
                add("block.hbm_m.balebomb_test", "Balebomb");
                add("item.hbm_m.airbomb_a", "Airbomb [Projectile]");
                add("item.hbm_m.airnukebomb_a", "Nuclear Bomb [Projectile]");

                add("block.hbm_m.geiger_counter_block", "Geiger Counter Block");
                add("block.hbm_m.decon", "Player Decontaminator");
                add("block.hbm_m.rad_absorber.base", "Radiation Absorber");
                add("block.hbm_m.rad_absorber.red", "Enhanced Radiation Absorber");
                add("block.hbm_m.rad_absorber.green", "Advanced Radiation Absorber");
                add("block.hbm_m.rad_absorber.pink", "Elite Radiation Absorber");
                add("item.hbm_m.powder_desh_mix", "Desh Blend");
                add("item.hbm_m.powder_nitan_mix", "Nitanium Blend");
                add("block.hbm_m.wire_coated", "Red Copper Wire");

                // ORES
                add(ModBlocks.SEQUESTRUM_ORE.get(), "Niter Ore");
                add(ModItems.SEQUESTRUM.get(), "Niter");
                add(ModItems.AIRSTRIKE_TEST.get(), "Airstrike Designator");
                add(ModItems.AIRSTRIKE_HEAVY.get(), "Airstrike Designator");
                add(ModItems.AIRSTRIKE_AGENT.get(), "Airstrike Designator");
                add(ModItems.AIRSTRIKE_NUKE.get(), "Airstrike Designator");
                add(ModBlocks.RESOURCE_ASBESTOS.get(), "Asbestos Cluster");
                add(ModBlocks.RESOURCE_BAUXITE.get(), "Bauxite");
                add(ModBlocks.RESOURCE_HEMATITE.get(), "Hematite");
                add(ModBlocks.RESOURCE_LIMESTONE.get(), "Limestone Stratum");
                add(ModBlocks.RESOURCE_MALACHITE.get(), "Malachite");
                add(ModBlocks.RESOURCE_SULFUR.get(), "Sulfur Cluster");
                add("block.hbm_m.cinnabar_ore_deepslate", "Deepslate Cinnabar Ore");
                add("block.hbm_m.cobalt_ore_deepslate", "Deepslate Cobalt Ore");
                add("block.hbm_m.uranium_ore", "Uranium Ore");
                add("block.hbm_m.aluminum_ore", "Aluminum Ore");
                add("block.hbm_m.aluminum_ore_deepslate", "Deepslate Aluminum Ore");
                add("block.hbm_m.titanium_ore", "Titanium Ore");
                add("block.hbm_m.titanium_ore_deepslate", "Deepslate Titanium Ore");
                add("block.hbm_m.tungsten_ore", "Tungsten Ore");
                add("block.hbm_m.asbestos_ore", "Asbestos Ore");
                add("block.hbm_m.sulfur_ore", "Sulfur Ore");
                add("block.hbm_m.cobalt_ore", "Cobalt Ore");
                add("block.hbm_m.uranium_ore_deepslate", "Deepslate Uranium Ore");
                add("block.hbm_m.thorium_ore", "Thorium Ore");
                add("block.hbm_m.thorium_ore_deepslate", "Deepslate Thorium Ore");
                add("block.hbm_m.rareground_ore", "Rare Earth Ore");
                add("block.hbm_m.rareground_ore_deepslate", "Deepslate Rare Earth Ore");
                add("block.hbm_m.lignite_ore", "Lignite Ore");
                add("block.hbm_m.beryllium_ore", "Beryllium Ore");
                add("block.hbm_m.beryllium_ore_deepslate", "Deepslate Beryllium Ore");
                add("block.hbm_m.fluorite_ore", "Fluorite Ore");
                add("block.hbm_m.lead_ore", "Lead Ore");
                add("block.hbm_m.lead_ore_deepslate", "Deepslate Lead Ore");
                add("block.hbm_m.cinnabar_ore", "Cinnabar Ore");
                add("block.hbm_m.waste_grass", "Dead Grass");
                add("block.hbm_m.waste_leaves", "Dead Leaves");
                add("block.hbm_m.freaky_alien_block", "Freaky Allien Block");
                add("block.hbm_m.reinforced_stone", "Reinforced Stone");
                add("block.hbm_m.reinforced_stone_slab", "Reinforced Stone Slab");
                add("block.hbm_m.reinforced_stone_stairs", "Reinforced Stone Stairs");
                add("block.hbm_m.switch", "Switch");
                add("tooltip.hbm_m.rad_protection.value", "Radiation Resistance: %s");
                add("tooltip.hbm_m.rad_protection.value_short", "%s rad-resistance");

                // MACHINE GUI
                add("container.hbm_m.armor_table", "Armor Modification Table");
                add("container.hbm_m.machine_assembler", "Assembly Machine");
                add("container.hbm_m.wood_burner", "Wood Burner Generator");
                add(ModBlocks.TURRET_SENTRY.get(), "Sentry Turret");
                add("container.hbm_m.turret_sentry", "Sentry Turret");
                add(ModBlocks.TURRET_CHEKHOV.get(), "Chekhov Turret");
                add("container.hbm_m.turret_chekhov", "Chekhov Turret");
                add(ModBlocks.TURRET_FRIENDLY.get(), "Friendly Turret");
                add("container.hbm_m.turret_friendly", "Friendly Turret");
                add(ModBlocks.TURRET_JEREMY.get(), "Jeremy Turret");
                add("container.hbm_m.turret_jeremy", "Jeremy Turret");
                add(ModBlocks.TURRET_TAUON.get(), "Tauon Turret");
                add("container.hbm_m.turret_tauon", "Tauon Turret");
                add(ModBlocks.TURRET_RICHARD.get(), "Richard Turret");
                add("container.hbm_m.turret_richard", "Richard Turret");
                add(ModBlocks.TURRET_HOWARD.get(), "Howard Turret");
                add("container.hbm_m.turret_howard", "Howard Turret");
                add(ModBlocks.TURRET_MAXWELL.get(), "Maxwell Turret");
                add("container.hbm_m.turret_maxwell", "Maxwell Turret");
                add(ModBlocks.TURRET_FRITZ.get(), "Fritz Turret");
                add("container.hbm_m.turret_fritz", "Fritz Turret");
                add(ModBlocks.TURRET_ARTY.get(), "Artillery Turret");
                add("container.hbm_m.turret_arty", "Artillery Turret");
                add(ModBlocks.TURRET_HIMARS.get(), "HIMARS Turret");
                add("container.hbm_m.turret_himars", "HIMARS Turret");
                add("container.hbm_m.industrial_boiler", "Industrial Boiler");
                add("container.hbm_m.solar_boiler", "Solar Boiler");
                add("container.hbm_m.solar_mirrors", "Solar Mirrors");
                add("msg.hbm_m.solar_mirror.sky_access", "Mirror has sky access");
                add("msg.hbm_m.solar_mirror.no_sky_access", "Mirror is shaded");
                add("container.hbm_m.watz_powerplant", "WATZ Reactor");
                add("container.hbm_m.hydrotreater", "Hydrotreater");
                add("container.hbm_m.deuterium_tower", "Deuterium Tower");
                add("container.hbm_m.chemical_factory", "Chemical Factory");
                add("container.hbm_m.steam_turbine", "Steam Turbine");
                add("container.hbm_m.steam_condenser", "Steam Condenser");
                add("container.hbm_m.liquefactor", "Liquefactor");
                add("container.hbm_m.core_emitter", "Core Emitter");
                add("container.hbm_m.core_injector", "Core Injector");
                add("container.hbm_m.core_receiver", "Core Receiver");
                add("container.hbm_m.turbofan", "Turbofan");
                add("container.hbm_m.industrial_turbine", "Industrial Turbine");
                add("container.hbm_m.radar", "Radar (WIP)");
                add("chat.radar.tolow", "Radar must be placed higher up!");
                add("gui.hbm_m.radar.scan_missiles", "Scan missiles");
                add("gui.hbm_m.radar.scan_players", "Scan players");
                add("gui.hbm_m.radar.smart_mode", "Smart mode");
                add("gui.hbm_m.radar.tooltip.detect_missiles", "Detect Missiles");
                add("gui.hbm_m.radar.tooltip.detect_shells", "Detect Shells");
                add("gui.hbm_m.radar.tooltip.detect_players", "Detect Players");
                add("gui.hbm_m.radar.tooltip.smart_mode", "Smart Mode");
                add("gui.hbm_m.radar.tooltip.smart_mode.desc", "Redstone output ignores ascending missiles");
                add("gui.hbm_m.radar.tooltip.red_mode", "Redstone mode");
                add("gui.hbm_m.radar.tooltip.red_mode.on", "On: Redstone output based on range");
                add("gui.hbm_m.radar.tooltip.red_mode.off", "Off: Redstone output based on tier");
                add("gui.hbm_m.radar.contact.velocity", "Velocity: %s b/t");
                add("gui.hbm_m.radar.contact.distance", "Distance: %s");
                add("gui.hbm_m.radar.contact.distance_h", "Horiz.: %s");
                add("gui.hbm_m.radar.contact.coords", "X/Y/Z: %s / %s / %s");
                add("gui.hbm_m.radar.contact.alt", "Alt.: %s");
                add("gui.hbm_m.radar.slots", "Slots");
                add("gui.hbm_m.radar.tooltip.show_map", "Show Map (WIP, can be buggy)");
                add("gui.hbm_m.radar.tooltip.toggle_gui", "Switch View");
                add("gui.hbm_m.radar.tooltip.clear_map", "Clear Map");
                add("tooltip.hbm_m.radar_linker.linked", "Linked to:");
                add("tooltip.hbm_m.radar_linker.not_linked", "Not linked. RMB a launch pad.");
                add("message.hbm_m.radar_linker.linked", "Launch pad linked to radar");
                add("container.hbm_m.fraction_tower", "Fraction Tower");
                add("container.hbm_m.turbine", "Turbine");
                add("container.hbm_m.substation", "Substation (WIP)");
                add("container.hbm_m.heating_oven", "Heating Oven");
                add("container.hbm_m.advanced_assembly_machine", "Assembly Machine");
                add(ModBlocks.CRUCIBLE.get(), "Crucible");
                add(ModBlocks.FOUNDRY_BASIN.get(), "Foundry Basin");
                add(ModBlocks.SU47_TROPHY.get(), "Su-47 Trophy");
                add(ModBlocks.FOUNDRY_OUTLET.get(), "Foundry Outlet");
                add(ModBlocks.FOUNDRY_CHANNEL.get(), "Foundry Channel");
                add("container.hbm_m.crucible", "Crucible");
                add("container.hbm_m.machine_battery", "Machine Battery");
                add("container.hbm_m.battery_socket", "Battery Socket");
                add("container.hbm_m.press", "Press");
                add("container.hbm_m.anvil_block", "Industrial Anvil");
                add("container.hbm_m.anvil", "%s Anvil");
                add("container.hbm_m.crate_iron", "Iron Crate");
                add("container.hbm_m.crate_steel", "Steel Crate");
                add("container.hbm_m.crate_desh", "Desh Crate");
                add("container.hbm_m.crate_tungsten", "Tungsten Crate");
                add("container.hbm_m.crate_template", "Template Crate");
                add("container.hbm_m.crystallizer", "Ore Acidizer");
                add("container.hbm_m.breeder", "Breeder");
                add("container.hbm_m.large_pylon", "Large Pylon");
                add("container.hbm_m.chemical_plant", "Chemical Plant");
                add("container.hbm_m.centrifuge", "Centrifuge");

                add("gui.hbm_m.battery.priority.0", "Priority: Low");
                add("gui.hbm_m.battery.priority.0.desc", "Lowest priority. Will be drained first and filled last.");
                add("gui.hbm_m.battery.priority.1", "Priority: Normal");
                add("gui.hbm_m.battery.priority.1.desc", "Standard priority for energy transfer.");
                add("gui.hbm_m.battery.priority.2", "Priority: High");
                add("gui.hbm_m.battery.priority.2.desc", "Highest priority. Will be filled first and drained last.");
                add("gui.hbm_m.battery.priority.recommended", "(Recommended)");

                add("gui.hbm_m.battery.condition.no_signal", "When there is NO redstone signal:");
                add("gui.hbm_m.battery.condition.with_signal", "When there IS a redstone signal:");

                add("gui.hbm_m.door_model_selection.title", "Door Model Selection");
                add("door.model_type.hbm_m.legacy", "Legacy");
                add("door.skin.hbm_m.round_airlock_door.default", "Standard");
                add("door.skin.hbm_m.round_airlock_door.clean", "Clean");
                add("door.skin.hbm_m.round_airlock_door.green", "Green");
                add("door.skin.hbm_m.fire_door.default", "Standard");
                add("door.skin.hbm_m.fire_door.black", "Black");
                add("door.skin.hbm_m.fire_door.orange", "Orange");
                add("door.skin.hbm_m.fire_door.trefoil", "Radiation");
                add("door.skin.hbm_m.fire_door.yellow", "Yellow");
                add("door.skin.hbm_m.secure_access_door.default", "Standard");
                add("door.skin.hbm_m.secure_access_door.gray", "Gray");
                add("door.skin.hbm_m.secure_access_door.black", "Black");
                add("door.skin.hbm_m.secure_access_door.yellow", "Yellow");
                add("door.skin.hbm_m.sliding_blast_door.default", "Standard");
                add("door.skin.hbm_m.sliding_blast_door.variant1", "Variant 1");
                add("door.skin.hbm_m.sliding_blast_door.variant2", "Variant 2");
                add("door.skin.hbm_m.sliding_seal_door.default", "Standard");
                add("door.skin.hbm_m.large_vehicle_door.default", "Clean");
                add("door.skin.hbm_m.large_vehicle_door.rad", "Radiation");
                add("door.skin.hbm_m.large_vehicle_door.clear", "Standard");
                add("door.skin.hbm_m.water_door.default", "Standard");
                add("door.skin.hbm_m.water_door.clean", "Clean");
                add("door.skin.hbm_m.qe_sliding_door.default", "Standard");
                add("door.skin.hbm_m.qe_containment_door.default", "Standard");
                add("door.skin.hbm_m.qe_containment_door.trefoil", "Radiation");
                add("door.skin.hbm_m.qe_containment_door.trefoil_yellow", "Radiation 2");
                add("door.skin.hbm_m.vault_door.default", "Vault 101");
                add("door.skin.hbm_m.vault_door.skin_106", "Vault 106");
                add("door.skin.hbm_m.vault_door.skin_2", "Vault 2");
                add("door.skin.hbm_m.vault_door.skin_99", "Vault 99");
                add("door.skin.hbm_m.vault_door.skin_81", "Vault 81");
                add("door.skin.hbm_m.vault_door.skin_111", "Vault 111");

                add(ModItems.SCREWDRIVER.get(), "Screwdriver");
                add("tooltip.hbm_m.screwdriver", "RMB click - Configure energy converter or change door skin");
                add("tooltip.hbm_m.door_skin", "Use the screwdriver to change the skin!");

                add("gui.hbm_m.battery.mode.both", "Mode: Input & Output");
                add("gui.hbm_m.battery.mode.both.desc", "All energy operations are allowed.");
                add("gui.hbm_m.battery.mode.input", "Mode: Input Only");
                add("gui.hbm_m.battery.mode.input.desc", "Only receiving energy is allowed.");
                add("gui.hbm_m.battery.mode.output", "Mode: Output Only");
                add("gui.hbm_m.battery.mode.output.desc", "Only sending energy is allowed.");
                add("gui.hbm_m.battery.mode.locked", "Mode: Locked");
                add("gui.hbm_m.battery.mode.locked.desc", "All energy operations are disabled.");

                add("gui.recipe.setRecipe", "Set Recipe");
                add("gui.recipe.duration", "Duration");
                add("gui.recipe.consumption", "Consumption");
                add("gui.recipe.input", "Input");
                add("gui.recipe.output", "Output");
                add("gui.hbm_m.fluid.empty", "Empty");

                add("tooltip.hbm_m.battery.stored", "Stored energy:");
                add("tooltip.hbm_m.battery.transfer_rate", "Charge Speed: %1$s HE/t");
                add("tooltip.hbm_m.battery.discharge_rate", "Discharge rate: %1$s HE/t");

                add("tooltip.hbm_m.machine_battery.capacity", "Capacity: %1$s HE");
                add("tooltip.hbm_m.machine_battery.charge_speed", "Charge Speed: %1$s HE/t");
                add("tooltip.hbm_m.machine_battery.discharge_speed", "Discharge Speed: %1$s HE/t");
                add("tooltip.hbm_m.machine_battery.stored", "Stored: %1$s / %2$s HE");

                // HAZARD TOOLTIPS

                add("trait.radioactive", "Radioactive");
                add("trait.blinding", "Blinding");
                add("trait.digamma", "Digamma Radiation");
                add("trait.explosive", "Flammable / Explosive");
                add("trait.hot", "Pyrophoric / Hot");
                add("trait.hydro", "Hydroreactive");
                add("trait.drop", "Dangerous Drop");
                add("sounds.hbm_m.subtitle.debris", "Debris falling");

                add("hazard.hbm_m.radiation", "[Radioactive]");
                add("hazard.hbm_m.radiation.format", "%s RAD/s");
                add("hazard.hbm_m.radiation.stack", "Stack: %s RAD/s");
                add("hazard.hbm_m.digamma", "[Digamma]");
                add("hazard.hbm_m.digamma.format", "%s mDRX/s");
                add("hazard.hbm_m.digamma.stack", "Stack: %s mDRX/s");
                add("hazard.hbm_m.blinding", "[Blinding]");
                add("hazard.hbm_m.hydro_reactive", "[Hydro-reactive]");
                add("hazard.hbm_m.explosive_on_fire", "[Flammable / Explosive]");
                add("hazard.hbm_m.pyrophoric", "[Pyrophoric / Hot]");
                add("hazard.hbm_m.explosion_strength.format", " Explosion Strength - %s");
                add("hazard.hbm_m.stack", "Stack: %s");

                add("tooltip.hbm_m.abilities", "Abilities:");
                add("tooltip.hbm_m.vein_miner", "Vein Miner (%s)");
                add("tooltip.hbm_m.aoe", "AOE (%s x %s x %s)");
                add("tooltip.hbm_m.silk_touch", "Silk Touch");
                add("tooltip.hbm_m.fortune", "Fortune (%s)");
                add("tooltip.hbm_m.right_click", "Right click - toggle ability");
                add("tooltip.hbm_m.rbmk_fuel_drx", "Advanced nuclear fuel rod with enhanced energy output");
                add("tooltip.hbm_m.shift_right_click", "Shift + Right click - disable all");

                add("message.hbm_m.vein_miner.enabled", "Vein Miner %s enabled!");
                add("message.hbm_m.vein_miner.disabled", "Vein Miner %s disabled!");
                add("message.hbm_m.aoe.enabled", "AOE %s x %s x %s enabled!");
                add("message.hbm_m.aoe.disabled", "AOE %s x %s x %s disabled!");
                add("message.hbm_m.silk_touch.enabled", "Silk Touch enabled!");
                add("message.hbm_m.silk_touch.disabled", "Silk Touch disabled!");
                add("message.hbm_m.fortune.enabled", "Fortune %s enabled!");
                add("message.hbm_m.fortune.disabled", "Fortune %s disabled!");
                add("message.hbm_m.disabled", "All abilities disabled!");
                add("message.hbm_m.loaded", "Loaded world with %s %s for Minecraft %s!");
                add("message.hbm_m.modernized", "Hbm's Nuclear Tech Mod: Modernized");
                add("message.hbm_m.new_version", "New version %s is available!");
                add("message.hbm_m.download_now", "Download now: ");
                add("message.hbm_m.button_modrinth", "[Modrinth]");
                add("message.hbm_m.button_curseforge", "[CurseForge]");
                add("message.hbm_m.support_pitch", "Enjoying the mod? Support the team:");
                add("message.hbm_m.button_boosty", "[Boosty]");
                add("message.hbm_m.button_crypto", "[Crypto]");

                add("geiger.title", "GEIGER COUNTER");
                add("geiger.title.dosimeter", "DOSIMETER");
                add("geiger.chunkRad", "Ambient radiation after shielding:");
                add("geiger.localRad", "Nearby sources after shielding:");
                add("geiger.envRad", "Total environmental radiation:");
                add("geiger.playerRad", "Player contamination:");
                add("geiger.playerRes", "Player protection:");
                add("digamma.title", "DIGAMMA DIAGNOSTIC");
                add("digamma.playerDigamma", "Digamma dose:");
                add("digamma.playerHealth", "Digamma influence:");
                add("digamma.playerRes", "Digamma resistance:");

                add("item.hbm_m.meter.rads_over_limit", ">%s RAD/s");
                add("gui.hbm_m.battery.energy.info", "%s / %s HE");
                add("gui.hbm_m.battery.energy.delta", "%s HE/t");
                add("tooltip.hbm_m.hold_shift_for_details", "<Hold SHIFT to display more info>");

                add("sounds.hbm_m.geiger_counter", "Geiger Counter clicking");
                add("sounds.hbm_m.tool.techboop", "Geiger counter beep");
                add("sounds.hbm_m.thermal_vision_on", "Thermal vision activated");
                add("sounds.hbm_m.thermal_vision_off", "Thermal vision deactivated");
                
                add("commands.hbm_m.rad.cleared", "Radiation cleared for %s players.");
                add("commands.hbm_m.rad.cleared.self", "Your radiation has been cleared.");
                add("commands.hbm_m.rad.added", "Added %s radiation to %s players.");
                add("commands.hbm_m.rad.added.self", "You have been given %s radiation.");
                add("commands.hbm_m.rad.removed", "Removed %s radiation from %s players.");
                add("commands.hbm_m.rad.removed.self", "%s radiation has been removed from you.");
                add("commands.hbm_m.explosion.success", "Triggered nuclear explosion: %s");
                add("commands.hbm_m.explosion.unknown_type", "Unknown explosion type");
                add("commands.hbm_m.explosion.not_server_level", "This command must run on a server level");
                add("commands.hbm_m.explosion.greedy_too_short", "Expected key:value options and three coordinates (x y z)");
                add("commands.hbm_m.explosion.bad_coord_suffix", "Provide all three coordinates (x y z) or none to use the command source position");
                add("commands.hbm_m.explosion.bad_key_value", "Invalid key:value token or coordinate");
                add("commands.hbm_m.explosion.unsupported_key", "This explosion type does not support option: %s");
                
                // DEATH ATTACK MESSAGES
                add("death.attack.radiation", "Player %s die from Digamma Poisoning");
                add("death.attack.hardlanding_smash", "%1$s was flattened by %2$s");

                add("advancements.hbm_m.radiation_200.title", "Hooray, Radiation!");
                add("advancements.hbm_m.radiation_200.description", "Reach a radiation level of 200 RAD");
                add("advancements.hbm_m.radiation_1000.title", "Ouch, Radiation!");
                add("advancements.hbm_m.radiation_1000.description", "Die from radiation sickness");

                add("chat.hbm_m.structure.obstructed", "Placement obstructed by other blocks!");
                add("chat.hbm_m.chungus.on", "Leviathan Turbine: ON");
                add("chat.hbm_m.chungus.off", "Leviathan Turbine: OFF");

                add("text.autoconfig.hbm_m.title", "Radiation Settings (HBM Modernized)");

                // CONFIG

                // ── Config GUI (config.hbm_m.*) — custom vanilla-widget menu ──
                add("config.hbm_m.title", "HBM Modernized Settings");
                add("config.hbm_m.tab.client", "Client");
                add("config.hbm_m.tab.server", "Server");
                add("config.hbm_m.save", "Save");
                add("config.hbm_m.apply", "Apply");
                add("config.hbm_m.restart.title", "Restart Required");
                add("config.hbm_m.restart.message", "Some changes require a game restart or resource reload (F3+T) to take effect. Apply anyway?");
                add("config.hbm_m.reset", "Reset");
                add("config.hbm_m.reset.all", "Reset All");
                add("config.hbm_m.reset.title", "Reset settings?");
                add("config.hbm_m.reset.message", "Reset all values of the current side to their defaults? Changes apply after saving.");

                add("text.autoconfig.hbm_m.category.general", "General Settings");
                add("text.autoconfig.hbm_m.option.enableRadiation", "Enable radiation");
                add("text.autoconfig.hbm_m.option.enableChunkRads", "Enable chunk radiation");
                add("text.autoconfig.hbm_m.category.hazards", "HBM Hazards");
                add("text.autoconfig.hbm_m.option.enableHotHazard", "HBM hot materials");
                add("text.autoconfig.hbm_m.option.enableExplosiveHazard", "HBM explosive materials");
                add("text.autoconfig.hbm_m.option.enableHydroactiveHazard", "HBM hydroactive materials");
                add("text.autoconfig.hbm_m.option.enableBlindingHazard", "HBM blinding materials");
                add("text.autoconfig.hbm_m.option.enableToxicGasHazard", "HBM toxic gases and spills");
                add("text.autoconfig.hbm_m.option.enableDigammaHazard", "HBM digamma radiation");
                add("text.autoconfig.hbm_m.option.enableAirborneAsbestos", "Visible HBM airborne asbestos");
                add("text.autoconfig.hbm_m.option.enableBerylliosis", "Beryllium dust exposure");
                add("text.autoconfig.hbm_m.option.enableMOTD", "Join MOTD and update notice");
                add("text.autoconfig.hbm_m.option.usePrismSystem", "Use PRISM system (otherwise Simple), WIP");

                add("text.autoconfig.hbm_m.category.world_effects", "World Effects");

                add("text.autoconfig.hbm_m.option.enableRadFogEffect", "Radioactive Chunk Fog");
                add("text.autoconfig.hbm_m.option.enableRadFogEffect.@Tooltip", "Fog particles when chunk radiation ≥100 RAD (1 in 20 ticks), matching 1.7.10 fogRad/fogCh. Threshold and rate are fixed in code.");
                add("text.autoconfig.hbm_m.option.worldRadEffects", "World Radiation Effects");
                add("text.autoconfig.hbm_m.option.worldRadEffects.@Tooltip", "1.7.10 parity (RadiationConfig.worldRadEffects): grass/leaves mutation at ≥10 RAD/chunk, 5 chunks/tick, 10 passes. Thresholds are fixed in code.");
                add("text.autoconfig.hbm_m.option.taintTrails","Taint Trails");
                add("text.autoconfig.hbm_m.option.taintTrails.@Tooltip","When infected, the player leaves behind taint traces.");

                add("text.autoconfig.hbm_m.category.player", "Player");

                add("text.autoconfig.hbm_m.option.maxPlayerRad", "Max player radiation level");
                add("text.autoconfig.hbm_m.option.radDecay", "Player radiation decay rate");
                add("text.autoconfig.hbm_m.option.radDamage", "Radiation damage");
                add("text.autoconfig.hbm_m.option.radDamageThreshold", "Radiation damage threshold");
                add("text.autoconfig.hbm_m.option.radSickness", "Nausea threshold");
                add("text.autoconfig.hbm_m.option.radWater", "Water negative effect threshold, WIP");
                add("text.autoconfig.hbm_m.option.radConfusion", "Confusion threshold, WIP");
                add("text.autoconfig.hbm_m.option.radBlindness", "Blindness threshold");

                add("text.autoconfig.hbm_m.category.overlay", "Screen Overlays");

                add("text.autoconfig.hbm_m.option.radiationPixelEffect", "Radiation Screen Pixel Effect");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.enableRadiationPixelEffect", "Enable Radiation Screen Pixel Effect");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelEffectThreshold", "Pixel Effect Threshold");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelMaxIntensityRad", "Pixel Effect Max Intensity");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelEffectMaxDots", "Max Pixel Count");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelEffectGreenChance", "Green Pixel Chance");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelMinLifetime", "Min Pixel Lifetime");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelMaxLifetime", "Max Pixel Lifetime");
                add("text.autoconfig.hbm_m.option.obstructionHighlight", "Multiblock Obstruction Highlight");
                add("text.autoconfig.hbm_m.option.obstructionHighlight.enableObstructionHighlight", "Enable Obstruction Highlight");
                add("text.autoconfig.hbm_m.option.obstructionHighlight.enableObstructionHighlight.@Tooltip", "If enabled, blocks obstructing multiblock placement\nwill be highlighted with a red box.");
                add("text.autoconfig.hbm_m.option.obstructionHighlight.obstructionHighlightAlpha", "Obstruction Highlight Opacity");
                add("text.autoconfig.hbm_m.option.obstructionHighlight.obstructionHighlightAlpha.@Tooltip", "Sets the opacity of the highlight box's fill.\n0% = Invisible, 100% = Solid.");
                add("text.autoconfig.hbm_m.option.obstructionHighlight.obstructionHighlightDuration", "Highlight Duration (sec)");
                add("text.autoconfig.hbm_m.option.obstructionHighlight.obstructionHighlightDuration.@Tooltip", "The duration in seconds for how long the obstruction highlight will be visible.");
                add("text.autoconfig.hbm_m.option.infoToastOffsetX", "Info tooltip: left offset");
                add("text.autoconfig.hbm_m.option.infoToastOffsetY", "Info tooltip: top offset");
                add("text.autoconfig.hbm_m.option.infoToastOffsetX.@Tooltip", "Distance from the left edge of the screen.");
                add("text.autoconfig.hbm_m.option.infoToastOffsetY.@Tooltip", "Distance from the top edge of the screen.");

                add("text.autoconfig.hbm_m.category.chunk", "Chunk");

                add("text.autoconfig.hbm_m.option.maxRad", "Max chunk radiation");
                add("text.autoconfig.hbm_m.option.fogRad", "Fog radiation threshold");
                add("text.autoconfig.hbm_m.option.fogCh", "Fog chance (1 in fogCh), WIP");
                add("text.autoconfig.hbm_m.option.radChunkDecay", "Chunk radiation decay rate");
                add("text.autoconfig.hbm_m.option.radChunkSpreadFactor", "Chunk radiation spread factor");
                add("text.autoconfig.hbm_m.option.radSpreadThreshold", "Radiation spread threshold");
                add("text.autoconfig.hbm_m.option.minRadDecayAmount", "Min decay per tick");
                add("text.autoconfig.hbm_m.option.radSourceInfluenceFactor", "Source influence factor");
                add("text.autoconfig.hbm_m.option.radRandomizationFactor", "Chunk radiation randomization factor");

                add("text.autoconfig.hbm_m.category.rendering", "Rendering");

                add("text.autoconfig.hbm_m.option.modelUpdateDistance", "Distance for .obj model animated parts rendering");
                add("text.autoconfig.hbm_m.option.modelStaticRenderDistance", "Distance for .obj model static parts rendering");
                add("text.autoconfig.hbm_m.option.enableOcclusionCulling", "Enable model occlusion culling");
                add("text.autoconfig.hbm_m.option.useInstancedStaticRendering", "Instanced batching for obj model parts");
                add("text.autoconfig.hbm_m.option.useSlicedLight", "Sliced light (2×4×2 probes)");
                add("text.autoconfig.hbm_m.option.useMultiDrawIndirect", "Multi-draw indirect (MDI)");

                add("text.autoconfig.hbm_m.option.vatsRenderDistanceChunks", "VATS render distance (chunks)");

                add("text.autoconfig.hbm_m.category.debug", "Debug");

                add("text.autoconfig.hbm_m.option.enableDebugRender", "Enable radiation debug render");
                add("text.autoconfig.hbm_m.option.debugRenderTextSize", "Debug render text size");
                add("text.autoconfig.hbm_m.option.debugRenderDistance", "Debug render distance (chunks)");
                add("text.autoconfig.hbm_m.option.debugRenderInSurvival", "Show debug render in survival mode");
                add("text.autoconfig.hbm_m.option.enableDebugLogging", "Enable debug logging");

                add("key.hbm_m.open_config", "Open configuration menu");
                add("key.categories.hbm_m", "HBM Modernized");

                add("text.autoconfig.hbm_m.option.enableRadiation.@Tooltip", "If disabled, all radiation is turned off (chunks, items)");
                add("text.autoconfig.hbm_m.option.enableChunkRads.@Tooltip", "If disabled, chunk radiation is always 0");
                add("text.autoconfig.hbm_m.option.enableHydroactiveHazard.@Tooltip", "Only explicitly assigned hbm_m materials react with water; other mods' items remain safe.");
                add("text.autoconfig.hbm_m.option.enableAirborneAsbestos.@Tooltip", "Exposure occurs only inside visible hbm_m clouds. Carrying, mining, and processing ordinary asbestos are safe.");
                add("text.autoconfig.hbm_m.option.decontaminatorCleanupPerTick", "Decontaminator cleanup per tick");
                add("text.autoconfig.hbm_m.option.decontaminatorCleanupPerTick.@Tooltip", "Player RAD removed each tick while standing in an HBM decontaminator.");
                add("text.autoconfig.hbm_m.option.absorberCleanupMultiplier", "Radiation absorber cleanup multiplier");
                add("text.autoconfig.hbm_m.option.absorberCleanupMultiplier.@Tooltip", "Scales ambient radiation removed by all HBM absorber tiers.");
                add("text.autoconfig.hbm_m.option.enableMOTD.@Tooltip", "Welcome message on world join and a notice when a newer release is on Modrinth");
                add("text.autoconfig.hbm_m.option.usePrismSystem.@Tooltip", "Use PRISM system for chunk radiation (WIP)");

                add("text.autoconfig.hbm_m.option.maxPlayerRad.@Tooltip", "Maximum radiation the player can accumulate");
                add("text.autoconfig.hbm_m.option.radDecay.@Tooltip", "How fast player radiation decays per tick");
                add("text.autoconfig.hbm_m.option.radDamage.@Tooltip", "Damage per tick when above threshold (Will be reworked)");
                add("text.autoconfig.hbm_m.option.radDamageThreshold.@Tooltip", "Player starts taking damage above this value");
                add("text.autoconfig.hbm_m.option.radSickness.@Tooltip", "Threshold for nausea effect");
                add("text.autoconfig.hbm_m.option.radWater.@Tooltip", "Threshold for water negative effect (WIP)");
                add("text.autoconfig.hbm_m.option.radConfusion.@Tooltip", "Threshold for confusion effect (WIP)");
                add("text.autoconfig.hbm_m.option.radBlindness.@Tooltip", "Threshold for blindness effect");

                add("text.autoconfig.hbm_m.option.radiationPixelEffect.enableRadiationPixelEffect.@Tooltip", "Shows random, flickering pixels on the screen when the player is exposed to incoming radiation.");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelEffectThreshold.@Tooltip", "The minimum incoming radiation (RAD/s) required for the visual interference effect to appear.");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelMaxIntensityRad.@Tooltip", "The level of incoming radiation (RAD/s) at which the pixel effect reaches its maximum strength (maximum number of pixels).");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelEffectMaxDots.@Tooltip", "The maximum number of pixels that can be on the screen at once when the effect is at its peak intensity. Affects performance on weak systems.");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelEffectGreenChance.@Tooltip", "The probability (from 0.0 to 1.0) that a newly appeared pixel will be green instead of white. E.g., 0.1 = 10% chance.");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelMinLifetime.@Tooltip", "The minimum time (in ticks) a single pixel will stay on the screen. 20 ticks = 1 second.");
                add("text.autoconfig.hbm_m.option.radiationPixelEffect.radiationPixelMaxLifetime.@Tooltip", "The maximum time (in ticks) a single pixel will stay on the screen. A random value between min and max lifetime is chosen for each pixel.");
                
                add("text.autoconfig.hbm_m.option.maxRad.@Tooltip", "Maximum chunk radiation");
                add("text.autoconfig.hbm_m.option.fogRad.@Tooltip", "Chunk radiation for fog to appear (WIP)");
                add("text.autoconfig.hbm_m.option.fogCh.@Tooltip", "Chance for fog to appear (WIP)");
                add("text.autoconfig.hbm_m.option.radChunkDecay.@Tooltip", "How fast chunk radiation decays");
                add("text.autoconfig.hbm_m.option.radChunkSpreadFactor.@Tooltip", "How much radiation spreads to neighboring chunks");
                add("text.autoconfig.hbm_m.option.radSpreadThreshold.@Tooltip", "Below this, radiation doesn't spread");
                add("text.autoconfig.hbm_m.option.minRadDecayAmount.@Tooltip", "Minimum decay per tick in chunk");
                add("text.autoconfig.hbm_m.option.radSourceInfluenceFactor.@Tooltip", "Influence of radioactive blocks in chunk");
                add("text.autoconfig.hbm_m.option.radRandomizationFactor.@Tooltip", "Randomization factor for chunk radiation");

                add("text.autoconfig.hbm_m.option.modelUpdateDistance.@Tooltip", "Distance for .obj model animated parts rendering (in chunks)");
                add("text.autoconfig.hbm_m.option.modelStaticRenderDistance.@Tooltip", "Distance for .obj model static parts rendering (in chunks)");
                add("text.autoconfig.hbm_m.option.enableOcclusionCulling.@Tooltip", "Enable model occlusion culling (disable if your models are not rendering correctly)");
                add("text.autoconfig.hbm_m.option.useInstancedStaticRendering.@Tooltip", "Use batch rendering for obj parts. This greatly improves rendering performance in shaderless mode. If you experience issues, disable it");
                add("text.autoconfig.hbm_m.option.useSlicedLight.@Tooltip", "16 light probes instead of 8 corners — better on tall towers. Incompatible with MDI: parts fall back to separate instanced draws. Reload resources (F3+T) after changing.");
                add("text.autoconfig.hbm_m.option.useMultiDrawIndirect.@Tooltip", "One glMultiDrawElementsIndirect per frame instead of many instanced draws (no shader pack). Helps with large fields of identical machines. Does not apply with sliced light or GPU bone skinning.");

                add("text.autoconfig.hbm_m.option.vatsRenderDistanceChunks.@Tooltip","Max distance for mob health highlighting. Higher values increase range but reduce performance.");

                add("text.autoconfig.hbm_m.option.enableDebugRender.@Tooltip", "Whether radiation debug render is enabled (F3)");
                add("text.autoconfig.hbm_m.option.debugRenderTextSize.@Tooltip", "Debug render text size");
                add("text.autoconfig.hbm_m.option.debugRenderDistance.@Tooltip", "Debug render distance (in chunks)");
                add("text.autoconfig.hbm_m.option.debugRenderInSurvival.@Tooltip", "Show debug renderer in survival mode");
                add("text.autoconfig.hbm_m.option.enableDebugLogging.@Tooltip", "If disabled, deep logging of game events will be active. Do not enable unless you experience problems");

                // ── Missing categories & options (weapons / machines / nukes / explosions / rendering gaps) ──
                add("text.autoconfig.hbm_m.category.weapons", "Weapons");
                add("text.autoconfig.hbm_m.category.machines", "Machines");
                add("text.autoconfig.hbm_m.category.nukes", "Nukes");
                add("text.autoconfig.hbm_m.category.explosions", "Explosions");

                add("text.autoconfig.hbm_m.option.dropSingularity", "Drop singularity on item despawn");
                add("text.autoconfig.hbm_m.option.dropSingularity.@Tooltip", "Spawns a singularity/black hole when a singularity item is dropped (WeaponConfig.dropSing).");
                add("text.autoconfig.hbm_m.option.dropCell", "Antimatter explosion on cell drop");
                add("text.autoconfig.hbm_m.option.dropCell.@Tooltip", "Triggers an antimatter explosion when an antimatter cell/pellet is dropped (WeaponConfig.dropCell).");

                add("text.autoconfig.hbm_m.option.machineRadar", "Radar");
                add("text.autoconfig.hbm_m.option.machineRadar.generateChunks", "Generate chunks");
                add("text.autoconfig.hbm_m.option.machineRadar.generateChunks.@Tooltip", "When enabled, the radar forces loading/generation of the chunks it scans.");
                add("text.autoconfig.hbm_m.option.frackingTower", "Fracking Tower");
                add("text.autoconfig.hbm_m.option.frackingTower.maxPower", "Max power");
                add("text.autoconfig.hbm_m.option.frackingTower.maxPower.@Tooltip", "Maximum energy the fracking tower can store.");
                add("text.autoconfig.hbm_m.option.frackingTower.consumption", "Power consumption");
                add("text.autoconfig.hbm_m.option.frackingTower.consumption.@Tooltip", "Energy consumed per operation.");
                add("text.autoconfig.hbm_m.option.frackingTower.solutionRequired", "Solution required");
                add("text.autoconfig.hbm_m.option.frackingTower.solutionRequired.@Tooltip", "Fracking solution (mB) consumed per operation.");
                add("text.autoconfig.hbm_m.option.frackingTower.delay", "Operation delay");
                add("text.autoconfig.hbm_m.option.frackingTower.delay.@Tooltip", "Ticks between each fracking operation.");
                add("text.autoconfig.hbm_m.option.frackingTower.oilPerDeposit", "Oil per deposit");
                add("text.autoconfig.hbm_m.option.frackingTower.oilPerDeposit.@Tooltip", "Oil (mB) yielded per normal deposit.");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerDepositMin", "Min gas per deposit");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerDepositMin.@Tooltip", "Minimum gas (mB) yielded per normal deposit.");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerDepositMax", "Max gas per deposit");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerDepositMax.@Tooltip", "Maximum gas (mB) yielded per normal deposit.");
                add("text.autoconfig.hbm_m.option.frackingTower.drainChance", "Deposit drain chance");
                add("text.autoconfig.hbm_m.option.frackingTower.drainChance.@Tooltip", "Chance (0–1) that an operation drains the deposit.");
                add("text.autoconfig.hbm_m.option.frackingTower.oilPerBedrockDeposit", "Oil per bedrock deposit");
                add("text.autoconfig.hbm_m.option.frackingTower.oilPerBedrockDeposit.@Tooltip", "Oil (mB) yielded per bedrock deposit.");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerBedrockDepositMin", "Min gas per bedrock deposit");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerBedrockDepositMin.@Tooltip", "Minimum gas (mB) yielded per bedrock deposit.");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerBedrockDepositMax", "Max gas per bedrock deposit");
                add("text.autoconfig.hbm_m.option.frackingTower.gasPerBedrockDepositMax.@Tooltip", "Maximum gas (mB) yielded per bedrock deposit.");
                add("text.autoconfig.hbm_m.option.frackingTower.destructionRange", "Destruction range");
                add("text.autoconfig.hbm_m.option.frackingTower.destructionRange.@Tooltip", "Explosion radius when a fracking tower is destroyed.");

                add("text.autoconfig.hbm_m.option.gadgetRadius", "Gadget radius");
                add("text.autoconfig.hbm_m.option.gadgetRadius.@Tooltip", "Radius of the Gadget.");
                add("text.autoconfig.hbm_m.option.boyRadius", "Little Boy radius");
                add("text.autoconfig.hbm_m.option.boyRadius.@Tooltip", "Radius of Little Boy.");
                add("text.autoconfig.hbm_m.option.manRadius", "Fat Man radius");
                add("text.autoconfig.hbm_m.option.manRadius.@Tooltip", "Radius of Fat Man.");
                add("text.autoconfig.hbm_m.option.mikeRadius", "Ivy Mike radius");
                add("text.autoconfig.hbm_m.option.mikeRadius.@Tooltip", "Radius of Ivy Mike.");
                add("text.autoconfig.hbm_m.option.tsarRadius", "Tsar Bomba radius");
                add("text.autoconfig.hbm_m.option.tsarRadius.@Tooltip", "Radius of the Tsar Bomba.");
                add("text.autoconfig.hbm_m.option.prototypeRadius", "Prototype radius");
                add("text.autoconfig.hbm_m.option.prototypeRadius.@Tooltip", "Radius of the Prototype.");
                add("text.autoconfig.hbm_m.option.fleijaRadius", "F.L.E.I.J.A. radius");
                add("text.autoconfig.hbm_m.option.fleijaRadius.@Tooltip", "Radius of F.L.E.I.J.A.");
                add("text.autoconfig.hbm_m.option.soliniumRadius", "Solinium radius");
                add("text.autoconfig.hbm_m.option.soliniumRadius.@Tooltip", "Radius of the blue rinse (Solinium).");
                add("text.autoconfig.hbm_m.option.n2Radius", "N2 mine radius");
                add("text.autoconfig.hbm_m.option.n2Radius.@Tooltip", "Radius of the N2 mine.");
                add("text.autoconfig.hbm_m.option.missileRadius", "Nuclear missile radius");
                add("text.autoconfig.hbm_m.option.missileRadius.@Tooltip", "Radius of the nuclear missile.");
                add("text.autoconfig.hbm_m.option.mirvRadius", "MIRV radius");
                add("text.autoconfig.hbm_m.option.mirvRadius.@Tooltip", "Radius of a MIRV.");
                add("text.autoconfig.hbm_m.option.fatmanRadius", "Fatman launcher radius");
                add("text.autoconfig.hbm_m.option.fatmanRadius.@Tooltip", "Radius of the Fatman Launcher.");
                add("text.autoconfig.hbm_m.option.nukaRadius", "Nuka grenade radius");
                add("text.autoconfig.hbm_m.option.nukaRadius.@Tooltip", "Radius of the nuka grenade.");
                add("text.autoconfig.hbm_m.option.aSchrabRadius", "Anti-schrabidium radius");
                add("text.autoconfig.hbm_m.option.aSchrabRadius.@Tooltip", "Radius of dropped anti-schrabidium.");

                add("text.autoconfig.hbm_m.option.mk5TickTimeMs", "MK5 tick time (ms)");
                add("text.autoconfig.hbm_m.option.mk5TickTimeMs.@Tooltip", "Minimum milliseconds per tick allocated for MK5 chunk processing.");
                add("text.autoconfig.hbm_m.option.blastSpeed", "Blast speed");
                add("text.autoconfig.hbm_m.option.blastSpeed.@Tooltip", "Base speed of MK3/Tom detonations (blocks/tick).");
                add("text.autoconfig.hbm_m.option.falloutRangePercent", "Fallout range (%)");
                add("text.autoconfig.hbm_m.option.falloutRangePercent.@Tooltip", "Radius of the fallout area as a percentage of the base blast radius.");
                add("text.autoconfig.hbm_m.option.falloutDelay", "Fallout delay");
                add("text.autoconfig.hbm_m.option.falloutDelay.@Tooltip", "Ticks to wait between each fallout chunk computation.");
                add("text.autoconfig.hbm_m.option.enableChunkLoading", "Enable chunk loading");
                add("text.autoconfig.hbm_m.option.enableChunkLoading.@Tooltip", "Allows procedural explosions to keep the central chunk loaded and generate new chunks.");
                add("text.autoconfig.hbm_m.option.explosionAlgorithm", "Explosion algorithm");
                add("text.autoconfig.hbm_m.option.explosionAlgorithm.@Tooltip", "0 = Legacy, 1 = Threaded DDA, 2 = Threaded DDA with damage accumulation.");
                add("text.autoconfig.hbm_m.option.enableCraterBiomes", "Enable crater biomes");
                add("text.autoconfig.hbm_m.option.enableCraterBiomes.@Tooltip", "Converts the crater left by nuclear explosions into radioactive crater biomes.");
                add("text.autoconfig.hbm_m.option.craterBiomeInnerRad", "Inner crater biome RAD/s");
                add("text.autoconfig.hbm_m.option.craterBiomeInnerRad.@Tooltip", "RAD/s applied to the player inside the inner_crater biome.");
                add("text.autoconfig.hbm_m.option.craterBiomeRad", "Crater biome RAD/s");
                add("text.autoconfig.hbm_m.option.craterBiomeRad.@Tooltip", "RAD/s applied to the player inside the crater biome.");
                add("text.autoconfig.hbm_m.option.craterBiomeOuterRad", "Outer crater biome RAD/s");
                add("text.autoconfig.hbm_m.option.craterBiomeOuterRad.@Tooltip", "RAD/s applied to the player inside the outer_crater biome.");
                add("text.autoconfig.hbm_m.option.craterBiomeWaterMult", "Crater biome water multiplier");
                add("text.autoconfig.hbm_m.option.craterBiomeWaterMult.@Tooltip", "Multiplier applied to crater biome RAD/s when the player is in water or rain.");
                add("text.autoconfig.hbm_m.option.limitExplosionLifespan", "Explosion lifespan limit");
                add("text.autoconfig.hbm_m.option.limitExplosionLifespan.@Tooltip", "How long an explosion can stay unloaded before it dies (seconds). 0 = unlimited.");

                // Rendering — missing missile tracking and instanced render options
                add("text.autoconfig.hbm_m.option.enableMissileNetworkTrack", "Track missiles over network");
                add("text.autoconfig.hbm_m.option.missileTrackMaxRangeBlocks", "Missile track max range (blocks)");
                add("text.autoconfig.hbm_m.option.missileTrackMaxRangeBlocks.@Tooltip", "Maximum distance (in blocks) at which missiles are network-tracked. 0 = unlimited.");
                add("text.autoconfig.hbm_m.option.missileTrackInterval", "Missile track interval");
                add("text.autoconfig.hbm_m.option.missileTrackInterval.@Tooltip", "How often (in ticks) missile positions are synced to clients.");
                add("text.autoconfig.hbm_m.option.instanceVboOrphanBeforeUpload", "Instance VBO orphaning");
                add("text.autoconfig.hbm_m.option.instanceVboOrphanBeforeUpload.@Tooltip", "Orphan the instance VBO (glBufferData NULL) before upload to avoid driver sync stalls. Disable only if it causes issues.");
                add("text.autoconfig.hbm_m.option.gpuBoneSkinning", "GPU bone skinning");
                add("text.autoconfig.hbm_m.option.gpuBoneSkinning.@Tooltip", "Compute base×part matrices on the GPU for the advanced assembler instanced path (vanilla only; Iris/Oculus use a separate path).");
                add("text.autoconfig.hbm_m.option.mdiDebugLogDispatch", "MDI debug log dispatch");
                add("text.autoconfig.hbm_m.option.mdiDebugLogDispatch.@Tooltip", "Log one INFO line per MDI dispatch (sub-draw count, instances, atlas).");
                add("text.autoconfig.hbm_m.option.mdiVerboseSubdraws", "MDI verbose subdraws");
                add("text.autoconfig.hbm_m.option.mdiVerboseSubdraws.@Tooltip", "Log one INFO line per MDI command (part tag, baseInstance, etc.).");
                add("text.autoconfig.hbm_m.option.maxInstancedInstancesPerPart", "Max instances per part");
                add("text.autoconfig.hbm_m.option.maxInstancedInstancesPerPart.@Tooltip", "Maximum instances per OBJ part for instanced static rendering. Large machine fields need 4096+.");

                // DAMAGE TYPES FOR POWER ARMOR TOOLTIPS
                add("damage.type.physical", "Physical");
                add("damage.type.explosion", "Explosion");
                add("damage.type.fire", "Fire");
                add("damage.type.energy", "Energy");
                add("damage.type.radiation", "Radiation");
                add("damage.type.cold", "Cold");
                add("damage.type.fall", "Fall");
                add("damage.type.projectile", "Projectile");
                add("armor.fsb.damageResistance", "Damage Resistance:");

                // DAMAGE RESISTANCE TOOLTIPS (ported from original HBM)
                add("damage.inset", "Resistances when worn in set:");
                add("damage.item", "Resistances when worn:");
                add("damage.category.EN", "Energy");
                add("damage.category.EXPL", "Explosion");
                add("damage.category.FIRE", "Fire");
                add("damage.category.PHYS", "Physical");
                add("damage.exact.fall", "Fall damage");

                // ══════════════════════════════════════════════════════════════════════
                // DEV: Namen fuer importierte fehlende Bloecke (siehe ModBlocks DEV-Sektion)
                // ══════════════════════════════════════════════════════════════════════
                add(ModBlocks.ANCIENT_SCRAP.get(), "Ancient Scrap Metal");
                add(ModBlocks.ASH_DIGAMMA.get(), "Ash");
                add(ModBlocks.ASPHALT_LIGHT.get(), "Glowing Asphalt");
                add(ModBlocks.BARBED_WIRE_ACID.get(), "Caustic Barbed Wire");
                add(ModBlocks.BARBED_WIRE_ULTRADEATH.get(), "Radioactive Barbed Wire");
                add(ModBlocks.BASALT.get(), "Basalt");
                add(ModBlocks.BASALT_SMOOTH.get(), "Smooth Basalt");
                add(ModBlocks.BASALT_TILES.get(), "Basalt Tiles");
                add(ModBlocks.BATTERY_LITHIUM_BLOCK.get(), "Lithium-Ion Battery (LEGACY)");
                add(ModBlocks.BATTERY_POTATO_BLOCK.get(), "Potato Battery");
                add(ModBlocks.BATTERY_SCHRABIDIUM_BLOCK.get(), "Schrabidium Battery (LEGACY)");
                add(ModBlocks.BLAST_DOOR.get(), "Sliding Blast Door");
                add(ModBlocks.BLOCK_ALUMINIUM.get(), "Block of Aluminium");
                add(ModBlocks.BOXCAR.get(), "Boxcar");
                add(ModBlocks.BRICK_ASBESTOS.get(), "Asbestos Bricks");
                add(ModBlocks.BRICK_COMPOUND.get(), "Compound Mesh");
                add(ModBlocks.BRICK_JUNGLE.get(), "Enargite Bricks");
                add(ModBlocks.BRICK_JUNGLE_CIRCLE.get(), "Mechanist's Circle");
                add(ModBlocks.BRICK_JUNGLE_CRACKED.get(), "Cracked Enargite Bricks");
                add(ModBlocks.BRICK_JUNGLE_FRAGILE.get(), "Brittle Enargite Bricks");
                add(ModBlocks.BRICK_JUNGLE_GLYPH.get(), "Enargite Glyph Bricks");
                add(ModBlocks.BRICK_JUNGLE_LAVA.get(), "Magmatic Enargite Bricks");
                add(ModBlocks.BRICK_JUNGLE_MYSTIC.get(), "Arcane Enargite Bricks");
                add(ModBlocks.BRICK_JUNGLE_OOZE.get(), "Radioactive Enargite Bricks");
                add(ModBlocks.BRICK_JUNGLE_TRAP.get(), "Trapped Enargite Bricks");
                add(ModBlocks.BRICK_RED.get(), "Red Room Brick");
                add(ModBlocks.BROADCASTER_PC.get(), "Corrupted Broadcaster");
                add(ModBlocks.CABLE_DETECTOR.get(), "Redstone Power Switch");
                add(ModBlocks.CABLE_DIODE.get(), "Red Copper Diode");
                add(ModBlocks.CABLE_SWITCH.get(), "Power Switch");
                add(ModBlocks.CAPACITOR_BUS.get(), "Capacitor Bus (LEGACY)");
                add(ModBlocks.CAPACITOR_COPPER.get(), "Old Capacitor");
                add(ModBlocks.CAPACITOR_GOLD.get(), "Golden Capacitor (LEGACY)");
                add(ModBlocks.CAPACITOR_NIOBIUM.get(), "Niobium Capacitor (LEGACY)");
                add(ModBlocks.CAPACITOR_SCHRABIDATE.get(), "Schrabidate Capacitor (LEGACY)");
                add(ModBlocks.CAPACITOR_TANTALIUM.get(), "Tantalum Capacitor (LEGACY)");
                add(ModBlocks.CHARGE_C4.get(), "Demolition Charge");
                add(ModBlocks.CHARGE_DYNAMITE.get(), "Time Bomb");
                add(ModBlocks.CHARGE_MINER.get(), "Timed Mining Charge");
                add(ModBlocks.CHARGE_SEMTEX.get(), "Semtex Mining Charge");
                add(ModBlocks.CHLORINE_GAS.get(), "Chlorine Gas");
                add(ModBlocks.CLUSTER_ALUMINIUM.get(), "Aluminium Ore Cluster");
                add(ModBlocks.CLUSTER_COPPER.get(), "Copper Ore Cluster");
                add(ModBlocks.CLUSTER_DEPTH_IRON.get(), "Depth Iron Ore Cluster");
                add(ModBlocks.CLUSTER_DEPTH_TITANIUM.get(), "Depth Titanium Ore Cluster");
                add(ModBlocks.CLUSTER_DEPTH_TUNGSTEN.get(), "Depth Tungsten Ore Cluster");
                add(ModBlocks.CLUSTER_IRON.get(), "Iron Ore Cluster");
                add(ModBlocks.CLUSTER_TITANIUM.get(), "Titanium Ore Cluster");
                add(ModBlocks.CM_FLUX.get(), "Neutron Flux Receiver");
                add(ModBlocks.CM_HEAT.get(), "Heat Receiver");
                add(ModBlocks.CMB_BRICK.get(), "CMB Steel Tile");
                add(ModBlocks.CMB_BRICK_REINFORCED.get(), "Reinforced CMB Bricks");
                add(ModBlocks.COMPACT_LAUNCHER.get(), "Compact Launch Pad");
                add(ModBlocks.CONCRETE_COLORED_EXT_BRONZE.get(), "Builder's Choice Concrete - Bronze Plating");
                add(ModBlocks.CONCRETE_COLORED_EXT_HAZARD.get(), "Builder's Choice Concrete - Hazard Stripe");
                add(ModBlocks.CONCRETE_COLORED_EXT_INDIGO.get(), "Builder's Choice Concrete - Deep Indigo");
                add(ModBlocks.CONCRETE_COLORED_EXT_MACHINE.get(), "Builder's Choice Concrete - Industrial Tinge");
                add(ModBlocks.CONCRETE_COLORED_EXT_MACHINE_STRIPE.get(), "Builder's Choice Concrete - Industrial Stripe");
                add(ModBlocks.CONCRETE_COLORED_EXT_PINK.get(), "Builder's Choice Concrete - Manly Pink");
                add(ModBlocks.CONCRETE_COLORED_EXT_PURPLE.get(), "Builder's Choice Concrete - Mysterious Purple");
                add(ModBlocks.CONCRETE_COLORED_EXT_SAND.get(), "Builder's Choice Concrete - Desert Storm");
                add(ModBlocks.CONVEYOR.get(), "Conveyor Belt");
                add(ModBlocks.CONVEYOR_DOUBLE.get(), "Double-Lane Conveyor Belt");
                add(ModBlocks.CONVEYOR_EXPRESS.get(), "Express Conveyor Belt");
                add(ModBlocks.CONVEYOR_TRIPLE.get(), "Triple-Lane Conveyor Belt");
                add(ModBlocks.CRANE_BOXER.get(), "Conveyor Boxer");
                add(ModBlocks.CRANE_GRABBER.get(), "Conveyor Grabber");
                add(ModBlocks.CRANE_PARTITIONER.get(), "Acidizer Input Partitioner");
                add(ModBlocks.CRANE_ROUTER.get(), "Conveyor Sorter");
                add(ModBlocks.CRANE_SPLITTER.get(), "Conveyor Splitter");
                add(ModBlocks.CRANE_UNBOXER.get(), "Conveyor Unboxer");
                add(ModBlocks.CRATE_AMMO.get(), "Starmetal Crate");
                add(ModBlocks.CRATE_CAN.get(), "Conserve Crate");
                add(ModBlocks.CRATE_JUNGLE.get(), "Enargite Crate");
                add(ModBlocks.CRATE_RED.get(), "Red Crate");
                add(ModBlocks.DECO_ALUMINIUM.get(), "Aluminium Deco Block");
                add(ModBlocks.DEPTH_DNT.get(), "DNT-Reinforced Depth Bricks");
                add(ModBlocks.DET_CHARGE.get(), "Demolition Charge (Component)");
                add(ModBlocks.DET_CORD.get(), "Det Cord");
                add(ModBlocks.DET_NUKE.get(), "Nuclear Charge (Component)");
                add(ModBlocks.DFC_CORE.get(), "Dark Fusion Core");
                add(ModBlocks.DFC_EMITTER.get(), "DFC Emitter");
                add(ModBlocks.DFC_INJECTOR.get(), "DFC Fuel Injector");
                add(ModBlocks.DFC_RECEIVER.get(), "DFC Receiver");
                add(ModBlocks.DFC_STABILIZER.get(), "DFC Stabilizer");
                add(ModBlocks.DIRT_DEAD.get(), "Dead Dirt");
                add(ModBlocks.DIRT_OILY.get(), "Oily Dirt");
                add(ModBlocks.DRONE_CRATE.get(), "Transport Drone Crate");
                add(ModBlocks.DRONE_CRATE_PROVIDER.get(), "Logistics Provider Crate");
                add(ModBlocks.DRONE_CRATE_REQUESTER.get(), "Logistics Requester Crate");
                add(ModBlocks.DRONE_DOCK.get(), "Logistics Drone Dock");
                add(ModBlocks.DRONE_WAYPOINT.get(), "Transport Drone Waypoint");
                add(ModBlocks.DRONE_WAYPOINT_REQUEST.get(), "Logistics Drone Waypoint");
                add(ModBlocks.DUCRETE.get(), "Ducrete Tile");
                add(ModBlocks.DYNAMITE.get(), "Dynamite");
                add(ModBlocks.FACTORY_ADVANCED_HULL.get(), "Factory Block");
                add(ModBlocks.FACTORY_TITANIUM_HULL.get(), "Factory Block");
                add(ModBlocks.FENCE_METAL.get(), "Chainlink Fence");
                add(ModBlocks.FENCE_METAL_POST.get(), "Chainlink Fence Post");
                add(ModBlocks.FIELD_DISTURBER.get(), "High Energy Field Jammer");
                add(ModBlocks.FIRE_DIGAMMA.get(), "Lingering Digamma");
                add(ModBlocks.FIREWORKS.get(), "Firework Battery");
                add(ModBlocks.FISSURE_BOMB.get(), "Fissure Bomb");
                add(ModBlocks.FLAME_WAR.get(), "Flame War in a Box");
                add(ModBlocks.FLUID_COUNTER_VALVE.get(), "Fluid Valve with Counter");
                add(ModBlocks.FLUID_DUCT_BOX.get(), "Universal Fluid Duct (Boxduct)");
                add(ModBlocks.FLUID_DUCT_PAINTABLE.get(), "Paintable Coated Universal Fluid Duct");
                add(ModBlocks.FLUID_SWITCH.get(), "Redstone Fluid Valve");
                add(ModBlocks.FOUNDRY_MOLD.get(), "Shallow Foundry Basin");
                add(ModBlocks.FOUNDRY_SLAGTAP.get(), "Foundry Spill Outlet");
                add(ModItems.MOLD_BARREL_HEAVY.get(), "Cast Mold: Heavy Barrel");
                add(ModItems.MOLD_BARREL_LIGHT.get(), "Cast Mold: Light Barrel");
                add(ModItems.MOLD_BASE.get(), "Cast Mold: Base");
                add(ModItems.MOLD_BILLET.get(), "Cast Mold: Billet");
                add(ModItems.MOLD_BLADE.get(), "Cast Mold: Blade");
                add(ModItems.MOLD_BLADES.get(), "Cast Mold: Blades");
                add(ModItems.MOLD_BLOCK.get(), "Cast Mold: Block");
                add(ModItems.MOLD_C357.get(), "Cast Mold: .357 Casing");
                add(ModItems.MOLD_CBUCKSHOT.get(), "Cast Mold: Buckshot");
                add(ModItems.MOLD_GEM.get(), "Cast Mold: Gem");
                add(ModItems.MOLD_GRIP.get(), "Cast Mold: Grip");
                add(ModItems.MOLD_HULL_BIG.get(), "Cast Mold: Big Hull");
                add(ModItems.MOLD_HULL_SMALL.get(), "Cast Mold: Small Hull");
                add(ModItems.MOLD_INGOT.get(), "Cast Mold: Ingot");
                add(ModItems.MOLD_INGOTS.get(), "Cast Mold: Ingots");
                add(ModItems.MOLD_MECHANISM.get(), "Cast Mold: Mechanism");
                add(ModItems.MOLD_MOGUS.get(), "Cast Mold: Mogus");
                add(ModItems.MOLD_NUGGET.get(), "Cast Mold: Nugget");
                add(ModItems.MOLD_PIPE.get(), "Cast Mold: Pipe");
                add(ModItems.MOLD_PIPES.get(), "Cast Mold: Pipes");
                add(ModItems.MOLD_PLATE.get(), "Cast Mold: Plate");
                add(ModItems.MOLD_PLATE_CAST.get(), "Cast Mold: Cast Plate");
                add(ModItems.MOLD_PLATES.get(), "Cast Mold: Plates");
                add(ModItems.MOLD_PLATES_CAST.get(), "Cast Mold: Cast Plates");
                add(ModItems.MOLD_RECEIVER_HEAVY.get(), "Cast Mold: Heavy Receiver");
                add(ModItems.MOLD_RECEIVER_LIGHT.get(), "Cast Mold: Light Receiver");
                add(ModItems.MOLD_SHELL.get(), "Cast Mold: Shell");
                add(ModItems.MOLD_STAMP.get(), "Cast Mold: Stamp");
                add(ModItems.MOLD_STEEL_BASE.get(), "Cast Mold: Steel Base");
                add(ModItems.MOLD_STOCK.get(), "Cast Mold: Stock");
                add(ModItems.MOLD_WIRE.get(), "Cast Mold: Wire");
                add(ModItems.MOLD_WIRE_DENSE.get(), "Cast Mold: Dense Wire");
                add(ModItems.MOLD_WIRES_DENSE.get(), "Cast Mold: Dense Wires");
                add(ModBlocks.FOUNDRY_TANK.get(), "Foundry Storage Basin");
                add(ModBlocks.FROZEN_DIRT.get(), "Frozen Dirt");
                add(ModBlocks.FROZEN_GRASS.get(), "Frozen Grass");
                add(ModBlocks.FROZEN_LOG.get(), "Frozen Log");
                add(ModBlocks.FROZEN_PLANKS.get(), "Frozen Planks");
                add(ModBlocks.FUSION_COMPONENT.get(), "Superconducting BSCCO Coils");
                add(ModBlocks.FUSION_COMPONENT_BLANKET.get(), "Fusion Reactor Blanket");
                add(ModBlocks.FUSION_COMPONENT_BSCCO_WELDED.get(), "Welded BSCCO Coils");
                add(ModBlocks.FUSION_COMPONENT_MOTOR.get(), "Fusion Reactor Piping");
                add(ModBlocks.FUSION_HATCH.get(), "Duct Deco Block");
                add(ModBlocks.FUSION_HEATER.get(), "Plasma Heater Component");
                add(ModBlocks.GAS_ASBESTOS.get(), "Airborne Asbestos Particles");
                add(ModBlocks.GAS_COAL.get(), "Legacy Coal Dust (Inert)");
                add(ModBlocks.GAS_EXPLOSIVE.get(), "Explosive Gas");
                add(ModBlocks.GAS_FLAMMABLE.get(), "Flammable Gas");
                add(ModBlocks.GAS_MELTDOWN.get(), "Meltdown Gas");
                add(ModBlocks.GAS_MONOXIDE.get(), "Carbon Monoxide");
                add(ModBlocks.GAS_RADON.get(), "Radon Gas");
                add(ModBlocks.GAS_RADON_DENSE.get(), "Dense Radon Gas");
                add(ModBlocks.GAS_RADON_TOMB.get(), "Tomb Gas");
                add(ModBlocks.GLASS_ASH.get(), "Ash Glass");
                add(ModBlocks.GLASS_BORON.get(), "Boron Glass");
                add(ModBlocks.GLASS_LEAD.get(), "Lead Glass");
                add(ModBlocks.GLASS_POLARIZED.get(), "Polarized Glass");
                add(ModBlocks.GLASS_POLONIUM.get(), "Polonium Glass");
                add(ModBlocks.GLASS_QUARTZ.get(), "Quartz Glass");
                add(ModBlocks.GLASS_TRINITITE.get(), "Trinity Glass");
                add(ModBlocks.GLASS_URANIUM.get(), "Uranium Glass");
                add(ModBlocks.GLYPHID_BASE.get(), "Glyphid Hive Block");
                add(ModBlocks.GRAVEL_DIAMOND.get(), "Diamond Gravel");
                add(ModBlocks.GRAVEL_OBSIDIAN.get(), "Crushed Obsidian");
                add(ModBlocks.HADRON_COIL_ALLOY.get(), "Dense Superconducting Coil");
                add(ModBlocks.HADRON_COIL_CHLOROPHYTE.get(), "Dense Chlorophyte Coil");
                add(ModBlocks.HADRON_COIL_GOLD.get(), "Dense Gold Coil");
                add(ModBlocks.HADRON_COIL_MAGTUNG.get(), "Dense 4000K Superconductor Coil");
                add(ModBlocks.HADRON_COIL_MESE.get(), "Dense Mese Coil");
                add(ModBlocks.HADRON_COIL_NEODYMIUM.get(), "Dense Neodymium Coil");
                add(ModBlocks.HADRON_COIL_SCHRABIDATE.get(), "Dense Schrabidate Coil");
                add(ModBlocks.HADRON_COIL_SCHRABIDIUM.get(), "Dense Schrabidic Coil");
                add(ModBlocks.HADRON_COIL_STARMETAL.get(), "Dense Starmetal Coil");
                add(ModBlocks.HEV_BATTERY.get(), "Suit Battery");
                add(ModBlocks.ICF_COMPONENT.get(), "ICF Stability Element");
                add(ModBlocks.ICF_COMPONENT_STRUCTURE.get(), "ICF Casing");
                add(ModBlocks.ICF_COMPONENT_STRUCTURE_BOLTED.get(), "ICF Casing (Riveted)");
                add(ModBlocks.ICF_COMPONENT_VESSEL.get(), "ICF Containment Vessel Wall");
                add(ModBlocks.ICF_COMPONENT_VESSEL_WELDED.get(), "ICF Containment Vessel Wall (Welded)");
                add(ModBlocks.ICF_CONTROLLER.get(), "ICF Laser Controller");
                add(ModBlocks.LADDER_ALUMINIUM.get(), "Aluminium Ladder");
                add(ModBlocks.LADDER_COBALT.get(), "Cobalt Ladder");
                add(ModBlocks.LADDER_COPPER.get(), "Copper Ladder");
                add(ModBlocks.LADDER_GOLD.get(), "Golden Ladder");
                add(ModBlocks.LADDER_IRON.get(), "Iron Ladder");
                add(ModBlocks.LADDER_LEAD.get(), "Lead Ladder");
                add(ModBlocks.LADDER_STEEL.get(), "Steel Ladder");
                add(ModBlocks.LADDER_STURDY.get(), "Sturdy Wooden Ladder");
                add(ModBlocks.LADDER_TITANIUM.get(), "Titanium Ladder");
                add(ModBlocks.LADDER_TUNGSTEN.get(), "Tungsten Ladder");
                add(ModBlocks.LAMP_DEMON.get(), "Demon Core Lamp");
                add(ModBlocks.LAMP_TRITIUM_BLUE_OFF.get(), "Blue Tritium Lamp");
                add(ModBlocks.LAMP_TRITIUM_BLUE_ON.get(), "Blue Tritium Lamp");
                add(ModBlocks.LAMP_TRITIUM_GREEN_OFF.get(), "Green Tritium Lamp");
                add(ModBlocks.LAMP_TRITIUM_GREEN_ON.get(), "Green Tritium Lamp");
                add(ModBlocks.LIGHTSTONE_BRICKS.get(), "Lightstone Bricks");
                add(ModBlocks.LIGHTSTONE_BRICKS_CHISELED.get(), "Lightstone Chiseled Bricks");
                add(ModBlocks.LIGHTSTONE_CHISELED.get(), "Chiseled Lightstone");
                add(ModBlocks.LIGHTSTONE_TILE.get(), "Lightstone Tile");
                add(ModBlocks.LIGHTSTONE_UNREFINED.get(), "Raw Lightstone");
                add(ModBlocks.MACHINE_AUTOCRAFTER.get(), "Automatic Crafting Table");
                add(ModBlocks.MACHINE_BOILER.get(), "Boiler");
                add(ModBlocks.MACHINE_CENTRIFUGE.get(), "Centrifuge");
                add(ModBlocks.MACHINE_CHUNGUS.get(), "Leviathan Steam Turbine");
                add(ModBlocks.MACHINE_CONTROLLER.get(), "Reactor Remote Control Block");
                add(ModBlocks.MACHINE_CONVERTER_HE_RF.get(), "HE to RF Converter");
                add(ModBlocks.MACHINE_CONVERTER_RF_HE.get(), "RF to HE Converter");
                add(ModBlocks.MACHINE_CRYSTALLIZER.get(), "Legacy Acidizer (craft to upgrade)");
                add(ModBlocks.MACHINE_DETECTOR.get(), "Power Detector");
                add(ModBlocks.MACHINE_EPRESS.get(), "Electric Press");
                add(ModBlocks.MACHINE_FENSU.get(), "FEnSU (LEGACY)");
                add(ModBlocks.MACHINE_FLUIDTANK.get(), "Tank");
                add(ModBlocks.MACHINE_FORCEFIELD.get(), "Forcefield Emitter");
                add(ModBlocks.MACHINE_FUNNEL.get(), "Combinator Funnel");
                add(ModBlocks.MACHINE_GASCENT.get(), "Gas Centrifuge");
                add(ModBlocks.MACHINE_ICF_PRESS.get(), "ICF Pellet Press");
                add(ModBlocks.MACHINE_KEYFORGE.get(), "Locksmith Table");
                add(ModBlocks.MACHINE_LARGE_TURBINE.get(), "Large Steam Turbine");
                add(ModBlocks.MACHINE_MICROWAVE.get(), "Microwave");
                add(ModBlocks.MACHINE_MINING_LASER.get(), "Mining Laser");
                add(ModBlocks.MACHINE_MISSILE_ASSEMBLY.get(), "Missile Assembly Station");
                add(ModBlocks.MACHINE_PRESS.get(), "Burner Press");
                add(ModBlocks.MACHINE_PUF6_TANK.get(), "Plutonium Hexafluoride Tank");
                add(ModBlocks.MACHINE_RADAR.get(), "Radar");
                add(ModBlocks.MACHINE_RADGEN.get(), "Radiation-Powered Engine");
                add(ModBlocks.MACHINE_REACTOR.get(), "Breeding Reactor (Unported)");
                add(ModBlocks.MACHINE_REACTOR_SMALL.get(), "Mini Nuclear Reactor (Unported)");
                add(ModBlocks.MACHINE_REFINERY.get(), "Oil Refinery");
                add(ModBlocks.MACHINE_SATLINKER.get(), "Satellite ID Manager");
                add(ModBlocks.MACHINE_SOLAR_BOILER.get(), "Solar Tower Boiler");
                add(ModBlocks.MACHINE_STORAGE_DRUM.get(), "Nuclear Waste Disposal Drum");
                add(ModBlocks.MACHINE_UF6_TANK.get(), "Uranium Hexafluoride Tank");
                add(ModBlocks.MASS_STORAGE.get(), "Mass Storage Unit");
                add(ModBlocks.METEOR_SPAWNER.get(), "Cyber Crab Assembler");
                add(ModBlocks.MINE_HE.get(), "Anti-Tank Mine");
                add(ModBlocks.MINE_NAVAL.get(), "Naval Mine");
                add(ModBlocks.MINE_SHRAP.get(), "Shrapnel Mine");
                add(ModBlocks.MOON_TURF.get(), "Moon Turf");
                add(ModBlocks.MUSH.get(), "Glowing Mushroom");
                add(ModBlocks.NUKE_FSTBMB.get(), "Balefire Bomb");
                add(ModBlocks.NUKE_N2.get(), "N² Mine");
                add(ModBlocks.NUKE_SOLINIUM.get(), "The Blue Rinse");
                add(ModBlocks.OIL_SPILL.get(), "Oil Spill");
                add(ModBlocks.PEDESTAL.get(), "Pedestal");
                add(ModBlocks.PINK_LOG.get(), "Pink Log");
                add(ModBlocks.PINK_PLANKS.get(), "Pink Wood Planks");
                add(ModBlocks.PLANT_FLOWER_CD0.get(), "Mustard Willow");
                add(ModBlocks.PLANT_FLOWER_CD1.get(), "Mustard Willow");
                add(ModBlocks.PLANT_FLOWER_FOXGLOVE.get(), "Foxglove");
                add(ModBlocks.PLANT_FLOWER_NIGHTSHADE.get(), "Deadly Nightshade");
                add(ModBlocks.PLANT_FLOWER_TOBACCO.get(), "Tobacco Plant");
                add(ModBlocks.PLANT_FLOWER_WEED.get(), "Hemp");
                add(ModBlocks.PLASMA_HEATER.get(), "Plasma Heater");
                add(ModBlocks.PNEUMATIC_TUBE.get(), "Pneumatic Tube");
                add(ModBlocks.PNEUMATIC_TUBE_PAINTABLE.get(), "Paintable Pneumatic Tube");
                add(ModBlocks.PRESS_PREHEATER.get(), "Burner Press Preheater");
                add(ModBlocks.PWR_BLOCK.get(), "PWR");
                add(ModBlocks.PWR_CASING.get(), "PWR Pressure Vessel");
                add(ModBlocks.PWR_CHANNEL.get(), "PWR Coolant Channel");
                add(ModBlocks.PWR_CONTROL.get(), "PWR Control Rod");
                add(ModBlocks.PWR_CONTROLLER.get(), "PWR Controller");
                add(ModBlocks.PWR_FUEL.get(), "PWR Fuel Rod");
                add(ModBlocks.PWR_HEATEX.get(), "PWR Heat Exchanger");
                add(ModBlocks.PWR_HEATSINK.get(), "PWR Heatsink");
                add(ModBlocks.PWR_NEUTRON_SOURCE.get(), "PWR Neutron Source");
                add(ModBlocks.PWR_PORT.get(), "PWR Access Port");
                add(ModBlocks.PWR_REFLECTOR.get(), "PWR Neutron Reflector");
                add(ModBlocks.RADIO_TELEX.get(), "Telex Machine");
                add(ModBlocks.RADIOBOX.get(), "Rosenberg Pest Control Box");
                add(ModBlocks.RADIOREC.get(), "FM Radio");
                add(ModBlocks.RAIL_BOOSTER.get(), "High Speed Booster Rail");
                add(ModBlocks.RAIL_HIGHSPEED.get(), "High Speed Rail");
                add(ModBlocks.RAIL_NARROW.get(), "Narrow Gauge Cart Rail");
                add(ModBlocks.RAIL_WOOD.get(), "Wooden Tracks");
                add(ModBlocks.RED_CABLE.get(), "Red Copper Cable");
                add(ModBlocks.RED_CABLE_CLASSIC.get(), "Red Copper Cable (Classic)");
                add(ModBlocks.RED_CONNECTOR.get(), "Electricity Connector");
                add(ModBlocks.RED_PYLON.get(), "Electricity Pylon");
                add(ModBlocks.RED_PYLON_LARGE.get(), "Large Electricity Pylon");
                add(ModBlocks.RED_WIRE_COATED.get(), "Coated Red Copper Cable");
                add(ModBlocks.REINFORCED_BRICK.get(), "Reinforced Stone");
                add(ModBlocks.REINFORCED_DUCRETE.get(), "Reinforced Ducrete");
                add(ModBlocks.REINFORCED_GLASS_PANE.get(), "Reinforced Glass Pane");
                add(ModBlocks.REINFORCED_LAMINATE.get(), "Reinforced Laminate");
                add(ModBlocks.REINFORCED_LAMINATE_PANE.get(), "Reinforced Laminate Pane");
                add(ModBlocks.REINFORCED_LAMP_OFF.get(), "Reinforced Lamp");
                add(ModBlocks.REINFORCED_LAMP_ON.get(), "Reinforced Lamp");
                add(ModBlocks.REINFORCED_LIGHT.get(), "Reinforced Glowstone");
                add(ModBlocks.REINFORCED_SAND.get(), "Reinforced Sandstone");
                add(ModBlocks.SAFE.get(), "Safe");
                add(ModBlocks.SAND_BORON.get(), "Boron Sand");
                add(ModBlocks.SAND_DIRTY.get(), "Oily Sand");
                add(ModBlocks.SAND_DIRTY_RED.get(), "Red Oily Sand");
                add(ModBlocks.SAND_LEAD.get(), "Lead Sand");
                add(ModBlocks.SAND_POLONIUM.get(), "Polonium Sand");
                add(ModBlocks.SAND_QUARTZ.get(), "Quartz Sand");
                add(ModBlocks.SAND_URANIUM.get(), "Uranium Sand");
                add(ModBlocks.SANDBAGS.get(), "Sandbags");
                add(ModBlocks.SAT_DOCK.get(), "Cargo Landing Pad");
                add(ModBlocks.SAT_FOEQ.get(), "PEAF - Mk.I FOEQ Duna Probe with experimental Nuclear Propulsion (Deco Block)");
                add(ModBlocks.SAT_SCANNER.get(), "Satellite with Depth-Resource Scanning Module (Deco Block)");
                add(ModBlocks.SEAL_CONTROLLER.get(), "Silo Hatch Opener");
                add(ModBlocks.SEAL_FRAME.get(), "Silo Hatch Frame");
                add(ModBlocks.SEAL_HATCH.get(), "Silo Hatch");
                add(ModBlocks.SEMTEX.get(), "Semtex");
                add(ModBlocks.SOYUZ_CAPSULE.get(), "Cargo Landing Capsule");
                add("container.hbm_m.soyuz_capsule", "Cargo Landing Capsule");
                add(ModBlocks.SOYUZ_LAUNCHER.get(), "Soyuz Launch Platform");
                add(ModBlocks.DECO_SOYUZ_ROCKET.get(), "Soyuz Launch Vehicle");
                add(ModItems.MISSILE_SOYUZ_LANDER.get(), "Soyuz Landing Module");
                add(ModBlocks.SPIKES.get(), "Spikes");
                add(ModBlocks.STALACTITE_ASBESTOS.get(), "Asbestos Stalactite");
                add(ModBlocks.STALACTITE_SULFUR.get(), "Sulfurous Stalactite");
                add(ModBlocks.STALAGMITE_ASBESTOS.get(), "Asbestos Stalagmite");
                add(ModBlocks.STALAGMITE_SULFUR.get(), "Sulfurous Stalagmite");
                add(ModBlocks.STEEL_ROOF.get(), "Flat Steel Roof");
                add(ModBlocks.STEEL_SCAFFOLD.get(), "Steel Scaffold");
                add(ModBlocks.STONE_CRACKED.get(), "Cracked Stone");
                add(ModBlocks.STONE_DEPTH.get(), "Depth Rock");
                add(ModBlocks.STONE_DEPTH_NETHER.get(), "Nether Depth Rock");
                add(ModBlocks.STONE_GNEISS.get(), "Graphitic Schist");
                add(ModBlocks.STONE_KEYHOLE.get(), "Strange Stone");
                add(ModBlocks.STONE_KEYHOLE_META.get(), "Strange Red Room Brick");
                add(ModBlocks.STONE_POROUS.get(), "Porous Stone");
                add(ModBlocks.STONE_RESOURCE_ASBESTOS.get(), "Chrysotile");
                add(ModBlocks.STONE_RESOURCE_BAUXITE.get(), "Bauxite");
                add(ModBlocks.STONE_RESOURCE_HEMATITE.get(), "Hematite");
                add(ModBlocks.STONE_RESOURCE_LIMESTONE.get(), "Limestone Stratum");
                add(ModBlocks.STONE_RESOURCE_MALACHITE.get(), "Malachite");
                add(ModBlocks.STONE_RESOURCE_SULFUR.get(), "Sulfurous Stone");
                add(ModBlocks.STRUCT_ICF_CORE.get(), "Inertial Confinement Fusion Reactor Core Component");
                add(ModBlocks.STRUCT_LAUNCHER.get(), "Launch Pad Component Block");
                add(ModBlocks.STRUCT_LAUNCHER_CORE.get(), "Compact Launcher Core Component");
                add(ModBlocks.STRUCT_LAUNCHER_CORE_LARGE.get(), "Launch Table Core Component");
                add(ModBlocks.STRUCT_SCAFFOLD.get(), "Launch Pad Scaffold Block");
                add(ModBlocks.STRUCT_SOYUZ_CORE.get(), "Soyuz Launcher Core Component");
                add(ModBlocks.STRUCT_TORUS_CORE.get(), "Fusion Reactor Vessel Core Component");
                add(ModBlocks.STRUCT_WATZ_CORE.get(), "Watz Powerplant Core Component");
                add(ModBlocks.TEKTITE.get(), "Tektite");
                add(ModBlocks.TESLA.get(), "Tesla Coil");
                add(ModBlocks.THERM_ENDO.get(), "Endothermic Bomb");
                add(ModBlocks.THERM_EXO.get(), "Exothermic Bomb");
                add(ModBlocks.TILE_LAB.get(), "Laboratory Tiles");
                add(ModBlocks.TILE_LAB_BROKEN.get(), "Broken Laboratory Tiles");
                add(ModBlocks.TILE_LAB_CRACKED.get(), "Cracked Laboratory Tiles");
                add(ModBlocks.TRAPDOOR_STEEL.get(), "Steel Trapdoor");
                add(ModBlocks.VACUUM.get(), "Vacuum");
                add(ModBlocks.VENT_CHLORINE.get(), "Chlorine Vent");
                add(ModBlocks.VENT_CHLORINE_SEAL.get(), "Chlorine Seal");
                add(ModBlocks.VENT_CLOUD.get(), "Cloud Vent");
                add(ModBlocks.VENT_PINK_CLOUD.get(), "Pink Cloud Vent");
                add(ModBlocks.VINE_PHOSPHOR.get(), "Phosphor Vines");
                add(ModBlocks.VINYL_TILE_LARGE.get(), "Large Vinyl Tile");
                add(ModBlocks.VOLCANO_CORE.get(), "Volcano Core");
                add(ModBlocks.VOLCANO_RAD_CORE.get(), "Rad Volcano Core");
                add(ModBlocks.WAND_AIR.get(), "Structure Wand Block (Air)");
                add(ModBlocks.WAND_JIGSAW.get(), "Structure Wand Block (Jigsaw)");
                add(ModBlocks.WAND_LOGIC.get(), "Structure Wand Block (Logic)");
                add(ModBlocks.WAND_LOOT.get(), "Structure Wand Block (Lootable)");
                add(ModBlocks.WASTE_EARTH.get(), "Dead Grass");
                add(ModBlocks.WASTE_MYCELIUM.get(), "Glowing Mycelium");
                add(ModBlocks.WASTE_TRINITITE.get(), "Trinitite Ore");
                add(ModBlocks.WASTE_TRINITITE_RED.get(), "Red Trinitite Ore");
                add(ModBlocks.WATZ_COOLER.get(), "Watz Reactor Supercooler");
                add(ModBlocks.WATZ_ELEMENT.get(), "Watz Reaction Chamber");
                add(ModBlocks.WOOD_BARRIER.get(), "Wooden Barrier");
                // DEV: Namen fuer importierte fehlende Items (siehe ModItems DEV-Sektion)
                addDevItemTranslationsEnUs();
                add("damage.other", "Other");
                break;
        }
    }

    private void addDevItemTranslationsEnUs() {
                add(ModItems.ACETYLENE_TORCH.get(), "Acetylene Welding Torch");
                add(ModItems.AMMO_ARTY.get(), "16\" Artillery Shell");
                add(ModItems.AMMO_ARTY_CARGO.get(), "16\" Express Delivery Artillery Shell");
                add(ModItems.AMMO_ARTY_CHLORINE.get(), "16\" Chlorine Gas Artillery Shell");
                add(ModItems.AMMO_ARTY_CLASSIC.get(), "16\" Artillery Shell (The Factorio Special)");
                add(ModItems.AMMO_ARTY_HE.get(), "16\" High Explosive Artillery Shell");
                add(ModItems.AMMO_ARTY_MINI_NUKE.get(), "16\" Micro Nuclear Artillery Shell");
                add(ModItems.AMMO_ARTY_MINI_NUKE_MULTI.get(), "16\" Multi Micro Nuclear Artillery Shell");
                add(ModItems.AMMO_ARTY_MUSTARD_GAS.get(), "16\" Mustard Gas Artillery Shell");
                add(ModItems.AMMO_ARTY_NUKE.get(), "16\" Nuclear Artillery Shell");
                add(ModItems.AMMO_ARTY_PHOSGENE.get(), "16\" Phosgene Artillery Shell");
                add(ModItems.AMMO_ARTY_PHOSPHORUS.get(), "16\" Phosphorus Shell");
                add(ModItems.AMMO_ARTY_PHOSPHORUS_MULTI.get(), "16\" Multi Phosphorus Shell");
                add(ModItems.AMMO_BAG.get(), "Ammo Bag");
                add(ModItems.AMMO_BAG_INFINITE.get(), "Infinite Ammo Bag");
                add(ModItems.AMMO_CONTAINER.get(), "Ammo Container");
                add(ModItems.AMMO_DGK.get(), "Goalkeeper Twin CIWS 200 Round Belt");
                add(ModItems.AMMO_FIREEXT.get(), "Fire Extinguisher Water Tank");
                add(ModItems.AMMO_FIREEXT_FOAM.get(), "Fire Extinguisher Foam Tank");
                add(ModItems.AMMO_FIREEXT_SAND.get(), "Fire Extinguisher Sand Tank");
                add(ModItems.AMMO_SHELL.get(), "240mm Shell");
                add(ModItems.AMMO_SHELL_APFSDS_DU.get(), "240mm APFSDS-DU");
                add(ModItems.AMMO_SHELL_APFSDS_T.get(), "240mm APFSDS-T");
                add(ModItems.AMMO_SHELL_EXPLOSIVE.get(), "240mm HE Shell");
                add(ModItems.AMMO_SHELL_W9.get(), "240mm W9 Nuclear Shell");
                add(ModItems.AMS_CATALYST_ALUMINIUM.get(), "Aluminium Reaction Catalyst");
                add(ModItems.AMS_CATALYST_BERYLLIUM.get(), "Beryllium Reaction Catalyst");
                add(ModItems.AMS_CATALYST_BLANK.get(), "Blank Reaction Catalyst");
                add(ModItems.AMS_CATALYST_CAESIUM.get(), "Caeseium Reaction Catalyst");
                add(ModItems.AMS_CATALYST_CERIUM.get(), "Cerium Reaction Catalyst");
                add(ModItems.AMS_CATALYST_COBALT.get(), "Cobalt Reaction Catalyst");
                add(ModItems.AMS_CATALYST_COPPER.get(), "Copper Reaction Catalyst");
                add(ModItems.AMS_CATALYST_DINEUTRONIUM.get(), "Dineutronium Reaction Catalyst");
                add(ModItems.AMS_CATALYST_EUPHEMIUM.get(), "Euphemium Reaction Catalyst");
                add(ModItems.AMS_CATALYST_IRON.get(), "Iron Reaction Catalyst");
                add(ModItems.AMS_CATALYST_LITHIUM.get(), "Lithium Reaction Catalyst");
                add(ModItems.AMS_CATALYST_NIOBIUM.get(), "Niobium Reaction Catalyst");
                add(ModItems.AMS_CATALYST_SCHRABIDIUM.get(), "Schrabidium Reaction Catalyst");
                add(ModItems.AMS_CATALYST_STRONTIUM.get(), "Strontium Reaction Catalyst");
                add(ModItems.AMS_CATALYST_THORIUM.get(), "Thorium Reaction Catalyst");
                add(ModItems.AMS_CATALYST_TUNGSTEN.get(), "Tungsten Reaction Catalyst");
                add(ModItems.AMS_CORE_EYEOFHARMONY.get(), "Eye of Harmony (AMS/DFC Core)");
                add(ModItems.AMS_CORE_SING.get(), "Vibrant Singularity (AMS/DFC Core)");
                add(ModItems.AMS_CORE_THINGY.get(), "Thingy (AMS/DFC Core)");
                add(ModItems.AMS_CORE_WORMHOLE.get(), "Tiny Wormhole (AMS/DFC Core)");
                add(ModItems.AMS_LENS.get(), "Stabilizer Lens");
                add(ModItems.ANALYSIS_TOOL.get(), "Analysis Tool");
                add(ModItems.ANALYZER.get(), "Analyzer");
                add(ModItems.ANCHOR_REMOTE.get(), "Recall Device");
                add(ModItems.APPLE_EUPHEMIUM.get(), "Euphemium Apple");
                add(ModItems.APPLE_LEAD.get(), "Lead Apple");
                add(ModItems.APPLE_SCHRABIDIUM.get(), "Schrabidium Apple");
                add(ModItems.ARC_ELECTRODE.get(), "Graphite Electrode");
                add(ModItems.ARMOR_POLISH.get(), "ShiningArmor™ Armor Polish");
                add(ModItems.ASHGLASSES.get(), "Ash Goggles");
                add(ModItems.ASSEMBLY_NUKE.get(), "Mini Nuke Shell");
                add(ModItems.ATTACHMENT_MASK.get(), "Gas Mask Attachable");
                add(ModItems.ATTACHMENT_MASK_MONO.get(), "Half Mask Attachable");
                add(ModItems.AUSTRALIUM_III.get(), "Mark III Life Extender");
                add(ModItems.BACK_TESLA.get(), "Back-Mounted Tesla Coil");
                add(ModItems.BALEFIRE_AND_HAM.get(), "Ham and Balefire Eggs");
                add(ModItems.BALEFIRE_AND_STEEL.get(), "Balefire and Steel");
                add(ModItems.BALEFIRE_SCRAMBLED.get(), "Scrambled Balefire Egg");
                add(ModItems.BALL_DYNAMITE.get(), "Dynamite");
                add(ModItems.BALL_FIRECLAY.get(), "Fireclay");
                add(ModItems.BALL_RESIN.get(), "Latex");
                add(ModItems.BALL_TATB.get(), "TATB");
                add(ModItems.BALLISTIC_GAUNTLET.get(), "Ballistic Gauntlet");
                add(ModItems.BALLISTITE.get(), "Ballistite");
                add(ModItems.BANDAID.get(), "Velvet Band-Aid");
                add(ModItems.BATHWATER.get(), "Toxic Soapy Water");
                add(ModItems.BATHWATER_MK2.get(), "Toxic Soapy Water (Horse Scented)");
                add(ModItems.BDCL.get(), "BDCL");
                add(ModItems.BEDROCK_ORE_FRAGMENT.get(), "%s Bedrock Ore Fragment");
                add(ModItems.BEDROCK_ORE_BASE.get(), "Raw Bedrock Ore");

                // Bedrock-Ore-Veredelung (ItemBedrockOreGraded): Namen/Traits 1:1 aus dem Original-Lang
                // (item.bedrock_ore.grade.*.name / item.bedrock_ore.type.*.name / item.bedrock_ore.trait.*)
                // uebernommen, nur mit hbm_m-Modid-Praefix und einer bedrock_ore.*-Zwischenebene, damit sie
                // nicht mit den Item-Registry-Namen kollidieren. %s wird zur Laufzeit durch den Typnamen ersetzt.
                add("item.hbm_m.bedrock_ore.grade.base.name", "%s Bedrock Ore");
                add("item.hbm_m.bedrock_ore.grade.base_roasted.name", "Roasted %s Bedrock Ore");
                add("item.hbm_m.bedrock_ore.grade.base_washed.name", "Washed %s Bedrock Ore");
                add("item.hbm_m.bedrock_ore.grade.primary.name", "%s Bedrock Ore, Primary Fraction");
                add("item.hbm_m.bedrock_ore.grade.primary_roasted.name", "%s Bedrock Ore, Roasted Primary Fraction");
                add("item.hbm_m.bedrock_ore.grade.primary_sulfuric.name", "%s Bedrock Ore, Sulfuric Primary Fraction");
                add("item.hbm_m.bedrock_ore.grade.primary_nosulfuric.name", "%s Bedrock Ore, Separated Sulfuric Primary Fraction");
                add("item.hbm_m.bedrock_ore.grade.primary_solvent.name", "%s Bedrock Ore, Dissolved Primary Fraction");
                add("item.hbm_m.bedrock_ore.grade.primary_nosolvent.name", "%s Bedrock Ore, Separated Dissolved Primary Fraction");
                add("item.hbm_m.bedrock_ore.grade.primary_rad.name", "%s Bedrock Ore, Cleaned Primary Fraction");
                add("item.hbm_m.bedrock_ore.grade.primary_norad.name", "%s Bedrock Ore, Separated Cleaned Primary Fraction");
                add("item.hbm_m.bedrock_ore.grade.primary_first.name", "%s Bedrock Ore, Primary Fraction, Higher Weight");
                add("item.hbm_m.bedrock_ore.grade.primary_second.name", "%s Bedrock Ore, Primary Fraction, Lower Weight");
                add("item.hbm_m.bedrock_ore.grade.crumbs.name", "%s Bedrock Ore Crumbs");
                add("item.hbm_m.bedrock_ore.grade.sulfuric_byproduct.name", "%s Bedrock Ore, Sulfuric Byproduct");
                add("item.hbm_m.bedrock_ore.grade.sulfuric_roasted.name", "%s Bedrock Ore, Roasted Sulfuric Byproduct");
                add("item.hbm_m.bedrock_ore.grade.sulfuric_arc.name", "%s Bedrock Ore, Seared Sulfuric Byproduct");
                add("item.hbm_m.bedrock_ore.grade.sulfuric_washed.name", "%s Bedrock Ore, Washed Sulfuric Byproduct");
                add("item.hbm_m.bedrock_ore.grade.solvent_byproduct.name", "%s Bedrock Ore, Dissolved Byproduct");
                add("item.hbm_m.bedrock_ore.grade.solvent_roasted.name", "%s Bedrock Ore, Roasted Dissolved Byproduct");
                add("item.hbm_m.bedrock_ore.grade.solvent_arc.name", "%s Bedrock Ore, Seared Dissolved Byproduct");
                add("item.hbm_m.bedrock_ore.grade.solvent_washed.name", "%s Bedrock Ore, Washed Dissolved Byproduct");
                add("item.hbm_m.bedrock_ore.grade.rad_byproduct.name", "%s Bedrock Ore, Cleaned Byproduct");
                add("item.hbm_m.bedrock_ore.grade.rad_roasted.name", "%s Bedrock Ore, Roasted Cleaned Byproduct");
                add("item.hbm_m.bedrock_ore.grade.rad_arc.name", "%s Bedrock Ore, Seared Cleaned Byproduct");
                add("item.hbm_m.bedrock_ore.grade.rad_washed.name", "%s Bedrock Ore, Washed Cleaned Byproduct");

                add("item.hbm_m.bedrock_ore.type.light.name", "Light Metal");
                add("item.hbm_m.bedrock_ore.type.heavy.name", "Heavy Metal");
                add("item.hbm_m.bedrock_ore.type.rare.name", "Rare Earth");
                add("item.hbm_m.bedrock_ore.type.actinide.name", "Actinide");
                add("item.hbm_m.bedrock_ore.type.nonmetal.name", "Non-Metal");
                add("item.hbm_m.bedrock_ore.type.crystal.name", "Crystalline");

                add("tooltip.hbm_m.bedrock_ore.trait.roasted", "§eCombination Oven Roasted");
                add("tooltip.hbm_m.bedrock_ore.trait.arc", "§6Arc Smelted");
                add("tooltip.hbm_m.bedrock_ore.trait.washed", "§bWashed");
                add("tooltip.hbm_m.bedrock_ore.trait.centrifuged", "§9Centrifuged");
                add("tooltip.hbm_m.bedrock_ore.trait.sulfuric", "§6Treated with Sulfuric Acid");
                add("tooltip.hbm_m.bedrock_ore.trait.solvent", "§fTreated with Solvent");
                add("tooltip.hbm_m.bedrock_ore.trait.rad", "§aTreated with High-Performance Solvent");
                add(ModItems.BEDROCK_ORE_BASE_LIGHT.get(), "Light Metal Ore");
                add(ModItems.BEDROCK_ORE_BASE_HEAVY.get(), "Heavy Metal Ore");
                add(ModItems.BEDROCK_ORE_BASE_RARE.get(), "Rare Earth Ore");
                add(ModItems.BEDROCK_ORE_BASE_ACTINIDE.get(), "Actinide Ore");
                add(ModItems.BEDROCK_ORE_BASE_NONMETAL.get(), "Non-Metal Ore");
                add(ModItems.BEDROCK_ORE_BASE_CRYSTAL.get(), "Crystalline Ore");
                add(ModItems.BEDROCK_ORE_BASE_ROASTED_LIGHT.get(), "Light Metal Roasted Ore");
                add(ModItems.BEDROCK_ORE_BASE_ROASTED_HEAVY.get(), "Heavy Metal Roasted Ore");
                add(ModItems.BEDROCK_ORE_BASE_ROASTED_RARE.get(), "Rare Earth Roasted Ore");
                add(ModItems.BEDROCK_ORE_BASE_ROASTED_ACTINIDE.get(), "Actinide Roasted Ore");
                add(ModItems.BEDROCK_ORE_BASE_ROASTED_NONMETAL.get(), "Non-Metal Roasted Ore");
                add(ModItems.BEDROCK_ORE_BASE_ROASTED_CRYSTAL.get(), "Crystalline Roasted Ore");
                add(ModItems.BEDROCK_ORE_BASE_WASHED_LIGHT.get(), "Light Metal Washed Ore");
                add(ModItems.BEDROCK_ORE_BASE_WASHED_HEAVY.get(), "Heavy Metal Washed Ore");
                add(ModItems.BEDROCK_ORE_BASE_WASHED_RARE.get(), "Rare Earth Washed Ore");
                add(ModItems.BEDROCK_ORE_BASE_WASHED_ACTINIDE.get(), "Actinide Washed Ore");
                add(ModItems.BEDROCK_ORE_BASE_WASHED_NONMETAL.get(), "Non-Metal Washed Ore");
                add(ModItems.BEDROCK_ORE_BASE_WASHED_CRYSTAL.get(), "Crystalline Washed Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_LIGHT.get(), "Light Metal Primary Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_HEAVY.get(), "Heavy Metal Primary Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_RARE.get(), "Rare Earth Primary Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_ACTINIDE.get(), "Actinide Primary Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_NONMETAL.get(), "Non-Metal Primary Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_CRYSTAL.get(), "Crystalline Primary Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_ROASTED_LIGHT.get(), "Light Metal Roasted Primary Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_ROASTED_HEAVY.get(), "Heavy Metal Roasted Primary Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_ROASTED_RARE.get(), "Rare Earth Roasted Primary Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_ROASTED_ACTINIDE.get(), "Actinide Roasted Primary Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_ROASTED_NONMETAL.get(), "Non-Metal Roasted Primary Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_ROASTED_CRYSTAL.get(), "Crystalline Roasted Primary Ore");
                add(ModItems.BEDROCK_ORE_PRIMARY_SULFURIC_LIGHT.get(), "Light Metal Primary Ore (Sulfuric)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SULFURIC_HEAVY.get(), "Heavy Metal Primary Ore (Sulfuric)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SULFURIC_RARE.get(), "Rare Earth Primary Ore (Sulfuric)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SULFURIC_ACTINIDE.get(), "Actinide Primary Ore (Sulfuric)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SULFURIC_NONMETAL.get(), "Non-Metal Primary Ore (Sulfuric)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SULFURIC_CRYSTAL.get(), "Crystalline Primary Ore (Sulfuric)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NOSULFURIC_LIGHT.get(), "Light Metal Primary Ore (Desulfurized)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NOSULFURIC_HEAVY.get(), "Heavy Metal Primary Ore (Desulfurized)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NOSULFURIC_RARE.get(), "Rare Earth Primary Ore (Desulfurized)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NOSULFURIC_ACTINIDE.get(), "Actinide Primary Ore (Desulfurized)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NOSULFURIC_NONMETAL.get(), "Non-Metal Primary Ore (Desulfurized)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NOSULFURIC_CRYSTAL.get(), "Crystalline Primary Ore (Desulfurized)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SOLVENT_LIGHT.get(), "Light Metal Primary Ore (Solvent)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SOLVENT_HEAVY.get(), "Heavy Metal Primary Ore (Solvent)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SOLVENT_RARE.get(), "Rare Earth Primary Ore (Solvent)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SOLVENT_ACTINIDE.get(), "Actinide Primary Ore (Solvent)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SOLVENT_NONMETAL.get(), "Non-Metal Primary Ore (Solvent)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SOLVENT_CRYSTAL.get(), "Crystalline Primary Ore (Solvent)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NOSOLVENT_LIGHT.get(), "Light Metal Primary Ore (Desolventized)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NOSOLVENT_HEAVY.get(), "Heavy Metal Primary Ore (Desolventized)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NOSOLVENT_RARE.get(), "Rare Earth Primary Ore (Desolventized)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NOSOLVENT_ACTINIDE.get(), "Actinide Primary Ore (Desolventized)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NOSOLVENT_NONMETAL.get(), "Non-Metal Primary Ore (Desolventized)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NOSOLVENT_CRYSTAL.get(), "Crystalline Primary Ore (Desolventized)");
                add(ModItems.BEDROCK_ORE_PRIMARY_RAD_LIGHT.get(), "Light Metal Primary Ore (Radiogenic)");
                add(ModItems.BEDROCK_ORE_PRIMARY_RAD_HEAVY.get(), "Heavy Metal Primary Ore (Radiogenic)");
                add(ModItems.BEDROCK_ORE_PRIMARY_RAD_RARE.get(), "Rare Earth Primary Ore (Radiogenic)");
                add(ModItems.BEDROCK_ORE_PRIMARY_RAD_ACTINIDE.get(), "Actinide Primary Ore (Radiogenic)");
                add(ModItems.BEDROCK_ORE_PRIMARY_RAD_NONMETAL.get(), "Non-Metal Primary Ore (Radiogenic)");
                add(ModItems.BEDROCK_ORE_PRIMARY_RAD_CRYSTAL.get(), "Crystalline Primary Ore (Radiogenic)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NORAD_LIGHT.get(), "Light Metal Primary Ore (Non-Radiogenic)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NORAD_HEAVY.get(), "Heavy Metal Primary Ore (Non-Radiogenic)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NORAD_RARE.get(), "Rare Earth Primary Ore (Non-Radiogenic)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NORAD_ACTINIDE.get(), "Actinide Primary Ore (Non-Radiogenic)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NORAD_NONMETAL.get(), "Non-Metal Primary Ore (Non-Radiogenic)");
                add(ModItems.BEDROCK_ORE_PRIMARY_NORAD_CRYSTAL.get(), "Crystalline Primary Ore (Non-Radiogenic)");
                add(ModItems.BEDROCK_ORE_PRIMARY_FIRST_LIGHT.get(), "Light Metal Primary Ore (Enriched I)");
                add(ModItems.BEDROCK_ORE_PRIMARY_FIRST_HEAVY.get(), "Heavy Metal Primary Ore (Enriched I)");
                add(ModItems.BEDROCK_ORE_PRIMARY_FIRST_RARE.get(), "Rare Earth Primary Ore (Enriched I)");
                add(ModItems.BEDROCK_ORE_PRIMARY_FIRST_ACTINIDE.get(), "Actinide Primary Ore (Enriched I)");
                add(ModItems.BEDROCK_ORE_PRIMARY_FIRST_NONMETAL.get(), "Non-Metal Primary Ore (Enriched I)");
                add(ModItems.BEDROCK_ORE_PRIMARY_FIRST_CRYSTAL.get(), "Crystalline Primary Ore (Enriched I)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SECOND_LIGHT.get(), "Light Metal Primary Ore (Enriched II)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SECOND_HEAVY.get(), "Heavy Metal Primary Ore (Enriched II)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SECOND_RARE.get(), "Rare Earth Primary Ore (Enriched II)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SECOND_ACTINIDE.get(), "Actinide Primary Ore (Enriched II)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SECOND_NONMETAL.get(), "Non-Metal Primary Ore (Enriched II)");
                add(ModItems.BEDROCK_ORE_PRIMARY_SECOND_CRYSTAL.get(), "Crystalline Primary Ore (Enriched II)");
                add(ModItems.BEDROCK_ORE_CRUMBS_LIGHT.get(), "Light Metal Ore Crumbs");
                add(ModItems.BEDROCK_ORE_CRUMBS_HEAVY.get(), "Heavy Metal Ore Crumbs");
                add(ModItems.BEDROCK_ORE_CRUMBS_RARE.get(), "Rare Earth Ore Crumbs");
                add(ModItems.BEDROCK_ORE_CRUMBS_ACTINIDE.get(), "Actinide Ore Crumbs");
                add(ModItems.BEDROCK_ORE_CRUMBS_NONMETAL.get(), "Non-Metal Ore Crumbs");
                add(ModItems.BEDROCK_ORE_CRUMBS_CRYSTAL.get(), "Crystalline Ore Crumbs");
                add(ModItems.BEDROCK_ORE_SULFURIC_BYPRODUCT_LIGHT.get(), "Light Metal Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_BYPRODUCT_HEAVY.get(), "Heavy Metal Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_BYPRODUCT_RARE.get(), "Rare Earth Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_BYPRODUCT_ACTINIDE.get(), "Actinide Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_BYPRODUCT_NONMETAL.get(), "Non-Metal Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_BYPRODUCT_CRYSTAL.get(), "Crystalline Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_ROASTED_LIGHT.get(), "Light Metal Roasted Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_ROASTED_HEAVY.get(), "Heavy Metal Roasted Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_ROASTED_RARE.get(), "Rare Earth Roasted Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_ROASTED_ACTINIDE.get(), "Actinide Roasted Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_ROASTED_NONMETAL.get(), "Non-Metal Roasted Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_ROASTED_CRYSTAL.get(), "Crystalline Roasted Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_ARC_LIGHT.get(), "Light Metal Arc-Refined Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_ARC_HEAVY.get(), "Heavy Metal Arc-Refined Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_ARC_RARE.get(), "Rare Earth Arc-Refined Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_ARC_ACTINIDE.get(), "Actinide Arc-Refined Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_ARC_NONMETAL.get(), "Non-Metal Arc-Refined Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_ARC_CRYSTAL.get(), "Crystalline Arc-Refined Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_WASHED_LIGHT.get(), "Light Metal Washed Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_WASHED_HEAVY.get(), "Heavy Metal Washed Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_WASHED_RARE.get(), "Rare Earth Washed Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_WASHED_ACTINIDE.get(), "Actinide Washed Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_WASHED_NONMETAL.get(), "Non-Metal Washed Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SULFURIC_WASHED_CRYSTAL.get(), "Crystalline Washed Sulfuric Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_BYPRODUCT_LIGHT.get(), "Light Metal Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_BYPRODUCT_HEAVY.get(), "Heavy Metal Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_BYPRODUCT_RARE.get(), "Rare Earth Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_BYPRODUCT_ACTINIDE.get(), "Actinide Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_BYPRODUCT_NONMETAL.get(), "Non-Metal Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_BYPRODUCT_CRYSTAL.get(), "Crystalline Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_ROASTED_LIGHT.get(), "Light Metal Roasted Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_ROASTED_HEAVY.get(), "Heavy Metal Roasted Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_ROASTED_RARE.get(), "Rare Earth Roasted Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_ROASTED_ACTINIDE.get(), "Actinide Roasted Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_ROASTED_NONMETAL.get(), "Non-Metal Roasted Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_ROASTED_CRYSTAL.get(), "Crystalline Roasted Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_ARC_LIGHT.get(), "Light Metal Arc-Refined Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_ARC_HEAVY.get(), "Heavy Metal Arc-Refined Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_ARC_RARE.get(), "Rare Earth Arc-Refined Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_ARC_ACTINIDE.get(), "Actinide Arc-Refined Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_ARC_NONMETAL.get(), "Non-Metal Arc-Refined Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_ARC_CRYSTAL.get(), "Crystalline Arc-Refined Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_WASHED_LIGHT.get(), "Light Metal Washed Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_WASHED_HEAVY.get(), "Heavy Metal Washed Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_WASHED_RARE.get(), "Rare Earth Washed Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_WASHED_ACTINIDE.get(), "Actinide Washed Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_WASHED_NONMETAL.get(), "Non-Metal Washed Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_SOLVENT_WASHED_CRYSTAL.get(), "Crystalline Washed Solvent Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_BYPRODUCT_LIGHT.get(), "Light Metal Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_BYPRODUCT_HEAVY.get(), "Heavy Metal Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_BYPRODUCT_RARE.get(), "Rare Earth Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_BYPRODUCT_ACTINIDE.get(), "Actinide Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_BYPRODUCT_NONMETAL.get(), "Non-Metal Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_BYPRODUCT_CRYSTAL.get(), "Crystalline Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_ROASTED_LIGHT.get(), "Light Metal Roasted Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_ROASTED_HEAVY.get(), "Heavy Metal Roasted Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_ROASTED_RARE.get(), "Rare Earth Roasted Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_ROASTED_ACTINIDE.get(), "Actinide Roasted Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_ROASTED_NONMETAL.get(), "Non-Metal Roasted Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_ROASTED_CRYSTAL.get(), "Crystalline Roasted Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_ARC_LIGHT.get(), "Light Metal Arc-Refined Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_ARC_HEAVY.get(), "Heavy Metal Arc-Refined Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_ARC_RARE.get(), "Rare Earth Arc-Refined Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_ARC_ACTINIDE.get(), "Actinide Arc-Refined Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_ARC_NONMETAL.get(), "Non-Metal Arc-Refined Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_ARC_CRYSTAL.get(), "Crystalline Arc-Refined Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_WASHED_LIGHT.get(), "Light Metal Washed Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_WASHED_HEAVY.get(), "Heavy Metal Washed Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_WASHED_RARE.get(), "Rare Earth Washed Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_WASHED_ACTINIDE.get(), "Actinide Washed Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_WASHED_NONMETAL.get(), "Non-Metal Washed Radioactive Byproduct");
                add(ModItems.BEDROCK_ORE_RAD_WASHED_CRYSTAL.get(), "Crystalline Washed Radioactive Byproduct");
                add(ModItems.BETA.get(), "Beta Features");
                add(ModItems.BIG_SWORD.get(), "Great Sword");
                add(ModItems.BILLET_ACTINIUM.get(), "Actinium-227 Billet");
                add(ModItems.BILLET_AM241.get(), "Americium-241 Billet");
                add(ModItems.BILLET_AM242.get(), "Americium-242 Billet");
                add(ModItems.BILLET_AM_MIX.get(), "Reactor Grade Americium Billet");
                add(ModItems.BILLET_AMERICIUM_FUEL.get(), "Americium Fuel Billet");
                add(ModItems.BILLET_AU198.get(), "Gold-198 Billet");
                add(ModItems.BILLET_AUSTRALIUM.get(), "Australium Billet");
                add(ModItems.BILLET_AUSTRALIUM_GREATER.get(), "Greater Australium Billet");
                add(ModItems.BILLET_AUSTRALIUM_LESSER.get(), "Lesser Australium Billet");
                add(ModItems.BILLET_BALEFIRE_GOLD.get(), "Flashgold Billet");
                add(ModItems.BILLET_BERYLLIUM.get(), "Beryllium Billet");
                add(ModItems.BILLET_BISMUTH.get(), "Bismuth Billet");
                add(ModItems.BILLET_CO60.get(), "Cobalt-60 Billet");
                add(ModItems.BILLET_COBALT.get(), "Cobalt Billet");
                add(ModItems.BILLET_FLASHLEAD.get(), "Flashlead Billet");
                add(ModItems.BILLET_GH336.get(), "Ghiorsium-336 Billet");
                add(ModItems.BILLET_HES.get(), "Highly Enriched Schrabidium Fuel Billet");
                add(ModItems.BILLET_LES.get(), "Low Enriched Schrabidium Fuel Billet");
                add(ModItems.BILLET_MOX_FUEL.get(), "MOX Fuel Billet");
                add(ModItems.BILLET_NEPTUNIUM.get(), "Neptunium Billet");
                add(ModItems.BILLET_NEPTUNIUM_FUEL.get(), "Neptunium Fuel Billet");
                add(ModItems.BILLET_NUCLEAR_WASTE.get(), "Nuclear Waste Billet");
                add(ModItems.BILLET_PB209.get(), "Lead-209 Billet");
                add(ModItems.BILLET_PLUTONIUM_FUEL.get(), "Plutonium Fuel Billet");
                add(ModItems.BILLET_PO210BE.get(), "Po210Be Billet");
                add(ModItems.BILLET_POLONIUM.get(), "Polonium-210 Billet");
                add(ModItems.BILLET_PU238.get(), "Plutonium-238 Billet");
                add(ModItems.BILLET_PU238BE.get(), "Pu238Be Billet");
                add(ModItems.BILLET_PU239.get(), "Plutonium-239 Billet");
                add(ModItems.BILLET_PU240.get(), "Plutonium-240 Billet");
                add(ModItems.BILLET_PU241.get(), "Plutonium-241 Billet");
                add(ModItems.BILLET_PU_MIX.get(), "Reactor Grade Plutonium Billet");
                add(ModItems.BILLET_RA226.get(), "Radium-226 Billet");
                add(ModItems.BILLET_RA226BE.get(), "Ra226Be Billet");
                add(ModItems.BILLET_SCHRABIDIUM.get(), "Schrabidium Billet");
                add(ModItems.BILLET_SCHRABIDIUM_FUEL.get(), "Schrabidium Fuel Billet");
                add(ModItems.BILLET_SOLINIUM.get(), "Solinium Billet");
                add(ModItems.BILLET_SR90.get(), "Strontium-90 Billet");
                add(ModItems.BILLET_TECHNETIUM.get(), "Technetium-99 Billet");
                add(ModItems.BILLET_TH232.get(), "Thorium-232 Billet");
                add(ModItems.BILLET_THORIUM_FUEL.get(), "Thorium Fuel Billet");
                add(ModItems.BILLET_U233.get(), "Uranium-233 Billet");
                add(ModItems.BILLET_U235.get(), "Uranium-235 Billet");
                add(ModItems.BILLET_U238.get(), "Uranium-238 Billet");
                add(ModItems.BILLET_URANIUM.get(), "Uranium Billet");
                add(ModItems.BILLET_URANIUM_FUEL.get(), "Uranium Fuel Billet");
                add(ModItems.BILLET_UZH.get(), "Uranium Zirconium Hydride Billet");
                add(ModItems.BILLET_YHARONITE.get(), "Yharonite Billet");
                add(ModItems.BILLET_ZFB_AM_MIX.get(), "Reactor Grade Americium ZFB Billet");
                add(ModItems.BILLET_ZFB_BISMUTH.get(), "Bismuth ZFB Billet");
                add(ModItems.BILLET_ZFB_PU241.get(), "Pu-241 ZFB Billet");
                add(ModItems.BILLET_ZIRCONIUM.get(), "Zirconium Billet");
                add(ModItems.BIO_WAFER.get(), "Algae Wafer");
                add(ModItems.BIOMASS.get(), "Biomass");
                add(ModItems.BIOMASS_COMPRESSED.get(), "Compressed Biomass");
                add(ModItems.BISMUTH_AXE.get(), "Bismuth Axe");
                add(ModItems.BISMUTH_PICKAXE.get(), "Bismuth Pickaxe");
                add(ModItems.BISMUTH_TOOL.get(), "Magnetic Extractor");
                add(ModItems.BJ_BOOTS.get(), "Lunar Studded Boots");
                add(ModItems.BJ_HELMET.get(), "Eyepatch with Thermal Sensor");
                add(ModItems.BJ_LEGS.get(), "Lunar Cybernetic Leg Replacements");
                add(ModItems.BJ_PLATE.get(), "Lunar Cybernetic Plating");
                add(ModItems.BJ_PLATE_JETPACK.get(), "Lunar Cybernetic Plating (Winged)");
                add(ModItems.BLADE_METEORITE.get(), "Meteorite Blade");
                add(ModItems.BLADE_TUNGSTEN.get(), "Tungsten Reinforced Blade");
                add(ModItems.BLADES_ADVANCED_ALLOY.get(), "Advanced Shredder Blades");
                add(ModItems.BLADES_DESH.get(), "Desh Shredder Blades");
                add(ModItems.BLADES_STEEL.get(), "Steel Shredder Blades");
                add(ModItems.BLADES_TITANIUM.get(), "Titanium Shredder Blades");
                add(ModItems.BLOWTORCH.get(), "Blowtorch");
                add(ModItems.BLUEPRINTS.get(), "Blueprints");
                add(ModItems.BOARD_COPPER.get(), "Copper Panel");
                add(ModItems.BOAT_RUBBER.get(), "Rubber Boat");
                add(ModItems.BOBMAZON.get(), "Bobmazon");
                add(ModItems.BOLT_SPIKE.get(), "Railroad Spike");
                add(ModItems.BOLTGUN.get(), "Pneumatic Rivet Gun");
                add(ModItems.BOMB_CALLER.get(), "Airstrike Designator");
                add(ModItems.BOMB_WAFFLE.get(), "Waffle of Mass Destruction");
                add(ModItems.BOOK_GUIDE.get(), "Guide Book");
                add(ModItems.BOOK_LEMEGETON.get(), "Lemegeton");
                add(ModItems.BOOK_OF_.get(), "The Book of Boxcars");
                add(ModItems.BOOK_SECRET.get(), "3-596-50802-9");
                add(ModItems.BOTTLE2_EMPTY.get(), "Empty Bottle");
                add(ModItems.BOTTLE2_FRITZ.get(), "Fritz Cola");
                add(ModItems.BOTTLE2_KORL.get(), "Korl");
                add(ModItems.BOTTLE2_SUNSET.get(), "Sunset Sarsaparilla");
                add(ModItems.BOTTLE_CHERRY.get(), "Bottle of Nuka Cherry");
                add(ModItems.BOTTLE_EMPTY.get(), "Empty Bomb-Shaped Bottle");
                add(ModItems.BOTTLE_MERCURY.get(), "Bottle of Mercury");
                add(ModItems.BOTTLE_NUKA.get(), "Bottle of Nuka Cola");
                add(ModItems.BOTTLE_OPENER.get(), "Hbm's Own Self-Made Bottle Opener");
                add(ModItems.BOTTLE_QUANTUM.get(), "Bottle of Nuka Cola Quantum");
                add(ModItems.BOTTLE_RAD.get(), "Bottle of S~Cola RAD");
                add(ModItems.BOTTLE_SPARKLE.get(), "Bottle of S~Cola");
                add(ModItems.BOTTLED_CLOUD.get(), "Cloud in a Bottle");
                add(ModItems.BOY_BULLET.get(), "U235 Projectile");
                add(ModItems.BOY_IGNITER.get(), "Bomb Igniter");
                add(ModItems.BOY_KIT.get(), "Little Boy Kit");
                add(ModItems.BOY_PROPELLANT.get(), "Propellant");
                add(ModItems.BOY_SHIELDING.get(), "Neutron Shielding");
                add(ModItems.BOY_TARGET.get(), "Subcritical U235 Target");
                add(ModItems.BROKEN_ITEM.get(), "Broken Item");
                add(ModItems.BUCKET_ACID.get(), "Bucket of Acid");
                add(ModItems.BUCKET_MUD.get(), "Bucket of Poisonous Mud");
                add(ModItems.BUCKET_SCHRABIDIC_ACID.get(), "Bucket of Schrabidic Acid");
                add(ModItems.BUCKET_SULFURIC_ACID.get(), "Bucket of Sulfuric Acid");
                add(ModItems.BUCKET_TOXIC.get(), "Bucket of Stereotypical Green Ooze");
                add(ModItems.BURNT_BARK.get(), "Burnt Bark");
                add(ModItems.CANISTER_EMPTY.get(), "Empty Canister");
                add(ModItems.CANISTER_NAPALM.get(), "Napalm B");
                add(ModItems.CANNED_SLIME.get(), "Condensed Horse Slime");
                add(ModItems.CANTEEN_VODKA.get(), "Stylish Flask");
                add(ModItems.CAP_FRITZ.get(), "Fritz Cola Bottle Cap");
                add(ModItems.CAP_KORL.get(), "Korl Bottle Cap");
                add(ModItems.CAP_NUKA.get(), "Nuka Cola Bottle Cap");
                add(ModItems.CAP_QUANTUM.get(), "Nuka Cola Quantum Bottle Cap");
                add(ModItems.CAP_RAD.get(), "S~Cola RAD Bottle Cap");
                add(ModItems.CAP_SPARKLE.get(), "S~Cola Bottle Cap");
                add(ModItems.CAP_STAR.get(), "Sunset Sarsaparilla Star Cap");
                add(ModItems.CAP_SUNSET.get(), "Sunset Sarsaparilla Bottle Cap");
                add(ModItems.CAPE_GASMASK.get(), "Cape (Gas Mask)");
                add(ModItems.CAPE_RADIATION.get(), "Cape (Radiation)");
                add(ModItems.CAPE_SCHRABIDIUM.get(), "Cape (Schrabidic)");
                add(ModItems.CARD_AOS.get(), "Ace of Spades");
                add(ModItems.CARD_QOS.get(), "Queen of Spades");
                add(ModItems.CASING_BAG.get(), "Bullet Casing Bag");
                add(ModItems.CATALYST_CLAY.get(), "Clay Catalyst");
                add(ModItems.CATALYTIC_CONVERTER.get(), "Catalytic Converter");
                add(ModItems.CBT_DEVICE.get(), "CBT Device");
                add(ModItems.CELL_ANTI_SCHRABIDIUM.get(), "Antischrabidium Cell");
                add(ModItems.CELL_ANTIMATTER.get(), "Antimatter Cell");
                add(ModItems.CELL_BALEFIRE.get(), "Gaseous Balefire Cell");
                add(ModItems.CELL_DEUTERIUM.get(), "Deuterium Cell");
                add(ModItems.CELL_EMPTY.get(), "Empty Cell");
                add(ModItems.CELL_PUF6.get(), "Plutonium Hexafluoride Cell");
                add(ModItems.CELL_TRITIUM.get(), "Tritium Cell");
                add(ModItems.CELL_UF6.get(), "Uranium Hexafluoride Cell");
                add(ModItems.CENTRI_STICK.get(), "Centrifuge on a Stick");
                add(ModItems.CHAINSAW.get(), "Chainsaw");
                add(ModItems.CHEESE.get(), "Cheese");
                add(ModItems.CHEMISTRY_SET.get(), "Laboratory Glassware");
                add(ModItems.CHEMISTRY_SET_BORON.get(), "Laboratory Glassware (Boron Glass)");
                add(ModItems.CHERNOBYLSIGN.get(), "Chernobyl Warning Sign Battle Axe");
                add(ModItems.CHLORINE_PINWHEEL.get(), "Chlorine Pinwheel");
                add(ModItems.CHLOROPHYTE_AXE.get(), "Chlorophyte Axe");
                add(ModItems.CHLOROPHYTE_PICKAXE.get(), "Chlorophyte Pickaxe");
                add(ModItems.CHOCOLATE.get(), "Ithis-Brand Radium Chocolate");
                add(ModItems.CHOCOLATE_MILK.get(), "Chocolate Milk");
                add(ModItems.CHOPPER.get(), "Hunter Chopper");
                add(ModItems.CHOPPER_BLADES.get(), "Hunter Chopper Rotor Blades");
                add(ModItems.CHOPPER_GUN.get(), "Emplacement Gun");
                add(ModItems.CHOPPER_HEAD.get(), "Hunter Chopper Cockpit");
                add(ModItems.CHOPPER_TAIL.get(), "Hunter Chopper Tail");
                add(ModItems.CHOPPER_TORSO.get(), "Hunter Chopper Body");
                add(ModItems.CHOPPER_WING.get(), "Hunter Chopper Wing");
                add(ModItems.CIGARETTE.get(), "FFI-Brand Cigarette");
                add(ModItems.CIRCUIT_STAR.get(), "StarControl Circuit Board");
                add(ModItems.CLAY_TABLET.get(), "Clay Tablet");
                add(ModItems.CMB_AXE.get(), "CMB Steel Axe");
                add(ModItems.CMB_BOOTS.get(), "CMB Steel Boots");
                add(ModItems.CMB_HELMET.get(), "CMB Steel Helmet");
                add(ModItems.CMB_HOE.get(), "CMB Steel Hoe");
                add(ModItems.CMB_LEGS.get(), "CMB Steel Leggings");
                add(ModItems.CMB_PLATE.get(), "CMB Steel Chestplate");
                add(ModItems.CMB_SHOVEL.get(), "CMB Steel Shovel");
                add(ModItems.CMB_SWORD.get(), "CMB Steel Sword");
                add(ModItems.COAL_INFERNAL.get(), "Infernal Coal");
                add(ModItems.COBALT_AXE.get(), "Cobalt Axe");
                add(ModItems.COBALT_DECORATED_AXE.get(), "Decorated Cobalt Axe");
                add(ModItems.COBALT_DECORATED_HOE.get(), "Decorated Cobalt Hoe");
                add(ModItems.COBALT_DECORATED_PICKAXE.get(), "Decorated Cobalt Pickaxe");
                add(ModItems.COBALT_DECORATED_SHOVEL.get(), "Decorated Cobalt Shovel");
                add(ModItems.COBALT_DECORATED_SWORD.get(), "Decorated Cobalt Sword");
                add(ModItems.COBALT_HOE.get(), "Cobalt Hoe");
                add(ModItems.COBALT_PICKAXE.get(), "Cobalt Pickaxe");
                add(ModItems.COBALT_SHOVEL.get(), "Cobalt Shovel");
                add(ModItems.COBALT_SWORD.get(), "Cobalt Sword");
                add(ModItems.COFFEE.get(), "Coffee");
                add(ModItems.COFFEE_RADIUM.get(), "Radium Coffee");
                add(ModItems.COIN_CREEPER.get(), "Nuclear Creeper Coin");
                add(ModItems.COIN_MASKMAN.get(), "Maskman Coin");
                add(ModItems.COIN_RADIATION.get(), "Radiation Coin");
                add(ModItems.COIN_TOKEN.get(), "Vending Machine Token");
                add(ModItems.COIN_UFO.get(), "UFO Coin");
                add(ModItems.COIN_WORM.get(), "Balls-O-Tron Coin");
                add(ModItems.COMBINE_SCRAP.get(), "CMB Scrap Metal");
                add(ModItems.COMPONENT_EMITTER.get(), "Emitter Component");
                add(ModItems.COMPONENT_LIMITER.get(), "Stabilizer Component");
                add(ModItems.CONTAINMENT_BOX.get(), "Containment Box");
                add(ModItems.CORDITE.get(), "Cordite");
                add(ModItems.COTTON_CANDY.get(), "Radioactive Cotton Candy");
                add(ModItems.CRACKPIPE.get(), "Health Pipe");
                add(ModItems.CRATE_CALLER.get(), "Supply Drop Requester");
                add(ModItems.CRUCIBLE_TEMPLATE.get(), "Crucible Template:");
                add(ModItems.CUBE_POWER.get(), "Electronium Cube");
                add(ModItems.CUSTOM_AMAT.get(), "Custom Nuke Antimatter Rod");
                add(ModItems.CUSTOM_DIRTY.get(), "Custom Nuke Dirty Rod");
                add(ModItems.CUSTOM_FALL.get(), "Custom Nuke Drop Upgrade");
                add(ModItems.CUSTOM_HYDRO.get(), "Custom Nuke Hydrogen Rod");
                add(ModItems.CUSTOM_KIT.get(), "Custom Nuke Kit");
                add(ModItems.CUSTOM_NUKE.get(), "Custom Nuke Nuclear Rod");
                add(ModItems.CUSTOM_SCHRAB.get(), "Custom Nuke Schrabidium Rod");
                add(ModItems.CUSTOM_TNT.get(), "Custom Nuke Explosive Charge");
                add(ModItems.DEBRIS_CONCRETE.get(), "Broken Concrete");
                add(ModItems.DEBRIS_ELEMENT.get(), "Broken ZIRNOX Fuel Element");
                add(ModItems.DEBRIS_EXCHANGER.get(), "Heat Exchanger Piece");
                add(ModItems.DEBRIS_FUEL.get(), "RBMK Fuel Chunk");
                add(ModItems.DEBRIS_GRAPHITE.get(), "Hot Graphite Chunk");
                add(ModItems.DEBRIS_METAL.get(), "Broken Metal Bar");
                add(ModItems.DEBRIS_SHRAPNEL.get(), "Walkway Shrapnel");
                add(ModItems.DEFINITELYFOOD.get(), "MRE");
                add(ModItems.DEFUSER_GOLD.get(), "Golden Wire Cutter");
                add(ModItems.DEMON_CORE_CLOSED.get(), "Closed Demon Core");
                add(ModItems.DEMON_CORE_OPEN.get(), "Suspended Demon Core");
                add(ModItems.DESH_AXE.get(), "Desh Axe");
                add(ModItems.DESH_HOE.get(), "Desh Hoe");
                add(ModItems.DESH_PICKAXE.get(), "Desh Pickaxe");
                add(ModItems.DESH_SHOVEL.get(), "Desh Shovel");
                add(ModItems.DESH_SWORD.get(), "Desh Sword");
                add(ModItems.DESIGNATOR_ARTY_RANGE.get(), "Long Range Artillery Remote");
                add(ModItems.DETONATOR_DE.get(), "Dead Man's Explosive");
                add(ModItems.DETONATOR_DEADMAN.get(), "Dead Man's Detonator");
                add(ModItems.DETONATOR_LASER.get(), "Laser Detonator");
                add(ModItems.DEUTERIUM_FILTER.get(), "Deuterium Filter");
                add(ModItems.DIAMOND_GAVEL.get(), "Diamond Gavel");
                add(ModItems.DIESELSUIT_BOOTS.get(), "Diesel-Powered High Heels");
                add(ModItems.DIESELSUIT_HELMET.get(), "Diesel-Powered Head-Mounted Environmental Sensor");
                add(ModItems.DIESELSUIT_LEGS.get(), "Diesel-Powered Leg Servos");
                add(ModItems.DIESELSUIT_PLATE.get(), "Diesel-Powered Cybernetics");
                add(ModItems.DISPERSER_CANISTER.get(), " Disperser Canister:");
                add(ModItems.DNT_SWORD.get(), "dinuatureum sword");
                add(ModItems.DOOR_METAL.get(), "Metal Door");
                add(ModItems.DOOR_RED.get(), "Red Door");
                add(ModItems.DRAX.get(), "Terra Drill (LEGACY)");
                add(ModItems.DRAX_MK2.get(), "Hardened Terra Drill (LEGACY)");
                add(ModItems.DRAX_MK3.get(), "Schrabidic Terra Drill (LEGACY)");
                add(ModItems.DRILLBIT_DESH.get(), "Desh Drillbit");
                add(ModItems.DRILLBIT_DESH_DIAMOND.get(), "Desh Drillbit (Diamond-Tipped)");
                add(ModItems.DRILLBIT_FERRO.get(), "Ferrouranium Drillbit");
                add(ModItems.DRILLBIT_FERRO_DIAMOND.get(), "Ferrouranium Drillbit (Diamond-Tipped)");
                add(ModItems.DRILLBIT_HSS.get(), "High-Speed Steel Drillbit");
                add(ModItems.DRILLBIT_HSS_DIAMOND.get(), "High-Speed Steel Drillbit (Diamond-Tipped)");
                add(ModItems.DRILLBIT_STEEL.get(), "Steel Drillbit");
                add(ModItems.DRILLBIT_STEEL_DIAMOND.get(), "Steel Drillbit (Diamond-Tipped)");
                add(ModItems.DRILLBIT_TCALLOY.get(), "Technetium Steel Drillbit");
                add(ModItems.DRILLBIT_TCALLOY_DIAMOND.get(), "Technetium Steel Drillbit (Diamond-Tipped)");
                add(ModItems.DRONE_LINKER.get(), "Transport Drone Linker");
                add(ModItems.DWARVEN_PICKAXE.get(), "Dwarven Pickaxe");
                add(ModItems.DYSFUNCTIONAL_REACTOR.get(), "Dysfunctional Nuclear Reactor");
                add(ModItems.EGG_BALEFIRE.get(), "Balefire Egg");
                add(ModItems.EGG_BALEFIRE_SHARD.get(), "Balefire Shard");
                add(ModItems.EGG_GLYPHID.get(), "Glyphid Egg");
                add(ModItems.ELEC_SHOVEL.get(), "Spiral Drill");
                add(ModItems.ELEC_SWORD.get(), "Stunstick");
                add(ModItems.ENERGY_CORE.get(), "Makeshift Energy Core");
                add(ModItems.ENTANGLEMENT_KIT.get(), "Entanglement Kit");
                add(ModItems.EUPHEMIUM_BOOTS.get(), "Euphemium Boots");
                add(ModItems.EUPHEMIUM_HELMET.get(), "Euphemium Helmet");
                add(ModItems.EUPHEMIUM_LEGS.get(), "Euphemium Leggings");
                add(ModItems.EUPHEMIUM_PLATE.get(), "Euphemium Chestplate");
                add(ModItems.FAU_BOOTS.get(), "FAU Boots");
                add(ModItems.FAU_HELMET.get(), "FAU Helmet");
                add(ModItems.FAU_LEGS.get(), "FAU Leggings");
                add(ModItems.FAU_PLATE.get(), "FAU Chestplate");
                add(ModItems.FILTER_COAL.get(), "Activated Carbon Filter");
                add(ModItems.FINS_BIG_STEEL.get(), "Big Steel Grid Fins");
                add(ModItems.FINS_FLAT.get(), "Flat Steel Casing");
                add(ModItems.FINS_QUAD_TITANIUM.get(), "Small Titanium Fins");
                add(ModItems.FINS_SMALL_STEEL.get(), "Small Steel Grid Fins");
                add(ModItems.FINS_TRI_STEEL.get(), "Large Steel Fins");
                add(ModItems.FLAME_CONSPIRACY.get(), "Conspiracy Theory");
                add(ModItems.FLAME_OPINION.get(), "Own Opinion");
                add(ModItems.FLAME_POLITICS.get(), "Political Topic");
                add(ModItems.FLAME_PONY.get(), "Painting of a Cartoon Pony");
                add(ModItems.FLEIJA_CORE.get(), "F.L.E.I.J.A. Uranium 235 Charge");
                add(ModItems.FLEIJA_IGNITER.get(), "Pulse Igniter");
                add(ModItems.FLEIJA_KIT.get(), "F.L.E.I.J.A. Kit");
                add(ModItems.FLEIJA_PROPELLANT.get(), "Schrabidium Propellant");
                add(ModItems.FLUID_IDENTIFIER_MULTI.get(), "Multi Fluid Identifier");
                add(ModItems.FLYWHEEL_BERYLLIUM.get(), "Beryllium Flywheel");
                add(ModItems.FOODITEM.get(), "food item");
                add(ModItems.FRAGMENT_ACTINIUM.get(), "Actinium-227 Fragment");
                add(ModItems.FRAGMENT_BORON.get(), "Boron Fragment");
                add(ModItems.FRAGMENT_CERIUM.get(), "Cerium Fragment");
                add(ModItems.FRAGMENT_COBALT.get(), "Cobalt Fragment");
                add(ModItems.FRAGMENT_COLTAN.get(), "Coltan");
                add(ModItems.FRAGMENT_LANTHANIUM.get(), "Lanthanium Fragment");
                add(ModItems.FRAGMENT_METEORITE.get(), "Meteorite Fragment");
                add(ModItems.FRAGMENT_NEODYMIUM.get(), "Neodymium Fragment");
                add(ModItems.FRAGMENT_NIOBIUM.get(), "Niobium Fragment");
                add(ModItems.FUSE.get(), "Fuse");
                add(ModItems.FUSION_CORE.get(), "Fusion Core");
                add(ModItems.FUSION_CORE_INFINITE.get(), "Infinite Fusion Core");
                add(ModItems.FUSION_SHIELD_CHLOROPHYTE.get(), "Chlorophyte-Metallized Fusion Reactor Blanket");
                add(ModItems.FUSION_SHIELD_DESH.get(), "Desh Fusion Reactor Blanket");
                add(ModItems.FUSION_SHIELD_TUNGSTEN.get(), "Tungsten Fusion Reactor Blanket");
                add(ModItems.FUSION_SHIELD_VAPORWAVE.get(), "Vaporwave Fusion Reactor Blanket");
                add(ModItems.GADGET_CORE.get(), "Large Plutonium Core");
                add(ModItems.GADGET_EXPLOSIVE.get(), "First Generation Explosive Lens");
                add(ModItems.GADGET_KIT.get(), "The Gadget Kit");
                add(ModItems.GADGET_WIREING.get(), "Wiring");
                add(ModItems.GAS_MASK.get(), "Gas Mask");
                add(ModItems.GAS_MASK_FILTER.get(), "Gas Mask Filter");
                add(ModItems.GAS_MASK_FILTER_COMBO.get(), "Gas Mask Combo Filter");
                add(ModItems.GAS_MASK_FILTER_MONO.get(), "Catalytic Mask Filter");
                add(ModItems.GAS_MASK_FILTER_PISS.get(), "Advanced Makeshift Gas Mask Filter");
                add(ModItems.GAS_MASK_FILTER_RAG.get(), "Makeshift Gas Mask Filter");
                add(ModItems.GAS_MASK_M65.get(), "M65-Z Gas Mask");
                add(ModItems.GAS_MASK_MONO.get(), "Half Mask");
                add(ModItems.GAS_MASK_OLDE.get(), "Leather Gas Mask");
                add(ModItems.GAS_TESTER.get(), "Gas Sensor");
                add(ModItems.GEAR_LARGE.get(), "Large Gear");
                add(ModItems.GEM_ALEXANDRITE.get(), "Alexandrite");
                add(ModItems.GEM_RAD.get(), "Radioactive Gem");
                add(ModItems.GEM_SODALITE.get(), "Sodalite");
                add(ModItems.GEM_TANTALIUM.get(), "Tantalum Polycrystal");
                add(ModItems.GEM_VOLCANIC.get(), "Volcanic Gem");
                add(ModItems.GENERATOR_FRONT.get(), "Generator Front");
                add(ModItems.GENERATOR_STEEL.get(), "Generator Body");
                add(ModItems.GLITCH.get(), "Glitch");
                add(ModItems.GLOWING_STEW.get(), "Glowing Mushroom Stew");
                add(ModItems.GLYPHID_GLAND.get(), " Gland");
                add(ModItems.GLYPHID_MEAT.get(), "Glyphid Meat");
                add(ModItems.GLYPHID_MEAT_GRILLED.get(), "Grilled Glyphid Meat");
                add(ModItems.GOGGLES.get(), "Protection Goggles");
                add(ModItems.GRENADE_UNIVERSAL.get(), "Grenade");
                add(ModItems.GUN_B92.get(), "§9B92 Energy Pistol§r");
                add(ModItems.GUN_FIREEXT.get(), "Fire Extinguisher");
                add(ModItems.GUN_KIT_1.get(), "Gun Oil");
                add(ModItems.GUN_KIT_2.get(), "Gun Repair Kit");
                add(ModItems.HAND_DRILL.get(), "Hand Drill");
                add(ModItems.HAND_DRILL_DESH.get(), "Desh Hand Drill");
                add(ModItems.HAZMAT_BOOTS_GREY.get(), "High-Performance Hazmat Boots");
                add(ModItems.HAZMAT_BOOTS_RED.get(), "Advanced Hazmat Boots");
                add(ModItems.HAZMAT_GREY_KIT.get(), "High-Performance Hazmat Kit");
                add(ModItems.HAZMAT_HELMET_GREY.get(), "High-Performance Hazmat Helmet");
                add(ModItems.HAZMAT_HELMET_RED.get(), "Advanced Hazmat Helmet");
                add(ModItems.HAZMAT_KIT.get(), "Hazmat Kit");
                add(ModItems.HAZMAT_LEGS_GREY.get(), "High-Performance Hazmat Leggings");
                add(ModItems.HAZMAT_LEGS_RED.get(), "Advanced Hazmat Leggings");
                add(ModItems.HAZMAT_PLATE_GREY.get(), "High-Performance Hazmat Chestplate");
                add(ModItems.HAZMAT_PLATE_RED.get(), "Advanced Hazmat Chestplate");
                add(ModItems.HAZMAT_RED_KIT.get(), "Advanced Hazmat Kit");
                add(ModItems.HEAVY_COMPONENT.get(), "Heavy %s Component");
                add(ModItems.HOLOTAPE_DAMAGED.get(), "Damaged Holotape");
                add(ModItems.HORSESHOE_MAGNET.get(), "Horseshoe Magnet");
                add(ModItems.HULL_BIG_ALUMINIUM.get(), "Big Aluminium Shell");
                add(ModItems.HULL_BIG_STEEL.get(), "Big Steel Shell");
                add(ModItems.HULL_BIG_TITANIUM.get(), "Big Titanium Shell");
                add(ModItems.HULL_SMALL_ALUMINIUM.get(), "Small Aluminium Shell");
                add(ModItems.HULL_SMALL_STEEL.get(), "Small Steel Shell");
                add(ModItems.ICF_PELLET.get(), "ICF Fuel Pellet");
                add(ModItems.ICF_PELLET_DEPLETED.get(), "Depleted ICF Fuel Pellet");
                add(ModItems.ICF_PELLET_EMPTY.get(), "Empty ICF Fuel Pellet");
                add(ModItems.INDUSTRIAL_MAGNET.get(), "Industrial Magnet");
                add(ModItems.INJECTOR_5HTP.get(), "5-HTP Autoinjector");
                add(ModItems.INJECTOR_KNIFE.get(), "8 Inch Blade Autoinjector");
                add(ModItems.INK.get(), "林 Ink");
                add(ModItems.INSERT_DOXIUM.get(), "Astolfium-Doped Doxium Insert");
                add(ModItems.INSERT_DU.get(), "DU Insert");
                add(ModItems.INSERT_ERA.get(), "Explosive Reactive Armor Insert");
                add(ModItems.INSERT_ESAPI.get(), "ESAPI Insert");
                add(ModItems.INSERT_GHIORSIUM.get(), "Ghiorsium Insert");
                add(ModItems.INSERT_KEVLAR.get(), "Kevlar Insert");
                add(ModItems.INSERT_POLONIUM.get(), "Polonium Insert");
                add(ModItems.INSERT_SAPI.get(), "SAPI Insert");
                add(ModItems.INSERT_STEEL.get(), "Heavy Steel Insert");
                add(ModItems.INSERT_XSAPI.get(), "XSAPI Insert");
                add(ModItems.INSERT_YHARONITE.get(), "Yharonite Insert");
                add(ModItems.IV_BLOOD.get(), "Blood Bag");
                add(ModItems.IV_EMPTY.get(), "IV Bag");
                add(ModItems.IV_XP.get(), "Experience Bag");
                add(ModItems.IV_XP_EMPTY.get(), "Empty Experience Bag");
                add(ModItems.JACKT.get(), "Damn Stylish Ballistic Jacket");
                add(ModItems.JACKT2.get(), "Damn Stylish Ballistic Jacket 2: Tokyo Drift");
                add(ModItems.JETPACK_BOOST.get(), "Boostpack");
                add(ModItems.JETPACK_BREAK.get(), "Builder's Jetpack");
                add(ModItems.JETPACK_FLY.get(), "Jetpack");
                add(ModItems.JETPACK_TANK.get(), "Jetpack Reserve Fuel Tank");
                add(ModItems.JETPACK_VECTOR.get(), "Vectored Jetpack");
                add(ModItems.JOURNAL_BJ.get(), "Whiskey Drenched Notebook");
                add(ModItems.JOURNAL_PIP.get(), "Survivalist's Journal");
                add(ModItems.JOURNAL_SILVER.get(), "Contractor's Notes");
                add(ModItems.KEY.get(), "Key");
                add(ModItems.KEY_RED.get(), "Red Key");
                add(ModItems.KEY_RED_CRACKED.get(), "Cracked Key");
                add(ModItems.LASER_CRYSTAL_BISMUTH.get(), "BiSmUTh Laser Crystal");
                add(ModItems.LASER_CRYSTAL_CMB.get(), "CMB-Schrabidate Antimatter Laser Crystal");
                add(ModItems.LASER_CRYSTAL_CO2.get(), "CO2-Desh Laser Crystal");
                add(ModItems.LASER_CRYSTAL_DIGAMMA.get(), "Digamma Laser Crystal");
                add(ModItems.LASER_CRYSTAL_DNT.get(), "Spark Laser Crystal");
                add(ModItems.LAUNCH_CODE.get(), "Silo Launch Code");
                add(ModItems.LAUNCH_CODE_PIECE.get(), "Silo Launch Code Piece");
                add(ModItems.LAUNCH_KEY.get(), "Silo Launch Key");
                add(ModItems.LEAD_GAVEL.get(), "Leaden Gavel");
                add(ModItems.LEMON.get(), "\"Lemon\"");
                add(ModItems.LINKER.get(), "Telelinker");
                add(ModItems.LITHIUM.get(), "Lithium Cube");
                add(ModItems.LODESTONE.get(), "Lodestone");
                add(ModItems.LOOP_STEW.get(), "IT Breakfast");
                add(ModItems.LOOPS.get(), "Lööps");
                add(ModItems.LOOT_10.get(), "Size 10 Missile Loot Crate");
                add(ModItems.LOOT_15.get(), "Size 15 Missile Loot Crate");
                add(ModItems.LOOT_MISC.get(), "General Missile Loot Crate");
                add(ModItems.MAN_KIT.get(), "Fat Man Kit");
                add(ModItems.MARSHMALLOW.get(), "Marshmallow on a Stick");
                add(ModItems.MASK_OF_INFAMY.get(), "Mask of Infamy");
                add(ModItems.MASK_PISS.get(), "Trench Mask");
                add(ModItems.MASK_RAG.get(), "Crude Protective Mask");
                add(ModItems.MATCHSTICK.get(), "Matchstick");
                add(ModItems.MECH_KEY.get(), "Large Silver Key");
                add(ModItems.MED_BAG.get(), "First Aid Kit");
                add(ModItems.MED_IPECAC.get(), "Ipecac Syrup");
                add(ModItems.MED_PTSD.get(), "PTSD Medication");
                add(ModItems.MEDAL_LIQUIDATOR.get(), "Liquidator Medal");
                add(ModItems.MELTDOWN_TOOL.get(), "Dyatlov Instant Meltdown Applicator");
                add(ModItems.MEMESPOON.get(), "§eMarket Gardener");
                add(ModItems.MESE_AXE.get(), "Mese Axe");
                add(ModItems.MESE_GAVEL.get(), "Mese Gavel");
                add(ModItems.MESE_PICKAXE.get(), "Mese Pickaxe");
                add(ModItems.METEOR_CHARM.get(), "Meteor Charm");
                add(ModItems.METEOR_REMOTE.get(), "Meteorite Remote");
                add(ModItems.MIKE_COOLING_UNIT.get(), "Deuterium Cooling Unit");
                add(ModItems.MIKE_CORE.get(), "Uranium Coated Deuterium Tank");
                add(ModItems.MIKE_DEUT.get(), "Deuterium Tank");
                add(ModItems.MIKE_KIT.get(), "Ivy Mike Kit");
                add(ModItems.MIRROR_TOOL.get(), "Mirror Adjustment Tool");
                add(ModItems.MISSILE_ANTI_BALLISTIC.get(), "Anti-Ballistic Missile");
                add(ModItems.MISSILE_CARRIER.get(), "HTR-01 Carrier Rocket");
                add(ModItems.MISSILE_CUSTOM.get(), "Custom Missile");
                add(ModItems.MISSILE_ENDO.get(), "Endothermic Missile");
                add(ModItems.MISSILE_EXO.get(), "Exothermic Missile");
                add(ModItems.MISSILE_KIT.get(), "Missile Kit");
                add(ModItems.MORNING_GLORY.get(), "Morning Glory");
                add(ModItems.MP_C_1.get(), "Tier 1 Missile Targeting Circuit");
                add(ModItems.MP_C_2.get(), "Tier 2 Missile Targeting Circuit");
                add(ModItems.MP_C_3.get(), "Tier 3 Missile Targeting Circuit");
                add(ModItems.MP_C_4.get(), "Tier 4 Missile Targeting Circuit");
                add(ModItems.MP_C_5.get(), "Tier 5 Missile Targeting Circuit");
                add(ModItems.MUCHO_MANGO.get(), "AriZona Mucho Mango");
                add(ModItems.MULTI_KIT.get(), "Multi Purpose Bomb Kit");
                add(ModItems.N2_CHARGE.get(), "Large Explosive Charge");
                add(ModItems.NEUTRINO_LENS.get(), "Neutrino Lens");
                add(ModItems.NIGHT_VISION.get(), "Night Vision Goggles");
                add(ModItems.NITRA.get(), "Nitra");
                add(ModItems.NITRA_SMALL.get(), "Small Pile of Nitra");
                add(ModItems.NO9.get(), "Mining Helmet");
                add(ModItems.NOTHING.get(), "Nothing");
                add(ModItems.NUCLEAR_WASTE.get(), "Nuclear Waste");
                add(ModItems.NUCLEAR_WASTE_LONG.get(), "Long-Lived Nuclear Waste");
                add(ModItems.NUCLEAR_WASTE_LONG_DEPLETED.get(), "Decayed Long-Lived Nuclear Waste");
                add(ModItems.NUCLEAR_WASTE_PEARL.get(), "Nuclear Waste Pearl");
                add(ModItems.NUCLEAR_WASTE_SHORT.get(), "Short-Lived Nuclear Waste");
                add(ModItems.NUCLEAR_WASTE_SHORT_DEPLETED.get(), "Decayed Short-Lived Nuclear Waste");
                add(ModItems.NUCLEAR_WASTE_VITRIFIED.get(), "Vitrified Nuclear Waste");
                add(ModItems.NUGGET.get(), "Chicken Nugget");
                add(ModItems.NUGGET_ACTINIUM.get(), "Actinium-227 Nugget");
                add(ModItems.NUGGET_AM241.get(), "Americium-241 Nugget");
                add(ModItems.NUGGET_AM242.get(), "Americium-242 Nugget");
                add(ModItems.NUGGET_AM_MIX.get(), "Reactor Grade Americium Nugget");
                add(ModItems.NUGGET_AMERICIUM_FUEL.get(), "Americium Fuel Nugget");
                add(ModItems.NUGGET_ARSENIC.get(), "Arsenic Nugget");
                add(ModItems.NUGGET_AU198.get(), "Gold-198 Nugget");
                add(ModItems.NUGGET_AUSTRALIUM.get(), "Australium Nugget");
                add(ModItems.NUGGET_AUSTRALIUM_GREATER.get(), "Greater Australium Nugget");
                add(ModItems.NUGGET_AUSTRALIUM_LESSER.get(), "Lesser Australium Nugget");
                add(ModItems.NUGGET_BERYLLIUM.get(), "Beryllium Nugget");
                add(ModItems.NUGGET_BISMUTH.get(), "Bismuth Nugget");
                add(ModItems.NUGGET_CO60.get(), "Cobalt-60 Nugget");
                add(ModItems.NUGGET_COBALT.get(), "Cobalt Nugget");
                add(ModItems.NUGGET_DESH.get(), "Desh Nugget");
                add(ModItems.NUGGET_DINEUTRONIUM.get(), "Dineutronium Nugget");
                add(ModItems.NUGGET_EUPHEMIUM.get(), "Euphemium Nugget");
                add(ModItems.NUGGET_GH336.get(), "Ghiorsium-336 Nugget");
                add(ModItems.NUGGET_HES.get(), "Highly Enriched Schrabidium Fuel Nugget");
                add(ModItems.NUGGET_LEAD.get(), "Lead Nugget");
                add(ModItems.NUGGET_LES.get(), "Low Enriched Schrabidium Fuel Nugget");
                add(ModItems.NUGGET_MERCURY.get(), "Drop of Mercury");
                add(ModItems.NUGGET_MOX_FUEL.get(), "Nugget of MOX Fuel");
                add(ModItems.NUGGET_NEPTUNIUM.get(), "Neptunium Nugget");
                add(ModItems.NUGGET_NEPTUNIUM_FUEL.get(), "Neptunium Fuel Nugget");
                add(ModItems.NUGGET_NIOBIUM.get(), "Niobium Nugget");
                add(ModItems.NUGGET_OSMIRIDIUM.get(), "Osmiridium Nugget");
                add(ModItems.NUGGET_PB209.get(), "Lead-209 Nugget");
                add(ModItems.NUGGET_PLUTONIUM.get(), "Plutonium Nugget");
                add(ModItems.NUGGET_PLUTONIUM_FUEL.get(), "Nugget of Plutonium Fuel");
                add(ModItems.NUGGET_POLONIUM.get(), "Polonium-210 Nugget");
                add(ModItems.NUGGET_PU238.get(), "Plutonium-238 Nugget");
                add(ModItems.NUGGET_PU239.get(), "Plutonium-239 Nugget");
                add(ModItems.NUGGET_PU240.get(), "Plutonium-240 Nugget");
                add(ModItems.NUGGET_PU241.get(), "Plutonium-241 Nugget");
                add(ModItems.NUGGET_PU_MIX.get(), "Reactor Grade Plutonium Nugget");
                add(ModItems.NUGGET_RA226.get(), "Radium-226 Nugget");
                add(ModItems.NUGGET_SCHRABIDIUM.get(), "Schrabidium Nugget");
                add(ModItems.NUGGET_SCHRABIDIUM_FUEL.get(), "Nugget of Schrabidium Fuel");
                add(ModItems.NUGGET_SOLINIUM.get(), "Solinium Nugget");
                add(ModItems.NUGGET_SR90.get(), "Strontium-90 Nugget");
                add(ModItems.NUGGET_TECHNETIUM.get(), "Technetium-99 Nugget");
                add(ModItems.NUGGET_TH232.get(), "Thorium-232 Nugget");
                add(ModItems.NUGGET_THORIUM_FUEL.get(), "Nugget of Thorium Fuel");
                add(ModItems.NUGGET_U233.get(), "Uranium-233 Nugget");
                add(ModItems.NUGGET_U235.get(), "Uranium-235 Nugget");
                add(ModItems.NUGGET_U238.get(), "Uranium-238 Nugget");
                add(ModItems.NUGGET_URANIUM.get(), "Uranium Nugget");
                add(ModItems.NUGGET_URANIUM_FUEL.get(), "Nugget of Uranium Fuel");
                add(ModItems.NUGGET_ZIRCONIUM.get(), "Zirconium Splinter");
                add(ModItems.NUKE_ADVANCED_KIT.get(), "Atomic Science Advanced Kit");
                add(ModItems.NUKE_COMMERCIALLY_KIT.get(), "Atomic Science Kit for Commercial Uses");
                add(ModItems.NUKE_ELECTRIC_KIT.get(), "Electronic Engineer's Kit");
                add(ModItems.NUKE_STARTER_KIT.get(), "Atomic Science Starter Kit");
                add(ModItems.ORE_BEDROCK.get(), "%s Bedrock Ore");
                add(ModItems.ORE_CENTRIFUGED.get(), "Centrifuged %s Ore");
                add(ModItems.ORE_CLEANED.get(), "Cleaned %s Ore");
                add(ModItems.ORE_DEEPCLEANED.get(), "Deep Cleaned %s Ore");
                add(ModItems.ORE_DENSITY_SCANNER.get(), "Bedrock Ore Density Scanner");
                add(ModItems.ORE_ENRICHED.get(), "Enriched %s Ore");
                add(ModItems.ORE_NITRATED.get(), "Nitrated %s Ore");
                add(ModItems.ORE_NITROCRYSTALLINE.get(), "Nitrocrystalline %s Ore");
                add(ModItems.ORE_PURIFIED.get(), "Purified %s Ore");
                add(ModItems.ORE_RADCLEANED.get(), "Radiation-Cleaned %s Ore");
                add(ModItems.ORE_SEARED.get(), "Seared %s Ore");
                add(ModItems.ORE_SEPARATED.get(), "Separated %s Ore");
                add(ModItems.OVERFUSE.get(), "Singularity Screwdriver");
                add(ModItems.PADLOCK.get(), "Padlock");
                add(ModItems.PADLOCK_REINFORCED.get(), "Reinforced Padlock");
                add(ModItems.PADLOCK_RUSTY.get(), "Rusty Padlock");
                add(ModItems.PADLOCK_UNBREAKABLE.get(), "Unbreakable Padlock");
                add(ModItems.PADS_RUBBER.get(), "Rubber Pads");
                add(ModItems.PADS_SLIME.get(), "Slime Pads");
                add(ModItems.PADS_STATIC.get(), "Static Pads");
                add(ModItems.PANCAKE.get(), "Pancake made from Scrap Metal, Nails and Gem Dust");
                add(ModItems.PART_BARREL_HEAVY.get(), "Heavy %s Barrel");
                add(ModItems.PART_BARREL_LIGHT.get(), "Light %s Barrel");
                add(ModItems.PART_GRIP.get(), "%s Grip");
                add(ModItems.PART_MECHANISM.get(), "%s Mechanism");
                add(ModItems.PART_RECEIVER_HEAVY.get(), "Heavy %s Receiver");
                add(ModItems.PART_RECEIVER_LIGHT.get(), "Light %s Receiver");
                add(ModItems.PART_STOCK.get(), "%s Stock");
                add(ModItems.PARTICLE_AMAT.get(), "Antimatter Capsule");
                add(ModItems.PARTICLE_ASCHRAB.get(), "Antischrabidium Capsule");
                add(ModItems.PARTICLE_COPPER.get(), "Copper Ion Capsule");
                add(ModItems.PARTICLE_DARK.get(), "Dark Matter Capsule");
                add(ModItems.PARTICLE_DIGAMMA.get(), "§cThe Digamma Particle§r");
                add(ModItems.PARTICLE_EMPTY.get(), "Empty Particle Capsule");
                add(ModItems.PARTICLE_HIGGS.get(), "Higgs Boson Capsule");
                add(ModItems.PARTICLE_HYDROGEN.get(), "Hydrogen Ion Capsule");
                add(ModItems.PARTICLE_LEAD.get(), "Lead Ion Capsule");
                add(ModItems.PARTICLE_LUTECE.get(), "Lutece Quasiparticle");
                add(ModItems.PARTICLE_MUON.get(), "Muon Capsule");
                add(ModItems.PARTICLE_SPARKTICLE.get(), "Sparkticle Capsule");
                add(ModItems.PARTICLE_STRANGE.get(), "Strange Quark Capsule");
                add(ModItems.PARTICLE_TACHYON.get(), "Tachyon Capsule");
                add(ModItems.PEAS.get(), "Peas");
                add(ModItems.PEDESTAL_STEEL.get(), "Steel Pedestal");
                add(ModItems.PELLET_ANTIMATTER.get(), "Antimatter Cluster");
                add(ModItems.PELLET_CLUSTER.get(), "Explosive Pellets");
                add(ModItems.PELLET_GAS.get(), "Poison Gas Cartridge");
                add(ModItems.PELLET_RTG.get(), "Plutonium-238 RTG Pellet");
                add(ModItems.PELLET_RTG_ACTINIUM.get(), "Actinium-227 RTG Pellet");
                add(ModItems.PELLET_RTG_AMERICIUM.get(), "Americium-241 RTG Pellet");
                add(ModItems.PELLET_RTG_BERKELIUM.get(), "Berkelium RTG Pellet");
                add(ModItems.PELLET_RTG_COBALT.get(), "Cobalt-60 RTG Pellet");
                add(ModItems.PELLET_RTG_GOLD.get(), "Gold-198 RTG Pellet");
                add(ModItems.PELLET_RTG_LEAD.get(), "Lead-209 RTG Pellet");
                add(ModItems.PELLET_RTG_POLONIUM.get(), "Polonium-210 RTG Pellet");
                add(ModItems.PELLET_RTG_RADIUM.get(), "Radium-226 RTG Pellet");
                add(ModItems.PELLET_RTG_STRONTIUM.get(), "Strontium-90 RTG Pellet");
                add(ModItems.PELLET_RTG_WEAK.get(), "Weak Uranium RTG Pellet");
                add(ModItems.PHOTO_PANEL.get(), "Photovoltaic Panel");
                add(ModItems.PILE_ROD_BORON.get(), "Chicago Pile Control Rod");
                add(ModItems.PILE_ROD_DETECTOR.get(), "Chicago Pile Control & Detector Rod");
                add(ModItems.PILE_ROD_LITHIUM.get(), "Chicago Pile Lithium Cell");
                add(ModItems.PILE_ROD_PLUTONIUM.get(), "Chicago Pile Plutonium Rod");
                add(ModItems.PILE_ROD_PU239.get(), "Chicago Pile Bred Uranium Rod");
                add(ModItems.PILE_ROD_SOURCE.get(), "Chicago Pile Ra226Be Neutron Source");
                add(ModItems.PILE_ROD_URANIUM.get(), "Chicago Pile Uranium Rod");
                add(ModItems.PILL_HERBAL.get(), "Herbal Paste");
                add(ModItems.PILL_RED.get(), "Red Pill");
                add(ModItems.PIN.get(), "Bobby Pin");
                add(ModItems.PIPES_STEEL.get(), "Steel Pipes");
                add(ModItems.PIPETTE.get(), "Pipette");
                add(ModItems.PIPETTE_BORON.get(), "Boron Pipette");
                add(ModItems.PIPETTE_LABORATORY.get(), "Laboratory Grade Pipette");
                add(ModItems.PISTON_SELENIUM.get(), "Combustion Engine Piston");
                add(ModItems.PISTON_SET_DESH.get(), "Desh Piston Set");
                add(ModItems.PISTON_SET_DURA.get(), "High-Speed Steel Piston Set");
                add(ModItems.PISTON_SET_STARMETAL.get(), "Starmetal Piston Set");
                add(ModItems.PISTON_SET_STEEL.get(), "Steel Piston Set");
                add(ModItems.PLAN_C.get(), "Plan C");
                add(ModItems.PLASTIC_BAG.get(), "Plastic Bag");
                add(ModItems.POLAROID.get(), "The Polaroid");
                add(ModItems.POLLUTION_DETECTOR.get(), "Pollution Detector");
                add(ModItems.POWER_NET_TOOL.get(), "Cable Network Analysis Tool");
                add(ModItems.PROTECTION_CHARM.get(), "Charm of Protection");
                add(ModItems.PROTOTYPE_KIT.get(), "Prototype Kit");
                add(ModItems.PUDDING.get(), "Pudding");
                add(ModItems.PWR_PRINTER.get(), "PWR Printer");
                add(ModItems.QUARTZ_PLUTONIUM.get(), "Plutonic Quartz");
                add(ModItems.RADAR_LINKER.get(), "Radar Linker");
                add(ModItems.RAG.get(), "Cloth");
                add(ModItems.RAG_DAMP.get(), "Damp Cloth");
                add(ModItems.RAG_PISS.get(), "Piss-Soaked Rag");
                add(ModItems.RBMK_FUEL_BALEFIRE.get(), "Balefire RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_BALEFIRE_GOLD.get(), "Flashgold RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_FLASHLEAD.get(), "Flashlead RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_HEA241.get(), "HEA-241 RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_HEA242.get(), "HEA-242 RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_HEAUS.get(), "HEAus RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_HEN.get(), "HEN RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_HEP241.get(), "HEP-241 RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_HES.get(), "HES RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_HEU233.get(), "HEU-233 RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_LEA.get(), "LEA RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_LEAUS.get(), "LEAus RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_LES.get(), "LES RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_MEA.get(), "MEA RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_MEN.get(), "MEN RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_MEP.get(), "MEP-239 RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_MES.get(), "MES RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_MEU.get(), "MEU RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_PO210BE.get(), "Po210Be RBMK Neutron Source");
                add(ModItems.RBMK_FUEL_PU238BE.get(), "Pu238Be RBMK Neutron Source");
                add(ModItems.RBMK_FUEL_RA226BE.get(), "Ra226Be RBMK Neutron Source");
                add(ModItems.RBMK_FUEL_THMEU.get(), "ThMEU RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_UEU.get(), "NU RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_UZH.get(), "UZrH RBMK Fuel Rod");
                add(ModItems.RBMK_FUEL_ZFB_AM_MIX.get(), "Fuel Grade Americium RBMK ZFB Rod");
                add(ModItems.RBMK_FUEL_ZFB_BISMUTH.get(), "Bismuth RBMK ZFB Rod");
                add(ModItems.RBMK_FUEL_ZFB_PU241.get(), "Pu-241 RBMK ZFB Rod");
                add(ModItems.RBMK_PELLET_BALEFIRE.get(), "Balefire Fuel Pellet");
                add(ModItems.RBMK_PELLET_BALEFIRE_GOLD.get(), "Flashgold Fuel Pellet");
                add(ModItems.RBMK_PELLET_DRX.get(), "§cDigamma Fuel Pellet§r");
                add(ModItems.RBMK_PELLET_FLASHLEAD.get(), "Flashlead Fuel Pellet");
                add(ModItems.RBMK_PELLET_HEA241.get(), "HEA-241 Fuel Pellet");
                add(ModItems.RBMK_PELLET_HEA242.get(), "HEA-242 Fuel Pellet");
                add(ModItems.RBMK_PELLET_HEAUS.get(), "HEAus Fuel Pellet");
                add(ModItems.RBMK_PELLET_HEN.get(), "HEN Fuel Pellet");
                add(ModItems.RBMK_PELLET_HEP241.get(), "HEP-241 Fuel Pellet");
                add(ModItems.RBMK_PELLET_HES.get(), "HES Fuel Pellet");
                add(ModItems.RBMK_PELLET_HEU233.get(), "HEU-233 Fuel Pellet");
                add(ModItems.RBMK_PELLET_LEA.get(), "LEA Fuel Pellet");
                add(ModItems.RBMK_PELLET_LEAUS.get(), "LEAus Fuel Pellet");
                add(ModItems.RBMK_PELLET_LES.get(), "LES Fuel Pellet");
                add(ModItems.RBMK_PELLET_MEA.get(), "MEA Fuel Pellet");
                add(ModItems.RBMK_PELLET_MEN.get(), "MEN Fuel Pellet");
                add(ModItems.RBMK_PELLET_MEP.get(), "MEP Fuel Pellet");
                add(ModItems.RBMK_PELLET_MES.get(), "MES Fuel Pellet");
                add(ModItems.RBMK_PELLET_MEU.get(), "MEU Fuel Pellet");
                add(ModItems.RBMK_PELLET_PO210BE.get(), "Po210Be Neutron Source Pellet");
                add(ModItems.RBMK_PELLET_PU238BE.get(), "Pu238Be Neutron Source Pellet");
                add(ModItems.RBMK_PELLET_RA226BE.get(), "Ra226Be Neutron Source Pellet");
                add(ModItems.RBMK_PELLET_THMEU.get(), "ThMEU Fuel Pellet");
                add(ModItems.RBMK_PELLET_UEU.get(), "NU Fuel Pellet");
                add(ModItems.RBMK_PELLET_UZH.get(), "UZrH Fuel Pellet");
                add(ModItems.RBMK_PELLET_ZFB_AM_MIX.get(), "Fuel Grade Americium ZFB Pellet");
                add(ModItems.RBMK_PELLET_ZFB_BISMUTH.get(), "Bismuth ZFB Pellet");
                add(ModItems.RBMK_PELLET_ZFB_PU241.get(), "Pu-241 ZFB Pellet");
                add(ModItems.RBMK_TOOL.get(), "RBMK Console Linking Device");
                add(ModItems.REACHER.get(), "Tungsten Reacher");
                add(ModItems.REACTOR_CORE.get(), "Breeding Reactor Core");
                add(ModItems.REACTOR_SENSOR.get(), "Reactor Remote Sensor");
                add(ModItems.REBAR_PLACER.get(), "Rebar Placer");
                add(ModItems.REDSTONE_SWORD.get(), "Redstone Sword");
                add(ModItems.RING_PULL.get(), "Ring Pull");
                add(ModItems.RING_STARMETAL.get(), "§9Starmetal Ring§r");
                add(ModItems.ROBES_BOOTS.get(), "Field Boots");
                add(ModItems.ROBES_HELMET.get(), "Casual Hoodie");
                add(ModItems.ROBES_LEGS.get(), "Casual Pants");
                add(ModItems.ROBES_PLATE.get(), "Casual Sweater");
                add(ModItems.ROCKET_FUEL.get(), "Missile Solid Propellant");
                add(ModItems.ROD_DUAL_EMPTY.get(), "Empty Dual Rod");
                add(ModItems.ROD_EMPTY.get(), "Empty Rod");
                add(ModItems.ROD_OF_DISCORD.get(), "Rod of Discord");
                add(ModItems.ROD_QUAD_EMPTY.get(), "Empty Quad Rod");
                add(ModItems.RTG_UNIT.get(), "RTG Unit");
                add(ModItems.RTTY_PAGER.get(), "Redstone-over-Radio Pager");
                add(ModItems.RUNE_BLANK.get(), "Blank Catalyst Matrix");
                add(ModItems.RUNE_DAGAZ.get(), "Balanced Catalyst Matrix");
                add(ModItems.RUNE_HAGALAZ.get(), "Rough Catalyst Matrix");
                add(ModItems.RUNE_ISA.get(), "Cool Catalyst Matrix");
                add(ModItems.RUNE_JERA.get(), "Multiplicative Catalyst Matrix");
                add(ModItems.RUNE_THURISAZ.get(), "Additive Catalyst Matrix");
                add(ModItems.SAFETY_FUSE.get(), "Safety Fuse");
                add(ModItems.SAT_CHIP.get(), "Satellite ID-Chip");
                add(ModItems.SAT_COORD.get(), "Satellite Designator");
                add(ModItems.SAT_DESIGNATOR.get(), "Satellite Laser Designator");
                add(ModItems.SAT_GERALD.get(), "Gerald The Construction Android");
                add(ModItems.SAT_BASE.get(), "Orbital Satellite Bus");
                add(ModItems.SAT_LASER.get(), "Orbital Death Ray");
                add(ModItems.SAT_RADAR.get(), "LEO Radar Satellite");
                add(ModItems.SAT_MAPPER.get(), "Orbital Mapper Satellite");
                add(ModItems.SAT_RESONATOR.get(), "Xenium Resonator Satellite");
                add(ModItems.SAT_DEPTH_SCANNER.get(), "Orbital Depth Scanner");
                add(ModItems.SAT_PRECISION_LASER.get(), "Precision Orbital Laser");
                add(ModItems.SAT_DETECTOR.get(), "UWB Emission Detector Satellite");
                add(ModItems.SAT_RAY_SCAN.get(), "Narrowband Ray Scanner Satellite");
                add(ModItems.SAT_SCIENCE.get(), "Orbital Science Probe");
                add("tooltip.hbm_m.satchip.freq", "Frequency: %s");
                add("message.hbm_m.satchip.freq_set", "Frequency set to %s");
                add("message.hbm_m.satellite.no_coordinate_action", "This satellite has no coordinate action.");
                add("message.hbm_m.satellite.status_ready", "%s is ready.");
                add("message.hbm_m.satellite.not_connected", "No satellite answers on frequency %s.");
                add("message.hbm_m.satellite.connected", "Frequency %s connected to %s.");
                add("message.hbm_m.satellite.weapons_disabled", "Orbital weapons are disabled by the server.");
                add("message.hbm_m.satellite.cooldown", "Satellite recharging: %s seconds remaining.");
                add("message.hbm_m.satellite.outside_world_border", "Target is outside the world border.");
                add("message.hbm_m.satellite.strike_queue_full", "Orbital strike queue is full.");
                add("message.hbm_m.satellite.strike_rejected", "Orbital strike was rejected.");
                add("message.hbm_m.satellite.death_ray_locked", "Death Ray locked: %s, %s, %s. Impact in %s seconds.");
                add("message.hbm_m.satellite.death_ray_ready", "Death Ray charged and ready.");
                add("message.hbm_m.satellite.precision_locked", "Precision laser locked: %s, %s, %s.");
                add("message.hbm_m.satellite.precision_ready", "Precision laser charged and ready.");
                add("message.hbm_m.satellite.horizons_used", "Horizons has already been expended.");
                add("message.hbm_m.satellite.horizons_ready", "Horizons is armed for one deployment.");
                add("message.hbm_m.satellite.miner_ready", "%s mining cargo is ready for a landing pad.");
                add("message.hbm_m.satellite.miner_cooldown", "%s mining cargo returns in %s seconds.");
                add("message.hbm_m.satellite.utility_status", "%s target: %s, %s.");
                add("message.hbm_m.satellite.mapper_result", "Map %s,%s: surface Y=%s, biome=%s, visible players=%s.");
                add("message.hbm_m.satellite.scanner_result", "Depth scan %s,%s: %s ore samples; deepest=%s at Y=%s.");
                add("message.hbm_m.satellite.radar_result", "Radar contacts: %s; nearest: %s.");
                add("message.hbm_m.satellite.resonator_arrival", "Xenium transfer complete at %s, %s, %s.");
                add("message.hbm_m.satellite.relay_message", "%s relayed %s coordinates: %s, %s, %s.");
                add("message.hbm_m.satellite.detector_result", "Emission survey %s,%s: ambient radiation %s RAD/s.");
                add("message.hbm_m.satellite.ray_scan_result", "Ray scan: %s at %s, %s, %s; light emission %s.");
                add("message.hbm_m.satellite.science_result", "Science probe: biome=%s, surface=%s, sea level=%s, dimension=%s.");
                add("container.hbm_m.sat_dock", "Satellite Cargo Landing Pad");
                add(ModItems.SAT_HEAD_SCANNER.get(), "M700 Survey Scanner");
                add(ModItems.SAT_INTERFACE.get(), "Satellite Control Interface");
                add(ModItems.SAT_LUNAR_MINER.get(), "Lunar Mining Ship");
                add(ModItems.SAT_MINER.get(), "Asteroid Mining Ship");
                add(ModItems.SAT_RELAY.get(), "Satellite Radar Relay");
                add(ModItems.SAWBLADE.get(), "Sawblade");
                add(ModItems.SCHNITZEL_VEGAN.get(), "Vegan Schnitzel");
                add(ModItems.SCHRABIDIUM_AXE.get(), "Schrabidium Axe");
                add(ModItems.SCHRABIDIUM_BOOTS.get(), "Schrabidium Boots");
                add(ModItems.SCHRABIDIUM_HAMMER.get(), "Schrabidium Hammer");
                add(ModItems.SCHRABIDIUM_HELMET.get(), "Schrabidium Helmet");
                add(ModItems.SCHRABIDIUM_HOE.get(), "Schrabidium Hoe");
                add(ModItems.SCHRABIDIUM_LEGS.get(), "Schrabidium Leggings");
                add(ModItems.SCHRABIDIUM_PICKAXE.get(), "Schrabidium Pickaxe");
                add(ModItems.SCHRABIDIUM_PLATE.get(), "Schrabidium Chestplate");
                add(ModItems.SCHRABIDIUM_SHOVEL.get(), "Schrabidium Shovel");
                add(ModItems.SCHRABIDIUM_SWORD.get(), "Schrabidium Sword");
                add(ModItems.SCRAP_NUCLEAR.get(), "Radioactive Scraps");
                add(ModItems.SCRAP_OIL.get(), "Oily Scraps");
                add(ModItems.SCRAP_PLASTIC.get(), "Plastic Scraps");
                add(ModItems.SCRAPS.get(), "%s Scraps");
                add(ModItems.SCREWDRIVER_DESH.get(), "Desh Screwdriver");
                add(ModItems.SCRUMPY.get(), "Bottle of Scrumpy");
                add(ModItems.SEG_10.get(), "Size 10 Connector");
                add(ModItems.SEG_15.get(), "Size 15 Connector");
                add(ModItems.SEG_20.get(), "Size 20 Connector");
                add(ModItems.SERUM.get(), "Serum");
                add(ModItems.SERVO_SET.get(), "Servo Set");
                add(ModItems.SERVO_SET_DESH.get(), "Desh Servo Set");
                add(ModItems.SETTINGS_TOOL.get(), "Settings Tool");
                add(ModItems.SHACKLES.get(), "Shackles");
                add(ModItems.SHIMMER_AXE.get(), "Shimmer Axe");
                add(ModItems.SHIMMER_AXE_HEAD.get(), "Heavy Axe Head");
                add(ModItems.SHIMMER_HANDLE.get(), "Reinforced Polymer Handle");
                add(ModItems.SHIMMER_HEAD.get(), "Heavy Hammer Head");
                add(ModItems.SHIMMER_SLEDGE.get(), "Shimmer Sledge");
                add(ModItems.SINGULARITY.get(), "Singularity");
                add(ModItems.SIOX.get(), "SiOX Cancer Medication");
                add(ModItems.SIPHON.get(), "Siphon");
                add(ModItems.SMASHING_HAMMER.get(), "Smashing Hammer");
                add(ModItems.SOLID_FUEL_PRESTO.get(), "Presto Log");
                add(ModItems.SOLID_FUEL_PRESTO_BF.get(), "Presto Log (Balefire)");
                add(ModItems.SOLID_FUEL_PRESTO_TRIPLET.get(), "Boosted Presto Logs");
                add(ModItems.SOLID_FUEL_PRESTO_TRIPLET_BF.get(), "Boosted Presto Logs (Balefire)");
                add(ModItems.N2_KIT.get(), "N² Mine Test Kit");
                add(ModItems.BALEFIRE_KIT.get(), "Balefire Bomb Test Kit");
                add("tooltip.hbm_m.bomb_kit.contents", "Unpacks the bomb shell, validated components, protection, and test tools.");
                add("tooltip.hbm_m.bomb_kit.inventory_warning", "Leave inventory space before opening.");
                add("message.hbm_m.bomb_kit.definition_missing", "Bomb definition unavailable: %s");
                add("tooltip.hbm_m.custom_missile.pad_fuel.kerosene", "Launch pad: kerosene + hydrogen peroxide");
                add("tooltip.hbm_m.custom_missile.pad_fuel.hydrogen", "Launch pad: hydrogen + oxygen");
                add("tooltip.hbm_m.custom_missile.pad_fuel.xenon", "Launch pad: xenon (fuel tank only)");
                add("tooltip.hbm_m.custom_missile.pad_fuel.balefire", "Launch pad: balefire + hydrogen peroxide");
                add("tooltip.hbm_m.custom_missile.pad_fuel.solid", "Launch pad: Missile Solid Propellant in the fuel slot (250 units each)");
                add(ModItems.SOLINIUM_CORE.get(), "Semi-Stable Solinium Core");
                add(ModItems.SOLINIUM_IGNITER.get(), "SOL Pulse Igniter");
                add(ModItems.SOLINIUM_KIT.get(), "Solinium Kit");
                add(ModItems.SOLINIUM_PROPELLANT.get(), "SOL Compression Charge");
                add(ModItems.SOPSIGN.get(), "Sop Sign Battle Axe");
                add(ModItems.SPAWN_DUCK.get(), "Golden Egg");
                add(ModItems.SPAWN_UFO.get(), "Martian Invasion Ship");
                add(ModItems.SPAWN_WORM.get(), "Balls-O-Tron Prime");
                add(ModItems.SPHERE_STEEL.get(), "Steel Sphere");
                add(ModItems.SPIDER_MILK.get(), "Bottle of Spider Milk");
                add(ModItems.SPONGEBOB_MACARONI.get(), "Spongebob Macaroni");
                add(ModItems.STAMP_357.get(), ".357 Magnum Stamp");
                add(ModItems.STAMP_44.get(), ".44 Magnum Stamp");
                add(ModItems.STAMP_50.get(), "Large Caliber Stamp");
                add(ModItems.STAMP_9.get(), "Small Caliber Stamp");
                add(ModItems.STATIC_SANDWICH.get(), "Sandwich Garnished with TV Static");
                add(ModItems.STEALTH_BOY.get(), "Stealth Device");
                add(ModItems.STEAMSUIT_BOOTS.get(), "Steam Suit Boots");
                add(ModItems.STEAMSUIT_HELMET.get(), "Steam Suit Respirator Helmet");
                add(ModItems.STEAMSUIT_LEGS.get(), "Steam Suit Leggings");
                add(ModItems.STEAMSUIT_PLATE.get(), "Steam Suit Chestplate");
                add(ModItems.STICK_C4.get(), "Stick of C-4");
                add(ModItems.STICK_DYNAMITE.get(), "Stick of Dynamite");
                add(ModItems.STICK_DYNAMITE_FISHING.get(), "Stick of Fishing Dynamite");
                add(ModItems.STICK_SEMTEX.get(), "Stick of Semtex");
                add(ModItems.STICK_TNT.get(), "Stick of TNT");
                add(ModItems.STOPSIGN.get(), "Stop Sign Battle Axe");
                add(ModItems.STRUCTURE_CUSTOMMACHINE.get(), "Custom Machine Structure Output Wand");
                add(ModItems.SURVEY_SCANNER.get(), "Survey Scanner");
                add(ModItems.SYRINGE_ANTIDOTE.get(), "Antidote");
                add(ModItems.SYRINGE_AWESOME.get(), "AWESOME");
                add(ModItems.SYRINGE_EMPTY.get(), "Empty Syringe");
                add(ModItems.SYRINGE_METAL_EMPTY.get(), "Metal Syringe");
                add(ModItems.SYRINGE_METAL_MEDX.get(), "Med-X");
                add(ModItems.SYRINGE_METAL_PSYCHO.get(), "Psycho");
                add(ModItems.SYRINGE_METAL_STIMPAK.get(), "Stimpak");
                add(ModItems.SYRINGE_METAL_SUPER.get(), "Super Stimpak");
                add(ModItems.SYRINGE_MKUNICORN.get(), "MKUNICORN");
                add(ModItems.SYRINGE_POISON.get(), "Poisonous Injection");
                add(ModItems.SYRINGE_TAINT.get(), "Watery Taint Injection");
                add(ModItems.TANK_STEEL.get(), "Steel Tank");
                add(ModItems.TAURUN_BOOTS.get(), "Taurun Boots");
                add(ModItems.TAURUN_HELMET.get(), "Taurun Helmet");
                add(ModItems.TAURUN_LEGS.get(), "Taurun Leggings");
                add(ModItems.TAURUN_PLATE.get(), "Taurun Chestplate");
                add(ModItems.TEM_FLAKES.get(), "Tem Flakes");
                add(ModItems.THERMO_ELEMENT.get(), "Thermoelectric Element");
                add(ModItems.THRUSTER_NUCLEAR.get(), "LV-N Nuclear Rocket Engine");
                add(ModItems.TITANIUM_FILTER.get(), "Titanium Filter");
                add(ModItems.TRENCHMASTER_BOOTS.get(), "Trenchmaster's Boots");
                add(ModItems.TRENCHMASTER_HELMET.get(), "Trenchmaster's Helmet");
                add(ModItems.TRENCHMASTER_LEGS.get(), "Trenchmaster's Leggings");
                add(ModItems.TRENCHMASTER_PLATE.get(), "Trenchmaster's Chestplate");
                add(ModItems.TRINITITE.get(), "Trinitite");
                add(ModItems.TSAR_CORE.get(), "Tsar Bomba Core");
                add(ModItems.TSAR_KIT.get(), "Tsar Bomba Kit");
                add(ModItems.TURBINE_TUNGSTEN.get(), "Reinforced Turbofan Blades");
                add(ModItems.TURRET_CHIP.get(), "Turret AI-Chip");
                add(ModItems.TWINKIE.get(), "Twinkie");
                add(ModItems.ULLAPOOL_CABER.get(), "Ullapool Caber");
                add(ModItems.UNDEFINED.get(), "Undefined");
                add(ModItems.VOLCANIC_AXE.get(), "Molten Axe");
                add(ModItems.VOLCANIC_PICKAXE.get(), "Molten Pickaxe");
                add(ModItems.WAND_D.get(), "Debug Wand");
                add(ModItems.WAND_S.get(), "Structure Wand");
                add(ModItems.WARHEAD_INCENDIARY_LARGE.get(), "Large Incendiary Warhead");
                add(ModItems.WASTE_MOX.get(), "Depleted MOX Fuel");
                add(ModItems.WASTE_PLATE_MOX.get(), "Depleted MOX Plate Fuel");
                add(ModItems.WASTE_PLATE_PU238BE.get(), "Depleted Pu238Be Plate Fuel");
                add(ModItems.WASTE_PLATE_RA226BE.get(), "Depleted Ra226Be Plate Fuel");
                add(ModItems.WASTE_PLATE_SA326.get(), "Depleted HES-326 Plate Fuel");
                add(ModItems.WASTE_PLUTONIUM.get(), "Depleted Plutonium Fuel");
                add(ModItems.WASTE_SCHRABIDIUM.get(), "Depleted Schrabidium Fuel");
                add(ModItems.WASTE_THORIUM.get(), "Depleted Thorium Fuel");
                add(ModItems.WASTE_URANIUM.get(), "Depleted Uranium Fuel");
                add(ModItems.WASTE_ZFB_MOX.get(), "Depleted ZFB MOX Fuel");
                add(ModItems.WATCH.get(), "Broken Pocket Watch");
                add(ModItems.WD40.get(), "VT-40");
                add(ModItems.WILD_P.get(), "Wild Pegasus Dry Whiskey");
                add(ModItems.WINGS_LIMP.get(), "Limp Wings");
                add(ModItems.WINGS_MURK.get(), "Murky Wings");
                add(ModItems.WIRING_RED_COPPER.get(), "Cable Drum");
                add(ModItems.WOOD_GAVEL.get(), "Wooden Gavel");
                add(ModItems.WRENCH.get(), "Pipe Wrench");
                add(ModItems.WRENCH_ARCHINEER.get(), "Archineer's Wrench");
                add(ModItems.WRENCH_FLIPPED.get(), "Blade on a Wrench");
                add(ModItems.XANAX.get(), "NAXA Anti-Digamma Medication");
                add(ModItems.ZIRCONIUM_LEGS.get(), "Zirconium Pants");

                ModItems.MISSILE_PART_ITEMS.forEach((path, item) -> {
                    if (!path.startsWith("mp_c_")) add(item.get(), humanizeMissilePart(path));
                });
                add("tooltip.hbm_m.missile_part.type", "Type: %s");
                add("tooltip.hbm_m.missile_part.payload", "Payload: %s (strength %.1f)");
                add("tooltip.hbm_m.missile_part.weight", "Weight: %.1f t");
                add("tooltip.hbm_m.missile_part.fuel", "Fuel: %s (capacity %.0f mB)");
                add("tooltip.hbm_m.missile_part.thruster", "Fuel: %s, use %.2f/t, lift %.1f t");
                add("tooltip.hbm_m.missile_part.inaccuracy", "Inaccuracy: %.2f%%");
                add("tooltip.hbm_m.missile_part.health", "Health: %.1f HP");
                add("tooltip.hbm_m.missile_part.author", "By %s");
                add("tooltip.hbm_m.missile_part.unavailable", "Definition unavailable");
                add("tooltip.hbm_m.custom_missile.invalid", "Invalid missile data: %s");
                add("tooltip.hbm_m.custom_missile.unassembled", "No assembled components");
                add("tooltip.hbm_m.custom_missile.payload", "Payload: %s (strength %.1f)");
                add("tooltip.hbm_m.custom_missile.fuel", "Fuel: %s, %.0f mB at %.2f mB/t");
                add("tooltip.hbm_m.custom_missile.guidance", "Target deviation: %.2f%%");
                add("tooltip.hbm_m.custom_missile.health", "Airframe health: %.1f HP");
                add("tooltip.hbm_m.custom_missile.size", "Airframe: %s to %s");
    }

    /**
     * Translations for runtime-facing systems which used to expose raw keys.
     * Keep this separate from the legacy translation table so every supported
     * locale receives a readable fallback when a newly restored sound or item
     * does not yet have a hand-authored translation.
     */
    private void addRuntimeFixTranslations() {
        boolean russian = "ru_ru".equals(this.locale);

        add("container.hbm_m.fracking_tower", russian ? "Фрекинговая вышка" : "Fracking Tower");
        add("screen.hbm_m.flash_warning.title", russian ? "Предупреждение о фоточувствительности" : "Photosensitivity Warning");
        add("screen.hbm_m.flash_warning.line1", russian
                ? "Ядерные взрывы могут сопровождаться яркими вспышками."
                : "Nuclear detonations can display intense flashing light.");
        add("screen.hbm_m.flash_warning.line2", russian
                ? "Режим «Без вспышки» заменяет их плавным затемнением."
                : "No Flash replaces them with a smooth dark pulse.");
        add("screen.hbm_m.flash_warning.remember", russian ? "Запомнить мой выбор" : "Remember my choice");
        add("screen.hbm_m.flash_warning.no_flash", russian ? "Без вспышки" : "No Flash");
        add("screen.hbm_m.flash_warning.yes", russian ? "Да, включить вспышки" : "Yes, Enable Flashes");
        add("option.hbm_m.nuclear_flashes", russian ? "Ядерные вспышки" : "Nuclear Flashes");
        add("option.hbm_m.nuclear_flashes.tooltip", russian
                ? "Показывать яркие вспышки ядерных взрывов. Если выключено, используется плавное затемнение."
                : "Show bright nuclear detonation flashes. When disabled, a smooth dark pulse is used instead.");

        addConfigFieldTranslation("enableNuclearFlashes",
                russian ? "Ядерные вспышки" : "Nuclear flashes",
                russian ? "Показывать яркую вспышку вместо безопасного плавного затемнения."
                        : "Show a bright flash instead of the safer smooth dark pulse.");
        addConfigFieldTranslation("rememberNuclearFlashChoice",
                russian ? "Запомнить выбор вспышек" : "Remember flash choice",
                russian ? "Не показывать предупреждение снова после подтверждения выбора."
                        : "Do not show the photosensitivity prompt again after confirming a choice.");
        addConfigFieldTranslation("nuclearCloudletLimitFancy",
                russian ? "Облака взрыва (детально)" : "Fancy nuclear cloudlets",
                russian ? "Максимальное число частиц облака при детальной графике."
                        : "Maximum simulated nuclear cloudlets with fancy graphics.");
        addConfigFieldTranslation("nuclearCloudletLimitFast",
                russian ? "Облака взрыва (быстро)" : "Fast nuclear cloudlets",
                russian ? "Максимальное число частиц облака при быстрой графике."
                        : "Maximum simulated nuclear cloudlets with fast graphics.");
        addConfigFieldTranslation("nuclearParticleFrameBudget",
                russian ? "Частицы взрыва за кадр" : "Nuclear particles per frame",
                russian ? "Максимальное число частиц ядерного облака, отрисовываемых за кадр."
                        : "Maximum nuclear cloud particles rendered in one frame.");
        addConfigFieldTranslation("nuclearWeaponsBreakBedrock",
                russian ? "Ядерное оружие разрушает бедрок" : "Nuclear weapons break bedrock",
                russian ? "Разрешить настоящему ядерному оружию разрушать только обычный бедрок во внутреннем радиусе."
                        : "Allow true nuclear weapons to destroy vanilla bedrock inside their smaller inner radius.");
        addConfigFieldTranslation("maxNuclearBedrockRadius",
                russian ? "Максимальный радиус разрушения бедрока" : "Maximum bedrock-breaking radius",
                russian ? "Ограничивает внутренний радиус разрушения бедрока ядерным оружием."
                        : "Caps the inner radius in which nuclear weapons may destroy vanilla bedrock.");

        add(ModItems.PLATE_CAST_IRON.get(), russian ? "Литая железная пластина" : "Cast Iron Plate");
        add(ModItems.PLATE_CAST_STEEL.get(), russian ? "Литая стальная пластина" : "Cast Steel Plate");
        add(ModItems.PLATE_CAST_LEAD.get(), russian ? "Литая свинцовая пластина" : "Cast Lead Plate");
        add(ModItems.POWDER_POWER.get(), russian ? "Энергетический порошок" : "Energy Powder");
        add(ModItems.PLATE_CAST_COPPER.get(), russian ? "Литая медная пластина" : "Cast Copper Plate");
        add(ModItems.PLATE_CAST_GOLD.get(), russian ? "Литая золотая пластина" : "Cast Gold Plate");
        add(ModItems.PLATE_CAST_TITANIUM.get(), russian ? "Литая титановая пластина" : "Cast Titanium Plate");
        add(ModItems.PLATE_CAST_ALUMINIUM.get(), russian ? "Литая алюминиевая пластина" : "Cast Aluminium Plate");
        add(ModItems.PLATE_CAST_TUNGSTEN.get(), russian ? "Литая вольфрамовая пластина" : "Cast Tungsten Plate");
        add(ModItems.PLATE_CAST_ZIRCONIUM.get(), russian ? "Литая циркониевая пластина" : "Cast Zirconium Plate");
        add(ModItems.PLATE_CAST_OSMIRIDIUM.get(), russian ? "Литая осмиридиевая пластина" : "Cast Osmiridium Plate");
        add(ModItems.PLATE_CAST_ALLOY.get(), russian ? "Литая пластина из сплава" : "Cast Advanced Alloy Plate");
        add(ModItems.PLATE_CAST_DURA_STEEL.get(), russian ? "Литая пластина дюрастали" : "Cast Dura Steel Plate");
        add(ModItems.PLATE_CAST_DESH.get(), russian ? "Литая пластина деша" : "Cast Desh Plate");
        add(ModItems.PLATE_CAST_STAR_METAL.get(), russian ? "Литая пластина звёздного металла" : "Cast Starmetal Plate");
        add(ModItems.PLATE_CAST_TCALLOY.get(), russian ? "Литая пластина TC-сплава" : "Cast TC Alloy Plate");
        add(ModItems.PLATE_CAST_CDALLOY.get(), russian ? "Литая пластина CD-сплава" : "Cast CD Alloy Plate");
        add(ModItems.PLATE_CAST_CMB.get(), russian ? "Литая пластина CMB-стали" : "Cast CMB Steel Plate");
        add(ModItems.PLATE_CAST_SCHRABIDIUM.get(), russian ? "Литая шрабидиевая пластина" : "Cast Schrabidium Plate");
        add(ModItems.PLATE_CAST_BBRONZE.get(), russian ? "Литая висмутовая бронзовая пластина" : "Cast Bismuth Bronze Plate");
        add(ModItems.PLATE_CAST_ABRONZE.get(), russian ? "Литая мышьяковая бронзовая пластина" : "Cast Arsenic Bronze Plate");
        add(ModItems.PLATE_CAST_SATURNITE.get(), russian ? "Литая сатурнитовая пластина" : "Cast Saturnite Plate");

        add(ModItems.PLATE_WELDED_IRON.get(), russian ? "Сварная железная пластина" : "Welded Iron Plate");
        add(ModItems.PLATE_WELDED_STEEL.get(), russian ? "Сварная стальная пластина" : "Welded Steel Plate");
        add(ModItems.PLATE_WELDED_COPPER.get(), russian ? "Сварная медная пластина" : "Welded Copper Plate");
        add(ModItems.PLATE_WELDED_TITANIUM.get(), russian ? "Сварная титановая пластина" : "Welded Titanium Plate");
        add(ModItems.PLATE_WELDED_ALUMINIUM.get(), russian ? "Сварная алюминиевая пластина" : "Welded Aluminium Plate");
        add(ModItems.PLATE_WELDED_TUNGSTEN.get(), russian ? "Сварная вольфрамовая пластина" : "Welded Tungsten Plate");
        add(ModItems.PLATE_WELDED_ZIRCONIUM.get(), russian ? "Сварная циркониевая пластина" : "Welded Zirconium Plate");
        add(ModItems.PLATE_WELDED_OSMIRIDIUM.get(), russian ? "Сварная осмиридиевая пластина" : "Welded Osmiridium Plate");
        add(ModItems.PLATE_WELDED_TCALLOY.get(), russian ? "Сварная пластина TC-сплава" : "Welded TC Alloy Plate");
        add(ModItems.PLATE_WELDED_CDALLOY.get(), russian ? "Сварная пластина CD-сплава" : "Welded CD Alloy Plate");
        add(ModItems.PLATE_WELDED_CMB.get(), russian ? "Сварная пластина CMB-стали" : "Welded CMB Steel Plate");

        String[][] subtitles = {
                {"sounds.hbm_m.subtitle.alarm_6", "Alarm sounds"},
                {"sounds.hbm_m.subtitle.assembler_cut", "Assembler cuts"},
                {"sounds.hbm_m.subtitle.assembler_operate", "Assembler operates"},
                {"sounds.hbm_m.subtitle.assembler_start", "Assembler starts"},
                {"sounds.hbm_m.subtitle.assembler_stop", "Assembler stops"},
                {"sounds.hbm_m.subtitle.assembler_strike", "Assembler strikes"},
                {"sounds.hbm_m.subtitle.chemical_plant", "Chemical plant operates"},
                {"sounds.hbm_m.subtitle.chungus_turbine", "Turbine roars"},
                {"sounds.hbm_m.subtitle.cratebreak1", "Crate breaks"},
                {"sounds.hbm_m.subtitle.cratebreak2", "Crate breaks"},
                {"sounds.hbm_m.subtitle.cratebreak4", "Crate breaks"},
                {"sounds.hbm_m.subtitle.cratebreak5", "Crate breaks"},
                {"sounds.hbm_m.subtitle.door_move_2", "Heavy door moves"},
                {"sounds.hbm_m.subtitle.door_shut_1", "Heavy door shuts"},
                {"sounds.hbm_m.subtitle.door_slide_opened_1", "Sliding door opens"},
                {"sounds.hbm_m.subtitle.door_slide_opening_1", "Sliding door slides"},
                {"sounds.hbm_m.subtitle.door_wgh_big_start", "Blast door starts"},
                {"sounds.hbm_m.subtitle.door_wgh_big_stop", "Blast door stops"},
                {"sounds.hbm_m.subtitle.silo_hatch_open", "Silo hatch opens"},
                {"sounds.hbm_m.subtitle.silo_hatch_close", "Silo hatch closes"},
                {"sounds.hbm_m.subtitle.garage_move", "Garage door moves"},
                {"sounds.hbm_m.subtitle.garage_stop", "Garage door stops"},
                {"sounds.hbm_m.subtitle.large_turbine", "Large turbine roars"},
                {"sounds.hbm_m.subtitle.lever_1", "Lever clicks"},
                {"sounds.hbm_m.subtitle.metal_box_close", "Metal box closes"},
                {"sounds.hbm_m.subtitle.metal_box_open", "Metal box opens"},
                {"sounds.hbm_m.subtitle.metal_stop_1", "Metal mechanism stops"},
                {"sounds.hbm_m.subtitle.motor", "Motor hums"},
                {"sounds.hbm_m.subtitle.press", "Press stamps"},
                {"sounds.hbm_m.subtitle.shredder", "Shredder grinds"},
                {"sounds.hbm_m.subtitle.siren", "Siren wails"},
                {"sounds.hbm_m.subtitle.sliding_door_opened", "Sliding door opens"},
                {"sounds.hbm_m.subtitle.sliding_door_opening", "Sliding door slides"},
                {"sounds.hbm_m.subtitle.sliding_door_shut", "Sliding door shuts"},
                {"sounds.hbm_m.subtitle.sonar_ping", "Sonar pings"},
                {"subtitle.hbm_m.block.switch.on", "Switch clicks"},
                {"sounds.hbm_m.subtitle.transition_seal_close", "Transition seal closes"},
                {"sounds.hbm_m.subtitle.transition_seal_open", "Transition seal opens"},
                {"sounds.hbm_m.subtitle.vault_scrape", "Vault door scrapes"},
                {"sounds.hbm_m.subtitle.vault_thud", "Vault door thuds"},
                {"sounds.hbm_m.subtitle.wgh_start", "Heavy mechanism starts"},
                {"sounds.hbm_m.subtitle.wgh_stop", "Heavy mechanism stops"},
                {"sounds.hbm_m.bombdet1", "Bomb timer ticks"},
                {"sounds.hbm_m.bombdet2", "Bomb timer ticks"},
                {"sounds.hbm_m.bombdet3", "Bomb timer ticks"},
                {"sounds.hbm_m.bomber1", "Bomber approaches"},
                {"sounds.hbm_m.bomber2", "Bomber passes"},
                {"sounds.hbm_m.bombwhistle", "Bomb whistles"},
                {"sounds.hbm_m.subtitle.bounce", "Object bounces"},
                {"sounds.hbm_m.click", "Mechanism clicks"},
                {"sounds.hbm_m.crateclose", "Crate closes"},
                {"sounds.hbm_m.crateopen", "Crate opens"},
                {"sounds.hbm_m.explosionlargefar", "Distant large explosion"},
                {"sounds.hbm_m.explosionlargenear", "Large explosion"},
                {"sounds.hbm_m.explosionsmallfar1", "Distant explosion"},
                {"sounds.hbm_m.explosionsmallfar2", "Distant explosion"},
                {"sounds.hbm_m.explosionsmallnear1", "Explosion"},
                {"sounds.hbm_m.explosionsmallnear2", "Explosion"},
                {"sounds.hbm_m.explosionsmallnear3", "Explosion"},
                {"sounds.hbm_m.explosiontiny", "Small explosion"},
                {"sounds.hbm_m.grenadetrigger", "Grenade fuse ignites"},
                {"sounds.hbm_m.missile_takeoff", "Missile launches"},
                {"sounds.hbm_m.mukeexplosion", "Nuclear explosion"},
                {"item.hbm_m.music_disc_bunker.desc", "Bunker Theme"},
                {"sounds.hbm_m.nuclear_explosion", "Nuclear explosion"},
                {"sounds.hbm_m.oldexplosion", "Explosion"},
                {"subtitles.hbm_m.soyuz_alarm", "Soyuz claims a victim"},
                {"subtitles.hbm_m.soyuz_chime", "Soyuz chime sounds"},
                {"subtitles.hbm_m.soyuz_countdown", "Soyuz countdown alarm sounds"},
                {"subtitles.hbm_m.soyuz_ready", "Soyuz reports ready"},
                {"subtitles.hbm_m.soyuz_takeoff", "Soyuz launches"},
                {"sounds.hbm_m.techbleep", "Console bleeps"},
                {"sounds.hbm_m.techboop", "Console boops"},
                {"sounds.hbm_m.subtitle.extract", "Tool extracts part"},
                {"sounds.hbm_m.subtitle.repair", "Tool repairs"}
        };
        for (String[] subtitle : subtitles) {
            add(subtitle[0], subtitle[1]);
        }
    }

    private void addSolidFuelHeaterConfigTranslations() {
        boolean ru="ru_ru".equals(locale);
        String[] families={"Log","Wood","Coal","Lignite","Coke","Solid","Rocket","Balefire"};
        String[] english={"logs","wood, planks and sawdust","coal","lignite","coke","solid fuel","rocket fuel","Balefire fuel"};
        String[] russian={"брёвна","древесина, доски и опилки","уголь","лигнит","кокс","твёрдое топливо","ракетное топливо","балефайр"};
        for(String group:java.util.List.of("firebox","heatingOven")){
            String machine=group.equals("firebox")?(ru?"Топка: ":"Firebox: "):(ru?"Нагревательная печь: ":"Heating Oven: ");
            addConfigFieldTranslation(group+".baseHeat",machine+(ru?"базовый нагрев":"base heat"),
                    ru?"TU за такт до множителя вида топлива. Ноль отключает новый розжиг; уже горящее топливо сохраняет свой расчёт.":"TU per tick before the fuel-family multiplier. Zero disables new ignition; an existing burn keeps its original quote.");
            addConfigFieldTranslation(group+".burnTimeMultiplier",machine+(ru?"множитель длительности":"burn duration multiplier"),
                    ru?"Применяется после длительности вида топлива с округлением вниз. Ноль оставляет один оплаченный такт розжига.":"Applied after the fuel-family duration, rounding down. Zero still pays one ignition epoch.");
            addConfigFieldTranslation(group+".heatCap",machine+(ru?"теплоёмкость, TU":"heat capacity, TU"),
                    ru?"Уменьшение не удаляет уже накопленное тепло. Заполненный нагреватель приостанавливает горение без бесплатного тепла.":"Lowering this retains already-earned heat. Full storage pauses the burn without creating free heat.");
            if(group.equals("heatingOven"))addConfigFieldTranslation(group+".heatPullEfficiency",machine+(ru?"КПД передачи снизу":"below-source transfer efficiency"),
                    ru?"Сохраняемая доля фактически извлечённого тепла источника снизу; остальное учитывается как потери.":"Retained fraction of heat actually extracted from the source below; the remainder is accounted as transfer loss.");
            for(int i=0;i<families.length;i++){
                String family=ru?russian[i]:english[i];
                addConfigFieldTranslation(group+".time"+families[i],machine+family+(ru?" — время":" duration"),
                        ru?"Множитель времени топлива Forge до машинного множителя. Ноль отключает новый розжиг этого вида; текущий цикл не меняется.":"Forge fuel-time multiplier before the machine multiplier. Zero disables new ignition for this family; an active burn is unchanged.");
                addConfigFieldTranslation(group+".heat"+families[i],machine+family+(ru?" — нагрев":" heat"),
                        ru?"Множитель базового нагрева с округлением вниз. Ноль отключает новый розжиг; уже оплаченный цикл сохраняет свою скорость.":"Base-heat multiplier, rounding down. Zero disables new ignition; an already-paid active burn keeps its original rate.");
            }
        }
    }

    private void addConfigFieldTranslation(String field, String name, String tooltip) {
        add("config.hbm_m.field." + field, name);
        add("config.hbm_m.field." + field + ".tooltip", tooltip);
        add("text.autoconfig.hbm_m.option." + field, name);
        add("text.autoconfig.hbm_m.option." + field + ".@Tooltip", tooltip);
    }

    private static String humanizeMissilePart(String path) {
        String value = path.replace("mp_", "").replace('_', ' ');
        StringBuilder result = new StringBuilder("Missile ");
        for (String word : value.split(" ")) {
            if (word.isEmpty()) continue;
            if (word.matches("\\d+")) result.append(word).append(' ');
            else result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(' ');
        }
        return result.toString().trim();
    }
}
//?}
