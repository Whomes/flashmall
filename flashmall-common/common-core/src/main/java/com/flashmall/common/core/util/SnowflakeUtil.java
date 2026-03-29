package com.flashmall.common.core.util;

import cn.hutool.core.util.IdUtil;

public class SnowflakeUtil {

    private static final SnowflakeFlushedFlippedBitWorker WORKER = new SnowflakeFlushedFlippedBitWorker(1, 1);

    public static long nextId() {
        return WORKER.nextId();
    }

    public static String nextIdStr() {
        return String.valueOf(nextId());
    }

    /**
     * 简化雪花算法：workerId 固定，高并发下 ID 更连续
     * 64 bit = 1(符号) + 41(时间戳) + 10(机器) + 12(序列号)
     */
    private static class SnowflakeFlushedFlippedBitWorker {
        private final long workerId;
        private final long dataCenterId;
        private long sequence = 0L;
        private long lastTimestamp = -1L;

        private static final long WORKER_ID_BITS = 10L;
        private static final long DATA_CENTER_ID_BITS = 10L;
        private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);
        private static final long MAX_DATA_CENTER_ID = ~(-1L << DATA_CENTER_ID_BITS);
        private static final long SEQUENCE_BITS = 12L;
        private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;
        private static final long DATA_CENTER_ID_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;
        private static final long TIMESTAMP_LEFT_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS + DATA_CENTER_ID_BITS;
        private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);

        SnowflakeFlushedFlippedBitWorker(long workerId, long dataCenterId) {
            if (workerId > MAX_WORKER_ID || workerId < 0) {
                throw new IllegalArgumentException("workerId 超出范围: " + workerId);
            }
            if (dataCenterId > MAX_DATA_CENTER_ID || dataCenterId < 0) {
                throw new IllegalArgumentException("dataCenterId 超出范围: " + dataCenterId);
            }
            this.workerId = workerId;
            this.dataCenterId = dataCenterId;
        }

        public synchronized long nextId() {
            long timestamp = timeGen();
            if (timestamp < lastTimestamp) {
                timestamp = waitNextMillis(timestamp);
            }
            if (lastTimestamp == timestamp) {
                sequence = (sequence + 1) & SEQUENCE_MASK;
                if (sequence == 0) {
                    timestamp = waitNextMillis(timestamp);
                }
            } else {
                sequence = 0L;
            }
            lastTimestamp = timestamp;
            return ((timestamp - 1700000000000L) << TIMESTAMP_LEFT_SHIFT)
                    | (dataCenterId << DATA_CENTER_ID_SHIFT)
                    | (workerId << WORKER_ID_SHIFT)
                    | sequence;
        }

        private long waitNextMillis(long timestamp) {
            while (timestamp <= lastTimestamp) {
                timestamp = timeGen();
            }
            return timestamp;
        }

        private long timeGen() {
            return System.currentTimeMillis();
        }
    }
}
