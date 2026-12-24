package dsa.os;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.zip.CRC32;

/**
 * A small Unix-like file system with a journal. After a power failure at <b>any</b> moment, every operation has happened
 * completely or not at all, and one that returned has happened.
 *
 * <h2>Layout, in blocks of 512 bytes</h2>
 * <pre>
 * | 0: super | 1: journal header | journal copies | bitmap | inodes | data ... |
 * </pre>
 * <ul>
 *   <li><b>inode</b>: 64 bytes that <i>are</i> the file: type, size, 12 block numbers, and one block with more numbers. The
 *       name is not in it.</li>
 *   <li><b>directory</b>: a file whose content is a list of (inode number, name). A rename changes only this list.</li>
 *   <li><b>bitmap</b>: one bit per block, set when the block is in use.</li>
 * </ul>
 *
 * <h2>Journal (write-ahead log)</h2>
 * Creating one file changes a data block, the bitmap, an inode and a directory, and a disk writes one block at a time. So:
 * <ol>
 *   <li>copy all changed blocks into the journal, <b>flush</b>;</li>
 *   <li>write the header that says "these copies are complete", <b>flush</b>. This single block is the moment it counts;</li>
 *   <li>write the blocks to their real places, <b>flush</b>;</li>
 *   <li>clear the header, <b>flush</b>.</li>
 * </ol>
 * After a crash, a valid header means: do step 3 again. No header means nothing had happened. Each flush is needed: without the
 * first, the header can reach the disk before the copies it vouches for.
 *
 * <p>Simplifications: a file is read and written as a whole, there is one user and no permissions, and not thread-safe.
 */
public final class MiniFileSystem {

    static final int BLOCK = 512;
    private static final int MAGIC = 0x4D696E69;
    private static final int HEADER = 1;
    private static final int MAX_CHANGED = 122;       // block numbers that fit into the header beside three other values
    private static final int BITMAP = HEADER + 1 + MAX_CHANGED;
    private static final int INODES = BITMAP + 1;
    private static final int INODE_SIZE = 64;
    private static final int INODES_PER_BLOCK = BLOCK / INODE_SIZE;
    private static final int INODE_COUNT = 128;
    private static final int DATA = INODES + INODE_COUNT / INODES_PER_BLOCK;
    private static final int DIRECT = 12;
    private static final int MAX_FILE_BLOCKS = 100;   // small enough that every operation fits into the journal
    private static final int FREE = 0;
    private static final int FILE = 1;
    private static final int DIRECTORY = 2;
    private static final int ROOT = 0;

    /** The largest file, in bytes. */
    public static final int MAX_FILE_SIZE = MAX_FILE_BLOCKS * BLOCK;

    /** The operation is not possible. Nothing was changed. */
    public static final class FileSystemException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        FileSystemException(String message) { super(message); }
    }

    private record Inode(int type, int size, int[] blocks) { }

    private final CrashingDisk disk;
    private final Map<Integer, byte[]> changed = new TreeMap<>(); // blocks changed by the running operation

    private MiniFileSystem(CrashingDisk disk) { this.disk = disk; }

    /** Erases the disk and writes an empty root directory. */
    public static MiniFileSystem format(CrashingDisk disk) {
        if (disk.blockSize() != BLOCK || disk.blocks() <= DATA || disk.blocks() > BLOCK * 8) {
            throw new IllegalArgumentException("needs " + (DATA + 1) + " to " + BLOCK * 8 + " blocks of " + BLOCK + " bytes");
        }
        for (int b = 0; b < DATA; b++) {
            disk.write(b, new byte[BLOCK]);
        }
        MiniFileSystem fs = new MiniFileSystem(disk);
        for (int b = 0; b < DATA; b++) {
            fs.setUsed(b, true);
        }
        fs.putInode(ROOT, new Inode(DIRECTORY, 0, new int[0]));
        fs.changed.forEach(disk::write);
        fs.changed.clear();
        disk.flush();
        disk.write(0, ByteBuffer.allocate(BLOCK).putInt(MAGIC).array()); // last, so that a half-formatted disk is not mounted
        disk.flush();
        return fs;
    }

    /** Opens a formatted disk and finishes what a crash interrupted. */
    public static MiniFileSystem mount(CrashingDisk disk) {
        if (disk.blockSize() != BLOCK || ByteBuffer.wrap(disk.read(0)).getInt() != MAGIC) {
            throw new FileSystemException("not a MiniFileSystem disk");
        }
        MiniFileSystem fs = new MiniFileSystem(disk);
        fs.recover();
        return fs;
    }

    // ---- operations ----

    /** Creates the file or replaces its whole content. */
    public void write(String path, byte[] content) {
        transaction(() -> {
            Place place = find(path);
            int inode = place.inode();
            if (inode == -1) {
                inode = newInode();
                link(place, inode);
            } else if (inode(inode).type() != FILE) {
                throw new FileSystemException("is a directory: " + path);
            }
            putContent(inode, FILE, content);
            return null;
        });
    }

    public byte[] read(String path) {
        int inode = existing(path);
        if (inode(inode).type() != FILE) {
            throw new FileSystemException("is a directory: " + path);
        }
        return content(inode);
    }

    public void makeDirectory(String path) {
        transaction(() -> {
            Place place = find(path);
            if (place.inode() != -1) {
                throw new FileSystemException("exists: " + path);
            }
            int inode = newInode();
            link(place, inode);
            putContent(inode, DIRECTORY, new byte[0]);
            return null;
        });
    }

    /** Names in a directory, sorted. */
    public List<String> list(String path) { return List.copyOf(entries(existing(path)).keySet()); }

    public boolean isDirectory(String path) { return inode(existing(path)).type() == DIRECTORY; }

    /** Deletes a file or an empty directory. */
    public void delete(String path) {
        transaction(() -> {
            Place place = find(path);
            remove(existing(path), path);
            unlink(place);
            return null;
        });
    }

    /**
     * Moves a file or directory. A file at the new place is replaced, and there is no moment without one of the two: this is why
     * "write a temporary file, then rename" is the safe way to save.
     */
    public void rename(String from, String to) {
        transaction(() -> {
            int inode = existing(from);
            Place source = find(from);
            if (inode == ROOT || (to + "/").startsWith(from + "/") && !to.equals(from)) {
                throw new FileSystemException("cannot move a directory into itself");
            }
            Place target = find(to);
            if (target.inode() == inode) {
                return null;
            }
            if (target.inode() != -1) {
                if (inode(inode).type() != FILE || inode(target.inode()).type() != FILE) {
                    throw new FileSystemException("only a file can replace a file");
                }
                remove(target.inode(), to); // its name is reused below
            }
            unlink(source);
            link(target, inode);
            return null;
        });
    }

    // ---- journal ----

    private <T> T transaction(Supplier<T> work) {
        try {
            T result = work.get(); // changes only blocks in memory, so an exception leaves the disk as it was
            commit();
            return result;
        } finally {
            changed.clear();
        }
    }

    private void commit() {
        if (changed.isEmpty()) {
            return;
        }
        if (changed.size() > MAX_CHANGED) {
            throw new FileSystemException("too many blocks for one operation");
        }
        ByteBuffer header = ByteBuffer.allocate(BLOCK).putInt(MAGIC).putInt(changed.size());
        CRC32 checksum = new CRC32();
        int copy = HEADER + 1;
        for (Map.Entry<Integer, byte[]> block : changed.entrySet()) {
            disk.write(copy++, block.getValue());
            header.putInt(block.getKey());
            checksum.update(block.getValue());
        }
        header.putInt(BLOCK - 4, (int) checksum.getValue());
        disk.flush();
        disk.write(HEADER, header.array());
        disk.flush();
        changed.forEach(disk::write);
        disk.flush();
        disk.write(HEADER, new byte[BLOCK]);
        disk.flush();
    }

    private void recover() {
        ByteBuffer header = ByteBuffer.wrap(disk.read(HEADER));
        if (header.getInt() != MAGIC) {
            return;
        }
        int count = header.getInt();
        CRC32 checksum = new CRC32();
        for (int i = 0; i < count; i++) {
            checksum.update(disk.read(HEADER + 1 + i));
        }
        if ((int) checksum.getValue() != header.getInt(BLOCK - 4)) {
            throw new FileSystemException("the journal is damaged"); // cannot happen through a power failure alone
        }
        for (int i = 0; i < count; i++) {
            disk.write(header.getInt(), disk.read(HEADER + 1 + i)); // doing it twice does no harm, so a crash here is fine too
        }
        disk.flush();
        disk.write(HEADER, new byte[BLOCK]);
        disk.flush();
    }

    // ---- paths and directories ----

    /** Where a path leads: the directory, the last name, and its inode or -1. The root has no directory and no name. */
    private record Place(int directory, String name, int inode) { }

    private Place find(String path) {
        if (!path.startsWith("/")) {
            throw new FileSystemException("a path starts with /: " + path);
        }
        Place place = new Place(-1, "", ROOT);
        if (path.equals("/")) {
            return place;
        }
        for (String name : path.substring(1).split("/", -1)) {
            int bytes = name.getBytes(StandardCharsets.UTF_8).length;
            if (bytes == 0 || bytes > 60 || name.equals(".") || name.equals("..")) {
                throw new FileSystemException("bad name in " + path);
            }
            if (place.inode() == -1) {
                throw new FileSystemException("no such directory: " + place.name());
            }
            place = new Place(place.inode(), name, entries(place.inode()).getOrDefault(name, -1));
        }
        return place;
    }

    private int existing(String path) {
        int inode = find(path).inode();
        if (inode == -1) {
            throw new FileSystemException("not found: " + path);
        }
        return inode;
    }

    private TreeMap<String, Integer> entries(int directory) {
        if (inode(directory).type() != DIRECTORY) {
            throw new FileSystemException("not a directory");
        }
        TreeMap<String, Integer> entries = new TreeMap<>();
        ByteBuffer data = ByteBuffer.wrap(content(directory));
        while (data.hasRemaining()) {
            int inode = data.getInt();
            byte[] name = new byte[data.get()];
            data.get(name);
            entries.put(new String(name, StandardCharsets.UTF_8), inode);
        }
        return entries;
    }

    private void link(Place place, int inode) {
        TreeMap<String, Integer> entries = entries(place.directory());
        entries.put(place.name(), inode);
        putEntries(place.directory(), entries);
    }

    private void unlink(Place place) {
        TreeMap<String, Integer> entries = entries(place.directory());
        entries.remove(place.name());
        putEntries(place.directory(), entries);
    }

    private void putEntries(int directory, TreeMap<String, Integer> entries) {
        ByteBuffer data = ByteBuffer.allocate(entries.size() * (4 + 1 + 60));
        entries.forEach((name, inode) -> {
            byte[] bytes = name.getBytes(StandardCharsets.UTF_8);
            data.putInt(inode).put((byte) bytes.length).put(bytes);
        });
        putContent(directory, DIRECTORY, Arrays.copyOf(data.array(), data.position()));
    }

    private void remove(int inode, String path) {
        if (inode == ROOT || inode(inode).type() == DIRECTORY && inode(inode).size() > 0) {
            throw new FileSystemException("the directory is not empty, or is the root: " + path);
        }
        putContent(inode, FREE, new byte[0]);
    }

    // ---- inodes and blocks ----

    private byte[] content(int number) {
        Inode inode = inode(number);
        byte[] content = new byte[inode.size()];
        for (int i = 0; i * BLOCK < content.length; i++) {
            System.arraycopy(block(inode.blocks()[i]), 0, content, i * BLOCK, Math.min(BLOCK, content.length - i * BLOCK));
        }
        return content;
    }

    /** Gives back the old blocks, takes new ones and fills them. The extra block for numbers is the last in the list. */
    private void putContent(int number, int type, byte[] content) {
        if (content.length > MAX_FILE_SIZE) {
            throw new FileSystemException("larger than " + MAX_FILE_SIZE + " bytes");
        }
        for (int b : inode(number).blocks()) {
            setUsed(b, false);
            changed.remove(b); // the same operation may already have filled it
        }
        int count = (content.length + BLOCK - 1) / BLOCK;
        int[] blocks = new int[count > DIRECT ? count + 1 : count];
        for (int i = 0; i < blocks.length; i++) {
            blocks[i] = newBlock();
        }
        for (int i = 0; i < count; i++) {
            changed.put(blocks[i], Arrays.copyOf(Arrays.copyOfRange(content, i * BLOCK, Math.min(content.length, (i + 1) * BLOCK)), BLOCK));
        }
        if (count > DIRECT) {
            ByteBuffer more = ByteBuffer.allocate(BLOCK);
            for (int i = DIRECT; i < count; i++) {
                more.putInt(blocks[i]);
            }
            changed.put(blocks[count], more.array());
        }
        putInode(number, new Inode(type, content.length, blocks));
    }

    private Inode inode(int number) {
        ByteBuffer data = ByteBuffer.wrap(block(INODES + number / INODES_PER_BLOCK));
        data.position(number % INODES_PER_BLOCK * INODE_SIZE);
        int type = data.getInt();
        int size = data.getInt();
        int count = (size + BLOCK - 1) / BLOCK;
        int[] blocks = new int[count > DIRECT ? count + 1 : count];
        for (int i = 0; i < Math.min(count, DIRECT); i++) {
            blocks[i] = data.getInt();
        }
        if (count > DIRECT) {
            blocks[count] = data.getInt();
            ByteBuffer more = ByteBuffer.wrap(block(blocks[count]));
            for (int i = DIRECT; i < count; i++) {
                blocks[i] = more.getInt();
            }
        }
        return new Inode(type, size, blocks);
    }

    private void putInode(int number, Inode inode) {
        byte[] table = block(INODES + number / INODES_PER_BLOCK);
        int at = number % INODES_PER_BLOCK * INODE_SIZE;
        Arrays.fill(table, at, at + INODE_SIZE, (byte) 0);
        ByteBuffer data = ByteBuffer.wrap(table).position(at).putInt(inode.type()).putInt(inode.size());
        for (int i = 0; i < Math.min(inode.blocks().length, DIRECT); i++) {
            data.putInt(inode.blocks()[i]);
        }
        if (inode.blocks().length > DIRECT) {
            data.putInt(inode.blocks()[inode.blocks().length - 1]);
        }
        changed.put(INODES + number / INODES_PER_BLOCK, table);
    }

    private int newInode() {
        for (int i = 0; i < INODE_COUNT; i++) {
            if (inode(i).type() == FREE) {
                return i;
            }
        }
        throw new FileSystemException("no inode left: too many files, even if there is space");
    }

    private int newBlock() {
        byte[] bitmap = block(BITMAP);
        for (int b = DATA; b < disk.blocks(); b++) {
            if ((bitmap[b / 8] >> b % 8 & 1) == 0) {
                setUsed(b, true);
                return b;
            }
        }
        throw new FileSystemException("the disk is full");
    }

    private void setUsed(int block, boolean used) {
        byte[] bitmap = block(BITMAP);
        bitmap[block / 8] = (byte) (used ? bitmap[block / 8] | 1 << block % 8 : bitmap[block / 8] & ~(1 << block % 8));
        changed.put(BITMAP, bitmap);
    }

    /** A copy of the block as the running operation sees it. */
    private byte[] block(int number) {
        byte[] block = changed.get(number);
        return block != null ? block.clone() : disk.read(number);
    }

    /** What {@code fsck} looks for: everything reachable is used exactly once, and nothing else is marked as used. */
    void checkInvariants() {
        boolean[] blockSeen = new boolean[disk.blocks()];
        Arrays.fill(blockSeen, 0, DATA, true);
        boolean[] inodeSeen = new boolean[INODE_COUNT];
        List<Integer> open = new ArrayList<>(List.of(ROOT));
        while (!open.isEmpty()) {
            int number = open.remove(open.size() - 1);
            require(!inodeSeen[number], "inode " + number + " has two names");
            inodeSeen[number] = true;
            for (int b : inode(number).blocks()) {
                require(!blockSeen[b], "block " + b + " belongs to two files");
                blockSeen[b] = true;
            }
            if (inode(number).type() == DIRECTORY) {
                open.addAll(entries(number).values());
            }
        }
        byte[] bitmap = block(BITMAP);
        for (int b = 0; b < blockSeen.length; b++) {
            require(blockSeen[b] == ((bitmap[b / 8] >> b % 8 & 1) == 1), "the bitmap is wrong about block " + b);
        }
        for (int i = 0; i < INODE_COUNT; i++) {
            require(inodeSeen[i] == (inode(i).type() != FREE), "inode " + i + " is lost or missing");
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
