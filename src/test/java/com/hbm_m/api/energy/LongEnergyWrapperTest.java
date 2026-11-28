package com.hbm_m.api.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class LongEnergyWrapperTest {

    @AfterEach
    void restoreCompatibilityDefaults() {
        ModClothConfig.get().enableExternalEnergy = true;
        ModClothConfig.get().externalEnergyTransferLimit = Integer.MAX_VALUE;
    }

    @Test
    void allConnectedFacesExposeTheSameStandardForgeEnergyView() {
        TestStorage storage = new TestStorage(10_000, 5_000, 2_000, 3_000);

        for (Direction direction : Direction.values()) {
            LongEnergyWrapper wrapper = new LongEnergyWrapper(storage, direction);
            assertEquals(5_000, wrapper.getEnergyStored());
            assertEquals(10_000, wrapper.getMaxEnergyStored());
            assertTrue(wrapper.canReceive());
            assertTrue(wrapper.canExtract());
        }
    }

    @Test
    void simulationAndTransferLimitsAreHonoredWithoutMutation() {
        TestStorage storage = new TestStorage(10_000, 5_000, 2_000, 3_000);
        LongEnergyWrapper wrapper = new LongEnergyWrapper(storage, Direction.NORTH);

        assertEquals(2_000, wrapper.receiveEnergy(4_000, true));
        assertEquals(5_000, storage.energy);
        assertEquals(3_000, wrapper.extractEnergy(4_000, true));
        assertEquals(5_000, storage.energy);

        ModClothConfig.get().externalEnergyTransferLimit = 750;
        assertEquals(750, wrapper.receiveEnergy(4_000, false));
        assertEquals(5_750, storage.energy);
        assertEquals(750, wrapper.extractEnergy(4_000, false));
        assertEquals(5_000, storage.energy);
    }

    @Test
    void intWindowSaturatesWithoutPackingLongBitsIntoFaces() {
        TestStorage storage = new TestStorage(Long.MAX_VALUE, (long) Integer.MAX_VALUE + 99_000L,
                Long.MAX_VALUE, Long.MAX_VALUE);

        LongEnergyWrapper north = new LongEnergyWrapper(storage, Direction.NORTH);
        LongEnergyWrapper south = new LongEnergyWrapper(storage, Direction.SOUTH);

        assertEquals(Integer.MAX_VALUE, north.getEnergyStored());
        assertEquals(Integer.MAX_VALUE, south.getEnergyStored());
        assertEquals(Integer.MAX_VALUE, north.getMaxEnergyStored());
        assertFalse(north.canReceive(), "The visible FE window is already full");
        assertEquals(0, north.receiveEnergy(Integer.MAX_VALUE, false));
        assertEquals(Integer.MAX_VALUE, north.extractEnergy(Integer.MAX_VALUE, true));
        assertEquals(storage.energy, (long) Integer.MAX_VALUE + 99_000L);
    }

    @Test
    void disabledOrDisconnectedSidesExposeNoTransfer() {
        TestStorage storage = new TestStorage(10_000, 5_000, 2_000, 3_000);
        storage.connected = false;
        LongEnergyWrapper wrapper = new LongEnergyWrapper(storage, Direction.UP);

        assertFalse(wrapper.canReceive());
        assertFalse(wrapper.canExtract());
        assertEquals(0, wrapper.receiveEnergy(1_000, false));
        assertEquals(0, wrapper.extractEnergy(1_000, false));

        storage.connected = true;
        ModClothConfig.get().enableExternalEnergy = false;
        assertFalse(wrapper.canReceive());
        assertFalse(wrapper.canExtract());
    }

    private static final class TestStorage implements IEnergyReceiver, IEnergyProvider {
        private final long capacity;
        private final long receiveSpeed;
        private final long provideSpeed;
        private long energy;
        private boolean connected = true;

        private TestStorage(long capacity, long energy, long receiveSpeed, long provideSpeed) {
            this.capacity = capacity;
            this.energy = energy;
            this.receiveSpeed = receiveSpeed;
            this.provideSpeed = provideSpeed;
        }

        @Override
        public long getEnergyStored() {
            return energy;
        }

        @Override
        public long getMaxEnergyStored() {
            return capacity;
        }

        @Override
        public void setEnergyStored(long energy) {
            this.energy = Math.max(0, Math.min(capacity, energy));
        }

        @Override
        public long getReceiveSpeed() {
            return receiveSpeed;
        }

        @Override
        public Priority getPriority() {
            return Priority.NORMAL;
        }

        @Override
        public long receiveEnergy(long maxReceive, boolean simulate) {
            long accepted = Math.max(0, Math.min(maxReceive, Math.min(receiveSpeed, capacity - energy)));
            if (!simulate) energy += accepted;
            return accepted;
        }

        @Override
        public boolean canReceive() {
            return energy < capacity;
        }

        @Override
        public long getProvideSpeed() {
            return provideSpeed;
        }

        @Override
        public long extractEnergy(long maxExtract, boolean simulate) {
            long extracted = Math.max(0, Math.min(maxExtract, Math.min(provideSpeed, energy)));
            if (!simulate) energy -= extracted;
            return extracted;
        }

        @Override
        public boolean canExtract() {
            return energy > 0;
        }

        @Override
        public boolean canConnectEnergy(Direction side) {
            return connected;
        }
    }
}
