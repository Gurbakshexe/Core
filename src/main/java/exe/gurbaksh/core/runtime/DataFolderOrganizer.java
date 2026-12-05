package exe.gurbaksh.core.runtime;

import exe.gurbaksh.core.utils.CoreLog;
import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.FileVisitor;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileAttribute;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class DataFolderOrganizer {
    private static final Map<String, String[]> LEGACY = new LinkedHashMap<String, String[]>();

    private DataFolderOrganizer() {
    }

    public static void prepare(File file) {
        if (file == null) {
            return;
        }
        try {
            Files.createDirectories(file.toPath(), new FileAttribute[0]);
        }
        catch (IOException iOException) {
            return;
        }
        DataFolderOrganizer.removeObsoleteResources(file);
        for (Map.Entry<String, String[]> entry : LEGACY.entrySet()) {
            File file2 = new File(file, entry.getKey());
            File file3 = new File(file2, "Data");
            try {
                Files.createDirectories(file3.toPath(), new FileAttribute[0]);
            }
            catch (IOException iOException) {
                continue;
            }
            for (String string : entry.getValue()) {
                if (string.endsWith(".db")) {
                    DataFolderOrganizer.migrateDatabaseFamily(file2, file3, string);
                    continue;
                }
                DataFolderOrganizer.migrate(file2, file3, string);
            }
            if ("Sell".equals(entry.getKey())) {
                DataFolderOrganizer.migrateSellBackups(file2, file3);
            }
            if (!"Spawners".equals(entry.getKey())) continue;
            DataFolderOrganizer.deleteIfEmpty(new File(file2, "data").toPath());
        }
    }

    private static void removeObsoleteResources(File file) {
        DataFolderOrganizer.deleteFile(new File(file, "Shards/GUI/gui.pay.yml").toPath());
        DataFolderOrganizer.deleteFile(new File(file, "Shards/GUI/gui.upgrade.yml").toPath());
        DataFolderOrganizer.deleteFile(new File(file, "Shards/GUI/gui.view.yml").toPath());
        DataFolderOrganizer.deleteIfEmpty(new File(file, "Shards/GUI").toPath());
        DataFolderOrganizer.deleteFile(new File(file, "Sell/gui/sell.history.yml").toPath());
        DataFolderOrganizer.deleteIfEmpty(new File(file, "prices").toPath());
    }

    private static void migrateDatabaseFamily(File file, File file2, String string) {
        Path path = new File(file, string).toPath();
        Path path2 = new File(file2, DataFolderOrganizer.leafName(string)).toPath();
        if (!Files.exists(path, new LinkOption[0])) {
            return;
        }
        if (Files.exists(path2, new LinkOption[0])) {
            return;
        }
        try {
            DataFolderOrganizer.moveFile(path, path2);
            DataFolderOrganizer.moveIfPresent(new File(file, string + "-wal").toPath(), new File(file2, DataFolderOrganizer.leafName(string) + "-wal").toPath());
            DataFolderOrganizer.moveIfPresent(new File(file, string + "-shm").toPath(), new File(file2, DataFolderOrganizer.leafName(string) + "-shm").toPath());
        }
        catch (IOException iOException) { CoreLog.warn("DataFolderOrganizer", iOException); }
    }

    private static void migrateSellBackups(File file2, File file3) {
        File[] fileArray = file2.listFiles(file -> file != null && file.isDirectory() && file.getName().startsWith("playerdata_backup_"));
        if (fileArray == null || fileArray.length == 0) {
            return;
        }
        Path path = new File(file3, "backups").toPath();
        try {
            Files.createDirectories(path, new FileAttribute[0]);
        }
        catch (IOException iOException) {
            return;
        }
        for (File file4 : fileArray) {
            try {
                DataFolderOrganizer.mergeDirectory(file4.toPath(), path.resolve(file4.getName()));
            }
            catch (IOException iOException) { CoreLog.warn("DataFolderOrganizer", iOException); }
        }
    }

    private static void migrate(File file, File file2, String string) {
        File file3 = new File(file, string);
        if (!file3.exists()) {
            return;
        }
        String string2 = DataFolderOrganizer.leafName(string);
        if (string2.equals("Playerdata") || string2.equals("Teams")) {
            string2 = string2.toLowerCase(Locale.ROOT);
        }
        Path path = new File(file2, string2).toPath();
        try {
            if (file3.isDirectory()) {
                DataFolderOrganizer.mergeDirectory(file3.toPath(), path);
            } else {
                DataFolderOrganizer.moveFile(file3.toPath(), path);
            }
        }
        catch (IOException iOException) { CoreLog.warn("DataFolderOrganizer", iOException); }
    }

    private static String leafName(String string) {
        String string2 = string.replace('\\', '/');
        int n = string2.lastIndexOf(47);
        return n >= 0 ? string2.substring(n + 1) : string2;
    }

    private static void moveIfPresent(Path path, Path path2) throws IOException {
        if (Files.exists(path, new LinkOption[0]) && !Files.exists(path2, new LinkOption[0])) {
            DataFolderOrganizer.moveFile(path, path2);
        }
    }

    private static void moveFile(Path path, Path path2) throws IOException {
        Files.createDirectories(path2.getParent(), new FileAttribute[0]);
        if (Files.exists(path2, new LinkOption[0])) {
            return;
        }
        try {
            Files.move(path, path2, StandardCopyOption.ATOMIC_MOVE);
        }
        catch (AtomicMoveNotSupportedException atomicMoveNotSupportedException) {
            Files.move(path, path2, new CopyOption[0]);
        }
    }

    private static void mergeDirectory(final Path path, final Path path2) throws IOException {
        Files.createDirectories(path2, new FileAttribute[0]);
        Files.walkFileTree(path, (FileVisitor<? super Path>)new SimpleFileVisitor<Path>(){

            @Override
            public FileVisitResult preVisitDirectory(Path path3, BasicFileAttributes basicFileAttributes) throws IOException {
                Files.createDirectories(path2.resolve(path.relativize(path3)), new FileAttribute[0]);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path path3, BasicFileAttributes basicFileAttributes) throws IOException {
                Path path22 = path2.resolve(path.relativize(path3));
                if (!Files.exists(path22, new LinkOption[0])) {
                    DataFolderOrganizer.moveFile(path3, path22);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path path3, IOException iOException) throws IOException {
                DataFolderOrganizer.deleteIfEmpty(path3);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void deleteFile(Path path) {
        try {
            Files.deleteIfExists(path);
        }
        catch (IOException iOException) { CoreLog.warn("DataFolderOrganizer", iOException); }
    }

    private static void deleteIfEmpty(Path path) {
        try {
            if (!Files.isDirectory(path, new LinkOption[0])) {
                return;
            }
            try (DirectoryStream<Path> directoryStream = Files.newDirectoryStream(path);){
                if (!directoryStream.iterator().hasNext()) {
                    Files.deleteIfExists(path);
                }
            }
        }
        catch (IOException iOException) { CoreLog.warn("DataFolderOrganizer", iOException); }
    }

    static {
        LEGACY.put("Auction", new String[]{"storage.db", "player.db"});
        LEGACY.put("Baltop", new String[]{"storage.db"});
        LEGACY.put("Bounty", new String[]{"bounties.db", "heads.db"});
        LEGACY.put("Crates", new String[]{"storage.db"});
        LEGACY.put("DeathMessages", new String[]{"playerdata.yml"});
        LEGACY.put("Homes", new String[]{"Playerdata", "playerdata"});
        LEGACY.put("KillReward", new String[]{"storage.db"});
        LEGACY.put("Leaderboards", new String[]{"heads.db", "stats.db"});
        LEGACY.put("MSG", new String[]{"data.db"});
        LEGACY.put("Order", new String[]{"orders.yml"});
        LEGACY.put("Paycore", new String[]{"players", "paycore_backup.db"});
        LEGACY.put("Rules", new String[]{"data.db"});
        LEGACY.put("Sell", new String[]{"playerdata"});
        LEGACY.put("Settings", new String[]{"Playerdata", "playerdata"});
        LEGACY.put("Shards", new String[]{"playerdata", "data.db"});
        LEGACY.put("Shop", new String[]{"players"});
        LEGACY.put("Spawn", new String[]{"spawns.yml", "playerdata.yml"});
        LEGACY.put("Spawners", new String[]{"data/spawners.properties"});
        LEGACY.put("TPA", new String[]{"playerdata.yml"});
        LEGACY.put("Teams", new String[]{"Teams", "teams"});
    }
}

