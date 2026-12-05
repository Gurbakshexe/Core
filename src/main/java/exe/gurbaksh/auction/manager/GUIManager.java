package exe.gurbaksh.auction.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.manager.Eco;
import exe.gurbaksh.auction.utils.AuctionItem;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class GUIManager {
    private FileConfiguration guiConfig;
    private File guiFile;
    private FileConfiguration myItemsGuiConfig;
    private File myItemsGuiFile;
    private List<Integer> cachedAuctionSlots = null;
    private ItemStack cachedPreviousPageItem = null;
    private ItemStack cachedNextPageItem = null;
    private ItemStack cachedFilterItem = null;
    private ItemStack cachedSearchItem = null;
    private ItemStack cachedMyAuctionsItem = null;
    private final Map<SortType, Integer> sortTypeToIndex = new HashMap<SortType, Integer>();

    public GUIManager() {
        this.setupGUIConfig();
    }

    private void setupGUIConfig() {
        File guiFolder;
        File dataFolder = AuctionHouse.getInstance().getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        if (!(guiFolder = new File(dataFolder, "gui")).exists()) {
            guiFolder.mkdirs();
        }
        String mainResource = null;
        if (AuctionHouse.getInstance().getResource("gui/main.gui.yml") != null) {
            mainResource = "gui/main.gui.yml";
        } else if (AuctionHouse.getInstance().getResource("main.gui.yml") != null) {
            mainResource = "main.gui.yml";
        }
        this.guiFile = new File(guiFolder, "main.gui.yml");
        if (!this.guiFile.exists() && mainResource != null) {
            AuctionHouse.getInstance().saveResource(mainResource, false);
        }
        this.guiConfig = YamlConfiguration.loadConfiguration((File)this.guiFile);
        String[] myItemsCandidates = new String[]{"gui/my-items.gui.yml", "gui/my.items.gui.yml", "my-items.gui.yml", "my.items.gui.yml"};
        String foundMyItemsResource = null;
        for (String candidate : myItemsCandidates) {
            if (AuctionHouse.getInstance().getResource(candidate) == null) continue;
            foundMyItemsResource = candidate;
            break;
        }
        String myItemsFileName = "my-items.gui.yml";
        if (foundMyItemsResource != null) {
            myItemsFileName = foundMyItemsResource.startsWith("gui/") ? foundMyItemsResource.substring("gui/".length()) : foundMyItemsResource;
        }
        this.myItemsGuiFile = new File(guiFolder, myItemsFileName);
        if (!this.myItemsGuiFile.exists() && foundMyItemsResource != null) {
            AuctionHouse.getInstance().saveResource(foundMyItemsResource, false);
        }
        this.myItemsGuiConfig = YamlConfiguration.loadConfiguration((File)this.myItemsGuiFile);
    }

    public void reloadGUIConfig() {
        this.guiConfig = YamlConfiguration.loadConfiguration((File)this.guiFile);
        this.myItemsGuiConfig = YamlConfiguration.loadConfiguration((File)this.myItemsGuiFile);
        this.cachedAuctionSlots = null;
        this.cachedPreviousPageItem = null;
        this.cachedNextPageItem = null;
        this.cachedFilterItem = null;
        this.cachedSearchItem = null;
        this.cachedMyAuctionsItem = null;
        this.sortTypeToIndex.clear();
        AuctionHouse.getInstance().getChatSignManager().loadConfig();
    }

    public FileConfiguration getGuiConfig() {
        return this.guiConfig;
    }

    public FileConfiguration getMyItemsGuiConfig() {
        return this.myItemsGuiConfig;
    }

    public String getMainGUITitle(int currentPage) {
        String title = this.guiConfig.getString("main-gui.title", "&8\u1d00\u1d1c\u1d04\u1d1b\u026a\u1d0f\u0274 (Page %current_page%)");
        title = title.replace("%current_page%", String.valueOf(currentPage));
        return ColorUtils.color(title);
    }

    public int getMainGUISize() {
        return this.guiConfig.getInt("main-gui.size", 54);
    }

    public int getAutoUpdateTicks() {
        return this.guiConfig.getInt("auto-update-ticks", 1200);
    }

    public List<Integer> getAuctionSlots() {
        if (this.cachedAuctionSlots != null) {
            return this.cachedAuctionSlots;
        }
        ArrayList<Integer> slots = new ArrayList<Integer>();
        Object slotsObj = this.guiConfig.get("main-gui.auction-slots");
        if (slotsObj instanceof List) {
            List list = (List)slotsObj;
            for (Object obj : list) {
                String slotStr = obj.toString();
                this.parseSlotString(slotStr, slots);
            }
        } else if (slotsObj instanceof String) {
            this.parseSlotString(slotsObj.toString(), slots);
        }
        this.cachedAuctionSlots = slots;
        return this.cachedAuctionSlots;
    }

    private void parseSlotString(String slotStr, List<Integer> slots) {
        if (slotStr.contains("-")) {
            String[] range = slotStr.split("-");
            try {
                int start = Integer.parseInt(range[0].trim());
                int end = Integer.parseInt(range[1].trim());
                for (int i = start; i <= end; ++i) {
                    slots.add(i);
                }
            }
            catch (NumberFormatException numberFormatException) { CoreLog.debug("GUIManager", numberFormatException); }
        } else {
            try {
                slots.add(Integer.parseInt(slotStr.trim()));
            }
            catch (NumberFormatException numberFormatException) { CoreLog.debug("GUIManager", numberFormatException); }
        }
    }

    public ItemStack getPreviousPageItem() {
        if (this.cachedPreviousPageItem != null) {
            return this.cachedPreviousPageItem;
        }
        String materialName = this.guiConfig.getString("previous-page.material", "ARROW");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.ARROW;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.guiConfig.getString("previous-page.name", "&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.guiConfig.getStringList("previous-page.lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        this.cachedPreviousPageItem = item;
        return this.cachedPreviousPageItem;
    }

    public int getPreviousPageSlot() {
        return this.guiConfig.getInt("previous-page.slot", 45);
    }

    public ItemStack getNextPageItem() {
        if (this.cachedNextPageItem != null) {
            return this.cachedNextPageItem;
        }
        String materialName = this.guiConfig.getString("next-page.material", "ARROW");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.ARROW;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.guiConfig.getString("next-page.name", "&#00fc88\u0274\u1d07x\u1d1b")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.guiConfig.getStringList("next-page.lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        this.cachedNextPageItem = item;
        return this.cachedNextPageItem;
    }

    public int getNextPageSlot() {
        return this.guiConfig.getInt("next-page.slot", 53);
    }

    public ItemStack getRefreshItem(Player player) {
        String materialName = this.guiConfig.getString("refresh.material", "PAPER");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.PAPER;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.guiConfig.getString("refresh.name", "&#00fc88\u1d00\u1d1c\u1d04\u1d1b\u026a\u1d0f\u0274")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.guiConfig.getStringList("refresh.lore")) {
            String formattedLine = line.replace("%sell_count%", String.valueOf(AuctionHouse.getInstance().getAuctionManager().getPlayerAuctionCount(player.getUniqueId()))).replace("%sell_limit%", String.valueOf(AuctionHouse.getInstance().getAuctionManager().getMaxAuctionsForPlayer(player)));
            lore.add(ColorUtils.color(formattedLine));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public int getRefreshSlot() {
        return this.guiConfig.getInt("refresh.slot", 49);
    }

    public ItemStack getSortItem(SortType currentSort) {
        String materialName = this.guiConfig.getString("sort.material", "CAULDRON");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.CAULDRON;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String displayName = ColorUtils.color(this.guiConfig.getString("sort.name", "&#00fc88\ua731\u1d0f\u0280\u1d1b"));
        meta.setDisplayName(displayName);
        List<String> configLore = this.guiConfig.getStringList("sort.lore");
        ArrayList<String> lore = new ArrayList<String>();
        if (!configLore.isEmpty()) {
            for (String line : configLore) {
                lore.add(ColorUtils.color(line));
            }
        }
        List keys = this.guiConfig.getStringList("sort.keys");
        List options = this.guiConfig.getStringList("sort.options");
        String activePrefix = this.guiConfig.getString("sort.active_prefix", "&#00fc88\u25cf ");
        String inactivePrefix = this.guiConfig.getString("sort.inactive_prefix", "&f\u25cf ");
        String coloredActivePrefix = ColorUtils.color(activePrefix);
        String coloredInactivePrefix = ColorUtils.color(inactivePrefix);
        if (this.sortTypeToIndex.isEmpty()) {
            for (int i = 0; i < keys.size(); ++i) {
                String key = ((String)keys.get(i)).toLowerCase();
                if (key.contains("highest") || key.contains("priciest")) {
                    this.sortTypeToIndex.put(SortType.PRICIEST, i);
                    continue;
                }
                if (key.contains("lowest") || key.contains("cheapest")) {
                    this.sortTypeToIndex.put(SortType.CHEAPEST, i);
                    continue;
                }
                if (key.contains("last") || key.contains("oldest")) {
                    this.sortTypeToIndex.put(SortType.OLDEST, i);
                    continue;
                }
                if (!key.contains("recent") && !key.contains("newest")) continue;
                this.sortTypeToIndex.put(SortType.NEWEST, i);
            }
        }
        int currentIndex = this.sortTypeToIndex.getOrDefault((Object)currentSort, 0);
        for (int i = 0; i < options.size(); ++i) {
            String option = (String)options.get(i);
            String coloredOption = ColorUtils.color(option);
            String line = i == currentIndex ? coloredActivePrefix + coloredOption : coloredInactivePrefix + coloredOption;
            lore.add(line);
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public int getSortSlot() {
        return this.guiConfig.getInt("sort.slot", 47);
    }

    public ItemStack getFilterItem(String currentFilter) {
        int i;
        String materialName = this.guiConfig.getString("filter.material", "HOPPER");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.HOPPER;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String displayName = ColorUtils.color(this.guiConfig.getString("filter.name", "&#00fc88\ua730\u026a\u029f\u1d1b\u1d07\u0280"));
        meta.setDisplayName(displayName);
        List<String> configLore = this.guiConfig.getStringList("filter.lore");
        ArrayList<String> lore = new ArrayList<String>();
        if (!configLore.isEmpty()) {
            for (String line : configLore) {
                lore.add(ColorUtils.color(line));
            }
        }
        List options = this.guiConfig.getStringList("filter.options");
        String activePrefix = this.guiConfig.getString("filter.active_prefix", "&#00fc88\u25cf ");
        String inactivePrefix = this.guiConfig.getString("filter.inactive_prefix", "&f\u25cf ");
        String coloredActivePrefix = ColorUtils.color(activePrefix);
        String coloredInactivePrefix = ColorUtils.color(inactivePrefix);
        int currentIndex = 0;
        for (i = 0; i < options.size(); ++i) {
            if (!((String)options.get(i)).equalsIgnoreCase(currentFilter)) continue;
            currentIndex = i;
            break;
        }
        for (i = 0; i < options.size(); ++i) {
            String option = (String)options.get(i);
            String coloredOption = ColorUtils.color(option);
            if (i == currentIndex) {
                lore.add(coloredActivePrefix + coloredOption);
                continue;
            }
            lore.add(coloredInactivePrefix + coloredOption);
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public List<String> getFilterOptions() {
        return this.guiConfig.getStringList("filter.options");
    }

    public int getFilterSlot() {
        return this.guiConfig.getInt("filter.slot", 48);
    }

    public ItemStack getMyAuctionsItem(Player player) {
        if (this.cachedMyAuctionsItem != null) {
            return this.cachedMyAuctionsItem;
        }
        String materialName = this.guiConfig.getString("my-items.material", "CHEST");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.CHEST;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.guiConfig.getString("my-items.name", "&#00fc88\u028f\u1d0f\u1d1c\u0280 \u026a\u1d1b\u1d07\u1d0d\ua731")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.guiConfig.getStringList("my-items.lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        this.cachedMyAuctionsItem = item;
        return this.cachedMyAuctionsItem;
    }

    public int getMyAuctionsSlot() {
        return this.guiConfig.getInt("my-items.slot", 51);
    }

    public ItemStack getSearchItem() {
        if (this.cachedSearchItem != null) {
            return this.cachedSearchItem;
        }
        String materialName = this.guiConfig.getString("search.material", "OAK_SIGN");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.OAK_SIGN;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.guiConfig.getString("search.name", "&#00fc88s\u1d07\u1d00\u0280\u1d04\u029c")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.guiConfig.getStringList("search.lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        this.cachedSearchItem = item;
        return this.cachedSearchItem;
    }

    public int getSearchSlot() {
        return this.guiConfig.getInt("search.slot", 50);
    }

    public List<String> getAuctionItemLore() {
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.guiConfig.getStringList("auction-item-lore")) {
            lore.add(ColorUtils.color(line));
        }
        return lore;
    }

    public ItemStack createAuctionItem(AuctionItem auction) {
        ItemStack item = auction.getItemStack().clone();
        ItemMeta meta = item.getItemMeta();
        List originalLore = meta.hasLore() ? meta.getLore() : new ArrayList();
        List<String> auctionLoreLines = this.getAuctionItemLore();
        ArrayList<String> combinedLore = new ArrayList<String>();
        if (!originalLore.isEmpty()) {
            combinedLore.addAll(originalLore);
        }
        for (String line : auctionLoreLines) {
            String formattedLine = line.replace("%seller%", auction.getSellerName()).replace("%price%", Eco.format(auction.getPrice(), true)).replace("%expires%", auction.getTimeLeft());
            combinedLore.add(formattedLine);
        }
        meta.setLore(combinedLore);
        item.setItemMeta(meta);
        return item;
    }

    public String getMyItemsGUITitle(int currentPage, int totalPages) {
        String title = this.myItemsGuiConfig.getString("my-items-gui.title", "&8\u1d00\u1d1c\u1d04\u1d1b\u026a\u1d0f\u0274 -> Your Items");
        title = title.replace("%current_page%", String.valueOf(currentPage));
        return ColorUtils.color(title);
    }

    public int getMyItemsGUISize() {
        return this.myItemsGuiConfig.getInt("my-items-gui.size", 27);
    }

    public List<Integer> getMyItemsAuctionSlots() {
        ArrayList<Integer> slots = new ArrayList<Integer>();
        String slotsConfig = this.myItemsGuiConfig.getString("my-items-gui.my-items-slots", "1-25");
        if (slotsConfig.contains("-")) {
            String[] range = slotsConfig.split("-");
            try {
                int start = Integer.parseInt(range[0].trim());
                int end = Integer.parseInt(range[1].trim());
                for (int i = start; i <= end; ++i) {
                    slots.add(i);
                }
            }
            catch (NumberFormatException e) {
                for (int i = 0; i <= 44; ++i) {
                    slots.add(i);
                }
            }
        } else {
            String[] singleSlots;
            for (String slotStr : singleSlots = slotsConfig.split(",")) {
                try {
                    slots.add(Integer.parseInt(slotStr.trim()));
                }
                catch (NumberFormatException numberFormatException) { CoreLog.debug("GUIManager", numberFormatException); }
            }
        }
        return slots;
    }

    public int getMyItemsAutoUpdateTicks() {
        return this.myItemsGuiConfig.getInt("auto-update-ticks", 20);
    }

    public ItemStack getMyItemsPreviousPageItem() {
        String materialName = this.myItemsGuiConfig.getString("previous-page.material", "ARROW");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.ARROW;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.myItemsGuiConfig.getString("previous-page.name", "&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.myItemsGuiConfig.getStringList("previous-page.lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public int getMyItemsPreviousPageSlot() {
        return this.myItemsGuiConfig.getInt("previous-page.slot", 45);
    }

    public ItemStack getMyItemsNextPageItem() {
        String materialName = this.myItemsGuiConfig.getString("next-page.material", "ARROW");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.ARROW;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.myItemsGuiConfig.getString("next-page.name", "&#00fc88\u0274\u1d07x\u1d1b")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.myItemsGuiConfig.getStringList("next-page.lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public int getMyItemsNextPageSlot() {
        return this.myItemsGuiConfig.getInt("next-page.slot", 53);
    }

    public ItemStack getMyItemsRefreshItem() {
        String materialName = this.myItemsGuiConfig.getString("refresh.material", "CLOCK");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.CLOCK;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.myItemsGuiConfig.getString("refresh.name", "&#00fc88\u1d00\u1d1c\u1d04\u1d1b\u026a\u1d0f\u0274")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.myItemsGuiConfig.getStringList("refresh.lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public int getMyItemsRefreshSlot() {
        return this.myItemsGuiConfig.getInt("refresh.slot", 49);
    }

    public ItemStack getMyItemsInformationItem(Player player) {
        String materialName = this.myItemsGuiConfig.getString("information.material", "PAPER");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.PAPER;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.myItemsGuiConfig.getString("information.name", "&#00fc88\u1d00\u1d1c\u1d04\u1d1b\u026a\u1d0f\u0274")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.myItemsGuiConfig.getStringList("information.lore")) {
            String formattedLine = line.replace("%sell_count%", String.valueOf(AuctionHouse.getInstance().getAuctionManager().getPlayerAuctionCount(player.getUniqueId()))).replace("%sell_limit%", String.valueOf(AuctionHouse.getInstance().getAuctionManager().getMaxAuctionsForPlayer(player)));
            lore.add(ColorUtils.color(formattedLine));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public int getMyItemsInformationSlot() {
        return this.myItemsGuiConfig.getInt("information.slot", 50);
    }

    public static enum SortType {
        NEWEST,
        OLDEST,
        CHEAPEST,
        PRICIEST;

    }
}

