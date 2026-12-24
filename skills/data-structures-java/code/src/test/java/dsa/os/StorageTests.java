package dsa.os;

import dsa.os.DiskScheduler.Policy;
import dsa.os.MiniFileSystem.FileSystemException;
import dsa.tests.Check;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/** Disk scheduling, and a file system that loses its power at every possible moment. */
public final class StorageTests {

    private StorageTests() { }

    public static void run() {
        diskExamples();
        diskRandom();
        files();
        largestOperation();
        filesRandom();
        powerFailures();
        saveByRename();
    }

    private static void diskExamples() {
        List<Integer> queue = List.of(98, 183, 37, 122, 14, 124, 65, 67); // Silberschatz, Galvin and Gagne: head at 53
        Map<Policy, Long> expected = Map.of(Policy.FCFS, 640L, Policy.SSTF, 236L, Policy.SCAN, 331L, Policy.LOOK, 299L,
                Policy.C_SCAN, 382L, Policy.C_LOOK, 322L);
        expected.forEach((policy, distance) ->
                Check.assertEquals(distance, DiskScheduler.plan(queue, 53, 200, policy).distance(), policy + " distance"));
        Check.assertEquals(List.of(65, 67, 37, 14, 98, 122, 124, 183),
                DiskScheduler.plan(queue, 53, 200, Policy.SSTF).order(), "nearest first");
        Check.assertEquals(List.of(65, 67, 98, 122, 124, 183, 14, 37),
                DiskScheduler.plan(queue, 53, 200, Policy.C_LOOK).order(), "up, then from the beginning");
        Check.assertThrows(IndexOutOfBoundsException.class,
                () -> DiskScheduler.plan(List.of(200), 0, 200, Policy.FCFS), "a track that does not exist");
    }

    private static void diskRandom() {
        Random random = new Random(51);
        for (int round = 0; round < 1500; round++) {
            int tracks = 1 + random.nextInt(30);
            List<Integer> requests = random.ints(random.nextInt(9), 0, tracks).boxed().toList();
            int head = random.nextInt(tracks);
            for (Policy policy : Policy.values()) {
                DiskScheduler.Plan plan = DiskScheduler.plan(requests, head, tracks, policy);
                Check.assertEquals(requests.stream().sorted().toList(), plan.order().stream().sorted().toList(), "all served once");
                List<Integer> walked = walk(requests, head, tracks, policy);
                Check.assertEquals(walked.subList(1, walked.size()), plan.order(), policy + " order");
                Check.assertEquals((long) walked.get(0), plan.distance(), policy + " distance");
            }
        }
    }

    /** Moves the arm one track at a time. The first number is the distance, the rest are the requests as they are met. */
    private static List<Integer> walk(List<Integer> requests, int head, int tracks, Policy policy) {
        List<Integer> waiting = new ArrayList<>(requests);
        List<Integer> result = new ArrayList<>(List.of(0));
        int at = head;
        int distance = 0;
        if (policy == Policy.FCFS || policy == Policy.SSTF) {
            while (!waiting.isEmpty()) {
                int next = 0;
                for (int i = 1; i < waiting.size() && policy == Policy.SSTF; i++) {
                    int gain = Math.abs(waiting.get(next) - at) - Math.abs(waiting.get(i) - at);
                    if (gain > 0 || gain == 0 && waiting.get(i) < waiting.get(next)) {
                        next = i;
                    }
                }
                distance += Math.abs(waiting.get(next) - at);
                at = waiting.remove(next);
                result.add(at);
            }
        } else {
            boolean toTheEdge = policy == Policy.SCAN || policy == Policy.C_SCAN;
            boolean circular = policy == Policy.C_SCAN || policy == Policy.C_LOOK;
            int step = 1;
            while (true) {
                while (waiting.remove((Integer) at)) {
                    result.add(at);
                }
                if (waiting.isEmpty()) {
                    break;
                }
                int here = at;
                boolean ahead = step < 0 || waiting.stream().anyMatch(r -> r > here) || toTheEdge && at < tracks - 1;
                if (!ahead && circular) {
                    int target = toTheEdge ? 0 : waiting.stream().min(Integer::compare).orElseThrow();
                    distance += at - target;
                    at = target;
                } else {
                    step = ahead ? step : -1;
                    at += step;
                    distance++;
                }
            }
        }
        result.set(0, distance);
        return result;
    }

    private static byte[] bytes(int length, int seed) {
        byte[] bytes = new byte[length];
        new Random(seed).nextBytes(bytes);
        return bytes;
    }

    private static CrashingDisk disk(int blocks) { return new CrashingDisk(blocks, MiniFileSystem.BLOCK); }

    private static void files() {
        CrashingDisk disk = disk(500);
        MiniFileSystem fs = MiniFileSystem.format(disk);
        fs.makeDirectory("/docs");
        for (int size : new int[] {0, 1, 511, 512, 513, 12 * 512, 12 * 512 + 1, MiniFileSystem.MAX_FILE_SIZE}) {
            fs.write("/docs/a", bytes(size, size));
            Check.assertTrue(Arrays.equals(bytes(size, size), fs.read("/docs/a")), "content of " + size + " bytes");
            fs.checkInvariants();
        }
        byte[] before = fs.read("/docs/a");
        List<Runnable> impossible = List.of(
                () -> fs.write("/docs/a", new byte[MiniFileSystem.MAX_FILE_SIZE + 1]), () -> fs.write("/docs", new byte[1]),
                () -> fs.write("/none/a", new byte[1]), () -> fs.write("/docs/a/b", new byte[1]), () -> fs.write("a", new byte[1]),
                () -> fs.write("/docs/../x", new byte[1]), () -> fs.write("/" + "x".repeat(61), new byte[1]),
                () -> fs.write("/", new byte[1]), () -> fs.read("/docs"), () -> fs.read("/none"), () -> fs.list("/docs/a"),
                () -> fs.makeDirectory("/docs"), () -> fs.delete("/docs"), () -> fs.delete("/"), () -> fs.delete("/none"),
                () -> fs.rename("/docs", "/docs/inside"), () -> fs.rename("/docs/a", "/docs"), () -> fs.rename("/", "/x"));
        for (Runnable operation : impossible) {
            long operations = disk.operations();
            Check.assertThrows(FileSystemException.class, operation::run, "refused");
            Check.assertEquals(operations, disk.operations(), "and nothing was written");
        }
        Check.assertTrue(Arrays.equals(before, fs.read("/docs/a")), "the old content is still there");
        Check.assertThrows(FileSystemException.class, () -> MiniFileSystem.mount(disk(500)), "an empty disk cannot be mounted");
        Check.assertThrows(FileSystemException.class, () -> {
            for (int i = 0; i < 200; i++) {
                fs.write("/f" + i, new byte[0]);
            }
        }, "inodes run out while there is still space");
        fs.checkInvariants();
        CrashingDisk tiny = disk(160);
        MiniFileSystem full = MiniFileSystem.format(tiny);
        Check.assertThrows(FileSystemException.class, () -> full.write("/big", new byte[40 * 512]), "the disk is full");
        full.checkInvariants();
        Check.assertEquals(List.of(), full.list("/"), "a failed write leaves no empty file behind");
    }

    /** The operation that changes the most blocks must still fit into the journal. */
    private static void largestOperation() {
        MiniFileSystem fs = MiniFileSystem.format(disk(1000));
        String longName = "/" + "n".repeat(57);
        for (int i = 100; i < 226; i++) {
            fs.write(longName + i, new byte[0]);
        }
        fs.write(longName + 226, bytes(MiniFileSystem.MAX_FILE_SIZE, 7));
        fs.checkInvariants();
        Check.assertEquals(127, fs.list("/").size(), "every inode is in use");
        Check.assertTrue(Arrays.equals(bytes(MiniFileSystem.MAX_FILE_SIZE, 7), fs.read(longName + 226)), "the largest file");
    }

    /** The same operations on a sorted map. Directories have the value null. */
    private static final class Model {
        private final TreeMap<String, byte[]> files = new TreeMap<>();

        boolean isDirectory(String path) { return path.isEmpty() || files.containsKey(path) && files.get(path) == null; }

        boolean isFile(String path) { return files.get(path) != null; }

        static String parent(String path) { return path.substring(0, path.lastIndexOf('/')); }

        List<String> children(String path) {
            return files.keySet().stream().filter(p -> parent(p).equals(path)).map(p -> p.substring(path.length() + 1)).toList();
        }

        Model copy() {
            Model copy = new Model();
            copy.files.putAll(files);
            return copy;
        }
    }

    private interface Operation {
        void run(MiniFileSystem fs);
    }

    /** Picks an operation, applies it to the model if it is legal, and returns it for the real file system. */
    private static Operation randomOperation(Random random, Model model, boolean[] legal) {
        String[] paths = {"/a", "/b", "/d", "/d/a", "/d/b", "/d/e", "/d/e/a"};
        String path = paths[random.nextInt(paths.length)];
        String other = paths[random.nextInt(paths.length)];
        boolean parentExists = model.isDirectory(Model.parent(path));
        switch (random.nextInt(5)) {
            case 0, 1 -> {
                byte[] content = bytes(random.nextInt(4) == 0 ? random.nextInt(9000) : random.nextInt(700), random.nextInt());
                legal[0] = parentExists && !model.isDirectory(path);
                if (legal[0]) {
                    model.files.put(path, content);
                }
                return fs -> fs.write(path, content);
            }
            case 2 -> {
                legal[0] = parentExists && !model.files.containsKey(path);
                if (legal[0]) {
                    model.files.put(path, null);
                }
                return fs -> fs.makeDirectory(path);
            }
            case 3 -> {
                legal[0] = model.files.containsKey(path) && (model.isFile(path) || model.children(path).isEmpty());
                if (legal[0]) {
                    model.files.remove(path);
                }
                return fs -> fs.delete(path);
            }
            default -> {
                boolean replaces = model.files.containsKey(other);
                legal[0] = model.files.containsKey(path) && model.isDirectory(Model.parent(other)) && !other.startsWith(path + "/")
                        && (path.equals(other) || !replaces || model.isFile(path) && model.isFile(other));
                if (legal[0] && !path.equals(other)) {
                    TreeMap<String, byte[]> moved = new TreeMap<>();
                    model.files.forEach((p, content) -> {
                        if (p.equals(path) || p.startsWith(path + "/")) {
                            moved.put(p, content);
                        }
                    });
                    moved.keySet().forEach(model.files::remove);
                    moved.forEach((p, content) -> model.files.put(other + p.substring(path.length()), content));
                }
                return fs -> fs.rename(path, other);
            }
        }
    }

    private static boolean same(MiniFileSystem fs, Model model) {
        return same(fs, model, "");
    }

    private static boolean same(MiniFileSystem fs, Model model, String directory) {
        List<String> names = fs.list(directory.isEmpty() ? "/" : directory);
        if (!names.equals(model.children(directory).stream().sorted().toList())) {
            return false;
        }
        for (String name : names) {
            String path = directory + "/" + name;
            if (fs.isDirectory(path) != model.isDirectory(path) || (fs.isDirectory(path) ? !same(fs, model, path)
                    : !Arrays.equals(fs.read(path), model.files.get(path)))) {
                return false;
            }
        }
        return true;
    }

    private static void filesRandom() {
        Random random = new Random(52);
        int refused = 0;
        for (int round = 0; round < 40; round++) {
            CrashingDisk disk = disk(400);
            MiniFileSystem fs = MiniFileSystem.format(disk);
            Model model = new Model();
            boolean[] legal = new boolean[1];
            for (int i = 0; i < 60; i++) {
                Operation operation = randomOperation(random, model, legal);
                if (legal[0]) {
                    operation.run(fs);
                } else {
                    refused++;
                    MiniFileSystem current = fs;
                    Check.assertThrows(FileSystemException.class, () -> operation.run(current), "refused like in the model");
                }
                fs.checkInvariants();
                Check.assertTrue(same(fs, model), "same files as the model");
                fs = MiniFileSystem.mount(disk); // nothing may live only in memory
            }
        }
        Check.assertTrue(refused > 200 && refused < 2200, "legal and illegal operations were tried: " + refused);
    }

    /** Runs one operation again and again, with the power failing one disk operation later each time. */
    private static void powerFailures() {
        Random random = new Random(53);
        int undone = 0;
        int finished = 0;
        for (int round = 0; round < 60; round++) {
            long seed = random.nextLong();
            boolean completed = false;
            for (int moment = 0; !completed; moment++) {
                Random script = new Random(seed); // the same script every time
                CrashingDisk disk = disk(400);
                MiniFileSystem fs = MiniFileSystem.format(disk);
                Model model = new Model();
                Model before = model;
                Operation last = null;
                boolean[] legal = new boolean[1];
                for (int i = 0; i < 8 || !legal[0]; i++) {
                    if (last != null) {
                        last.run(fs);
                    }
                    before = model.copy();
                    Operation next = randomOperation(script, model, legal);
                    last = legal[0] ? next : null;
                }
                Operation operation = last;
                disk.failAfter(moment);
                try {
                    operation.run(fs);
                    completed = true; // the power would have failed later
                } catch (CrashingDisk.PowerFailure e) {
                    // expected: this is the point of the test
                }
                disk.restart(random);
                if (random.nextInt(3) == 0) { // and it fails once more while recovering
                    disk.failAfter(random.nextInt(6));
                    try {
                        MiniFileSystem.mount(disk);
                    } catch (CrashingDisk.PowerFailure e) {
                        // expected
                    }
                    disk.restart(random);
                }
                MiniFileSystem recovered = MiniFileSystem.mount(disk);
                recovered.checkInvariants();
                boolean after = same(recovered, model);
                Check.assertTrue(completed ? after : after || same(recovered, before), "all or nothing, at moment " + moment);
                undone += after ? 0 : 1;
                finished += after && !completed ? 1 : 0;
            }
        }
        Check.assertTrue(undone > 100 && finished > 100, "crashes on both sides of the commit: " + undone + ", " + finished);
    }

    /** What an application sees: after write-then-rename the file is the old or the new one, never half of it. */
    private static void saveByRename() {
        Random random = new Random(54);
        for (int moment = 0; moment < 40; moment++) {
            CrashingDisk disk = disk(400);
            MiniFileSystem fs = MiniFileSystem.format(disk);
            fs.write("/settings", bytes(3000, 1));
            disk.failAfter(moment);
            try {
                fs.write("/settings.tmp", bytes(2000, 2));
                fs.rename("/settings.tmp", "/settings");
            } catch (CrashingDisk.PowerFailure e) {
                // expected
            }
            disk.restart(random);
            byte[] found = MiniFileSystem.mount(disk).read("/settings");
            Check.assertTrue(Arrays.equals(found, bytes(3000, 1)) || Arrays.equals(found, bytes(2000, 2)), "old or new");
        }
    }
}
