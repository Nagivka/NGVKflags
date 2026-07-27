package ua.nagivka.nGVKflags;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.SuffixNode;
import org.bukkit.entity.Player;

import java.util.Optional;

public class LuckPermsManager {

    private final LuckPerms luckPerms;
    private final int priority;

    public LuckPermsManager(int priority) {
        this.luckPerms = LuckPermsProvider.get();
        this.priority = priority;
    }

    public void setFlagSuffix(Player player, String flagChar) {
        String formattedGlyph = ColorUtils.formatGlyph(flagChar);
        luckPerms.getUserManager().modifyUser(player.getUniqueId(), user -> {
            user.data().clear(NodeType.SUFFIX.predicate(node -> node.getPriority() == priority));
            SuffixNode node = SuffixNode.builder(" " + formattedGlyph, priority).build();
            user.data().add(node);
        });
    }

    public void removeFlagSuffix(Player player) {
        luckPerms.getUserManager().modifyUser(player.getUniqueId(), user -> {
            user.data().clear(NodeType.SUFFIX.predicate(node -> node.getPriority() == priority));
        });
    }

    public String getCurrentFlagChar(Player player) {
        User user = luckPerms.getUserManager().getUser(player.getUniqueId());
        if (user == null) return "";

        Optional<SuffixNode> suffixNode = user.getNodes(NodeType.SUFFIX).stream()
                .filter(node -> node.getPriority() == priority)
                .findFirst();

        return suffixNode.map(node -> node.getMetaValue().trim()).orElse("");
    }
}