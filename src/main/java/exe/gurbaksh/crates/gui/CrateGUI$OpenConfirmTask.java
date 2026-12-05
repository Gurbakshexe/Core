package exe.gurbaksh.crates.gui;

import exe.gurbaksh.crates.Crates;
import exe.gurbaksh.crates.gui.ConfirmGUI;
import exe.gurbaksh.crates.manager.CrateManager;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

final class CrateGUI$OpenConfirmTask
implements Consumer {
    private final Crates plugin;
    private final CrateManager.CrateData crate;
    private final CrateManager.Reward reward;
    private final Player player;

    public CrateGUI$OpenConfirmTask(Crates crates, CrateManager.CrateData crateData, CrateManager.Reward reward, Player player) {
        this.plugin = crates;
        this.crate = crateData;
        this.reward = reward;
        this.player = player;
    }

    public void accept(Object object) {
        new ConfirmGUI(this.plugin, this.crate, this.reward, this.player).open();
    }
}

