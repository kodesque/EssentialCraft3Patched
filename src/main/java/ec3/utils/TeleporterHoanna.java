package ec3.utils;

import ec3.common.blocks.BlockHoannaPortal;
import ec3.common.init.ECBlocks;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Direction;
import net.minecraft.util.LongHashMap;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class TeleporterHoanna extends Teleporter {

    public final WorldServer worldServerInstance;
    private final Random random;
    private final LongHashMap destinationCoordinateCache = new LongHashMap();

    private final List destinationCoordinateKeys = new ArrayList();

    public TeleporterHoanna(@Nonnull WorldServer to)
    {
        super(to);
        this.worldServerInstance = to;
        this.random = new Random(to.getSeed());
    }

    public void placeInPortal(Entity entity, double x, double y, double z, float rotationYaw) {

            if (!this.placeInExistingPortal(entity, x, y, z, rotationYaw))
            {
                this.makePortal(entity);
                this.placeInExistingPortal(entity, x, y, z, rotationYaw);
            }

            int i = MathHelper.floor_double(entity.posX);
            int j = MathHelper.floor_double(entity.posY) - 1;
            int k = MathHelper.floor_double(entity.posZ);

            entity.setLocationAndAngles(i, j, k, entity.rotationYaw, 0.0F);
            entity.motionX = entity.motionY = entity.motionZ = 0.0D;
    }

    public boolean makePortal(Entity entity) {
        int centerX = MathHelper.floor_double(entity.posX);
        int centerY = MathHelper.floor_double(entity.posY);
        int centerZ = MathHelper.floor_double(entity.posZ);

        int portalX = 0;
        int portalY = 0;
        int portalZ = 0;

        boolean found = false;

        search:
        for (int x = centerX - 2; x <= centerX + 2; x++) {
            for (int y = centerY - 2; y <= centerY + 2; y++) {
                for (int z = centerZ - 2; z <= centerZ + 2; z++) {

                    if (y < 1 || y + 4 >= this.worldServerInstance.getActualHeight()) {
                        continue;
                    }

                    boolean valid = true;

                    for (int width = 0; width < 4 && valid; width++) {
                        if (!this.worldServerInstance.getBlock(x + width, y, z).getMaterial().isSolid()) {
                            valid = false;
                        }

                        for (int height = 1; height < 5 && valid; height++) {
                            if (!this.worldServerInstance.isAirBlock(x + width, y + height, z)) {
                                valid = false;
                            }
                        }
                    }

                    if (valid) {
                        portalX = x;
                        portalY = y;
                        portalZ = z;
                        found = true;
                        break search;
                    }
                }
            }
        }

        if (!found) {
            double bestDistance = Double.MAX_VALUE;

            for (int x = centerX - 16; x <= centerX + 16; x++) {
                for (int z = centerZ - 16; z <= centerZ + 16; z++) {
                    for (int y = 1; y < this.worldServerInstance.getActualHeight() - 4; y++) {

                        boolean valid = true;

                        for (int width = 0; width < 4 && valid; width++) {
                            if (!this.worldServerInstance.getBlock(x + width, y, z).getMaterial().isSolid()) {
                                valid = false;
                            }

                            for (int height = 1; height < 5 && valid; height++) {
                                if (!this.worldServerInstance.isAirBlock(x + width, y + height, z)) {
                                    valid = false;
                                }
                            }
                        }

                        if (!valid) {
                            continue;
                        }

                        double dx = x - centerX;
                        double dy = y - centerY;
                        double dz = z - centerZ;
                        double distance = dx * dx + dy * dy + dz * dz;

                        if (distance < bestDistance) {
                            bestDistance = distance;
                            portalX = x;
                            portalY = y;
                            portalZ = z;
                            found = true;
                        }
                    }
                }
            }
        }

        if (!found) {
            return false;
        }

        for (int width = 0; width < 4; width++) {
            for (int height = 0; height < 5; height++) {
                boolean frame = width == 0 || width == 3 || height == 0 || height == 4;

                this.worldServerInstance.setBlock(
                    portalX + width,
                    portalY + height,
                    portalZ,
                    frame ? Blocks.obsidian : ECBlocks.portal,
                    0,
                    2
                );
            }
        }

        return true;
    }

    public boolean placeInExistingPortal(Entity entity, double x, double y, double z, float rotationYaw)
    {
        short short1 = 128;
        double d3 = -1.0D;
        int i = 0;
        int j = 0;
        int k = 0;
        int l = MathHelper.floor_double(entity.posX);
        int i1 = MathHelper.floor_double(entity.posZ);
        long j1 = ChunkCoordIntPair.chunkXZ2Int(l, i1);
        boolean flag = true;
        double d7;
        int l3;

        if (this.destinationCoordinateCache.containsItem(j1))
        {
            TeleporterHoanna.PortalPosition portalposition = (TeleporterHoanna.PortalPosition)this.destinationCoordinateCache.getValueByKey(j1);
            d3 = 0.0D;
            i = portalposition.posX;
            j = portalposition.posY;
            k = portalposition.posZ;
            portalposition.lastUpdateTime = this.worldServerInstance.getTotalWorldTime();
            flag = false;
        }
        else
        {
            for (l3 = l - short1; l3 <= l + short1; ++l3)
            {
                double d4 = (double)l3 + 0.5D - entity.posX;

                for (int l1 = i1 - short1; l1 <= i1 + short1; ++l1)
                {
                    double d5 = (double)l1 + 0.5D - entity.posZ;

                    for (int i2 = this.worldServerInstance.getActualHeight() - 1; i2 >= 0; --i2)
                    {
                        if (this.worldServerInstance.getBlock(l3, i2, l1) == ECBlocks.portal)
                        {
                            while (this.worldServerInstance.getBlock(l3, i2 - 1, l1) == ECBlocks.portal)
                            {
                                --i2;
                            }

                            d7 = (double)i2 + 0.5D - entity.posY;
                            double d8 = d4 * d4 + d7 * d7 + d5 * d5;

                            if (d3 < 0.0D || d8 < d3)
                            {
                                d3 = d8;
                                i = l3;
                                j = i2;
                                k = l1;
                            }
                        }
                    }
                }
            }
        }

        if (d3 >= 0.0D)
        {
            if (flag)
            {
                this.destinationCoordinateCache.add(j1, new TeleporterHoanna.PortalPosition(i, j, k, this.worldServerInstance.getTotalWorldTime()));
                this.destinationCoordinateKeys.add(Long.valueOf(j1));
            }

            double d11 = (double)i + 0.5D;
            double d6 = (double)j + 0.5D;
            d7 = (double)k + 0.5D;
            int i4 = -1;

            if (this.worldServerInstance.getBlock(i - 1, j, k) == ECBlocks.portal)
            {
                i4 = 2;
            }

            if (this.worldServerInstance.getBlock(i + 1, j, k) == ECBlocks.portal)
            {
                i4 = 0;
            }

            if (this.worldServerInstance.getBlock(i, j, k - 1) == ECBlocks.portal)
            {
                i4 = 3;
            }

            if (this.worldServerInstance.getBlock(i, j, k + 1) == ECBlocks.portal)
            {
                i4 = 1;
            }

            int j2 = entity.getTeleportDirection();

            if (i4 > -1)
            {
                int k2 = Direction.rotateLeft[i4];
                int l2 = Direction.offsetX[i4];
                int i3 = Direction.offsetZ[i4];
                int j3 = Direction.offsetX[k2];
                int k3 = Direction.offsetZ[k2];
                boolean flag1 = !this.worldServerInstance.isAirBlock(i + l2 + j3, j, k + i3 + k3) || !this.worldServerInstance.isAirBlock(i + l2 + j3, j + 1, k + i3 + k3);
                boolean flag2 = !this.worldServerInstance.isAirBlock(i + l2, j, k + i3) || !this.worldServerInstance.isAirBlock(i + l2, j + 1, k + i3);

                if (flag1 && flag2)
                {
                    i4 = Direction.rotateOpposite[i4];
                    k2 = Direction.rotateOpposite[k2];
                    l2 = Direction.offsetX[i4];
                    i3 = Direction.offsetZ[i4];
                    j3 = Direction.offsetX[k2];
                    k3 = Direction.offsetZ[k2];
                    l3 = i - j3;
                    d11 -= j3;
                    int k1 = k - k3;
                    d7 -= k3;
                    flag1 = !this.worldServerInstance.isAirBlock(l3 + l2 + j3, j, k1 + i3 + k3) || !this.worldServerInstance.isAirBlock(l3 + l2 + j3, j + 1, k1 + i3 + k3);
                    flag2 = !this.worldServerInstance.isAirBlock(l3 + l2, j, k1 + i3) || !this.worldServerInstance.isAirBlock(l3 + l2, j + 1, k1 + i3);
                }

                float f1 = 0.5F;
                float f2 = 0.5F;

                if (!flag1 && flag2)
                {
                    f1 = 1.0F;
                }
                else if (flag1 && !flag2)
                {
                    f1 = 0.0F;
                }
                else if (flag1 && flag2)
                {
                    f2 = 0.0F;
                }

                d11 += ((float)j3 * f1 + f2 * (float)l2);
                d7 += ((float)k3 * f1 + f2 * (float)i3);
                float f3 = 0.0F;
                float f4 = 0.0F;
                float f5 = 0.0F;
                float f6 = 0.0F;

                if (i4 == j2)
                {
                    f3 = 1.0F;
                    f4 = 1.0F;
                }
                else if (i4 == Direction.rotateOpposite[j2])
                {
                    f3 = -1.0F;
                    f4 = -1.0F;
                }
                else if (i4 == Direction.rotateRight[j2])
                {
                    f5 = 1.0F;
                    f6 = -1.0F;
                }
                else
                {
                    f5 = -1.0F;
                    f6 = 1.0F;
                }

                double d9 = entity.motionX;
                double d10 = entity.motionZ;
                entity.motionX = d9 * (double)f3 + d10 * (double)f6;
                entity.motionZ = d9 * (double)f5 + d10 * (double)f4;
                entity.rotationYaw = rotationYaw - (float)(j2 * 90) + (float)(i4 * 90);
            }
            else
            {
                entity.motionX = entity.motionY = entity.motionZ = 0.0D;
            }

            entity.setLocationAndAngles(d11, d6, d7, entity.rotationYaw, entity.rotationPitch);
            return true;
        }
        else
        {
            return false;
        }
    }

    public void removeStalePortalLocations(long lastUpdateTime)
    {
        if (lastUpdateTime % 100L == 0L)
        {
            Iterator iterator = this.destinationCoordinateKeys.iterator();
            long j = lastUpdateTime - 600L;

            while (iterator.hasNext())
            {
                Long olong = (Long)iterator.next();
                TeleporterHoanna.PortalPosition portalposition = (TeleporterHoanna.PortalPosition)this.destinationCoordinateCache.getValueByKey(olong.longValue());

                if (portalposition == null || portalposition.lastUpdateTime < j)
                {
                    iterator.remove();
                    this.destinationCoordinateCache.remove(olong.longValue());
                }
            }
        }
    }

    public class PortalPosition extends ChunkCoordinates
    {
        public long lastUpdateTime;

        public PortalPosition(int x, int y, int z, long lastUpdateTime)
        {
            super(x, y, z);
            this.lastUpdateTime = lastUpdateTime;
        }
    }
}
