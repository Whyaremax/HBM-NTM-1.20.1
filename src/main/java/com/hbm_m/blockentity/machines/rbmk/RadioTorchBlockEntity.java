package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.block.machines.rbmk.RBMKColumnPartBlock;
import com.hbm_m.block.machines.rbmk.RadioTorchBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.radio.RadioBus;
import com.hbm_m.radio.RbmkRadioTelemetry;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class RadioTorchBlockEntity extends BlockEntity {
    public static final int LANES = 8, SIGNALS = 16;
    private final String[] channels = new String[LANES], names = new String[LANES];
    private final String[] mappings = new String[SIGNALS];
    private final Long[] previous = new Long[LANES];
    private boolean polling, customMap;
    private boolean needsPublish = true;

    public RadioTorchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIO_TORCH_BE.get(), pos, state);
        Arrays.fill(channels, "");
        Arrays.fill(names, "");
        Arrays.fill(mappings, "");
    }

    private RadioTorchBlock.Mode mode() { return ((RadioTorchBlock) getBlockState().getBlock()).mode(); }
    public boolean isReader() { return mode() == RadioTorchBlock.Mode.READER; }
    public boolean isSender() { return mode() == RadioTorchBlock.Mode.SENDER; }
    public String channel(int index) { return channels[index]; }
    public String name(int index) { return names[index]; }
    public String mapping(int index) { return mappings[index]; }
    public boolean polling() { return polling; }
    public boolean customMap() { return customMap; }
    public int strength() { return getBlockState().getValue(RadioTorchBlock.POWER); }

    public static void tick(Level level, BlockPos pos, BlockState state, RadioTorchBlockEntity torch) {
        if (!(level instanceof ServerLevel world)) return;
        switch (torch.mode()) {
            case READER -> torch.publish(world);
            case RECEIVER -> torch.read(world);
            case SENDER -> torch.transmitRedstone(world);
        }
    }

    private void transmitRedstone(ServerLevel world) {
        var back = getBlockState().getValue(RadioTorchBlock.FACING).getOpposite();
        var source = worldPosition.relative(back);
        int input = 0;
        if (world.hasChunkAt(source)) {
            var state = world.getBlockState(source);
            input = state.hasAnalogOutputSignal() ? state.getAnalogOutputSignal(world, source) : world.getSignal(source, back);
        }
        input = Math.max(0, Math.min(15, input));
        boolean changed = strength() != input;
        if (changed) updatePower(input);
        if (polling || changed || needsPublish) {
            String value = customMap ? mappings[input] : Integer.toString(input);
            if (!value.isEmpty()) RadioBus.send(world, channels[0], value);
        }
        needsPublish = false;
    }

    private void publish(ServerLevel world) {
        BlockPos source = worldPosition.relative(getBlockState().getValue(RadioTorchBlock.FACING).getOpposite());
        BlockEntity entity = null;
        if (world.hasChunkAt(source)) {
            BlockState state = world.getBlockState(source);
            if (state.getBlock() instanceof RBMKColumnPartBlock)
                source = source.below(state.getValue(RBMKColumnPartBlock.OFFSET));
            if (world.hasChunkAt(source)) entity = world.getBlockEntity(source);
        }
        if (entity == null) {
            Arrays.fill(previous, null);
            return;
        }
        for (int lane = 0; lane < LANES; lane++) {
            if (channels[lane].isEmpty() || names[lane].isEmpty()) continue;
            Long next = RbmkRadioTelemetry.read(entity, names[lane]);
            if (next != null && (polling || !next.equals(previous[lane])))
                RadioBus.send(world, channels[lane], next.toString());
            previous[lane] = next;
        }
    }

    private void read(ServerLevel world) {
        String signal = RadioBus.receive(world, channels[0]);
        if (signal == null && !polling) return;
        int next = 0;
        if (signal != null && customMap) {
            for (int i = SIGNALS - 1; i > 0; i--) {
                if (!mappings[i].isEmpty() && mappings[i].equals(signal)) { next = i; break; }
            }
        } else if (signal != null) {
            try { next = (int) Math.max(0, Math.min(15, Long.parseLong(signal))); }
            catch (NumberFormatException ignored) { /* Non-numeric signals are idle by default. */ }
        }
        updatePower(next);
    }

    private void updatePower(int strength) {
        if (level != null && !level.isClientSide && strength() != strength)
            level.setBlock(worldPosition, getBlockState().setValue(RadioTorchBlock.POWER, strength), 3);
    }

    public boolean configure(int row, String a, String b, int flags) {
        if (level == null || level.isClientSide) return false;
        if (isReader()) {
            if (row >= 0 && row < LANES) {
                if (!validChannel(a) || b.length() > 24 || b.codePoints().anyMatch(Character::isISOControl)) return false;
                channels[row] = RadioBus.channel(a);
                names[row] = b.strip();
                previous[row] = null;
            } else if (row == LANES && (flags == 0 || flags == 1)) polling = flags == 1;
            else return false;
        } else if (row == 0 && flags >= 0 && flags <= 3 && validChannel(a)) {
            channels[0] = RadioBus.channel(a);
            polling = (flags & 1) != 0;
            customMap = (flags & 2) != 0;
            if (!isSender()) updatePower(0);
        } else if (row > 0 && row <= SIGNALS && a.length() <= RadioBus.CHANNEL_LENGTH
                && a.codePoints().noneMatch(Character::isISOControl)) {
            mappings[row - 1] = a;
        } else return false;
        needsPublish = true;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        return true;
    }

    static boolean validChannel(String s) {
        return s.length() <= RadioBus.CHANNEL_LENGTH && s.codePoints().noneMatch(Character::isISOControl);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("polling", polling);
        tag.putBoolean("customMap", customMap);
        for (int i = 0; i < LANES; i++) {
            tag.putString("channel" + i, channels[i]);
            tag.putString("value" + i, names[i]);
        }
        for (int i = 0; i < SIGNALS; i++) tag.putString("remap" + i, mappings[i]);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        polling = tag.getBoolean("polling");
        customMap = tag.getBoolean("customMap");
        needsPublish = true;
        Arrays.fill(previous, null);
        for (int i = 0; i < LANES; i++) {
            channels[i] = RadioBus.channel(tag.getString("channel" + i));
            names[i] = bounded(tag.getString("value" + i), 24);
        }
        for (int i = 0; i < SIGNALS; i++) mappings[i] = bounded(tag.getString("remap" + i), RadioBus.CHANNEL_LENGTH);
    }

    static String bounded(String text, int length) {
        return text.length() <= length && text.codePoints().noneMatch(Character::isISOControl) ? text : "";
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) load(packet.getTag());
    }
}
