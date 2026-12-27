package net.pixeldreamstudios.difficultyplus.compat.emi;

import dev.emi.emi.runtime.EmiReloadManager;
import net.pixeldreamstudios.difficultyplus.client.loot.ClientLoot;
import net.pixeldreamstudios.difficultyplus.loot.RuleSheet;

import java.util.List;

public final class EmiRuleSync {

    private static List<RuleSheet> shown;
    private static boolean listening;

    private EmiRuleSync() {}

    public static synchronized void shown(List<RuleSheet> sheets) {
        shown = sheets;
        if (!listening) {
            listening = true;
            ClientLoot.listen(EmiRuleSync::changed);
        }
    }

    private static synchronized void changed() {
        if (!ClientLoot.joined()) {
            shown = null;
            return;
        }
        if (shown != null && !shown.equals(ClientLoot.sheets())) {
            shown = null;
            EmiReloadManager.reload();
        }
    }
}
