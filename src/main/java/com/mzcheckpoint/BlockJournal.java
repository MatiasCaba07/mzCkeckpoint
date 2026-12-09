package com.mzcheckpoint;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Journal of block changes. Every checkpoint starts a new "segment". The first time a position changes
 * inside a segment we remember what it was before: its BlockState and, if it had one, the full NBT of its
 * block entity (so chest / furnace / sign contents come back too).
 *
 * record() is called from WorldMixin (HEAD of Level.setBlock). touch() is called when a player opens a
 * block entity (chest...), because taking items out changes nothing for setBlock.
 */
public final class BlockJournal {
    public static final int MAX_ENTRIES = Integer.getInteger("mzcheckpoint.journalMax", 4000000);
    /** setBlock flags used when reverting: update clients, no neighbour shape updates. */
    public static final int FLAGS = 18;

    static volatile boolean active = false;
    static volatile boolean reverting = false;
    private static int suspended = 0;
    private static boolean overflowWarned = false;
    private static boolean errorWarned = false;

    private static final ArrayList<Seg> segs = new ArrayList<>();
    private static Seg cur;

    private BlockJournal() {}

    public static final class Entry {
        final BlockState state;
        final CompoundTag tag; // may be null
        Entry(BlockState state, CompoundTag tag) { this.state = state; this.tag = tag; }
    }

    public static final class Seg {
        final IdentityHashMap<ServerLevel, HashMap<Long, Entry>> changes = new IdentityHashMap<>();
        int count;
    }

    public static final class Op {
        final ServerLevel level;
        final long key;
        final Entry entry;
        Op(ServerLevel level, long key, Entry entry) { this.level = level; this.key = key; this.entry = entry; }
    }

    /** Signature kept identical to the old BlockJournal so the existing WorldMixin keeps working. */
    public static void record(Object levelObj, BlockPos pos, BlockState newState) {
        capture(levelObj, pos, newState, false);
    }

    /** A player is about to interact with a block entity: remember its contents. */
    /**
     * Runs {@code r} without the journal recording its block changes (server thread only). For changes that belong to
     * the WORLD, not to a cycle (barrier pillars, Sanctuary structures): a death must never rewind them.
     */
    public static void unrecorded(Runnable r) {
        suspended++;
        try { r.run(); } finally { suspended--; }
    }

    public static void touch(ServerLevel level, BlockPos pos) {
        capture(level, pos, null, true);
    }

    private static void capture(Object levelObj, BlockPos pos, BlockState newState, boolean force) {
        if (!active || reverting || suspended > 0) return;
        if (!(levelObj instanceof ServerLevel level)) return;
        long key = pack(pos.getX(), pos.getY(), pos.getZ());
        try {
            synchronized (BlockJournal.class) {
                Seg seg = cur;
                if (seg == null) return;
                HashMap<Long, Entry> m = seg.changes.get(level);
                if (m != null && m.containsKey(key)) return;
                BlockState old = level.getBlockState(pos);
                if (!force && old == newState) return;
                if (seg.count >= MAX_ENTRIES) {
                    if (!overflowWarned) {
                        overflowWarned = true;
                        System.out.println("[mzcheckpoint] diario de bloques lleno (" + MAX_ENTRIES + "); no se guardan mas cambios");
                    }
                    return;
                }
                CompoundTag tag = null;
                if (old.hasBlockEntity()) {
                    BlockEntity be = level.getBlockEntity(pos);
                    if (be != null) tag = be.saveWithFullMetadata(level.registryAccess()).copy();
                }
                if (force && tag == null) return; // touching a plain block: nothing to remember
                if (m == null) {
                    m = new HashMap<>();
                    seg.changes.put(level, m);
                }
                m.put(key, new Entry(old, tag));
                seg.count++;
            }
        } catch (Throwable t) {
            if (!errorWarned) {
                errorWarned = true;
                System.out.println("[mzcheckpoint] error en el diario de bloques (se sigue): " + t);
                t.printStackTrace();
            }
        }
    }

    public static synchronized Seg startSegment() {
        Seg s = new Seg();
        segs.add(s);
        cur = s;
        active = true;
        return s;
    }

    /**
     * Forgets every segment. The journal is static, so it outlives the world it was recording: without this a
     * new world would inherit segments (and ServerLevel references) of the previous one.
     */
    public static synchronized void reset() {
        segs.clear();
        cur = null;
        active = false;
        reverting = false;
        overflowWarned = false;
    }

    public static synchronized boolean has(Seg s) {
        return s != null && segs.contains(s);
    }

    public static synchronized int totalEntries() {
        int n = 0;
        for (Seg s : segs) n += s.count;
        return n;
    }

    /** Forget every segment older than the oldest one still referenced by a checkpoint. */
    public static synchronized void prune(Collection<Seg> keep) {
        if (segs.isEmpty()) return;
        int first = Integer.MAX_VALUE;
        for (Seg s : keep) {
            int i = segs.indexOf(s);
            if (i >= 0 && i < first) first = i;
        }
        if (first == Integer.MAX_VALUE || first == 0) return;
        segs.subList(0, first).clear();
    }

    /**
     * Everything needed to bring the world back to the start of {@code seg}. Newer segments are dropped and
     * {@code seg} becomes the current one again.
     */
    public static synchronized List<Op> takeRevert(Seg seg) {
        int n = segs.indexOf(seg);
        if (n < 0) return Collections.emptyList();
        IdentityHashMap<ServerLevel, HashMap<Long, Op>> merged = new IdentityHashMap<>();
        // newest -> oldest, so the oldest value of each position wins
        for (int i = segs.size() - 1; i >= n; i--) {
            for (Map.Entry<ServerLevel, HashMap<Long, Entry>> le : segs.get(i).changes.entrySet()) {
                HashMap<Long, Op> dst = merged.computeIfAbsent(le.getKey(), k -> new HashMap<>());
                for (Map.Entry<Long, Entry> pe : le.getValue().entrySet()) {
                    dst.put(pe.getKey(), new Op(le.getKey(), pe.getKey(), pe.getValue()));
                }
            }
        }
        ArrayList<Op> ops = new ArrayList<>();
        for (HashMap<Long, Op> m : merged.values()) ops.addAll(m.values());
        segs.subList(n + 1, segs.size()).clear();
        seg.changes.clear();
        seg.count = 0;
        cur = seg;
        return ops;
    }

    /** Applies ops starting at {@code from} for at most {@code budgetNs}. Returns how many were processed. */
    public static int apply(List<Op> ops, int from, long budgetNs) {
        long deadline = System.nanoTime() + budgetNs;
        int i = from;
        reverting = true;
        try {
            while (i < ops.size()) {
                Op op = ops.get(i);
                BlockPos pos = new BlockPos(unpackX(op.key), unpackY(op.key), unpackZ(op.key));
                try {
                    if (op.level.getBlockState(pos) != op.entry.state) {
                        op.level.setBlock(pos, op.entry.state, FLAGS);
                    }
                    if (op.entry.tag != null) {
                        BlockEntity be = BlockEntity.loadStatic(pos, op.entry.state, op.entry.tag.copy(), op.level.registryAccess());
                        if (be != null) {
                            op.level.setBlockEntity(be);
                            be.setChanged();
                        }
                    }
                } catch (Throwable t) {
                    System.out.println("[mzcheckpoint] no se pudo revertir " + pos + ": " + t);
                }
                i++;
                if ((i & 0x3F) == 0 && System.nanoTime() > deadline) break;
            }
        } finally {
            reverting = false;
        }
        return i - from;
    }

    static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (long) (y & 0xFFF);
    }
    static int unpackX(long l) { return (int) (l >> 38); }
    static int unpackY(long l) { return (int) (l << 52 >> 52); }
    static int unpackZ(long l) { return (int) (l << 26 >> 38); }
}
