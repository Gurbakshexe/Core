package exe.gurbaksh.teams.Manager;

import exe.gurbaksh.teams.Team;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class DataManager {
    private final String name;
    private String leader;
    private final LinkedHashSet<String> members;
    private final File teamFile;
    private final FileConfiguration teamConfig;
    private final Team plugin;

    public DataManager(String name, String leader, Team plugin) {
        this.name = name;
        this.leader = leader;
        this.members = new LinkedHashSet();
        this.members.add(leader);
        this.plugin = plugin;
        this.teamFile = this.getTeamFile(name);
        this.teamConfig = YamlConfiguration.loadConfiguration((File)this.teamFile);
        this.saveToFile();
    }

    public DataManager(String teamName, Team plugin) {
        this.plugin = plugin;
        this.teamFile = this.getTeamFile(teamName);
        this.teamConfig = YamlConfiguration.loadConfiguration((File)this.teamFile);
        this.name = this.teamConfig.getString("name", teamName);
        this.leader = this.teamConfig.getString("leader", "");
        this.members = new LinkedHashSet();
        if (this.teamConfig.contains("members")) {
            List saved = this.teamConfig.getStringList("members");
            this.members.addAll(saved);
        }
        long fallbackTime = this.teamFile.exists() ? this.teamFile.lastModified() : System.currentTimeMillis();
        boolean changed = false;
        for (String m : this.members) {
            if (this.teamConfig.contains("joinDates." + m)) continue;
            this.teamConfig.set("joinDates." + m, (Object)(fallbackTime > 0L ? fallbackTime : System.currentTimeMillis()));
            changed = true;
        }
        if (changed) {
            this.saveToFile();
        }
    }

    private File getTeamFile(String teamName) {
        File teamsFolder = new File(this.plugin.getDataFolder(), "Data/teams");
        if (teamsFolder.exists() || !teamsFolder.mkdirs()) {
            // empty if block
        }
        return new File(teamsFolder, teamName + ".yml");
    }

    public void saveToFile() {
        if (this.teamConfig == null || this.teamFile == null) {
            if (this.plugin != null) {
                // empty if block
            }
            return;
        }
        try {
            this.teamConfig.set("name", (Object)this.name);
            this.teamConfig.set("leader", (Object)this.leader);
            ArrayList<String> memberList = new ArrayList<String>(this.members);
            this.teamConfig.set("members", memberList);
            this.teamConfig.save(this.teamFile);
        }
        catch (IOException e) {
            if (this.plugin != null) {
                // empty if block
            }
        }
    }

    public void setHome(Location location) {
        this.teamConfig.set("home.world", (Object)location.getWorld().getName());
        this.teamConfig.set("home.x", (Object)location.getX());
        this.teamConfig.set("home.y", (Object)location.getY());
        this.teamConfig.set("home.z", (Object)location.getZ());
        this.teamConfig.set("home.yaw", (Object)Float.valueOf(location.getYaw()));
        this.teamConfig.set("home.pitch", (Object)Float.valueOf(location.getPitch()));
        this.saveToFile();
    }

    public Location getHome() {
        if (!this.teamConfig.contains("home")) {
            return null;
        }
        String worldName = this.teamConfig.getString("home.world");
        double x = this.teamConfig.getDouble("home.x");
        double y = this.teamConfig.getDouble("home.y");
        double z = this.teamConfig.getDouble("home.z");
        float yaw = (float)this.teamConfig.getDouble("home.yaw", 0.0);
        float pitch = (float)this.teamConfig.getDouble("home.pitch", 0.0);
        if (worldName != null && Bukkit.getWorld((String)worldName) != null) {
            return new Location(Bukkit.getWorld((String)worldName), x, y, z, yaw, pitch);
        }
        return null;
    }

    public boolean hasHome() {
        return this.teamConfig.contains("home");
    }

    public void deleteHome() {
        this.teamConfig.set("home", null);
        this.saveToFile();
    }

    public String getName() {
        return this.name;
    }

    public String getLeader() {
        return this.leader;
    }

    public Set<String> getMembers() {
        return new LinkedHashSet<String>(this.members);
    }

    public void addMember(String playerName) {
        this.members.add(playerName);
        if (this.teamConfig != null) {
            this.teamConfig.set("joinDates." + playerName, (Object)System.currentTimeMillis());
        }
        this.saveToFile();
    }

    public void removeMember(String playerName) {
        this.members.remove(playerName);
        if (this.teamConfig != null) {
            this.teamConfig.set("joinDates." + playerName, null);
        }
        this.saveToFile();
    }

    public boolean isMember(String playerName) {
        return this.members.contains(playerName);
    }

    public boolean isLeader(String playerName) {
        return Objects.equals(this.leader, playerName);
    }

    public void broadcastToMembers(String message) {
        for (String memberName : this.members) {
            Player player = Bukkit.getPlayer((String)memberName);
            if (player == null || !player.isOnline()) continue;
            player.sendMessage(message);
        }
    }

    public int getMemberCount() {
        return this.members.size();
    }

    public boolean hasMember(String playerName) {
        return this.isMember(playerName);
    }

    public void setLeader(String newLeader) {
        this.leader = newLeader;
        this.saveToFile();
    }

    public void deleteTeamFile() {
        boolean deleted;
        if (!this.teamFile.exists() || !(deleted = this.teamFile.delete())) {
            // empty if block
        }
    }

    public FileConfiguration getTeamConfig() {
        return this.teamConfig;
    }

    public long getMemberJoinTime(String playerName) {
        if (this.teamConfig == null) {
            return 0L;
        }
        return this.teamConfig.getLong("joinDates." + playerName, 0L);
    }

    public static boolean teamExists(String teamName, Team plugin) {
        File teamFile = new File(plugin.getDataFolder(), "Teams" + File.separator + teamName + ".yml");
        return teamFile.exists();
    }

    public static List<String> getAllTeamNames(Team plugin) {
        File[] files;
        ArrayList<String> teamNames = new ArrayList<String>();
        File teamsFolder = new File(plugin.getDataFolder(), "Data/teams");
        if (teamsFolder.exists() && teamsFolder.isDirectory() && (files = teamsFolder.listFiles((dir, name) -> name.endsWith(".yml"))) != null) {
            for (File file : files) {
                String fileName = file.getName();
                teamNames.add(fileName.substring(0, fileName.length() - 4));
            }
        }
        return teamNames;
    }
}

