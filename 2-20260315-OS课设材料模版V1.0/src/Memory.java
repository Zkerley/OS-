import java.util.ArrayList;
import java.util.List;

/**
 * 内存管理类
 * 用户内存区5000B，物理块100B，共50块
 * 位示图管理(5行×10列)，最佳适应算法实现可变分区分配与回收
 */
public class Memory {

    public static final int TOTAL_MEMORY = 5000;   // 总内存 5000B
    public static final int BLOCK_SIZE = 100;       // 每个物理块 100B
    public static final int TOTAL_BLOCKS = 50;      // 总物理块数 50
    public static final int ROWS = 5;               // 位示图行数
    public static final int COLS = 10;              // 位示图列数

    private int totalMemory;     // 总内存
    private int usedMemory;      // 已使用内存

    // 位示图：0=空闲, >0=作业ID(已分配)
    private int[][] bitmap;

    // 分区表：记录每个已分配分区的信息
    private List<Partition> partitions;

    /**
     * 内存分区
     */
    public static class Partition {
        public int startBlock;  // 起始块号
        public int blockCount;  // 块数
        public int jobId;       // 作业ID (0=空闲)

        public Partition(int startBlock, int blockCount, int jobId) {
            this.startBlock = startBlock;
            this.blockCount = blockCount;
            this.jobId = jobId;
        }

        public int getStartAddress() { return startBlock * BLOCK_SIZE; }
        public int getSize() { return blockCount * BLOCK_SIZE; }
    }

    public Memory(int totalMemory) {
        this.totalMemory = TOTAL_MEMORY;
        this.usedMemory = 0;
        this.bitmap = new int[ROWS][COLS];
        this.partitions = new ArrayList<>();
        // 初始：整个内存为一个空闲分区
        partitions.add(new Partition(0, TOTAL_BLOCKS, 0));
    }

    /**
     * 判断是否可以分配指定大小的内存
     */
    public boolean canAllocate(int size) {
        int blocksNeeded = (int) Math.ceil((double) size / BLOCK_SIZE);
        if (blocksNeeded == 0) blocksNeeded = 1;
        // 查找最佳适应的空闲分区
        for (Partition p : partitions) {
            if (p.jobId == 0 && p.blockCount >= blocksNeeded) {
                return true;
            }
        }
        return false;
    }

    /**
     * 最佳适应算法分配内存
     * @param size  需要的内存大小(字节)
     * @param jobId 作业ID
     * @return 分配的起始物理地址，失败返回-1
     */
    public int allocate(int size, int jobId) {
        int blocksNeeded = (int) Math.ceil((double) size / BLOCK_SIZE);
        if (blocksNeeded == 0) blocksNeeded = 1;

        // 最佳适应：找最小的能容纳的空闲分区
        int bestIdx = -1;
        int bestSize = Integer.MAX_VALUE;
        for (int i = 0; i < partitions.size(); i++) {
            Partition p = partitions.get(i);
            if (p.jobId == 0 && p.blockCount >= blocksNeeded && p.blockCount < bestSize) {
                bestIdx = i;
                bestSize = p.blockCount;
            }
        }

        if (bestIdx == -1) return -1; // 无合适分区

        Partition target = partitions.get(bestIdx);
        int startBlock = target.startBlock;

        if (target.blockCount == blocksNeeded) {
            // 刚好匹配
            target.jobId = jobId;
        } else {
            // 分割分区：前部分分配，后部分保留为空闲
            Partition allocated = new Partition(startBlock, blocksNeeded, jobId);
            target.startBlock += blocksNeeded;
            target.blockCount -= blocksNeeded;
            partitions.add(bestIdx, allocated);
        }

        // 更新位示图
        for (int i = startBlock; i < startBlock + blocksNeeded; i++) {
            int row = i / COLS;
            int col = i % COLS;
            bitmap[row][col] = jobId;
        }

        usedMemory += blocksNeeded * BLOCK_SIZE;
        return startBlock * BLOCK_SIZE; // 返回起始物理地址
    }

    /**
     * 简单分配（兼容旧接口）
     */
    public boolean allocate(int size) {
        return allocate(size, -1) >= 0;
    }

    /**
     * 回收指定作业的内存，并合并相邻空闲分区
     * @param jobId 作业ID
     */
    public void free(int jobId) {
        for (int i = 0; i < partitions.size(); i++) {
            Partition p = partitions.get(i);
            if (p.jobId == jobId) {
                // 清除位示图
                for (int b = p.startBlock; b < p.startBlock + p.blockCount; b++) {
                    int row = b / COLS;
                    int col = b % COLS;
                    bitmap[row][col] = 0;
                }
                usedMemory -= p.blockCount * BLOCK_SIZE;
                p.jobId = 0; // 标记为空闲
            }
        }
        // 合并相邻空闲分区
        mergePartitions();
    }

    /**
     * 释放指定大小（兼容旧接口）
     */
    public void free(int size, boolean legacy) {
        usedMemory -= size;
        if (usedMemory < 0) usedMemory = 0;
    }

    /**
     * 合并相邻空闲分区
     */
    private void mergePartitions() {
        for (int i = 0; i < partitions.size() - 1; ) {
            Partition curr = partitions.get(i);
            Partition next = partitions.get(i + 1);
            if (curr.jobId == 0 && next.jobId == 0) {
                curr.blockCount += next.blockCount;
                partitions.remove(i + 1);
            } else {
                i++;
            }
        }
    }

    /**
     * 获取位示图状态
     */
    public int[][] getBitmap() {
        return bitmap;
    }

    /**
     * 获取分区表
     */
    public List<Partition> getPartitions() {
        return partitions;
    }

    public int getFreeMemory() {
        return totalMemory - usedMemory;
    }

    public int getUsedMemory() {
        return usedMemory;
    }

    public int getTotalMemory() {
        return totalMemory;
    }

    /**
     * MMU地址变换：逻辑地址 → 物理地址
     * @param logicalAddr 逻辑地址
     * @param baseAddr    基地址
     * @return 物理地址
     */
    public static int translateAddress(int logicalAddr, int baseAddr) {
        return baseAddr + logicalAddr;
    }
}
